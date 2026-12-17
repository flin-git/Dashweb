package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.BrowserOverlay
import com.example.browser.BrowserTab
import com.example.browser.CarDisplayMode
import com.example.browser.DrivingState
import com.example.browser.FindInPageState
import com.example.browser.UrlValidator
import com.example.ui.theme.GuestViolet
import com.example.ui.theme.ParkedAmber
import com.example.ui.theme.SecureEmerald

@Composable
fun CockpitOmnibar(
    activeTab: BrowserTab,
    isBookmarked: Boolean,
    carDisplayMode: CarDisplayMode,
    drivingState: DrivingState,
    isWideLayout: Boolean,
    omnibarFocusRequester: FocusRequester,
    onSubmitUrl: (String) -> Unit,
    onVoiceSearch: () -> Unit,
    onToggleBookmark: () -> Unit,
    onReloadOrStop: () -> Unit,
    onToggleDrivingMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var isFocused by remember { mutableStateOf(false) }
    var textValue by remember(activeTab.id, activeTab.url) {
        mutableStateOf(activeTab.url.orEmpty())
    }

    LaunchedEffect(activeTab.url, isFocused) {
        if (!isFocused) {
            textValue = activeTab.url.orEmpty()
        }
    }

    val displayText = if (isFocused) {
        textValue
    } else if (activeTab.isSpeedDial) {
        ""
    } else {
        UrlValidator.extractDisplayHost(activeTab.url)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isWideLayout) 16.dp else 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Address / Search Field Pill
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    width = if (isFocused) 1.5.dp else 1.dp,
                    color = when {
                        isFocused -> MaterialTheme.colorScheme.primary
                        activeTab.isPrivate -> GuestViolet.copy(alpha = 0.6f)
                        else -> MaterialTheme.colorScheme.outline
                    }
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Security / Mode Indicator Icon
                    val leadingIcon = when {
                        activeTab.isPrivate -> Icons.Rounded.Security
                        activeTab.isSpeedDial -> Icons.Rounded.Search
                        activeTab.isSecureHttps -> Icons.Rounded.Lock
                        else -> Icons.Rounded.Warning
                    }
                    val leadingTint = when {
                        activeTab.isPrivate -> GuestViolet
                        activeTab.isSpeedDial -> MaterialTheme.colorScheme.primary
                        activeTab.isSecureHttps -> SecureEmerald
                        else -> ParkedAmber
                    }
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = if (activeTab.isSecureHttps) {
                            stringResource(R.string.cd_https_secure)
                        } else {
                            stringResource(R.string.cd_https_warning)
                        },
                        tint = leadingTint,
                        modifier = Modifier.size(18.dp)
                    )

                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (displayText.isEmpty() && !isFocused) {
                            Text(
                                text = stringResource(R.string.search_or_enter_url),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = if (isFocused) textValue else displayText,
                            onValueChange = { textValue = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Uri,
                                imeAction = ImeAction.Go
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    onSubmitUrl(textValue)
                                }
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(omnibarFocusRequester)
                                .onFocusChanged { focusState ->
                                    isFocused = focusState.isFocused
                                    if (focusState.isFocused) {
                                        textValue = activeTab.url.orEmpty()
                                    }
                                }
                                .testTag("omnibar_input")
                        )
                    }

                    if (isFocused && textValue.isNotEmpty()) {
                        IconButton(
                            onClick = { textValue = "" },
                            modifier = Modifier.testTag("clear_url_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_clear_url),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    } else if (!activeTab.isSpeedDial) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("bookmark_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) {
                                    Icons.Rounded.Bookmark
                                } else {
                                    Icons.Rounded.BookmarkBorder
                                },
                                contentDescription = stringResource(R.string.cd_bookmark_toggle),
                                tint = if (isBookmarked) {
                                    ParkedAmber
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    // Voice Input Button
                    IconButton(
                        onClick = onVoiceSearch,
                        modifier = Modifier.testTag("voice_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = stringResource(R.string.cd_voice_search),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Reload / Stop button in compact mode
            if (!isWideLayout && !activeTab.isSpeedDial) {
                IconButton(
                    onClick = onReloadOrStop,
                    modifier = Modifier.testTag("compact_reload_button")
                ) {
                    Icon(
                        imageVector = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (activeTab.isLoading) {
                            stringResource(R.string.cd_stop)
                        } else {
                            stringResource(R.string.cd_reload)
                        },
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Live Driving / Parked Status Pill (toggles Safety Simulation Driving Mode)
            val isDriving = drivingState.isDriving
            val badgeIcon = when {
                isDriving -> Icons.Rounded.VideocamOff
                carDisplayMode == CarDisplayMode.ANDROID_AUTO_PROJECTION -> Icons.Rounded.DirectionsCar
                else -> Icons.Rounded.LocalParking
            }
            val badgeLabel = when {
                drivingState.isCarRestricted -> if (isWideLayout) {
                    stringResource(R.string.status_driving_audio_only)
                } else {
                    "Driving"
                }
                drivingState.isSimulatedDriving -> if (isWideLayout) {
                    stringResource(R.string.status_driving_sim_audio_only)
                } else {
                    "Drive"
                }
                activeTab.isPrivate -> if (isWideLayout) stringResource(R.string.status_private_session) else "Guest"
                carDisplayMode == CarDisplayMode.ANDROID_AUTO_PROJECTION ->
                    if (isWideLayout) stringResource(R.string.status_android_auto_connected) else "Auto"
                else -> if (isWideLayout) stringResource(R.string.status_parked_ready) else "Parked"
            }
            val badgeTint = when {
                isDriving -> ParkedAmber
                activeTab.isPrivate -> GuestViolet
                carDisplayMode == CarDisplayMode.ANDROID_AUTO_PROJECTION -> SecureEmerald
                else -> MaterialTheme.colorScheme.primary
            }

            Surface(
                onClick = onToggleDrivingMode,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("driving_mode_toggle_pill"),
                shape = RoundedCornerShape(14.dp),
                color = badgeTint.copy(alpha = if (isDriving) 0.22f else 0.14f),
                border = BorderStroke(
                    width = if (isDriving) 1.4.dp else 1.dp,
                    color = badgeTint.copy(alpha = if (isDriving) 0.8f else 0.4f)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = if (isWideLayout) 12.dp else 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = badgeIcon,
                        contentDescription = stringResource(R.string.label_driving_mode),
                        tint = badgeTint,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = badgeTint,
                        maxLines = 1
                    )
                }
            }
        }

        // Loading progress bar or precision divider
        if (activeTab.isLoading && activeTab.progress in 1..99) {
            LinearProgressIndicator(
                progress = { activeTab.progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = if (activeTab.isPrivate) GuestViolet else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
            )
        } else {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
        }
    }
}

@Composable
fun FindInPageBar(
    state: FindInPageState,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = state.isOpen,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surfaceContainerHigh
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (state.query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.find_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    BasicTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("find_in_page_input")
                    )
                }

                if (state.query.isNotEmpty()) {
                    Text(
                        text = "${state.activeMatchIndex}/${state.totalMatches}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = onPrev,
                    modifier = Modifier.testTag("find_prev_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Previous match",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onNext,
                    modifier = Modifier.testTag("find_next_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Next match",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("find_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_panel),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AutomotiveSideRail(
    activeTab: BrowserTab,
    tabCount: Int,
    activeOverlay: BrowserOverlay,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onToggleOverlay: (BrowserOverlay) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier.fillMaxHeight()) {
        Column(
            modifier = Modifier
                .width(78.dp)
                .fillMaxHeight()
                .background(MaterialTheme.colorScheme.surface)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 10.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RailControlButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                enabled = !activeTab.isSpeedDial || activeOverlay != BrowserOverlay.NONE,
                selected = false,
                onClick = onBack,
                testTag = "nav_back_button"
            )
            RailControlButton(
                icon = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.cd_forward),
                enabled = activeTab.canGoForward,
                selected = false,
                onClick = onForward,
                testTag = "nav_forward_button"
            )
            RailControlButton(
                icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                contentDescription = if (activeTab.isLoading) {
                    stringResource(R.string.cd_stop)
                } else {
                    stringResource(R.string.cd_reload)
                },
                enabled = !activeTab.isSpeedDial,
                selected = false,
                onClick = onReloadOrStop,
                testTag = "nav_reload_button"
            )
            RailControlButton(
                icon = Icons.Rounded.Home,
                contentDescription = stringResource(R.string.cd_home),
                enabled = true,
                selected = activeTab.isSpeedDial && activeOverlay == BrowserOverlay.NONE,
                onClick = onHome,
                testTag = "nav_home_button"
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )

            // Tab Count Badge Button
            TabsCountButton(
                tabCount = tabCount,
                isPrivate = activeTab.isPrivate,
                selected = activeOverlay == BrowserOverlay.TABS,
                onClick = { onToggleOverlay(BrowserOverlay.TABS) },
                modifier = Modifier
                    .size(54.dp)
                    .testTag("nav_tabs_button")
            )

            RailControlButton(
                icon = Icons.Rounded.Bookmarks,
                contentDescription = stringResource(R.string.cd_bookmarks),
                enabled = true,
                selected = activeOverlay == BrowserOverlay.BOOKMARKS,
                onClick = { onToggleOverlay(BrowserOverlay.BOOKMARKS) },
                testTag = "nav_bookmarks_button"
            )
            RailControlButton(
                icon = Icons.Rounded.History,
                contentDescription = stringResource(R.string.cd_history),
                enabled = true,
                selected = activeOverlay == BrowserOverlay.HISTORY,
                onClick = { onToggleOverlay(BrowserOverlay.HISTORY) },
                testTag = "nav_history_button"
            )

            Spacer(modifier = Modifier.weight(1f))

            RailControlButton(
                icon = Icons.Rounded.Settings,
                contentDescription = stringResource(R.string.cd_settings),
                enabled = true,
                selected = activeOverlay == BrowserOverlay.SETTINGS || activeOverlay == BrowserOverlay.PAGE_TOOLS,
                onClick = { onToggleOverlay(BrowserOverlay.SETTINGS) },
                testTag = "nav_settings_button"
            )
        }

        VerticalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
        )
    }
}

@Composable
fun CompactBottomDock(
    activeTab: BrowserTab,
    tabCount: Int,
    activeOverlay: BrowserOverlay,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onHome: () -> Unit,
    onToggleOverlay: (BrowserOverlay) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DockIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    enabled = !activeTab.isSpeedDial || activeOverlay != BrowserOverlay.NONE,
                    selected = false,
                    onClick = onBack,
                    testTag = "nav_back_button"
                )
                DockIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = stringResource(R.string.cd_forward),
                    enabled = activeTab.canGoForward,
                    selected = false,
                    onClick = onForward,
                    testTag = "nav_forward_button"
                )
                DockIconButton(
                    icon = Icons.Rounded.Home,
                    contentDescription = stringResource(R.string.cd_home),
                    enabled = true,
                    selected = activeTab.isSpeedDial && activeOverlay == BrowserOverlay.NONE,
                    onClick = onHome,
                    testTag = "nav_home_button"
                )
                TabsCountButton(
                    tabCount = tabCount,
                    isPrivate = activeTab.isPrivate,
                    selected = activeOverlay == BrowserOverlay.TABS,
                    onClick = { onToggleOverlay(BrowserOverlay.TABS) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("nav_tabs_button")
                )
                DockIconButton(
                    icon = Icons.Rounded.Bookmarks,
                    contentDescription = stringResource(R.string.cd_bookmarks),
                    enabled = true,
                    selected = activeOverlay == BrowserOverlay.BOOKMARKS,
                    onClick = { onToggleOverlay(BrowserOverlay.BOOKMARKS) },
                    testTag = "nav_bookmarks_button"
                )
                DockIconButton(
                    icon = Icons.Rounded.Tune,
                    contentDescription = stringResource(R.string.cd_more_tools),
                    enabled = true,
                    selected = activeOverlay == BrowserOverlay.SETTINGS ||
                        activeOverlay == BrowserOverlay.PAGE_TOOLS ||
                        activeOverlay == BrowserOverlay.HISTORY,
                    onClick = { onToggleOverlay(BrowserOverlay.SETTINGS) },
                    testTag = "nav_settings_button"
                )
            }
        }
    }
}

@Composable
private fun RailControlButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(54.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            Color.Transparent
        },
        border = if (selected) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
        } else {
            null
        }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = when {
                    selected -> MaterialTheme.colorScheme.primary
                    enabled -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun DockIconButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .size(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = when {
                    selected -> MaterialTheme.colorScheme.primary
                    enabled -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                },
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun TabsCountButton(
    tabCount: Int,
    isPrivate: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        selected -> MaterialTheme.colorScheme.primary
        isPrivate -> GuestViolet
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
    ) {
        Box(contentAlignment = Alignment.Center) {
            Surface(
                modifier = Modifier.size(26.dp),
                shape = RoundedCornerShape(7.dp),
                color = Color.Transparent,
                border = BorderStroke(2.dp, borderColor)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (tabCount > 99) "99" else tabCount.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = borderColor
                    )
                }
            }
        }
    }
}
