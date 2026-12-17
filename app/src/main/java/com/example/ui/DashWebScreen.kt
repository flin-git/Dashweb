package com.example.ui

import android.app.Activity
import android.content.Intent
import android.provider.Settings
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.browser.BrowserOverlay
import com.example.browser.BrowserViewModel
import com.example.ui.components.AutomotiveSideRail
import com.example.ui.components.BackgroundMediaWebViewHost
import com.example.ui.components.BrowserViewport
import com.example.ui.components.CockpitOmnibar
import com.example.ui.components.CockpitOverlayHost
import com.example.ui.components.CompactBottomDock
import com.example.ui.components.FindInPageBar
import com.example.ui.components.FloatingAudioMiniPlayer
import com.example.ui.components.FullScreenVideoOverlay
import com.example.ui.components.SpeedDialHome
import com.example.ui.components.WipeDataConfirmationDialog
import com.example.ui.theme.DashWebTheme
import java.util.Locale

@Composable
fun DashWebApp(viewModel: BrowserViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val customVideoView by viewModel.customFullScreenView.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val omnibarFocusRequester = remember { FocusRequester() }

    val voiceUnavailableMsg = context.getString(R.string.voice_search_unavailable)
    val voicePrompt = context.getString(R.string.voice_search_prompt)

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            val spoken = matches?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                viewModel.submitOmnibarInput(spoken)
            }
        }
    }

    val launchVoiceSearch = remember(voiceLauncher, voicePrompt, voiceUnavailableMsg) {
        {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, voicePrompt)
            }
            runCatching { voiceLauncher.launch(intent) }.onFailure {
                viewModel.showSnackbar(voiceUnavailableMsg)
            }
            Unit
        }
    }

    val shareActivePage = remember(context, uiState.activeTab.url, uiState.activeTab.title) {
        {
            val url = uiState.activeTab.url
            if (!url.isNullOrBlank()) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, uiState.activeTab.title)
                    putExtra(Intent.EXTRA_TEXT, url)
                }
                runCatching {
                    context.startActivity(Intent.createChooser(shareIntent, "Share link"))
                }
            }
            Unit
        }
    }

    val openSecuritySettings = remember(context) {
        {
            val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
            Unit
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    val canInterceptBack = customVideoView != null ||
        uiState.activeOverlay != BrowserOverlay.NONE ||
        uiState.findInPage.isOpen ||
        !uiState.activeTab.isSpeedDial

    BackHandler(enabled = canInterceptBack) {
        viewModel.goBack()
    }

    DashWebTheme(darkTheme = uiState.settings.darkCockpitTheme) {
        // Strictly prevent fullscreen video display while driving
        val fullScreenPair = customVideoView
        if (fullScreenPair != null && !uiState.drivingState.isDriving) {
            FullScreenVideoOverlay(
                customView = fullScreenPair.first,
                onExitFullScreen = { viewModel.exitFullScreenVideo() }
            )
            return@DashWebTheme
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            val isWideLayout = maxWidth >= 600.dp || (maxWidth > maxHeight && maxWidth >= 480.dp)
            val activeTab = uiState.activeTab

            Box(modifier = Modifier.fillMaxSize()) {
                // Keep background media WebView alive when browsing another tab or Speed Dial
                BackgroundMediaWebViewHost(
                    backgroundMediaTabId = uiState.backgroundMedia.tabId,
                    activeTabId = activeTab.id,
                    webViewPool = viewModel.webViewPool,
                    modifier = Modifier.align(Alignment.TopStart)
                )

                Row(modifier = Modifier.fillMaxSize()) {
                    if (isWideLayout) {
                        AutomotiveSideRail(
                            activeTab = activeTab,
                            tabCount = uiState.tabs.size,
                            activeOverlay = uiState.activeOverlay,
                            onBack = { viewModel.goBack() },
                            onForward = { viewModel.goForward() },
                            onReloadOrStop = { viewModel.reloadOrStop() },
                            onHome = { viewModel.goHome() },
                            onToggleOverlay = { viewModel.openOverlay(it) }
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        CockpitOmnibar(
                            activeTab = activeTab,
                            isBookmarked = uiState.isActiveUrlBookmarked,
                            carDisplayMode = uiState.carDisplayMode,
                            drivingState = uiState.drivingState,
                            isWideLayout = isWideLayout,
                            omnibarFocusRequester = omnibarFocusRequester,
                            onSubmitUrl = { viewModel.submitOmnibarInput(it) },
                            onVoiceSearch = launchVoiceSearch,
                            onToggleBookmark = { viewModel.toggleBookmarkForActiveTab() },
                            onReloadOrStop = { viewModel.reloadOrStop() },
                            onToggleDrivingMode = { viewModel.toggleSimulatedDrivingMode() }
                        )

                        FindInPageBar(
                            state = uiState.findInPage,
                            onQueryChange = { viewModel.updateFindQuery(it) },
                            onPrev = { viewModel.findNext(forward = false) },
                            onNext = { viewModel.findNext(forward = true) },
                            onClose = { viewModel.closeFindInPage() }
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            if (activeTab.isSpeedDial) {
                                SpeedDialHome(
                                    isPrivate = activeTab.isPrivate,
                                    carDisplayMode = uiState.carDisplayMode,
                                    isWideLayout = isWideLayout,
                                    bookmarks = uiState.bookmarks,
                                    recentHistory = uiState.history,
                                    onNavigateUrl = { viewModel.navigateActiveTab(it) },
                                    onFocusOmnibar = {
                                        runCatching { omnibarFocusRequester.requestFocus() }
                                    },
                                    onVoiceSearch = launchVoiceSearch,
                                    onOpenNewPrivateTab = { viewModel.openNewTab(isPrivate = true) }
                                )
                            } else {
                                BrowserViewport(
                                    activeTab = activeTab,
                                    settings = uiState.settings,
                                    webViewPool = viewModel.webViewPool,
                                    webViewCallbacks = viewModel.webViewCallbacks,
                                    onRetry = { viewModel.reloadOrStop() },
                                    onGoHome = { viewModel.goHome() }
                                )
                            }

                            // Floating Bottom Audio Mini-Player (audio-only locked while driving, stays across tabs)
                            FloatingAudioMiniPlayer(
                                visible = uiState.shouldShowMiniPlayer,
                                media = uiState.backgroundMedia,
                                isWideLayout = isWideLayout,
                                onPrevious = { viewModel.previousMediaTrack() },
                                onRewind10 = { viewModel.skipMediaBy(-10) },
                                onPlayPause = { viewModel.toggleMediaPlayPause() },
                                onForward10 = { viewModel.skipMediaBy(10) },
                                onNext = { viewModel.nextMediaTrack() },
                                modifier = Modifier.align(Alignment.BottomCenter)
                            )
                        }

                        if (!isWideLayout) {
                            CompactBottomDock(
                                activeTab = activeTab,
                                tabCount = uiState.tabs.size,
                                activeOverlay = uiState.activeOverlay,
                                onBack = { viewModel.goBack() },
                                onForward = { viewModel.goForward() },
                                onHome = { viewModel.goHome() },
                                onToggleOverlay = { viewModel.openOverlay(it) }
                            )
                        }
                    }
                }

                // Slide-over / Modal Overlays for Tabs, Bookmarks, History, Settings
                CockpitOverlayHost(
                    uiState = uiState,
                    isWideLayout = isWideLayout,
                    onDismiss = { viewModel.closeOverlay() },
                    onSelectTab = { viewModel.selectTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onNewTab = { isPrivate -> viewModel.openNewTab(isPrivate = isPrivate) },
                    onNavigateUrl = { viewModel.navigateActiveTab(it) },
                    onAddCustomBookmark = { title, url -> viewModel.addCustomBookmark(title, url) },
                    onRemoveBookmark = { viewModel.removeBookmark(it) },
                    onRemoveHistory = { viewModel.removeHistoryItem(it) },
                    onClearHistory = { viewModel.clearHistory() },
                    onOpenHistory = { viewModel.openOverlay(BrowserOverlay.HISTORY) },
                    onOpenFindInPage = { viewModel.openFindInPage() },
                    onShareActivePage = shareActivePage,
                    onAdjustZoom = { viewModel.adjustTextZoom(it) },
                    onSetDesktopMode = { viewModel.setDesktopMode(it) },
                    onSetDarkTheme = { viewModel.setDarkCockpitTheme(it) },
                    onSetSearchEngine = { viewModel.setSearchEngine(it) },
                    onSetJavaScript = { viewModel.setJavaScriptEnabled(it) },
                    onSetAutoClearGuest = { viewModel.setAutoClearGuestData(it) },
                    onToggleDrivingMode = { viewModel.toggleSimulatedDrivingMode() },
                    onOpenSecuritySettings = openSecuritySettings,
                    onRequestWipeData = { viewModel.requestWipeAllData() }
                )

                WipeDataConfirmationDialog(
                    visible = uiState.showWipeConfirmation,
                    onDismiss = { viewModel.dismissWipeConfirmation() },
                    onConfirm = { viewModel.confirmWipeAllData() }
                )

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
