package com.example.browser

import android.app.Application
import android.view.View
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.local.BrowserDatabase
import com.example.data.local.BrowserPreferences
import com.example.data.local.BrowserRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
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

    private val drivingModeMonitor = DrivingModeMonitor(application) { restricted ->
        setCarDrivingRestricted(restricted)
    }

    private val mediaController = WebMediaController(
        context = application.applicationContext,
        onPlayPause = { toggleMediaPlayPause() },
        onSeekBy = { delta -> skipMediaBy(delta) },
        onPrevious = { previousMediaTrack() },
        onNext = { nextMediaTrack() }
    )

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
            if (_uiState.value.drivingState.isDriving) {
                webViewPool.get(tabId)?.let {
                    WebMediaController.applyDrivingVideoShield(it, true)
                }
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
            if (_uiState.value.drivingState.isDriving) {
                webViewPool.get(tabId)?.let {
                    WebMediaController.applyDrivingVideoShield(it, true)
                }
            }
            if (!isPrivateTab && UrlValidator.isSafeNavigationUrl(url)) {
                viewModelScope.launch {
                    repository.recordVisit(title = title, url = url)
                }
            }
            pollMediaForTab(tabId)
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
            if (_uiState.value.drivingState.isDriving) {
                // Strictly block video viewing while driving; keep audio playing in background
                runCatching { callback.onCustomViewHidden() }
                webViewPool.applyDrivingShieldToAll(true)
                showSnackbar(getApplication<Application>().getString(R.string.toast_video_blocked_driving))
                return
            }
            _customFullScreenView.value = view to callback
        }

        override fun onHideCustomView() {
            exitFullScreenVideo()
        }
    }

    init {
        carConnectionMonitor.start()
        drivingModeMonitor.start()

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

        // Continuously monitor active & background web media so the floating mini-player stays synced
        viewModelScope.launch {
            while (isActive) {
                pollCurrentMediaState()
                delay(1000L)
            }
        }
    }

    fun toggleSimulatedDrivingMode() {
        val current = _uiState.value.drivingState
        if (current.isCarRestricted) {
            showSnackbar("Driving Audio-Only Mode is locked on by vehicle motion.")
            return
        }
        val nextSimulated = !current.isSimulatedDriving
        applyDrivingState(current.copy(isSimulatedDriving = nextSimulated))
    }

    private fun setCarDrivingRestricted(restricted: Boolean) {
        val current = _uiState.value.drivingState
        if (current.isCarRestricted == restricted) return
        applyDrivingState(current.copy(isCarRestricted = restricted))
    }

    private fun applyDrivingState(next: DrivingState) {
        val isDriving = next.isDriving
        _uiState.update { state ->
            state.copy(
                drivingState = next,
                backgroundMedia = state.backgroundMedia.copy(isAudioOnlyLocked = isDriving)
            )
        }
        if (isDriving) {
            exitFullScreenVideo()
            webViewPool.applyDrivingShieldToAll(true)
            showSnackbar("Driving Mode active: all video switched to audio-only background play.")
        } else {
            webViewPool.applyDrivingShieldToAll(false)
        }
        pollCurrentMediaState()
    }

    private fun pollCurrentMediaState() {
        val state = _uiState.value
        val activeTab = state.activeTab
        val trackedMediaTabId = state.backgroundMedia.tabId

        if (state.drivingState.isDriving) {
            // Re-enforce video shield on active page in case SPA navigation loaded new video nodes
            if (!activeTab.isSpeedDial) {
                webViewPool.get(activeTab.id)?.let {
                    WebMediaController.applyDrivingVideoShield(it, true)
                }
            }
        }

        // First inspect active tab if it's on a web page
        if (!activeTab.isSpeedDial) {
            pollMediaForTab(activeTab.id, preferIfPlaying = true)
        }

        // Also keep polling the background media tab if user is browsing another tab or Speed Dial
        if (trackedMediaTabId != null && trackedMediaTabId != activeTab.id) {
            val trackedTabStillExists = state.tabs.any { it.id == trackedMediaTabId && !it.isSpeedDial }
            if (trackedTabStillExists) {
                pollMediaForTab(trackedMediaTabId, preferIfPlaying = false)
            } else {
                clearBackgroundMedia()
            }
        }
    }

    private fun pollMediaForTab(tabId: String, preferIfPlaying: Boolean = true) {
        val webView = webViewPool.get(tabId) ?: return
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (tab.isSpeedDial) return

        WebMediaController.queryMediaState(webView) { snapshot ->
            if (snapshot == null) return@queryMediaState
            val currentState = _uiState.value
            val currentMedia = currentState.backgroundMedia
            val isDriving = currentState.drivingState.isDriving

            if (snapshot.hasMedia) {
                val shouldClaimFocus = currentMedia.tabId == null ||
                    currentMedia.tabId == tabId ||
                    (preferIfPlaying && snapshot.isPlaying) ||
                    (!currentMedia.isPlaying && tabId == currentState.activeTabId)

                if (shouldClaimFocus) {
                    val host = UrlValidator.extractDisplayHost(tab.url)
                    val resolvedTitle = snapshot.title
                        .ifBlank { tab.title }
                        .ifBlank { host }
                    val updatedMedia = BackgroundMediaState(
                        tabId = tabId,
                        title = resolvedTitle,
                        sourceHost = snapshot.artist.ifBlank { host },
                        hasMedia = true,
                        hasVideo = snapshot.hasVideo,
                        isPlaying = snapshot.isPlaying,
                        currentTimeSec = snapshot.currentTimeSec,
                        durationSec = snapshot.durationSec,
                        isAudioOnlyLocked = isDriving
                    )
                    _uiState.update { it.copy(backgroundMedia = updatedMedia) }
                    mediaController.syncMediaSession(updatedMedia)
                }
            } else if (currentMedia.tabId == tabId) {
                clearBackgroundMedia()
            }
        }
    }

    private fun clearBackgroundMedia() {
        val empty = BackgroundMediaState(isAudioOnlyLocked = _uiState.value.drivingState.isDriving)
        _uiState.update { it.copy(backgroundMedia = empty) }
        mediaController.syncMediaSession(empty)
    }

    fun toggleMediaPlayPause() {
        val targetTabId = _uiState.value.backgroundMedia.tabId ?: _uiState.value.activeTabId
        val webView = webViewPool.get(targetTabId) ?: return
        WebMediaController.togglePlayPause(webView)
        // Optimistically toggle UI state, then confirm on next poll
        _uiState.update { state ->
            state.copy(
                backgroundMedia = state.backgroundMedia.copy(
                    isPlaying = !state.backgroundMedia.isPlaying
                )
            )
        }
        viewModelScope.launch {
            delay(250L)
            pollMediaForTab(targetTabId)
        }
    }

    fun skipMediaBy(deltaSeconds: Int) {
        val targetTabId = _uiState.value.backgroundMedia.tabId ?: _uiState.value.activeTabId
        val webView = webViewPool.get(targetTabId) ?: return
        WebMediaController.seekBySeconds(webView, deltaSeconds)
        _uiState.update { state ->
            val media = state.backgroundMedia
            val nextPos = (media.currentTimeSec + deltaSeconds).coerceAtLeast(0.0).let { pos ->
                if (media.durationSec > 0.0) pos.coerceAtMost(media.durationSec) else pos
            }
            state.copy(backgroundMedia = media.copy(currentTimeSec = nextPos))
        }
        viewModelScope.launch {
            delay(250L)
            pollMediaForTab(targetTabId)
        }
    }

    fun previousMediaTrack() {
        val targetTabId = _uiState.value.backgroundMedia.tabId ?: _uiState.value.activeTabId
        val webView = webViewPool.get(targetTabId) ?: return
        WebMediaController.triggerPrevious(webView) { handled ->
            if (!handled && webView.canGoBack()) {
                webView.goBack()
            }
            viewModelScope.launch {
                delay(400L)
                pollMediaForTab(targetTabId)
            }
        }
    }

    fun nextMediaTrack() {
        val targetTabId = _uiState.value.backgroundMedia.tabId ?: _uiState.value.activeTabId
        val webView = webViewPool.get(targetTabId) ?: return
        WebMediaController.triggerNext(webView) { handled ->
            if (!handled && webView.canGoForward()) {
                webView.goForward()
            }
            viewModelScope.launch {
                delay(400L)
                pollMediaForTab(targetTabId)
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
        val state = _uiState.value
        val activeTab = state.activeTab
        closeFindInPage()
        closeOverlay()

        // If this tab is actively playing background audio while driving, keep it playing in
        // the background and switch to a Speed Dial tab so the user can keep browsing seamlessly.
        if (state.drivingState.isDriving &&
            state.backgroundMedia.tabId == activeTab.id &&
            state.backgroundMedia.isPlaying
        ) {
            val existingSpeedDial = state.tabs.firstOrNull { it.isSpeedDial && it.id != activeTab.id }
            if (existingSpeedDial != null) {
                selectTab(existingSpeedDial.id)
            } else {
                openNewTab(initialUrl = null, isPrivate = activeTab.isPrivate)
            }
            return
        }

        webViewPool.get(activeTab.id)?.stopLoading()
        if (state.backgroundMedia.tabId == activeTab.id) {
            clearBackgroundMedia()
        }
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
        if (state.backgroundMedia.tabId == tabId) {
            clearBackgroundMedia()
        }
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
            clearBackgroundMedia()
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
        drivingModeMonitor.stop()
        mediaController.release()
        webViewPool.destroyAll()
    }
}
