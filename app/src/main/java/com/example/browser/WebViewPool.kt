package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.http.SslError
import android.os.Build
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient

interface WebViewCallbacks {
    fun onPageStarted(tabId: String, url: String)
    fun onPageFinished(tabId: String, url: String, title: String, canGoBack: Boolean, canGoForward: Boolean)
    fun onProgressChanged(tabId: String, progress: Int)
    fun onTitleReceived(tabId: String, title: String)
    fun onPageError(tabId: String, error: PageError)
    fun onFindResult(activeOrdinal: Int, numberOfMatches: Int)
    fun onOpenNewTabRequested(url: String)
    fun onShowCustomView(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onHideCustomView()
}

class WebViewPool(
    private val appContext: Context
) {
    private val webViews = mutableMapOf<String, WebView>()
    private val defaultUserAgents = mutableMapOf<String, String>()

    fun getOrCreate(
        tabId: String,
        isPrivate: Boolean,
        settings: BrowserSettings,
        callbacks: WebViewCallbacks
    ): WebView {
        val existing = webViews[tabId]
        if (existing != null) {
            applySettings(existing, tabId, isPrivate, settings)
            return existing
        }

        val webView = WebView(appContext).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(if (settings.darkCockpitTheme) Color.parseColor("#0A0E14") else Color.WHITE)
            isFocusable = true
            isFocusableInTouchMode = true
        }

        defaultUserAgents[tabId] = webView.settings.userAgentString
        configureSecurityAndSettings(webView, tabId, isPrivate, settings)
        attachClients(webView, tabId, callbacks)
        webView.setFindListener { activeMatchOrdinal, numberOfMatches, _ ->
            callbacks.onFindResult(activeMatchOrdinal, numberOfMatches)
        }

        webViews[tabId] = webView
        return webView
    }

    fun get(tabId: String): WebView? = webViews[tabId]

    fun applyDrivingShieldToAll(drivingEnabled: Boolean) {
        webViews.values.forEach { wv ->
            WebMediaController.applyDrivingVideoShield(wv, drivingEnabled)
        }
    }

    fun applySettingsToAll(tabs: List<BrowserTab>, settings: BrowserSettings) {
        tabs.forEach { tab ->
            val wv = webViews[tab.id] ?: return@forEach
            val prevDesktop = wv.settings.userAgentString == DESKTOP_USER_AGENT
            applySettings(wv, tab.id, tab.isPrivate, settings)
            if (prevDesktop != settings.desktopMode && !tab.isSpeedDial) {
                wv.reload()
            }
        }
    }

    fun destroyTab(tabId: String, wasPrivate: Boolean, autoClearGuest: Boolean) {
        val webView = webViews.remove(tabId)
        defaultUserAgents.remove(tabId)
        if (webView != null) {
            (webView.parent as? ViewGroup)?.removeView(webView)
            webView.stopLoading()
            webView.onPause()
            if (wasPrivate && autoClearGuest) {
                webView.clearCache(true)
                webView.clearHistory()
                webView.clearFormData()
            }
            webView.destroy()
        }
    }

    fun clearAllBrowsingData() {
        webViews.values.forEach { wv ->
            wv.clearCache(true)
            wv.clearHistory()
            wv.clearFormData()
        }
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            WebStorage.getInstance().deleteAllData()
        }
    }

    fun destroyAll() {
        val keys = webViews.keys.toList()
        keys.forEach { id ->
            destroyTab(id, wasPrivate = false, autoClearGuest = false)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Suppress("DEPRECATION")
    private fun configureSecurityAndSettings(
        webView: WebView,
        tabId: String,
        isPrivate: Boolean,
        settings: BrowserSettings
    ) {
        webView.settings.apply {
            javaScriptEnabled = settings.javaScriptEnabled
            domStorageEnabled = !isPrivate
            databaseEnabled = !isPrivate
            // Security hardening: block local file/content URI access and mixed content
            allowFileAccess = false
            allowContentAccess = false
            allowFileAccessFromFileURLs = false
            allowUniversalAccessFromFileURLs = false
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            // Shared vehicle safety: never save passwords or form data
            saveFormData = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }
            // Ergonomic rendering for car displays
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = true
            displayZoomControls = false
            setSupportZoom(true)
            setSupportMultipleWindows(true)
            javaScriptCanOpenWindowsAutomatically = false
            mediaPlaybackRequiresUserGesture = false
            cacheMode = if (isPrivate) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        }
        applySettings(webView, tabId, isPrivate, settings)
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun applySettings(
        webView: WebView,
        tabId: String,
        isPrivate: Boolean,
        settings: BrowserSettings
    ) {
        webView.settings.apply {
            javaScriptEnabled = settings.javaScriptEnabled
            textZoom = settings.textZoom.coerceIn(80, 200)
            userAgentString = if (settings.desktopMode) {
                DESKTOP_USER_AGENT
            } else {
                defaultUserAgents[tabId] ?: userAgentString
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                isAlgorithmicDarkeningAllowed = settings.darkCockpitTheme
            }
        }
        runCatching {
            CookieManager.getInstance().setAcceptCookie(!isPrivate)
            CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        }
    }

    private fun attachClients(
        webView: WebView,
        tabId: String,
        callbacks: WebViewCallbacks
    ) {
        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val targetUrl = request?.url?.toString() ?: return true
                if (!UrlValidator.isSafeNavigationUrl(targetUrl)) {
                    // Block javascript:, file:, content:, data:, intent: schemes
                    return true
                }
                if (targetUrl.startsWith("http://", ignoreCase = true) && !request.isRedirect) {
                    val upgraded = "https://" + targetUrl.substringAfter("://")
                    if (UrlValidator.isSafeNavigationUrl(upgraded)) {
                        view?.loadUrl(upgraded)
                        return true
                    }
                }
                return false
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                if (!url.isNullOrBlank()) {
                    callbacks.onPageStarted(tabId, url)
                }
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                val finalUrl = url ?: view?.url ?: return
                val pageTitle = view?.title?.takeIf { it.isNotBlank() }
                    ?: UrlValidator.extractDisplayHost(finalUrl)
                callbacks.onPageFinished(
                    tabId = tabId,
                    url = finalUrl,
                    title = pageTitle,
                    canGoBack = view?.canGoBack() == true,
                    canGoForward = view?.canGoForward() == true
                )
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                if (request?.isForMainFrame == true) {
                    val desc = error?.description?.toString()?.takeIf { it.isNotBlank() }
                        ?: "Network connection unavailable"
                    val failingUrl = request.url?.toString().orEmpty()
                    callbacks.onPageError(tabId, PageError.Network(desc, failingUrl))
                }
            }

            override fun onReceivedSslError(
                view: WebView?,
                handler: SslErrorHandler?,
                error: SslError?
            ) {
                // Strict security: never proceed past invalid SSL certificates
                handler?.cancel()
                val failingUrl = error?.url.orEmpty()
                callbacks.onPageError(tabId, PageError.SslBlocked(failingUrl))
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                super.onProgressChanged(view, newProgress)
                callbacks.onProgressChanged(tabId, newProgress)
            }

            override fun onReceivedTitle(view: WebView?, title: String?) {
                super.onReceivedTitle(view, title)
                if (!title.isNullOrBlank()) {
                    callbacks.onTitleReceived(tabId, title)
                }
            }

            override fun onCreateWindow(
                view: WebView?,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message?
            ): Boolean {
                val href = view?.hitTestResult?.extra
                if (isUserGesture && UrlValidator.isSafeNavigationUrl(href)) {
                    callbacks.onOpenNewTabRequested(href!!)
                }
                return false
            }

            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view != null && callback != null) {
                    callbacks.onShowCustomView(view, callback)
                }
            }

            override fun onHideCustomView() {
                callbacks.onHideCustomView()
            }
        }
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    }
}
