package com.cruchigramma.app.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.cruchigramma.app.model.ThemeMode
import com.cruchigramma.app.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "cruchigramma_settings")

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val USE_DYNAMIC_COLOR = booleanPreferencesKey("use_dynamic_color")
        val AUTO_ADVANCE = booleanPreferencesKey("auto_advance")
        val SKIP_FILLED = booleanPreferencesKey("skip_filled_cells")
        val AUTO_CHECK = booleanPreferencesKey("auto_check")
        val SHOW_TIMER = booleanPreferencesKey("show_timer")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUNDS = booleanPreferencesKey("sound_effects_enabled")
        val HAS_COMPLETED_TUTORIAL = booleanPreferencesKey("has_completed_tutorial")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val modeName = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(modeName) }.getOrDefault(ThemeMode.SYSTEM)
        UserSettings(
            themeMode = themeMode,
            useDynamicColor = prefs[Keys.USE_DYNAMIC_COLOR] ?: true,
            autoAdvance = prefs[Keys.AUTO_ADVANCE] ?: true,
            skipFilledCells = prefs[Keys.SKIP_FILLED] ?: true,
            autoCheck = prefs[Keys.AUTO_CHECK] ?: false,
            showTimer = prefs[Keys.SHOW_TIMER] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            soundEffectsEnabled = prefs[Keys.SOUNDS] ?: false,
            hasCompletedTutorial = prefs[Keys.HAS_COMPLETED_TUTORIAL] ?: false
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun updateUseDynamicColor(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.USE_DYNAMIC_COLOR] = enabled }
    }

    suspend fun updateAutoAdvance(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_ADVANCE] = enabled }
    }

    suspend fun updateSkipFilled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SKIP_FILLED] = enabled }
    }

    suspend fun updateAutoCheck(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_CHECK] = enabled }
    }

    suspend fun updateShowTimer(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_TIMER] = enabled }
    }

    suspend fun updateHaptics(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun updateSounds(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUNDS] = enabled }
    }

    suspend fun updateHasCompletedTutorial(completed: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAS_COMPLETED_TUTORIAL] = completed }
    }
}
