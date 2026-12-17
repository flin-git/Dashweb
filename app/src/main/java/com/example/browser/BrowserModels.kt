package com.example.browser

import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import java.util.UUID

enum class SearchEngine(
    val displayName: String,
    val searchUrlTemplate: String,
    val homeUrl: String
) {
    DUCKDUCKGO(
        displayName = "DuckDuckGo",
        searchUrlTemplate = "https://duckduckgo.com/?q=%s",
        homeUrl = "https://duckduckgo.com"
    ),
    GOOGLE(
        displayName = "Google",
        searchUrlTemplate = "https://www.google.com/search?q=%s",
        homeUrl = "https://www.google.com"
    ),
    BING(
        displayName = "Bing",
        searchUrlTemplate = "https://www.bing.com/search?q=%s",
        homeUrl = "https://www.bing.com"
    ),
    STARTPAGE(
        displayName = "Startpage",
        searchUrlTemplate = "https://www.startpage.com/do/search?q=%s",
        homeUrl = "https://www.startpage.com"
    )
}

data class BrowserSettings(
    val searchEngine: SearchEngine = SearchEngine.DUCKDUCKGO,
    val textZoom: Int = 115,
    val desktopMode: Boolean = false,
    val darkCockpitTheme: Boolean = true,
    val javaScriptEnabled: Boolean = true,
    val autoClearGuestData: Boolean = true
)

sealed interface PageError {
    data class Network(val description: String, val failingUrl: String) : PageError
    data class SslBlocked(val failingUrl: String) : PageError
}

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val url: String? = null,
    val title: String = "",
    val isPrivate: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecureHttps: Boolean = true,
    val pageError: PageError? = null
) {
    val isSpeedDial: Boolean get() = url.isNullOrBlank()
}

enum class CarDisplayMode {
    ANDROID_AUTO_PROJECTION,
    CAR_NATIVE,
    MOBILE_COMPANION
}

enum class BrowserOverlay {
    NONE,
    TABS,
    BOOKMARKS,
    HISTORY,
    SETTINGS,
    PAGE_TOOLS
}

data class SpeedDialSite(
    val id: String,
    val name: String,
    val subtitle: String,
    val url: String,
    val category: SpeedDialCategory
)

enum class SpeedDialCategory {
    SEARCH,
    REFERENCE,
    WEATHER,
    NEWS,
    EV_CHARGING,
    MAPS,
    MEDIA,
    TECH
}

data class FindInPageState(
    val isOpen: Boolean = false,
    val query: String = "",
    val activeMatchIndex: Int = 0,
    val totalMatches: Int = 0
)

data class DrivingState(
    val isCarRestricted: Boolean = false,
    val isSimulatedDriving: Boolean = false
) {
    val isDriving: Boolean get() = isCarRestricted || isSimulatedDriving
}

data class BackgroundMediaState(
    val tabId: String? = null,
    val title: String = "",
    val sourceHost: String = "",
    val hasMedia: Boolean = false,
    val hasVideo: Boolean = false,
    val isPlaying: Boolean = false,
    val currentTimeSec: Double = 0.0,
    val durationSec: Double = 0.0,
    val isAudioOnlyLocked: Boolean = false
)

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = tabs.first().id,
    val activeOverlay: BrowserOverlay = BrowserOverlay.NONE,
    val settings: BrowserSettings = BrowserSettings(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val carDisplayMode: CarDisplayMode = CarDisplayMode.MOBILE_COMPANION,
    val drivingState: DrivingState = DrivingState(),
    val backgroundMedia: BackgroundMediaState = BackgroundMediaState(),
    val isDeviceSecure: Boolean = false,
    val findInPage: FindInPageState = FindInPageState(),
    val snackbarMessage: String? = null,
    val showWipeConfirmation: Boolean = false
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()

    val isActiveUrlBookmarked: Boolean
        get() {
            val currentUrl = activeTab.url ?: return false
            return bookmarks.any { it.url.equals(currentUrl, ignoreCase = true) }
        }

    val shouldShowMiniPlayer: Boolean
        get() = backgroundMedia.hasMedia && (drivingState.isDriving || backgroundMedia.tabId != activeTabId)
}

object DefaultSpeedDialSites {
    val items: List<SpeedDialSite> = listOf(
        SpeedDialSite(
            id = "youtube",
            name = "YouTube",
            subtitle = "Audio When Driving",
            url = "https://m.youtube.com",
            category = SpeedDialCategory.MEDIA
        ),
        SpeedDialSite(
            id = "wikipedia",
            name = "Wikipedia",
            subtitle = "Encyclopedia",
            url = "https://en.m.wikipedia.org",
            category = SpeedDialCategory.REFERENCE
        ),
        SpeedDialSite(
            id = "duckduckgo",
            name = "DuckDuckGo",
            subtitle = "Private Search",
            url = "https://duckduckgo.com",
            category = SpeedDialCategory.SEARCH
        ),
        SpeedDialSite(
            id = "weather",
            name = "Weather",
            subtitle = "Forecast & Radar",
            url = "https://www.weather.gov",
            category = SpeedDialCategory.WEATHER
        ),
        SpeedDialSite(
            id = "npr",
            name = "NPR News",
            subtitle = "Headlines & Audio",
            url = "https://text.npr.org",
            category = SpeedDialCategory.NEWS
        ),
        SpeedDialSite(
            id = "plugshare",
            name = "PlugShare",
            subtitle = "EV Chargers",
            url = "https://www.plugshare.com",
            category = SpeedDialCategory.EV_CHARGING
        ),
        SpeedDialSite(
            id = "osm",
            name = "OpenStreetMap",
            subtitle = "Road & POI Map",
            url = "https://www.openstreetmap.org",
            category = SpeedDialCategory.MAPS
        ),
        SpeedDialSite(
            id = "github",
            name = "GitHub",
            subtitle = "Code & Docs",
            url = "https://github.com",
            category = SpeedDialCategory.TECH
        )
    )
}
