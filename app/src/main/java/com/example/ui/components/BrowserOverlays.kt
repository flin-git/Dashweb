package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.BrowserOverlay
import com.example.browser.BrowserTab
import com.example.browser.BrowserUiState
import com.example.browser.SearchEngine
import com.example.browser.UrlValidator
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.GuestViolet
import com.example.ui.theme.ParkedAmber
import com.example.ui.theme.SecureEmerald
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun CockpitOverlayHost(
    uiState: BrowserUiState,
    isWideLayout: Boolean,
    onDismiss: () -> Unit,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onNavigateUrl: (String) -> Unit,
    onAddCustomBookmark: (String, String) -> Unit,
    onRemoveBookmark: (Long) -> Unit,
    onRemoveHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onShareActivePage: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onSetDesktopMode: (Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetJavaScript: (Boolean) -> Unit,
    onSetAutoClearGuest: (Boolean) -> Unit,
    onToggleDrivingMode: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onRequestWipeData: () -> Unit
) {
    if (uiState.activeOverlay == BrowserOverlay.NONE) return

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.58f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = if (isWideLayout) Alignment.CenterEnd else Alignment.BottomCenter
    ) {
        Surface(
            modifier = if (isWideLayout) {
                Modifier
                    .fillMaxHeight()
                    .widthIn(min = 380.dp, max = 460.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            } else {
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.86f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            },
            shape = if (isWideLayout) {
                RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
            } else {
                RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
            },
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            when (uiState.activeOverlay) {
                BrowserOverlay.TABS -> TabsPanel(
                    tabs = uiState.tabs,
                    activeTabId = uiState.activeTabId,
                    onSelectTab = onSelectTab,
                    onCloseTab = onCloseTab,
                    onNewTab = onNewTab,
                    onClosePanel = onDismiss
                )
                BrowserOverlay.BOOKMARKS -> BookmarksPanel(
                    bookmarks = uiState.bookmarks,
                    onNavigateUrl = onNavigateUrl,
                    onAddCustomBookmark = onAddCustomBookmark,
                    onRemoveBookmark = onRemoveBookmark,
                    onClosePanel = onDismiss
                )
                BrowserOverlay.HISTORY -> HistoryPanel(
                    history = uiState.history,
                    onNavigateUrl = onNavigateUrl,
                    onRemoveHistory = onRemoveHistory,
                    onClearHistory = onClearHistory,
                    onClosePanel = onDismiss
                )
                BrowserOverlay.SETTINGS, BrowserOverlay.PAGE_TOOLS -> SettingsPanel(
                    uiState = uiState,
                    isWideLayout = isWideLayout,
                    onOpenHistory = onOpenHistory,
                    onOpenFindInPage = onOpenFindInPage,
                    onShareActivePage = onShareActivePage,
                    onAdjustZoom = onAdjustZoom,
                    onSetDesktopMode = onSetDesktopMode,
                    onSetDarkTheme = onSetDarkTheme,
                    onSetSearchEngine = onSetSearchEngine,
                    onSetJavaScript = onSetJavaScript,
                    onSetAutoClearGuest = onSetAutoClearGuest,
                    onToggleDrivingMode = onToggleDrivingMode,
                    onOpenSecuritySettings = onOpenSecuritySettings,
                    onRequestWipeData = onRequestWipeData,
                    onClosePanel = onDismiss
                )
                BrowserOverlay.NONE -> Unit
            }
        }
    }
}

@Composable
fun WipeDataConfirmationDialog(
    visible: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (!visible) return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.DeleteSweep,
                contentDescription = null,
                tint = AlertCoral,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.confirm_wipe_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = stringResource(R.string.confirm_wipe_body),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("confirm_wipe_button"),
                colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
            ) {
                Text(text = stringResource(R.string.action_confirm_wipe))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun PanelHeader(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 10.dp, top = 14.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onClose,
            modifier = Modifier.testTag("panel_close_button")
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.cd_close_panel),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    }
    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
}

@Composable
private fun TabsPanel(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onClosePanel: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        PanelHeader(
            title = stringResource(R.string.label_tabs),
            subtitle = "${tabs.size} open",
            onClose = onClosePanel
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { onNewTab(false) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("new_tab_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_new_tab))
            }

            OutlinedButton(
                onClick = { onNewTab(true) },
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .testTag("new_private_tab_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, GuestViolet.copy(alpha = 0.7f))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = GuestViolet,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_new_private_tab),
                    color = GuestViolet
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(tabs, key = { it.id }) { tab ->
                val isSelected = tab.id == activeTabId
                val title = when {
                    tab.title.isNotBlank() -> tab.title
                    tab.isPrivate -> stringResource(R.string.tab_guest_speed_dial)
                    else -> stringResource(R.string.tab_speed_dial)
                }
                val subtitle = if (tab.isSpeedDial) {
                    if (tab.isPrivate) "Private session · No history saved" else "Speed Dial Home"
                } else {
                    UrlValidator.extractDisplayHost(tab.url)
                }

                Surface(
                    onClick = { onSelectTab(tab.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tab_item_${tab.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = when {
                        isSelected && tab.isPrivate -> GuestViolet.copy(alpha = 0.18f)
                        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                        else -> MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = when {
                            isSelected && tab.isPrivate -> GuestViolet
                            isSelected -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(
                                    if (tab.isPrivate) GuestViolet.copy(alpha = 0.2f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (tab.isPrivate) Icons.Rounded.Security else Icons.Rounded.Language,
                                contentDescription = null,
                                tint = if (tab.isPrivate) GuestViolet else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        IconButton(
                            onClick = { onCloseTab(tab.id) },
                            modifier = Modifier.testTag("close_tab_${tab.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_close_tab),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarksPanel(
    bookmarks: List<BookmarkEntity>,
    onNavigateUrl: (String) -> Unit,
    onAddCustomBookmark: (String, String) -> Unit,
    onRemoveBookmark: (Long) -> Unit,
    onClosePanel: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(false) }
    var newTitle by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        PanelHeader(
            title = stringResource(R.string.label_bookmarks),
            subtitle = "${bookmarks.size} pinned",
            onClose = onClosePanel
        )

        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!showAddForm) {
                OutlinedButton(
                    onClick = { showAddForm = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("show_add_bookmark_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_add_bookmark))
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newTitle,
                            onValueChange = { newTitle = it },
                            label = { Text("Title") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_bookmark_title_input")
                        )
                        OutlinedTextField(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            label = { Text("Website URL (e.g. wikipedia.org)") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_bookmark_url_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                        ) {
                            TextButton(onClick = {
                                showAddForm = false
                                newTitle = ""
                                newUrl = ""
                            }) {
                                Text(stringResource(R.string.action_cancel))
                            }
                            Button(
                                onClick = {
                                    if (newUrl.isNotBlank()) {
                                        onAddCustomBookmark(newTitle, newUrl)
                                        showAddForm = false
                                        newTitle = ""
                                        newUrl = ""
                                    }
                                },
                                modifier = Modifier.testTag("save_bookmark_button")
                            ) {
                                Text(stringResource(R.string.action_save))
                            }
                        }
                    }
                }
            }
        }

        if (bookmarks.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.Bookmark,
                title = stringResource(R.string.empty_bookmarks_title),
                description = stringResource(R.string.empty_bookmarks_desc),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(bookmarks, key = { it.id }) { bookmark ->
                    Surface(
                        onClick = { onNavigateUrl(bookmark.url) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                tint = ParkedAmber,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bookmark.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = UrlValidator.extractDisplayHost(bookmark.url),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onRemoveBookmark(bookmark.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = stringResource(R.string.action_remove_bookmark),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryPanel(
    history: List<HistoryEntity>,
    onNavigateUrl: (String) -> Unit,
    onRemoveHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onClosePanel: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(history, searchQuery) {
        if (searchQuery.isBlank()) history
        else history.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.url.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PanelHeader(
            title = stringResource(R.string.label_history),
            subtitle = "${history.size} visits",
            onClose = onClosePanel
        )

        if (history.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Filter history…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = onClearHistory,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("clear_history_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(
                        text = "Clear",
                        color = AlertCoral
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                icon = Icons.Rounded.History,
                title = stringResource(R.string.empty_history_title),
                description = stringResource(R.string.empty_history_desc),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    Surface(
                        onClick = { onNavigateUrl(entry.url) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.title.ifBlank { UrlValidator.extractDisplayHost(entry.url) },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${UrlValidator.extractDisplayHost(entry.url)} · ${formatVisitTime(entry.visitedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onRemoveHistory(entry.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Remove history item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsPanel(
    uiState: BrowserUiState,
    isWideLayout: Boolean,
    onOpenHistory: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onShareActivePage: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onSetDesktopMode: (Boolean) -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetSearchEngine: (SearchEngine) -> Unit,
    onSetJavaScript: (Boolean) -> Unit,
    onSetAutoClearGuest: (Boolean) -> Unit,
    onToggleDrivingMode: () -> Unit,
    onOpenSecuritySettings: () -> Unit,
    onRequestWipeData: () -> Unit,
    onClosePanel: () -> Unit
) {
    val settings = uiState.settings
    val activeTab = uiState.activeTab

    Column(modifier = Modifier.fillMaxSize()) {
        PanelHeader(
            title = stringResource(R.string.label_settings),
            subtitle = "Android Auto Cockpit & Privacy",
            onClose = onClosePanel
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Quick Page Actions (Find, Share, History shortcut in compact mode)
            item(key = "page_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isWideLayout) {
                        QuickActionTile(
                            icon = Icons.Rounded.History,
                            label = stringResource(R.string.label_history),
                            onClick = onOpenHistory,
                            modifier = Modifier.weight(1f),
                            testTag = "settings_open_history"
                        )
                    }
                    if (!activeTab.isSpeedDial) {
                        QuickActionTile(
                            icon = Icons.Rounded.FindInPage,
                            label = "Find",
                            onClick = onOpenFindInPage,
                            modifier = Modifier.weight(1f),
                            testTag = "settings_find_in_page"
                        )
                        QuickActionTile(
                            icon = Icons.Rounded.Share,
                            label = "Share",
                            onClick = onShareActivePage,
                            modifier = Modifier.weight(1f),
                            testTag = "settings_share_page"
                        )
                    }
                }
            }

            // Driving Audio-Only Video Lock Card
            item(key = "driving_mode_card") {
                val driving = uiState.drivingState
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (driving.isDriving) {
                        ParkedAmber.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainer
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (driving.isDriving) {
                            ParkedAmber.copy(alpha = 0.6f)
                        } else {
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideocamOff,
                                contentDescription = null,
                                tint = if (driving.isDriving) ParkedAmber else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.label_driving_mode),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (driving.isCarRestricted) {
                                        stringResource(R.string.desc_driving_mode_car)
                                    } else {
                                        stringResource(R.string.desc_driving_mode_sim)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = driving.isDriving,
                                enabled = !driving.isCarRestricted,
                                onCheckedChange = { onToggleDrivingMode() },
                                modifier = Modifier.testTag("toggle_driving_mode_switch")
                            )
                        }
                    }
                }
            }

            // Cockpit Text Zoom Stepper
            item(key = "text_zoom") {
                SettingCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_text_zoom),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Optimized for arm's-length car screens",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            IconButton(
                                onClick = { onAdjustZoom(-15) },
                                enabled = settings.textZoom > 80,
                                modifier = Modifier.testTag("zoom_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "Decrease text zoom"
                                )
                            }
                            Text(
                                text = "${settings.textZoom}%",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            IconButton(
                                onClick = { onAdjustZoom(15) },
                                enabled = settings.textZoom < 200,
                                modifier = Modifier.testTag("zoom_in_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Increase text zoom"
                                )
                            }
                        }
                    }
                }
            }

            // Theme Mode Picker
            item(key = "theme_picker") {
                SettingCard {
                    Text(
                        text = stringResource(R.string.label_cockpit_theme),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemeOptionButton(
                            icon = Icons.Rounded.DarkMode,
                            label = stringResource(R.string.label_dark_cockpit),
                            selected = settings.darkCockpitTheme,
                            onClick = { onSetDarkTheme(true) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_dark_button")
                        )
                        ThemeOptionButton(
                            icon = Icons.Rounded.LightMode,
                            label = stringResource(R.string.label_light_cockpit),
                            selected = !settings.darkCockpitTheme,
                            onClick = { onSetDarkTheme(false) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("theme_light_button")
                        )
                    }
                }
            }

            // Search Engine Selector
            item(key = "search_engine") {
                SettingCard {
                    Text(
                        text = stringResource(R.string.label_search_engine),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(10.dp))
                    val engineRows = SearchEngine.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        engineRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                row.forEach { engine ->
                                    val selected = settings.searchEngine == engine
                                    Surface(
                                        onClick = { onSetSearchEngine(engine) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("engine_${engine.name.lowercase()}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.surface
                                        },
                                        border = BorderStroke(
                                            width = 1.dp,
                                            color = if (selected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            }
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = engine.displayName,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Browser Behavior Toggles
            item(key = "toggles") {
                SettingCard {
                    ToggleSettingRow(
                        icon = Icons.Rounded.DesktopWindows,
                        title = stringResource(R.string.label_desktop_mode),
                        subtitle = "Request widescreen desktop layouts",
                        checked = settings.desktopMode,
                        onCheckedChange = onSetDesktopMode,
                        testTag = "toggle_desktop_mode"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    ToggleSettingRow(
                        icon = Icons.Rounded.Language,
                        title = stringResource(R.string.label_javascript),
                        subtitle = "Required by most interactive websites",
                        checked = settings.javaScriptEnabled,
                        onCheckedChange = onSetJavaScript,
                        testTag = "toggle_javascript"
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 8.dp),
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    )
                    ToggleSettingRow(
                        icon = Icons.Rounded.Security,
                        title = stringResource(R.string.label_clear_on_exit),
                        subtitle = "Clear cache & form data when Guest tabs close",
                        checked = settings.autoClearGuestData,
                        onCheckedChange = onSetAutoClearGuest,
                        testTag = "toggle_auto_clear_guest"
                    )
                }
            }

            // Shared Vehicle Sensitive Data Protection Card (SD-1 / SD-2 compliance)
            item(key = "vehicle_privacy") {
                val secure = uiState.isDeviceSecure
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (secure) SecureEmerald.copy(alpha = 0.1f) else ParkedAmber.copy(alpha = 0.12f),
                    border = BorderStroke(
                        1.dp,
                        if (secure) SecureEmerald.copy(alpha = 0.45f) else ParkedAmber.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (secure) Icons.Rounded.Shield else Icons.Rounded.Warning,
                                contentDescription = null,
                                tint = if (secure) SecureEmerald else ParkedAmber,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.label_profile_lock),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = if (secure) {
                                stringResource(R.string.desc_profile_lock_secure)
                            } else {
                                stringResource(R.string.desc_profile_lock_unsecured)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!secure) {
                            OutlinedButton(
                                onClick = onOpenSecuritySettings,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_security_settings_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.action_open_security_settings))
                            }
                        }
                    }
                }
            }

            // One-Tap Wipe All Car Data
            item(key = "wipe_data") {
                Button(
                    onClick = onRequestWipeData,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("wipe_all_data_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AlertCoral.copy(alpha = 0.18f),
                        contentColor = AlertCoral
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_clear_all_data))
                }
            }
        }
    }
}

@Composable
private fun SettingCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ThemeOptionButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatVisitTime(timestamp: Long): String {
    return SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestamp))
}
