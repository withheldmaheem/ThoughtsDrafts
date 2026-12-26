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
    val biometricLock: Boolean = false,
    val hidePreviews: Boolean = false,
    val autoLockMinutes: Int = 1,
    val ftsEnabled: Boolean = true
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
    }

    val preferences = context.settingsStore.data.map { values ->
        AppPreferences(
            theme = values[Keys.theme] ?: "PAPER",
            cardTilt = values[Keys.cardTilt] ?: true,
            denseGrid = values[Keys.denseGrid] ?: false,
            haptics = values[Keys.haptics] ?: true,
            biometricLock = values[Keys.biometricLock] ?: false,
            hidePreviews = values[Keys.hidePreviews] ?: false,
            autoLockMinutes = values[Keys.autoLockMinutes] ?: 1,
            ftsEnabled = values[Keys.ftsEnabled] ?: true
        )
    }

    suspend fun update(transform: (AppPreferences) -> AppPreferences) {
        context.settingsStore.edit { values ->
            val current = AppPreferences(
                theme = values[Keys.theme] ?: "PAPER",
                cardTilt = values[Keys.cardTilt] ?: true,
                denseGrid = values[Keys.denseGrid] ?: false,
                haptics = values[Keys.haptics] ?: true,
                biometricLock = values[Keys.biometricLock] ?: false,
                hidePreviews = values[Keys.hidePreviews] ?: false,
                autoLockMinutes = values[Keys.autoLockMinutes] ?: 1,
                ftsEnabled = values[Keys.ftsEnabled] ?: true
            )
            val next = transform(current)
            values[Keys.theme] = next.theme
            values[Keys.cardTilt] = next.cardTilt
            values[Keys.denseGrid] = next.denseGrid
            values[Keys.haptics] = next.haptics
            values[Keys.biometricLock] = next.biometricLock
            values[Keys.hidePreviews] = next.hidePreviews
            values[Keys.autoLockMinutes] = next.autoLockMinutes
            values[Keys.ftsEnabled] = next.ftsEnabled
        }
    }
}
