package com.cruchigramma.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.games.common.ArcadeStatsSnapshot
import com.cruchigramma.app.model.PlayerStats
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class StatsViewModel(
    repository: CrosswordRepository,
    arcadeProgressStore: ArcadeProgressStore
) : ViewModel() {

    val stats: StateFlow<PlayerStats> = repository.observeStats()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = PlayerStats()
        )

    val arcadeStats: StateFlow<ArcadeStatsSnapshot> = arcadeProgressStore.statsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ArcadeStatsSnapshot()
        )

    class Factory(
        private val repository: CrosswordRepository,
        private val arcadeProgressStore: ArcadeProgressStore
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return StatsViewModel(repository, arcadeProgressStore) as T
        }
    }
}
