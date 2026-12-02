package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.BackendConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "niloy_aviator_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val BASE_URL = stringPreferencesKey("backend_base_url")
        val WS_URL = stringPreferencesKey("websocket_url")
        val API_TOKEN = stringPreferencesKey("api_token")
        val TARGET_WEBSITE = stringPreferencesKey("target_website_url")
        val WINDOW_SIZE = intPreferencesKey("analysis_window_size")
        val OVERLAY_OPACITY = floatPreferencesKey("overlay_opacity")
        val STRICT_PRIVACY = booleanPreferencesKey("strict_privacy_mode")
    }

    val configFlow: Flow<BackendConfig> = context.dataStore.data.map { prefs ->
        BackendConfig(
            baseUrl = prefs[Keys.BASE_URL] ?: "http://10.0.2.2:8000",
            websocketUrl = prefs[Keys.WS_URL] ?: "ws://10.0.2.2:8000/ws/live",
            apiToken = prefs[Keys.API_TOKEN] ?: "",
            targetWebsiteUrl = prefs[Keys.TARGET_WEBSITE] ?: "https://6uyhgljk.com/game/action/41172",
            analysisWindowSize = prefs[Keys.WINDOW_SIZE] ?: 100,
            overlayOpacity = prefs[Keys.OVERLAY_OPACITY] ?: 0.94f,
            strictPrivacyMode = prefs[Keys.STRICT_PRIVACY] ?: true
        )
    }

    suspend fun updateBackendConfig(
        baseUrl: String,
        websocketUrl: String,
        apiToken: String,
        targetWebsiteUrl: String,
        windowSize: Int,
        overlayOpacity: Float,
        strictPrivacyMode: Boolean
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BASE_URL] = baseUrl.trim().removeSuffix("/")
            prefs[Keys.WS_URL] = websocketUrl.trim()
            prefs[Keys.API_TOKEN] = apiToken.trim()
            prefs[Keys.TARGET_WEBSITE] = targetWebsiteUrl.trim()
            prefs[Keys.WINDOW_SIZE] = windowSize.coerceIn(20, 1000)
            prefs[Keys.OVERLAY_OPACITY] = overlayOpacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.STRICT_PRIVACY] = strictPrivacyMode
        }
    }
}
