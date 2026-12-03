package com.cruchigramma.app.ui.screens

import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.data.repository.PuzzleWithProgress
import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.PuzzleSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

enum class ArchiveStatusFilter(val label: String) {
    ALL("Todos"),
    UNSTARTED("Sin empezar"),
    IN_PROGRESS("En curso"),
    COMPLETED("Resueltos"),
    IMPORTED("Importados")
}

@Immutable
data class ArchiveItemUiModel(
    val item: PuzzleWithProgress,
    val filledFraction: Float
)

@Immutable
data class ArchiveUiState(
    val selectedDifficulty: Difficulty? = null,
    val selectedStatus: ArchiveStatusFilter = ArchiveStatusFilter.ALL,
    val items: List<ArchiveItemUiModel> = emptyList(),
    val statusMessage: String? = null
)

class ArchiveViewModel(
    private val repository: CrosswordRepository
) : ViewModel() {

    private val difficultyFilter = MutableStateFlow<Difficulty?>(null)
    private val statusFilter = MutableStateFlow(ArchiveStatusFilter.ALL)
    private val _statusMessage = MutableStateFlow<String?>(null)

    private val _uiState = MutableStateFlow(ArchiveUiState())
    val uiState: StateFlow<ArchiveUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            combine(
                repository.observeAllPuzzles(),
                difficultyFilter,
                statusFilter,
                _statusMessage
            ) { all, diff, status, msg ->
                val filtered = all.filter { item ->
                    val matchDiff = diff == null || item.puzzle.difficulty == diff
                    val prog = item.progress
                    val matchStatus = when (status) {
                        ArchiveStatusFilter.ALL -> true
                        ArchiveStatusFilter.UNSTARTED -> prog == null || (prog.cells.isEmpty() && !prog.isCompleted)
                        ArchiveStatusFilter.IN_PROGRESS -> prog != null && !prog.isCompleted && prog.cells.isNotEmpty()
                        ArchiveStatusFilter.COMPLETED -> prog?.isCompleted == true
                        ArchiveStatusFilter.IMPORTED -> item.puzzle.source == PuzzleSource.IMPORTED
                    }
                    matchDiff && matchStatus
                }.map { item ->
                    val prog = item.progress
                    val frac = if (prog != null && item.puzzle.totalWhiteCells > 0) {
                        (CrosswordValidator.filledCellCount(item.puzzle, prog).toFloat() /
                            item.puzzle.totalWhiteCells).coerceIn(0f, 1f)
                    } else 0f
                    ArchiveItemUiModel(item = item, filledFraction = frac)
                }
                ArchiveUiState(
                    selectedDifficulty = diff,
                    selectedStatus = status,
                    items = filtered,
                    statusMessage = msg
                )
            }
                .flowOn(Dispatchers.Default)
                .collect { state ->
                    _uiState.value = state
                }
        }
    }

    fun selectDifficulty(diff: Difficulty?) {
        difficultyFilter.value = diff
    }

    fun selectStatus(status: ArchiveStatusFilter) {
        statusFilter.value = status
    }

    fun importIpuz(contentResolver: ContentResolver, uri: Uri, onImported: (String) -> Unit) {
        viewModelScope.launch {
            val result = repository.importIpuzFromUri(contentResolver, uri)
            result.onSuccess { puzzle ->
                _statusMessage.value = "Importado '${puzzle.title}'"
                onImported(puzzle.id)
            }.onFailure { err ->
                _statusMessage.value = err.message ?: "No se pudo leer el archivo .ipuz"
            }
        }
    }

    fun consumeMessage() {
        _statusMessage.value = null
    }

    class Factory(private val repository: CrosswordRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return ArchiveViewModel(repository) as T
        }
    }
}
