package com.example.data.local

import com.example.browser.BrowserSettings
import com.example.browser.SearchEngine
import kotlinx.coroutines.flow.Flow

class BrowserRepository(
    private val dao: BrowserDao,
    private val preferences: BrowserPreferences
) {
    val bookmarks: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val history: Flow<List<HistoryEntity>> = dao.observeHistory()
    val settings: Flow<BrowserSettings> = preferences.settingsFlow

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        return if (dao.isBookmarked(url)) {
            dao.deleteBookmarkByUrl(url)
            false
        } else {
            dao.upsertBookmark(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url
                )
            )
            true
        }
    }

    suspend fun addBookmark(title: String, url: String) {
        dao.upsertBookmark(
            BookmarkEntity(
                title = title.ifBlank { url },
                url = url
            )
        )
    }

    suspend fun removeBookmark(id: Long) {
        dao.deleteBookmarkById(id)
    }

    suspend fun recordVisit(title: String, url: String) {
        if (url.isBlank()) return
        dao.insertHistory(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url,
                visitedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun removeHistoryItem(id: Long) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearHistory() {
        dao.clearHistory()
    }

    suspend fun setSearchEngine(engine: SearchEngine) = preferences.setSearchEngine(engine)
    suspend fun setTextZoom(zoom: Int) = preferences.setTextZoom(zoom)
    suspend fun setDesktopMode(enabled: Boolean) = preferences.setDesktopMode(enabled)
    suspend fun setDarkCockpitTheme(enabled: Boolean) = preferences.setDarkCockpitTheme(enabled)
    suspend fun setJavaScriptEnabled(enabled: Boolean) = preferences.setJavaScriptEnabled(enabled)
    suspend fun setAutoClearGuestData(enabled: Boolean) = preferences.setAutoClearGuestData(enabled)
}
