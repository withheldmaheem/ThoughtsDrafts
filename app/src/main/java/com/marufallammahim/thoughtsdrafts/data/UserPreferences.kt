package com.marufallammahim.thoughtsdrafts.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map

private val Context.settingsStore by preferencesDataStore(name = "thoughtsdrafts_settings")

data class AppPreferences(
    val theme: String = "PAPER",
    val cardTilt: Boolean = true,
    val denseGrid: Boolean = false,
    val haptics: Boolean = true,
    val biometricLock: Boolean = true,
    val hidePreviews: Boolean = false,
    val autoLockMinutes: Int = 1,
    val ftsEnabled: Boolean = true,
    val fontScale: String = "NORMAL",
    val layoutDensity: String = "COMFORTABLE",
    val viewMode: String = "GRID",
    val sortMode: String = "UPDATED",
    val recentSearches: List<String> = emptyList(),
    val currencySymbol: String = "৳"
)

class UserPreferences(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val cardTilt = booleanPreferencesKey("card_tilt")
        val denseGrid = booleanPreferencesKey("dense_grid")
        val haptics = booleanPreferencesKey("haptics")
        val biometricLock = booleanPreferencesKey("biometric_lock")
        val hidePreviews = booleanPreferencesKey("hide_previews")
        val autoLockMinutes = intPreferencesKey("auto_lock_minutes")
        val ftsEnabled = booleanPreferencesKey("fts_enabled")
        val fontScale = stringPreferencesKey("font_scale")
        val layoutDensity = stringPreferencesKey("layout_density")
        val viewMode = stringPreferencesKey("view_mode")
        val sortMode = stringPreferencesKey("sort_mode")
        val recentSearches = stringPreferencesKey("recent_searches")
        val currencySymbol = stringPreferencesKey("currency_symbol")
    }

    private fun read(values: androidx.datastore.preferences.core.Preferences) = AppPreferences(
        theme = values[Keys.theme] ?: "PAPER",
        cardTilt = values[Keys.cardTilt] ?: true,
        denseGrid = values[Keys.denseGrid] ?: false,
        haptics = values[Keys.haptics] ?: true,
        biometricLock = values[Keys.biometricLock] ?: true,
        hidePreviews = values[Keys.hidePreviews] ?: false,
        autoLockMinutes = values[Keys.autoLockMinutes] ?: 1,
        ftsEnabled = values[Keys.ftsEnabled] ?: true,
        fontScale = values[Keys.fontScale] ?: "NORMAL",
        layoutDensity = values[Keys.layoutDensity] ?: "COMFORTABLE",
        viewMode = values[Keys.viewMode] ?: "GRID",
        sortMode = values[Keys.sortMode] ?: "UPDATED",
        recentSearches = values[Keys.recentSearches]?.split("|")?.filter { it.isNotBlank() }?.take(6) ?: emptyList(),
        currencySymbol = values[Keys.currencySymbol] ?: "৳"
    )

    val preferences = context.settingsStore.data.map(::read)

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.settingsStore.edit { values ->
            val next = transform(read(values))
            values[Keys.theme] = next.theme
            values[Keys.cardTilt] = next.cardTilt
            values[Keys.denseGrid] = next.denseGrid
            values[Keys.haptics] = next.haptics
            values[Keys.biometricLock] = next.biometricLock
            values[Keys.hidePreviews] = next.hidePreviews
            values[Keys.autoLockMinutes] = next.autoLockMinutes
            values[Keys.ftsEnabled] = next.ftsEnabled
            values[Keys.fontScale] = next.fontScale
            values[Keys.layoutDensity] = next.layoutDensity
            values[Keys.viewMode] = next.viewMode
            values[Keys.sortMode] = next.sortMode
            values[Keys.recentSearches] = next.recentSearches.distinct().take(6).joinToString("|")
            values[Keys.currencySymbol] = next.currencySymbol
        }
    }
}
