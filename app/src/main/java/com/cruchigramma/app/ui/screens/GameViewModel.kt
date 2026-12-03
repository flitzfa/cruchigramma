package com.cruchigramma.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cruchigramma.app.data.local.SettingsDataStore
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.engine.CrosswordNavigator
import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.engine.CursorTarget
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.feedback.SoundEffectsPlayer
import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.CellValidationState
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState
import com.cruchigramma.app.model.UserSettings
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GameUiState(
    val isLoading: Boolean = true,
    val puzzle: CrosswordPuzzle? = null,
    val progress: PuzzleProgressState? = null,
    val selectedPosition: GridPosition? = null,
    val activeDirection: Direction = Direction.ACROSS,
    val isPencilMode: Boolean = false,
    val isPaused: Boolean = false,
    val showTutorial: Boolean = false,
    val showVictoryDialog: Boolean = false,
    val celebratingWordCells: List<GridPosition> = emptyList(),
    val clueNavigationDirection: Int = 1,
    val settings: UserSettings = UserSettings(),
    val currentStreak: Int = 0,
    val errorMessage: String? = null
) {
    val activeClue: Clue?
        get() {
            val puz = puzzle ?: return null
            val pos = selectedPosition ?: return null
            return puz.clueAt(pos, activeDirection) ?: puz.clueAt(pos, activeDirection.toggled())
        }

    val activeWordCells: Set<GridPosition>
        get() {
            val puz = puzzle ?: return emptySet()
            val clue = activeClue ?: return emptySet()
            return puz.wordCells(clue).toSet()
        }

    val isActiveClueFilled: Boolean
        get() {
            val puz = puzzle ?: return false
            val prog = progress ?: return false
            val clue = activeClue ?: return false
            return CrosswordValidator.isClueFilled(puz, prog, clue)
        }

    val progressFraction: Float
        get() {
            val puz = puzzle ?: return 0f
            val prog = progress ?: return 0f
            val total = puz.totalWhiteCells
            if (total == 0) return 0f
            return (CrosswordValidator.filledCellCount(puz, prog).toFloat() / total).coerceIn(0f, 1f)
        }
}

class GameViewModel(
    private val puzzleId: String,
    private val dailyDateIso: String?,
    private val repository: CrosswordRepository,
    private val settingsDataStore: SettingsDataStore,
    private val soundEffectsPlayer: SoundEffectsPlayer
) : ViewModel() {

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    // Decoupled from GameUiState so the timer never triggers board/keyboard recompositions every second
    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _exportStatusMessage = MutableStateFlow<String?>(null)
    val exportStatusMessage: StateFlow<String?> = _exportStatusMessage.asStateFlow()

    private val _boardFullWithErrorsEvent = MutableStateFlow(false)
    val boardFullWithErrorsEvent: StateFlow<Boolean> = _boardFullWithErrorsEvent.asStateFlow()

    private var timerJob: Job? = null
    private var celebrationJob: Job? = null
    private var saveJob: Job? = null

    init {
        viewModelScope.launch {
            val settings = settingsDataStore.settingsFlow.first()
            val loaded = repository.getPuzzleWithProgress(puzzleId)
            val stats = repository.observeStats().first()
            if (loaded == null) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = "No se encontró el crucigrama solicitado.")
                }
                return@launch
            }

            val puzzle = loaded.puzzle
            val initialProgress = loaded.progress ?: PuzzleProgressState(
                puzzleId = puzzle.id,
                lastPlayedAtEpochMs = System.currentTimeMillis(),
                dailyDateIso = dailyDateIso
            )

            _elapsedSeconds.value = initialProgress.elapsedSeconds

            val firstClue = puzzle.acrossClues.firstOrNull() ?: puzzle.downClues.firstOrNull()
            val startDir = firstClue?.direction ?: Direction.ACROSS
            val startPos = firstClue?.let { GridPosition(it.startRow, it.startCol) } ?: puzzle.firstWhiteCell()

            _uiState.update {
                it.copy(
                    isLoading = false,
                    puzzle = puzzle,
                    progress = initialProgress,
                    selectedPosition = startPos,
                    activeDirection = startDir,
                    settings = settings,
                    currentStreak = stats.currentStreak,
                    showTutorial = !settings.hasCompletedTutorial,
                    showVictoryDialog = false
                )
            }

            startTimerIfNeeded()

            launch {
                combine(
                    settingsDataStore.settingsFlow,
                    repository.observeStats()
                ) { newSettings, newStats -> newSettings to newStats.currentStreak }
                    .collect { (newSettings, streak) ->
                        _uiState.update { it.copy(settings = newSettings, currentStreak = streak) }
                    }
            }
        }
    }

    private fun startTimerIfNeeded() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _uiState.value
                val prog = state.progress ?: continue
                if (!state.isPaused && !state.showTutorial && !prog.isCompleted && state.puzzle != null) {
                    val nextSec = _elapsedSeconds.value + 1L
                    _elapsedSeconds.value = nextSec
                    if (nextSec % 10L == 0L) {
                        scheduleSave(prog.copy(elapsedSeconds = nextSec))
                    }
                }
            }
        }
    }

    private fun progressWithLiveTime(prog: PuzzleProgressState): PuzzleProgressState {
        return prog.copy(elapsedSeconds = _elapsedSeconds.value)
    }

    fun onAppPaused() {
        val state = _uiState.value
        val prog = state.progress ?: return
        if (!prog.isCompleted) {
            val synced = progressWithLiveTime(prog)
            _uiState.update { it.copy(isPaused = true, progress = synced) }
            persistNow(synced)
        }
    }

    fun togglePause() {
        val state = _uiState.value
        val prog = state.progress ?: return
        if (prog.isCompleted) return
        val nextPaused = !state.isPaused
        val synced = progressWithLiveTime(prog)
        _uiState.update { it.copy(isPaused = nextPaused, progress = synced) }
        persistNow(synced)
    }

    fun resumeGame() {
        _uiState.update { it.copy(isPaused = false) }
    }

    fun openTutorial() {
        _uiState.update { it.copy(showTutorial = true) }
    }

    fun completeOrSkipTutorial() {
        _uiState.update { it.copy(showTutorial = false) }
        viewModelScope.launch {
            settingsDataStore.updateHasCompletedTutorial(true)
        }
    }

    fun onCellTap(pos: GridPosition) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        if (puzzle.isBlock(pos.row, pos.col) || state.isPaused || state.showTutorial) return

        val avail = puzzle.availableDirections(pos)
        if (avail.isEmpty()) return

        val newDirection = if (pos == state.selectedPosition) {
            if (avail.size > 1) state.activeDirection.toggled() else avail.first()
        } else {
            if (state.activeDirection in avail) state.activeDirection else avail.first()
        }

        _uiState.update {
            it.copy(
                selectedPosition = pos,
                activeDirection = newDirection
            )
        }
    }

    fun toggleDirection() {
        val state = _uiState.value
        if (state.isPaused || state.showTutorial) return
        val puzzle = state.puzzle ?: return
        val pos = state.selectedPosition ?: return
        val avail = puzzle.availableDirections(pos)
        if (avail.size > 1) {
            _uiState.update { it.copy(activeDirection = state.activeDirection.toggled()) }
        }
    }

    fun selectClue(clue: Clue, navDir: Int = 1) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val cells = puzzle.wordCells(clue)
        val firstEmpty = cells.firstOrNull { prog.cellAt(it).letter == null } ?: cells.firstOrNull()
        _uiState.update {
            it.copy(
                activeDirection = clue.direction,
                selectedPosition = firstEmpty,
                clueNavigationDirection = navDir
            )
        }
    }

    fun moveToNextClue(forward: Boolean) {
        val state = _uiState.value
        if (state.isPaused || state.showTutorial) return
        val puzzle = state.puzzle ?: return
        val ordered = puzzle.acrossClues + puzzle.downClues
        if (ordered.isEmpty()) return

        val current = state.activeClue
        val currentIdx = if (current != null) ordered.indexOf(current) else -1
        val step = if (forward) 1 else -1

        val nextIdx = if (currentIdx == -1) 0
        else (currentIdx + step + ordered.size) % ordered.size

        selectClue(ordered[nextIdx], navDir = step)
    }

    fun moveCursorByArrow(dRow: Int, dCol: Int) {
        val state = _uiState.value
        if (state.isPaused || state.showTutorial) return
        val puzzle = state.puzzle ?: return
        val pos = state.selectedPosition ?: puzzle.firstWhiteCell() ?: return

        var r = pos.row + dRow
        var c = pos.col + dCol
        while (r in 0 until puzzle.height && c in 0 until puzzle.width) {
            if (!puzzle.isBlock(r, c)) {
                val target = GridPosition(r, c)
                val targetDir = if (dCol != 0) Direction.ACROSS else Direction.DOWN
                val avail = puzzle.availableDirections(target)
                val resolvedDir = if (targetDir in avail) targetDir else avail.firstOrNull() ?: state.activeDirection
                _uiState.update { it.copy(selectedPosition = target, activeDirection = resolvedDir) }
                return
            }
            r += dRow
            c += dCol
        }
    }

    fun togglePencilMode() {
        val state = _uiState.value
        if (state.isPaused || state.showTutorial) return
        _uiState.update { it.copy(isPencilMode = !it.isPencilMode) }
    }

    fun onLetterInput(rawChar: Char) {
        val letter = SpanishNormalizer.normalizeChar(rawChar) ?: return
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val pos = state.selectedPosition ?: return
        if (state.isPaused || state.showTutorial || prog.isCompleted || puzzle.isBlock(pos.row, pos.col)) return

        val previousWasFullWithErrors = CrosswordNavigator.isBoardFullWithErrors(puzzle, prog)
        val currentCell = prog.cellAt(pos)
        val locked = currentCell.validation == CellValidationState.REVEALED ||
            currentCell.validation == CellValidationState.CHECKED_CORRECT

        var playedErrorForInput = false
        var updatedProg = progressWithLiveTime(prog)
        if (!locked) {
            val autoCheck = state.settings.autoCheck
            val expected = puzzle.solutionChar(pos.row, pos.col)
            val validation = if (autoCheck && !state.isPencilMode && expected != null) {
                if (letter == expected) CellValidationState.CHECKED_CORRECT
                else CellValidationState.CHECKED_WRONG
            } else {
                CellValidationState.NONE
            }

            updatedProg = updatedProg
                .withCell(
                    pos,
                    CellUserState(
                        letter = letter,
                        isPencil = state.isPencilMode,
                        validation = validation
                    )
                )
                .copy(
                    usedAutoCheck = prog.usedAutoCheck || autoCheck,
                    lastPlayedAtEpochMs = System.currentTimeMillis()
                )

            if (state.settings.soundEffectsEnabled) {
                if (validation == CellValidationState.CHECKED_WRONG) {
                    soundEffectsPlayer.playError()
                    playedErrorForInput = true
                } else {
                    soundEffectsPlayer.playKeyTap()
                }
            }
        }

        val activeClue = state.activeClue
        if (activeClue != null &&
            !CrosswordValidator.isClueCorrect(puzzle, prog, activeClue) &&
            CrosswordValidator.isClueCorrect(puzzle, updatedProg, activeClue)
        ) {
            triggerWordCelebration(puzzle.wordCells(activeClue))
            if (state.settings.soundEffectsEnabled) {
                soundEffectsPlayer.playWordComplete()
            }
        }

        val nextTarget = if (activeClue != null) {
            CrosswordNavigator.nextCellAfterInput(
                puzzle = puzzle,
                previousProgress = prog,
                updatedProgress = updatedProg,
                activeClue = activeClue,
                typedPos = pos,
                autoAdvance = state.settings.autoAdvance,
                skipFilled = state.settings.skipFilledCells
            )
        } else {
            CursorTarget(pos, state.activeDirection)
        }

        applyProgressAndCheckVictory(
            updated = updatedProg,
            nextSelected = nextTarget.position,
            nextDirection = nextTarget.direction,
            clueNavDir = if (nextTarget.jumpedToNextClue) 1 else null,
            previousWasFullWithErrors = previousWasFullWithErrors,
            suppressFullBoardErrorTone = playedErrorForInput
        )
    }

    fun onBackspace() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val pos = state.selectedPosition ?: return
        if (state.isPaused || state.showTutorial || prog.isCompleted) return

        val synced = progressWithLiveTime(prog)
        val currentCell = synced.cellAt(pos)
        val isLocked = currentCell.validation == CellValidationState.REVEALED ||
            currentCell.validation == CellValidationState.CHECKED_CORRECT

        if (currentCell.letter != null && !isLocked) {
            val updated = synced.withCell(pos, CellUserState()).copy(lastPlayedAtEpochMs = System.currentTimeMillis())
            if (state.settings.soundEffectsEnabled) {
                soundEffectsPlayer.playBackspace()
            }
            _uiState.update { it.copy(progress = updated) }
            scheduleSave(updated)
            return
        }

        val clue = state.activeClue ?: return
        val cells = puzzle.wordCells(clue)
        val idx = cells.indexOf(pos)
        if (idx > 0) {
            val prevPos = cells[idx - 1]
            val prevCell = synced.cellAt(prevPos)
            val prevLocked = prevCell.validation == CellValidationState.REVEALED ||
                prevCell.validation == CellValidationState.CHECKED_CORRECT
            val updated = if (!prevLocked) {
                if (prevCell.letter != null && state.settings.soundEffectsEnabled) {
                    soundEffectsPlayer.playBackspace()
                }
                synced.withCell(prevPos, CellUserState()).copy(lastPlayedAtEpochMs = System.currentTimeMillis())
            } else {
                synced
            }
            _uiState.update { it.copy(progress = updated, selectedPosition = prevPos) }
            scheduleSave(updated)
        }
    }

    fun checkLetter() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val pos = state.selectedPosition ?: return
        val updated = CrosswordValidator.checkCells(puzzle, progressWithLiveTime(prog), listOf(pos))
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        applyProgressAndCheckVictory(updated, pos)
    }

    fun checkWord() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val clue = state.activeClue ?: return
        val updated = CrosswordValidator.checkCells(puzzle, progressWithLiveTime(prog), puzzle.wordCells(clue))
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        applyProgressAndCheckVictory(updated, state.selectedPosition)
    }

    fun checkBoard() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val allWhite = buildList {
            for (r in 0 until puzzle.height) {
                for (c in 0 until puzzle.width) {
                    if (!puzzle.isBlock(r, c)) add(GridPosition(r, c))
                }
            }
        }
        val updated = CrosswordValidator.checkCells(puzzle, progressWithLiveTime(prog), allWhite)
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        applyProgressAndCheckVictory(updated, state.selectedPosition)
    }

    fun revealLetter() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val pos = state.selectedPosition ?: return
        val previousWasFullWithErrors = CrosswordNavigator.isBoardFullWithErrors(puzzle, prog)
        val updated = CrosswordValidator.revealCells(puzzle, progressWithLiveTime(prog), listOf(pos))
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        val nextTarget = state.activeClue?.let {
            CrosswordNavigator.nextCellAfterInput(
                puzzle = puzzle,
                previousProgress = prog,
                updatedProgress = updated,
                activeClue = it,
                typedPos = pos,
                autoAdvance = true,
                skipFilled = state.settings.skipFilledCells
            )
        }
        applyProgressAndCheckVictory(
            updated = updated,
            nextSelected = nextTarget?.position ?: pos,
            nextDirection = nextTarget?.direction,
            clueNavDir = if (nextTarget?.jumpedToNextClue == true) 1 else null,
            previousWasFullWithErrors = previousWasFullWithErrors
        )
    }

    fun revealWord() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val clue = state.activeClue ?: return
        val previousWasFullWithErrors = CrosswordNavigator.isBoardFullWithErrors(puzzle, prog)
        val updated = CrosswordValidator.revealCells(puzzle, progressWithLiveTime(prog), puzzle.wordCells(clue))
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        applyProgressAndCheckVictory(
            updated = updated,
            nextSelected = state.selectedPosition,
            previousWasFullWithErrors = previousWasFullWithErrors
        )
    }

    fun revealBoard() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val allWhite = buildList {
            for (r in 0 until puzzle.height) {
                for (c in 0 until puzzle.width) {
                    if (!puzzle.isBlock(r, c)) add(GridPosition(r, c))
                }
            }
        }
        val updated = CrosswordValidator.revealCells(puzzle, progressWithLiveTime(prog), allWhite)
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        applyProgressAndCheckVictory(updated, state.selectedPosition)
    }

    fun clearErrors() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val prog = state.progress ?: return
        val updated = CrosswordValidator.clearErrors(puzzle, progressWithLiveTime(prog))
            .copy(lastPlayedAtEpochMs = System.currentTimeMillis())
        _uiState.update { it.copy(progress = updated) }
        scheduleSave(updated)
    }

    fun resetBoard() {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        _elapsedSeconds.value = 0L
        _boardFullWithErrorsEvent.value = false
        val fresh = PuzzleProgressState(
            puzzleId = puzzle.id,
            elapsedSeconds = 0L,
            lastPlayedAtEpochMs = System.currentTimeMillis(),
            dailyDateIso = dailyDateIso
        )
        val firstClue = puzzle.acrossClues.firstOrNull() ?: puzzle.downClues.firstOrNull()
        _uiState.update {
            it.copy(
                progress = fresh,
                selectedPosition = firstClue?.let { c -> GridPosition(c.startRow, c.startCol) } ?: puzzle.firstWhiteCell(),
                activeDirection = firstClue?.direction ?: Direction.ACROSS,
                isPaused = false,
                showVictoryDialog = false
            )
        }
        persistNow(fresh)
    }

    fun exportIpuz(contentResolver: android.content.ContentResolver, uri: android.net.Uri) {
        val puzzle = _uiState.value.puzzle ?: return
        viewModelScope.launch {
            repository.exportIpuzToUri(contentResolver, uri, puzzle)
                .onSuccess {
                    _exportStatusMessage.value = "Tablero exportado en formato .ipuz"
                }
                .onFailure { err ->
                    _exportStatusMessage.value = err.message ?: "No se pudo exportar el archivo .ipuz"
                }
        }
    }

    fun consumeExportMessage() {
        _exportStatusMessage.value = null
    }

    fun consumeBoardFullWithErrorsEvent() {
        _boardFullWithErrorsEvent.value = false
    }

    fun dismissVictoryDialog() {
        _uiState.update { it.copy(showVictoryDialog = false) }
    }

    fun buildShareText(): String? {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return null
        val prog = state.progress ?: return null
        return ShareResultFormatter.formatShareText(puzzle, progressWithLiveTime(prog), state.currentStreak)
    }

    private fun applyProgressAndCheckVictory(
        updated: PuzzleProgressState,
        nextSelected: GridPosition?,
        nextDirection: Direction? = null,
        clueNavDir: Int? = null,
        previousWasFullWithErrors: Boolean = false,
        suppressFullBoardErrorTone: Boolean = false
    ) {
        val state = _uiState.value
        val puzzle = state.puzzle ?: return
        val wasCompleted = updated.isCompleted
        val nowComplete = !wasCompleted && CrosswordValidator.isBoardComplete(puzzle, updated)

        val finalProgress = if (nowComplete) {
            updated.copy(
                elapsedSeconds = _elapsedSeconds.value,
                isCompleted = true,
                completedAtEpochMs = System.currentTimeMillis(),
                lastPlayedAtEpochMs = System.currentTimeMillis()
            )
        } else {
            updated
        }

        val nowFullWithErrors = !nowComplete && CrosswordNavigator.isBoardFullWithErrors(puzzle, finalProgress)
        if (!previousWasFullWithErrors && nowFullWithErrors) {
            _boardFullWithErrorsEvent.value = true
            if (state.settings.soundEffectsEnabled && !suppressFullBoardErrorTone) {
                soundEffectsPlayer.playError()
            }
        }

        _uiState.update {
            it.copy(
                progress = finalProgress,
                selectedPosition = nextSelected ?: it.selectedPosition,
                activeDirection = nextDirection ?: it.activeDirection,
                clueNavigationDirection = clueNavDir ?: it.clueNavigationDirection,
                showVictoryDialog = nowComplete || it.showVictoryDialog
            )
        }

        if (nowComplete) {
            if (state.settings.soundEffectsEnabled) {
                soundEffectsPlayer.playVictory()
            }
            persistNow(finalProgress)
        } else {
            scheduleSave(finalProgress)
        }
    }

    private fun triggerWordCelebration(cells: List<GridPosition>) {
        celebrationJob?.cancel()
        celebrationJob = viewModelScope.launch {
            _uiState.update { it.copy(celebratingWordCells = cells) }
            delay(cells.size * 45L + 380L)
            _uiState.update { it.copy(celebratingWordCells = emptyList()) }
        }
    }

    private fun scheduleSave(progress: PuzzleProgressState) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(280L)
            repository.saveProgress(progress)
        }
    }

    private fun persistNow(progress: PuzzleProgressState) {
        saveJob?.cancel()
        viewModelScope.launch {
            repository.saveProgress(progress)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        saveJob?.cancel()
    }

    class Factory(
        private val puzzleId: String,
        private val dailyDateIso: String?,
        private val repository: CrosswordRepository,
        private val settingsDataStore: SettingsDataStore,
        private val soundEffectsPlayer: SoundEffectsPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GameViewModel(
                puzzleId = puzzleId,
                dailyDateIso = dailyDateIso,
                repository = repository,
                settingsDataStore = settingsDataStore,
                soundEffectsPlayer = soundEffectsPlayer
            ) as T
        }
    }
}
