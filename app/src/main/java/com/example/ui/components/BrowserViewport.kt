package com.example.ui.components

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.browser.BrowserSettings
import com.example.browser.BrowserTab
import com.example.browser.PageError
import com.example.browser.WebViewCallbacks
import com.example.browser.WebViewPool
import com.example.ui.theme.AlertCoral

@Composable
fun BrowserViewport(
    activeTab: BrowserTab,
    settings: BrowserSettings,
    webViewPool: WebViewPool,
    webViewCallbacks: WebViewCallbacks,
    onRetry: () -> Unit,
    onGoHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("browser_webview"),
            factory = { context ->
                FrameLayout(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { container ->
                val webView = webViewPool.getOrCreate(
                    tabId = activeTab.id,
                    isPrivate = activeTab.isPrivate,
                    settings = settings,
                    callbacks = webViewCallbacks
                )
                if (container.childCount != 1 || container.getChildAt(0) !== webView) {
                    container.removeAllViews()
                    (webView.parent as? ViewGroup)?.removeView(webView)
                    container.addView(
                        webView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
        )

        val pageError = activeTab.pageError
        if (pageError != null) {
            PageErrorOverlay(
                error = pageError,
                onRetry = onRetry,
                onGoHome = onGoHome
            )
        }
    }
}

/**
 * Keeps a background media tab's WebView attached in a 1dp transparent host while the user
 * browses other tabs or Speed Dial, preventing Chromium from pausing background audio playback.
 */
@Composable
fun BackgroundMediaWebViewHost(
    backgroundMediaTabId: String?,
    activeTabId: String,
    webViewPool: WebViewPool,
    modifier: Modifier = Modifier
) {
    if (backgroundMediaTabId == null || backgroundMediaTabId == activeTabId) return
    val webView = webViewPool.get(backgroundMediaTabId) ?: return

    AndroidView(
        modifier = modifier.size(1.dp),
        factory = { context ->
            FrameLayout(context).apply {
                alpha = 0f
                isClickable = false
                isFocusable = false
            }
        },
        update = { container ->
            if (container.childCount != 1 || container.getChildAt(0) !== webView) {
                container.removeAllViews()
                (webView.parent as? ViewGroup)?.removeView(webView)
                container.addView(
                    webView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        }
    )
}

@Composable
fun FullScreenVideoOverlay(
    customView: View,
    onExitFullScreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                FrameLayout(context).apply {
                    (customView.parent as? ViewGroup)?.removeView(customView)
                    addView(
                        customView,
                        FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    )
                }
            }
        )

        Surface(
            onClick = onExitFullScreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(20.dp)
                .size(52.dp)
                .testTag("exit_fullscreen_video_button"),
            shape = CircleShape,
            color = Color(0xCC0F172A),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.CloseFullscreen,
                    contentDescription = stringResource(R.string.cd_close_panel),
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun PageErrorOverlay(
    error: PageError,
    onRetry: () -> Unit,
    onGoHome: () -> Unit
) {
    val isSsl = error is PageError.SslBlocked
    val title = if (isSsl) {
        stringResource(R.string.error_ssl_title)
    } else {
        stringResource(R.string.error_page_title)
    }
    val description = when (error) {
        is PageError.SslBlocked -> stringResource(R.string.error_ssl_desc)
        is PageError.Network -> error.description
    }
    val failingUrl = when (error) {
        is PageError.SslBlocked -> error.failingUrl
        is PageError.Network -> error.failingUrl
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.96f))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                width = 1.dp,
                color = if (isSsl) AlertCoral.copy(alpha = 0.6f)
                else MaterialTheme.colorScheme.outline
            )
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSsl) AlertCoral.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isSsl) Icons.Rounded.GppBad else Icons.Rounded.WifiOff,
                        contentDescription = null,
                        tint = if (isSsl) AlertCoral else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                if (failingUrl.isNotBlank()) {
                    Text(
                        text = failingUrl,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
                ) {
                    OutlinedButton(
                        onClick = onGoHome,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("error_go_home_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Home,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(text = stringResource(R.string.action_go_home))
                    }

                    if (!isSsl) {
                        Button(
                            onClick = onRetry,
                            modifier = Modifier
                                .height(50.dp)
                                .testTag("error_retry_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(text = stringResource(R.string.action_retry))
                        }
                    }
                }
            }
        }
    }
}
