package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "avtozhurnal_prefs")

data class AppPreferences(
    val isDarkTheme: Boolean = true,
    val isLiquidGlass: Boolean = true,
    val currency: String = "₴",
    val notificationsEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val LIQUID_GLASS = booleanPreferencesKey("is_liquid_glass")
        val CURRENCY = stringPreferencesKey("currency")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
    }

    val preferencesFlow: Flow<AppPreferences> = context.settingsDataStore.data.map { prefs ->
        AppPreferences(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            isLiquidGlass = prefs[Keys.LIQUID_GLASS] ?: true,
            currency = prefs[Keys.CURRENCY] ?: "₴",
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: true
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLiquidGlass(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LIQUID_GLASS] = enabled }
    }

    suspend fun setCurrency(currency: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }
}
