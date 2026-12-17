package com.example.browser

import android.app.Application
import android.view.View
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.BrowserDatabase
import com.example.data.local.BrowserPreferences
import com.example.data.local.BrowserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: BrowserRepository = BrowserRepository(
        dao = BrowserDatabase.getInstance(application).browserDao(),
        preferences = BrowserPreferences(application)
    )

    val webViewPool: WebViewPool = WebViewPool(application.applicationContext)

    private val _uiState = MutableStateFlow(
        BrowserUiState(
            isDeviceSecure = CarConnectionMonitor.isDeviceSecure(application)
        )
    )
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    private val _customFullScreenView = MutableStateFlow<Pair<View, WebChromeClient.CustomViewCallback>?>(null)
    val customFullScreenView: StateFlow<Pair<View, WebChromeClient.CustomViewCallback>?> =
        _customFullScreenView.asStateFlow()

    private val carConnectionMonitor = CarConnectionMonitor(application) { mode ->
        _uiState.update { it.copy(carDisplayMode = mode) }
    }

    val webViewCallbacks: WebViewCallbacks = object : WebViewCallbacks {
        override fun onPageStarted(tabId: String, url: String) {
            updateTab(tabId) { tab ->
                tab.copy(
                    url = url,
                    isLoading = true,
                    progress = 12,
                    isSecureHttps = url.startsWith("https://", ignoreCase = true),
                    pageError = null
                )
            }
        }

        override fun onPageFinished(
            tabId: String,
            url: String,
            title: String,
            canGoBack: Boolean,
            canGoForward: Boolean
        ) {
            var isPrivateTab = false
            updateTab(tabId) { tab ->
                isPrivateTab = tab.isPrivate
                tab.copy(
                    url = url,
                    title = title,
                    isLoading = false,
                    progress = 100,
                    canGoBack = canGoBack,
                    canGoForward = canGoForward,
                    isSecureHttps = url.startsWith("https://", ignoreCase = true)
                )
            }
            if (!isPrivateTab && UrlValidator.isSafeNavigationUrl(url)) {
                viewModelScope.launch {
                    repository.recordVisit(title = title, url = url)
                }
            }
        }

        override fun onProgressChanged(tabId: String, progress: Int) {
            updateTab(tabId) { tab ->
                tab.copy(
                    progress = progress,
                    isLoading = progress in 1..99
                )
            }
        }

        override fun onTitleReceived(tabId: String, title: String) {
            updateTab(tabId) { tab -> tab.copy(title = title) }
        }

        override fun onPageError(tabId: String, error: PageError) {
            updateTab(tabId) { tab ->
                tab.copy(
                    isLoading = false,
                    progress = 0,
                    pageError = error
                )
            }
        }

        override fun onFindResult(activeOrdinal: Int, numberOfMatches: Int) {
            _uiState.update { state ->
                state.copy(
                    findInPage = state.findInPage.copy(
                        activeMatchIndex = if (numberOfMatches > 0) activeOrdinal + 1 else 0,
                        totalMatches = numberOfMatches
                    )
                )
            }
        }

        override fun onOpenNewTabRequested(url: String) {
            openNewTab(initialUrl = url, isPrivate = _uiState.value.activeTab.isPrivate)
        }

        override fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback) {
            _customFullScreenView.value = view to callback
        }

        override fun onHideCustomView() {
            exitFullScreenVideo()
        }
    }

    init {
        carConnectionMonitor.start()

        viewModelScope.launch {
            repository.bookmarks.collect { bookmarks ->
                _uiState.update { it.copy(bookmarks = bookmarks) }
            }
        }
        viewModelScope.launch {
            repository.history.collect { history ->
                _uiState.update { it.copy(history = history) }
            }
        }
        viewModelScope.launch {
            repository.settings.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                webViewPool.applySettingsToAll(_uiState.value.tabs, settings)
            }
        }
    }

    fun refreshDeviceSecurityStatus() {
        val secure = CarConnectionMonitor.isDeviceSecure(getApplication())
        _uiState.update { it.copy(isDeviceSecure = secure) }
    }

    fun submitOmnibarInput(rawInput: String) {
        val settings = _uiState.value.settings
        when (val result = UrlValidator.resolveInput(rawInput, settings.searchEngine)) {
            is UrlResolution.ValidUrl -> navigateActiveTab(result.url)
            UrlResolution.BlockedScheme -> {
                showSnackbar("Only secure web addresses (HTTPS) are allowed in DashWeb.")
            }
            UrlResolution.Empty -> Unit
        }
    }

    fun handleIncomingUrl(rawUrl: String?) {
        val sanitized = UrlValidator.sanitizeIncomingIntentUrl(rawUrl) ?: return
        val active = _uiState.value.activeTab
        if (active.isSpeedDial) {
            navigateActiveTab(sanitized)
        } else {
            openNewTab(initialUrl = sanitized, isPrivate = false)
        }
    }

    fun navigateActiveTab(url: String) {
        if (!UrlValidator.isSafeNavigationUrl(url)) {
            showSnackbar("Only secure web addresses (HTTPS) are allowed in DashWeb.")
            return
        }
        val activeTab = _uiState.value.activeTab
        closeOverlay()
        closeFindInPage()

        val webView = webViewPool.getOrCreate(
            tabId = activeTab.id,
            isPrivate = activeTab.isPrivate,
            settings = _uiState.value.settings,
            callbacks = webViewCallbacks
        )
        updateTab(activeTab.id) { tab ->
            tab.copy(
                url = url,
                title = UrlValidator.extractDisplayHost(url),
                isLoading = true,
                progress = 10,
                isSecureHttps = url.startsWith("https://", ignoreCase = true),
                pageError = null
            )
        }
        webView.loadUrl(url)
    }

    fun goHome() {
        val activeTab = _uiState.value.activeTab
        closeFindInPage()
        closeOverlay()
        webViewPool.get(activeTab.id)?.stopLoading()
        updateTab(activeTab.id) { tab ->
            tab.copy(
                url = null,
                title = "",
                isLoading = false,
                progress = 0,
                pageError = null
            )
        }
    }

    fun goBack(): Boolean {
        if (_customFullScreenView.value != null) {
            exitFullScreenVideo()
            return true
        }
        if (_uiState.value.activeOverlay != BrowserOverlay.NONE) {
            closeOverlay()
            return true
        }
        if (_uiState.value.findInPage.isOpen) {
            closeFindInPage()
            return true
        }
        val activeTab = _uiState.value.activeTab
        if (activeTab.isSpeedDial) return false
        val webView = webViewPool.get(activeTab.id)
        if (webView != null && webView.canGoBack()) {
            webView.goBack()
            return true
        }
        goHome()
        return true
    }

    fun goForward() {
        val activeTab = _uiState.value.activeTab
        val webView = webViewPool.get(activeTab.id) ?: return
        if (activeTab.isSpeedDial && !webView.url.isNullOrBlank()) {
            updateTab(activeTab.id) { tab ->
                tab.copy(
                    url = webView.url,
                    title = webView.title.orEmpty(),
                    canGoBack = webView.canGoBack(),
                    canGoForward = webView.canGoForward()
                )
            }
        } else if (webView.canGoForward()) {
            webView.goForward()
        }
    }

    fun reloadOrStop() {
        val activeTab = _uiState.value.activeTab
        if (activeTab.isSpeedDial) return
        val webView = webViewPool.get(activeTab.id) ?: return
        if (activeTab.isLoading) {
            webView.stopLoading()
            updateTab(activeTab.id) { it.copy(isLoading = false, progress = 0) }
        } else {
            updateTab(activeTab.id) { it.copy(pageError = null, isLoading = true, progress = 10) }
            val currentUrl = activeTab.url
            if (webView.url.isNullOrBlank() && currentUrl != null) {
                webView.loadUrl(currentUrl)
            } else {
                webView.reload()
            }
        }
    }

    fun openNewTab(initialUrl: String? = null, isPrivate: Boolean = false) {
        val newTab = BrowserTab(isPrivate = isPrivate)
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs + newTab,
                activeTabId = newTab.id,
                activeOverlay = BrowserOverlay.NONE
            )
        }
        closeFindInPage()
        if (initialUrl != null && UrlValidator.isSafeNavigationUrl(initialUrl)) {
            navigateActiveTab(initialUrl)
        }
    }

    fun selectTab(tabId: String) {
        if (_uiState.value.tabs.none { it.id == tabId }) return
        closeFindInPage()
        _uiState.update {
            it.copy(
                activeTabId = tabId,
                activeOverlay = BrowserOverlay.NONE
            )
        }
    }

    fun closeTab(tabId: String) {
        val state = _uiState.value
        val target = state.tabs.firstOrNull { it.id == tabId } ?: return
        webViewPool.destroyTab(
            tabId = tabId,
            wasPrivate = target.isPrivate,
            autoClearGuest = state.settings.autoClearGuestData
        )
        val remaining = state.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val freshTab = BrowserTab()
            _uiState.update {
                it.copy(
                    tabs = listOf(freshTab),
                    activeTabId = freshTab.id
                )
            }
        } else {
            val nextActiveId = if (state.activeTabId == tabId) {
                remaining.last().id
            } else {
                state.activeTabId
            }
            _uiState.update {
                it.copy(
                    tabs = remaining,
                    activeTabId = nextActiveId
                )
            }
        }
    }

    fun openOverlay(overlay: BrowserOverlay) {
        _uiState.update { state ->
            state.copy(
                activeOverlay = if (state.activeOverlay == overlay) BrowserOverlay.NONE else overlay
            )
        }
    }

    fun closeOverlay() {
        _uiState.update { it.copy(activeOverlay = BrowserOverlay.NONE) }
    }

    fun toggleBookmarkForActiveTab() {
        val activeTab = _uiState.value.activeTab
        val url = activeTab.url ?: return
        val title = activeTab.title.ifBlank { UrlValidator.extractDisplayHost(url) }
        viewModelScope.launch {
            val added = repository.toggleBookmark(title = title, url = url)
            showSnackbar(if (added) "Bookmark saved" else "Bookmark removed")
        }
    }

    fun addCustomBookmark(title: String, rawUrl: String) {
        val resolved = UrlValidator.resolveInput(rawUrl, _uiState.value.settings.searchEngine)
        if (resolved is UrlResolution.ValidUrl) {
            viewModelScope.launch {
                repository.addBookmark(
                    title = title.trim().ifBlank { UrlValidator.extractDisplayHost(resolved.url) },
                    url = resolved.url
                )
                showSnackbar("Bookmark saved")
            }
        } else {
            showSnackbar("Only secure web addresses (HTTPS) are allowed in DashWeb.")
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch {
            repository.removeBookmark(id)
        }
    }

    fun removeHistoryItem(id: Long) {
        viewModelScope.launch {
            repository.removeHistoryItem(id)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showSnackbar("Browsing history cleared")
        }
    }

    fun requestWipeAllData() {
        _uiState.update { it.copy(showWipeConfirmation = true) }
    }

    fun dismissWipeConfirmation() {
        _uiState.update { it.copy(showWipeConfirmation = false) }
    }

    fun confirmWipeAllData() {
        viewModelScope.launch {
            repository.clearHistory()
            webViewPool.clearAllBrowsingData()
            _uiState.update {
                it.copy(
                    showWipeConfirmation = false,
                    snackbarMessage = "All browsing data wiped"
                )
            }
        }
    }

    fun openFindInPage() {
        closeOverlay()
        _uiState.update {
            it.copy(findInPage = it.findInPage.copy(isOpen = true))
        }
    }

    fun updateFindQuery(query: String) {
        _uiState.update {
            it.copy(findInPage = it.findInPage.copy(query = query))
        }
        val webView = webViewPool.get(_uiState.value.activeTabId) ?: return
        if (query.isBlank()) {
            webView.clearMatches()
            _uiState.update {
                it.copy(findInPage = it.findInPage.copy(activeMatchIndex = 0, totalMatches = 0))
            }
        } else {
            webView.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViewPool.get(_uiState.value.activeTabId)?.findNext(forward)
    }

    fun closeFindInPage() {
        webViewPool.get(_uiState.value.activeTabId)?.clearMatches()
        _uiState.update {
            it.copy(findInPage = FindInPageState())
        }
    }

    fun adjustTextZoom(delta: Int) {
        val next = (_uiState.value.settings.textZoom + delta).coerceIn(80, 200)
        viewModelScope.launch { repository.setTextZoom(next) }
    }

    fun setDesktopMode(enabled: Boolean) {
        viewModelScope.launch { repository.setDesktopMode(enabled) }
    }

    fun setDarkCockpitTheme(enabled: Boolean) {
        viewModelScope.launch { repository.setDarkCockpitTheme(enabled) }
    }

    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch { repository.setSearchEngine(engine) }
    }

    fun setJavaScriptEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setJavaScriptEnabled(enabled) }
    }

    fun setAutoClearGuestData(enabled: Boolean) {
        viewModelScope.launch { repository.setAutoClearGuestData(enabled) }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun exitFullScreenVideo() {
        val current = _customFullScreenView.value
        _customFullScreenView.value = null
        runCatching { current?.second?.onCustomViewHidden() }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) transform(tab) else tab
                }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        carConnectionMonitor.stop()
        webViewPool.destroyAll()
    }
}
