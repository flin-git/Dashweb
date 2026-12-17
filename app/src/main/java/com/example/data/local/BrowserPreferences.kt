package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.browser.BrowserSettings
import com.example.browser.SearchEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.browserDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "dashweb_settings"
)

class BrowserPreferences(private val context: Context) {

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val TEXT_ZOOM = intPreferencesKey("text_zoom")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val DARK_COCKPIT = booleanPreferencesKey("dark_cockpit")
        val JAVASCRIPT_ENABLED = booleanPreferencesKey("javascript_enabled")
        val AUTO_CLEAR_GUEST = booleanPreferencesKey("auto_clear_guest")
    }

    val settingsFlow: Flow<BrowserSettings> = context.browserDataStore.data.map { prefs ->
        val engineName = prefs[Keys.SEARCH_ENGINE] ?: SearchEngine.DUCKDUCKGO.name
        val engine = runCatching { SearchEngine.valueOf(engineName) }
            .getOrDefault(SearchEngine.DUCKDUCKGO)

        BrowserSettings(
            searchEngine = engine,
            textZoom = (prefs[Keys.TEXT_ZOOM] ?: 115).coerceIn(80, 200),
            desktopMode = prefs[Keys.DESKTOP_MODE] ?: false,
            darkCockpitTheme = prefs[Keys.DARK_COCKPIT] ?: true,
            javaScriptEnabled = prefs[Keys.JAVASCRIPT_ENABLED] ?: true,
            autoClearGuestData = prefs[Keys.AUTO_CLEAR_GUEST] ?: true
        )
    }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.name }
    }

    suspend fun setTextZoom(zoom: Int) {
        context.browserDataStore.edit { it[Keys.TEXT_ZOOM] = zoom.coerceIn(80, 200) }
    }

    suspend fun setDesktopMode(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.DESKTOP_MODE] = enabled }
    }

    suspend fun setDarkCockpitTheme(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.DARK_COCKPIT] = enabled }
    }

    suspend fun setJavaScriptEnabled(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.JAVASCRIPT_ENABLED] = enabled }
    }

    suspend fun setAutoClearGuestData(enabled: Boolean) {
        context.browserDataStore.edit { it[Keys.AUTO_CLEAR_GUEST] = enabled }
    }
}
