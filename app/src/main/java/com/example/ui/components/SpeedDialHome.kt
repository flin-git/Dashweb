package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.browser.CarDisplayMode
import com.example.browser.DefaultSpeedDialSites
import com.example.browser.SpeedDialCategory
import com.example.browser.SpeedDialSite
import com.example.browser.UrlValidator
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.ui.theme.GuestViolet
import com.example.ui.theme.ParkedAmber
import com.example.ui.theme.SecureEmerald
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SpeedDialHome(
    isPrivate: Boolean,
    carDisplayMode: CarDisplayMode,
    isWideLayout: Boolean,
    bookmarks: List<BookmarkEntity>,
    recentHistory: List<HistoryEntity>,
    onNavigateUrl: (String) -> Unit,
    onFocusOmnibar: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenNewPrivateTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    var currentTimeText by remember { mutableStateOf(formatCockpitClock()) }
    var currentDateText by remember { mutableStateOf(formatCockpitDate()) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTimeText = formatCockpitClock()
            currentDateText = formatCockpitDate()
            delay(15_000L)
        }
    }

    val columns = if (isWideLayout) 4 else 2
    val speedDialRows = remember(columns) { DefaultSpeedDialSites.items.chunked(columns) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("speed_dial_home"),
        contentPadding = PaddingValues(
            horizontal = if (isWideLayout) 24.dp else 16.dp,
            vertical = if (isWideLayout) 16.dp else 14.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Panoramic Automotive Hero Header
        item(key = "hero_banner") {
            CockpitHeroCard(
                timeText = currentTimeText,
                dateText = currentDateText,
                isPrivate = isPrivate,
                carDisplayMode = carDisplayMode,
                isWideLayout = isWideLayout,
                onFocusOmnibar = onFocusOmnibar,
                onVoiceSearch = onVoiceSearch,
                onOpenNewPrivateTab = onOpenNewPrivateTab
            )
        }

        // User's Pinned Bookmarks (if any)
        if (bookmarks.isNotEmpty()) {
            item(key = "bookmarks_section") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.Bookmark,
                        title = stringResource(R.string.section_pinned_bookmarks),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(bookmarks.take(12), key = { it.id }) { bookmark ->
                            PinnedBookmarkTile(
                                bookmark = bookmark,
                                onClick = { onNavigateUrl(bookmark.url) }
                            )
                        }
                    }
                }
            }
        }

        // Curated Parked-Friendly Quick Launch Grid
        item(key = "quick_launch_header") {
            SectionHeader(
                icon = Icons.Rounded.DirectionsCar,
                title = stringResource(R.string.section_quick_launch),
                tint = MaterialTheme.colorScheme.secondary
            )
        }

        items(speedDialRows.size, key = { "row_$it" }) { rowIndex ->
            val rowItems = speedDialRows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                rowItems.forEach { site ->
                    SpeedDialTile(
                        site = site,
                        onClick = { onNavigateUrl(site.url) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        // Recent Visits (hidden in Guest Mode for shared car privacy)
        if (!isPrivate && recentHistory.isNotEmpty()) {
            item(key = "recent_visits") {
                val distinctRecent = remember(recentHistory) {
                    recentHistory.distinctBy { it.url }.take(6)
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        icon = Icons.Rounded.History,
                        title = stringResource(R.string.section_recent_visits),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(distinctRecent, key = { it.id }) { entry ->
                            RecentVisitChip(
                                entry = entry,
                                onClick = { onNavigateUrl(entry.url) }
                            )
                        }
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CockpitHeroCard(
    timeText: String,
    dateText: String,
    isPrivate: Boolean,
    carDisplayMode: CarDisplayMode,
    isWideLayout: Boolean,
    onFocusOmnibar: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenNewPrivateTab: () -> Unit
) {
    val statusText = when {
        isPrivate -> stringResource(R.string.status_private_session)
        carDisplayMode == CarDisplayMode.ANDROID_AUTO_PROJECTION ->
            stringResource(R.string.status_android_auto_connected)
        carDisplayMode == CarDisplayMode.CAR_NATIVE ->
            stringResource(R.string.status_car_native)
        else -> stringResource(R.string.status_parked_ready)
    }
    val statusColor = when {
        isPrivate -> GuestViolet
        carDisplayMode == CarDisplayMode.ANDROID_AUTO_PROJECTION -> SecureEmerald
        carDisplayMode == CarDisplayMode.CAR_NATIVE -> MaterialTheme.colorScheme.primary
        else -> ParkedAmber
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isWideLayout) 168.dp else 204.dp),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (isPrivate) GuestViolet.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline
        ),
        color = MaterialTheme.colorScheme.surface
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_cockpit_hero_1797525660847),
                contentDescription = stringResource(R.string.cd_cockpit_hero),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Scrim for sharp legibility over hero artwork
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xE6070B12),
                                Color(0xB30A111D),
                                Color(0x8C0A111D)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusColor)
                            )
                            Text(
                                text = statusText.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = statusColor
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isPrivate) "Guest Cockpit" else "DashWeb",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }

                // Oversized Car-Ready Search Pill & Voice/Guest Action Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onFocusOmnibar,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("hero_search_pill"),
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xCC111827),
                        border = BorderStroke(1.dp, Color(0x5538BDF8))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = stringResource(R.string.search_or_enter_url),
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCBD5E1),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        onClick = onVoiceSearch,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("hero_voice_button"),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = stringResource(R.string.cd_voice_search),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    if (!isPrivate) {
                        Surface(
                            onClick = onOpenNewPrivateTab,
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("hero_guest_tab_button"),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xCC1E1B4B),
                            border = BorderStroke(1.dp, GuestViolet.copy(alpha = 0.55f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Security,
                                    contentDescription = stringResource(R.string.cd_new_private_tab),
                                    tint = GuestViolet,
                                    modifier = Modifier.size(20.dp)
                                )
                                if (isWideLayout) {
                                    Text(
                                        text = stringResource(R.string.action_new_private_tab),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    icon: ImageVector,
    title: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
private fun SpeedDialTile(
    site: SpeedDialSite,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, accentColor) = remember(site.category) {
        when (site.category) {
            SpeedDialCategory.REFERENCE -> Icons.Rounded.MenuBook to Color(0xFF38BDF8)
            SpeedDialCategory.SEARCH -> Icons.Rounded.Search to Color(0xFFFB923C)
            SpeedDialCategory.WEATHER -> Icons.Rounded.WbSunny to Color(0xFFFBBF24)
            SpeedDialCategory.NEWS -> Icons.Rounded.Newspaper to Color(0xFF60A5FA)
            SpeedDialCategory.EV_CHARGING -> Icons.Rounded.EvStation to Color(0xFF34D399)
            SpeedDialCategory.MAPS -> Icons.Rounded.Map to Color(0xFF2DD4BF)
            SpeedDialCategory.MEDIA -> Icons.Rounded.Public to Color(0xFFF472B6)
            SpeedDialCategory.TECH -> Icons.Rounded.Code to Color(0xFFA78BFA)
        }
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .height(92.dp)
            .testTag("speed_dial_${site.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = site.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = site.subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun PinnedBookmarkTile(
    bookmark: BookmarkEntity,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .widthIn(min = 148.dp, max = 210.dp)
            .height(64.dp)
            .testTag("pinned_bookmark_${bookmark.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bookmark,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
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
        }
    }
}

@Composable
private fun RecentVisitChip(
    entry: HistoryEntity,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .height(48.dp)
            .widthIn(max = 220.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = entry.title.ifBlank { UrlValidator.extractDisplayHost(entry.url) },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCockpitClock(): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
}

private fun formatCockpitDate(): String {
    return SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
}
