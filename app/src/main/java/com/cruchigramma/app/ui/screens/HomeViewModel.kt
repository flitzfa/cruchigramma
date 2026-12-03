package com.cruchigramma.app.ui.screens

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.data.repository.PuzzleWithProgress
import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class HomePuzzleCardModel(
    val item: PuzzleWithProgress,
    val filledFraction: Float
)

@Immutable
data class HomeUiState(
    val formattedDate: String = "",
    val selectedDifficulty: Difficulty = Difficulty.MINI,
    val dailyPuzzles: Map<Difficulty, HomePuzzleCardModel> = emptyMap(),
    val inProgressPuzzles: List<HomePuzzleCardModel> = emptyList(),
    val currentStreak: Int = 0,
    val totalSolved: Int = 0,
    val isGeneratingInfinite: Boolean = false
)

class HomeViewModel(
    private val repository: CrosswordRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(formattedDate = formatArgentineDate(LocalDate.now()))
    )
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val today = LocalDate.now()
    private val dailyIds = MutableStateFlow<Map<Difficulty, String>>(emptyMap())

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            val resolvedMap = mutableMapOf<Difficulty, String>()
            for (diff in Difficulty.entries) {
                val puz = repository.getOrCreateDailyPuzzle(today, diff)
                resolvedMap[diff] = puz.id
            }
            dailyIds.value = resolvedMap

            // Warm lexicon & generator index off the main thread in background
            launch(Dispatchers.Default) {
                repository.prewarmGenerator()
            }
        }

        viewModelScope.launch {
            combine(
                repository.observeAllPuzzles(),
                repository.observeStats(),
                dailyIds
            ) { allPuzzles, stats, dailyIdMap ->
                val byId = allPuzzles.associateBy { it.puzzle.id }
                val dailyMap = dailyIdMap.mapNotNull { (diff, id) ->
                    byId[id]?.let { diff to it.toCardModel() }
                }.toMap()

                val activeList = allPuzzles
                    .filter { item ->
                        val p = item.progress ?: return@filter false
                        !p.isCompleted && p.cells.isNotEmpty()
                    }
                    .sortedByDescending { it.progress?.lastPlayedAtEpochMs ?: 0L }
                    .take(6)
                    .map { it.toCardModel() }

                Triple(dailyMap, activeList, stats)
            }
                .flowOn(Dispatchers.Default)
                .collect { (dailyMap, activeList, stats) ->
                    _uiState.update {
                        it.copy(
                            dailyPuzzles = dailyMap,
                            inProgressPuzzles = activeList,
                            currentStreak = stats.currentStreak,
                            totalSolved = stats.totalSolved
                        )
                    }
                }
        }
    }

    private fun PuzzleWithProgress.toCardModel(): HomePuzzleCardModel {
        val prog = progress
        val frac = if (prog != null && puzzle.totalWhiteCells > 0) {
            (CrosswordValidator.filledCellCount(puzzle, prog).toFloat() / puzzle.totalWhiteCells).coerceIn(0f, 1f)
        } else 0f
        return HomePuzzleCardModel(item = this, filledFraction = frac)
    }

    fun selectDifficulty(difficulty: Difficulty) {
        _uiState.update { it.copy(selectedDifficulty = difficulty) }
    }

    fun startInfinitePuzzle(difficulty: Difficulty, onReady: (CrosswordPuzzle) -> Unit) {
        if (_uiState.value.isGeneratingInfinite) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGeneratingInfinite = true) }
            try {
                val generated = repository.generateInfinitePuzzle(difficulty)
                onReady(generated)
            } finally {
                _uiState.update { it.copy(isGeneratingInfinite = false) }
            }
        }
    }

    fun getTodayIso(): String = today.toString()

    private fun formatArgentineDate(date: LocalDate): String {
        val locale = Locale.Builder().setLanguage("es").setRegion("AR").build()
        val raw = date.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale))
        return raw.replaceFirstChar { it.uppercaseChar() }
    }

    class Factory(
        private val repository: CrosswordRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
