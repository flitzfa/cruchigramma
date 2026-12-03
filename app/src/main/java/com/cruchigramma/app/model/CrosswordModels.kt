package com.cruchigramma.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(
    val gridSize: Int,
    val displayName: String,
    val dimensionLabel: String
) {
    MINI(7, "Mini", "7×7"),
    CLASICO(11, "Clásico", "11×11"),
    EXPERTO(13, "Experto", "13×13");

    companion object {
        fun fromDimensions(width: Int, height: Int): Difficulty {
            val maxDim = maxOf(width, height)
            return when {
                maxDim <= 8 -> MINI
                maxDim <= 12 -> CLASICO
                else -> EXPERTO
            }
        }
    }
}

@Serializable
enum class Direction(val shortCode: String, val label: String) {
    ACROSS("H", "Horizontal"),
    DOWN("V", "Vertical");

    fun toggled(): Direction = if (this == ACROSS) DOWN else ACROSS
}

@Serializable
enum class PuzzleSource(val badgeLabel: String) {
    CURATED("Diario / Catálogo"),
    GENERATED("Infinito"),
    IMPORTED("Importado")
}

@Serializable
data class GridPosition(
    val row: Int,
    val col: Int
)

@Serializable
data class Clue(
    val number: Int,
    val direction: Direction,
    val text: String,
    val answer: String,
    val startRow: Int,
    val startCol: Int
) {
    val length: Int get() = answer.length
}

@Serializable
data class CrosswordPuzzle(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val author: String = "Cruchigramma",
    val difficulty: Difficulty,
    val width: Int,
    val height: Int,
    val grid: List<String>,
    val clues: List<Clue>,
    val source: PuzzleSource = PuzzleSource.CURATED,
    val dayIndex: Int? = null,
    val createdAtEpochMs: Long = 0L
) {
    val acrossClues: List<Clue> by lazy {
        clues.filter { it.direction == Direction.ACROSS }.sortedBy { it.number }
    }

    val downClues: List<Clue> by lazy {
        clues.filter { it.direction == Direction.DOWN }.sortedBy { it.number }
    }

    val clueNumbers: Map<GridPosition, Int> by lazy {
        val map = mutableMapOf<GridPosition, Int>()
        for (clue in clues) {
            val pos = GridPosition(clue.startRow, clue.startCol)
            val existing = map[pos]
            if (existing == null || clue.number < existing) {
                map[pos] = clue.number
            }
        }
        map
    }

    val totalWhiteCells: Int by lazy {
        var count = 0
        for (r in 0 until height) {
            val rowStr = grid.getOrNull(r) ?: continue
            for (c in 0 until width) {
                if (rowStr.getOrNull(c) != '#') count++
            }
        }
        count
    }

    fun isBlock(row: Int, col: Int): Boolean {
        if (row !in 0 until height || col !in 0 until width) return true
        return grid[row][col] == '#'
    }

    fun solutionChar(row: Int, col: Int): Char? {
        if (isBlock(row, col)) return null
        return grid[row][col]
    }

    fun wordCells(clue: Clue): List<GridPosition> {
        return List(clue.length) { index ->
            when (clue.direction) {
                Direction.ACROSS -> GridPosition(clue.startRow, clue.startCol + index)
                Direction.DOWN -> GridPosition(clue.startRow + index, clue.startCol)
            }
        }
    }

    fun clueAt(pos: GridPosition, direction: Direction): Clue? {
        if (isBlock(pos.row, pos.col)) return null
        val targetList = if (direction == Direction.ACROSS) acrossClues else downClues
        return targetList.firstOrNull { clue ->
            when (direction) {
                Direction.ACROSS -> pos.row == clue.startRow && pos.col in clue.startCol until (clue.startCol + clue.length)
                Direction.DOWN -> pos.col == clue.startCol && pos.row in clue.startRow until (clue.startRow + clue.length)
            }
        }
    }

    fun availableDirections(pos: GridPosition): List<Direction> {
        if (isBlock(pos.row, pos.col)) return emptyList()
        return buildList {
            if (clueAt(pos, Direction.ACROSS) != null) add(Direction.ACROSS)
            if (clueAt(pos, Direction.DOWN) != null) add(Direction.DOWN)
        }
    }

    fun firstWhiteCell(): GridPosition? {
        for (r in 0 until height) {
            for (c in 0 until width) {
                if (!isBlock(r, c)) return GridPosition(r, c)
            }
        }
        return null
    }
}

@Serializable
enum class CellValidationState {
    NONE,
    CHECKED_CORRECT,
    CHECKED_WRONG,
    REVEALED
}

@Serializable
data class CellUserState(
    val letter: Char? = null,
    val isPencil: Boolean = false,
    val validation: CellValidationState = CellValidationState.NONE
)

@Serializable
data class PuzzleProgressState(
    val puzzleId: String,
    val cells: Map<String, CellUserState> = emptyMap(),
    val elapsedSeconds: Long = 0L,
    val isCompleted: Boolean = false,
    val usedReveal: Boolean = false,
    val usedAutoCheck: Boolean = false,
    val usedCheckCount: Int = 0,
    val completedAtEpochMs: Long? = null,
    val lastPlayedAtEpochMs: Long = 0L,
    val dailyDateIso: String? = null
) {
    val isCleanSolve: Boolean
        get() = isCompleted && !usedReveal && !usedAutoCheck

    fun cellAt(pos: GridPosition): CellUserState =
        cells[posKey(pos.row, pos.col)] ?: CellUserState()

    fun withCell(pos: GridPosition, state: CellUserState): PuzzleProgressState {
        val mutable = cells.toMutableMap()
        val key = posKey(pos.row, pos.col)
        if (state.letter == null && state.validation == CellValidationState.NONE && !state.isPencil) {
            mutable.remove(key)
        } else {
            mutable[key] = state
        }
        return copy(cells = mutable)
    }

    companion object {
        fun posKey(row: Int, col: Int): String = "$row,$col"
    }
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val useDynamicColor: Boolean = true,
    val autoAdvance: Boolean = true,
    val skipFilledCells: Boolean = true,
    val autoCheck: Boolean = false,
    val showTimer: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = false,
    val hasCompletedTutorial: Boolean = false
)

data class DifficultyStats(
    val difficulty: Difficulty,
    val solvedCount: Int = 0,
    val cleanSolvedCount: Int = 0,
    val bestTimeSeconds: Long? = null,
    val averageTimeSeconds: Long? = null
)

data class PlayerStats(
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalSolved: Int = 0,
    val totalCleanSolves: Int = 0,
    val perDifficulty: List<DifficultyStats> = Difficulty.entries.map { DifficultyStats(it) }
) {
    val cleanSolvePercentage: Int
        get() = if (totalSolved == 0) 0 else ((totalCleanSolves * 100f) / totalSolved).toInt()
}

@Serializable
data class LexiconEntry(
    val word: String,
    val clue: String,
    val category: String = "General"
)
