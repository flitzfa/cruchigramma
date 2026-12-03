package com.cruchigramma.app.ui.screens

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cruchigramma.app.data.local.SettingsDataStore
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.model.ThemeMode
import com.cruchigramma.app.model.UserSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsDataStore: SettingsDataStore,
    private val repository: CrosswordRepository,
    private val arcadeProgressStore: ArcadeProgressStore? = null
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsDataStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserSettings()
        )

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsDataStore.updateThemeMode(mode) }
    fun setUseDynamicColor(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateUseDynamicColor(enabled) }
    fun setAutoAdvance(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateAutoAdvance(enabled) }
    fun setSkipFilled(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateSkipFilled(enabled) }
    fun setAutoCheck(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateAutoCheck(enabled) }
    fun setShowTimer(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateShowTimer(enabled) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateHaptics(enabled) }
    fun setSounds(enabled: Boolean) = viewModelScope.launch { settingsDataStore.updateSounds(enabled) }

    fun importIpuz(contentResolver: ContentResolver, uri: Uri, onImported: (String) -> Unit) {
        viewModelScope.launch {
            repository.importIpuzFromUri(contentResolver, uri)
                .onSuccess { puz ->
                    _message.value = "Importado '${puz.title}'"
                    onImported(puz.id)
                }
                .onFailure { err ->
                    _message.value = err.message ?: "Error al importar .ipuz"
                }
        }
    }

    fun resetAllStats() {
        viewModelScope.launch {
            repository.clearAllStatsAndProgress()
            arcadeProgressStore?.clearAll()
            _message.value = "Se reiniciaron las estadísticas y partidas."
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    class Factory(
        private val settingsDataStore: SettingsDataStore,
        private val repository: CrosswordRepository,
        private val arcadeProgressStore: ArcadeProgressStore? = null
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(settingsDataStore, repository, arcadeProgressStore) as T
        }
    }
}
