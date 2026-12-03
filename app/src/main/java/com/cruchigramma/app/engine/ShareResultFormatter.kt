package com.cruchigramma.app.engine

import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.PuzzleProgressState
import java.util.Locale

object ShareResultFormatter {

    fun formatTime(seconds: Long): String {
        val mins = seconds / 60
        val secs = seconds % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatShareText(
        puzzle: CrosswordPuzzle,
        progress: PuzzleProgressState,
        currentStreak: Int
    ): String {
        val cleanBadge = if (progress.isCleanSolve) "✨ Partida limpia" else "💡 Con ayudas"
        val streakPart = if (currentStreak > 0) " • 🔥 Racha: $currentStreak" else ""

        val gridPreview = buildString {
            val maxRows = minOf(puzzle.height, 9)
            val maxCols = minOf(puzzle.width, 9)
            for (r in 0 until maxRows) {
                for (c in 0 until maxCols) {
                    if (puzzle.isBlock(r, c)) {
                        append("⬛")
                    } else {
                        val cell = progress.cellAt(com.cruchigramma.app.model.GridPosition(r, c))
                        if (cell.validation == com.cruchigramma.app.model.CellValidationState.REVEALED) {
                            append("🟨")
                        } else {
                            append("🟩")
                        }
                    }
                }
                if (r < maxRows - 1) append('\n')
            }
        }

        return buildString {
            appendLine("🧩 Cruchigramma — ${puzzle.title}")
            appendLine("${puzzle.difficulty.displayName} (${puzzle.difficulty.dimensionLabel}) • ⏱️ ${formatTime(progress.elapsedSeconds)} • $cleanBadge$streakPart")
            appendLine()
            append(gridPreview)
        }
    }
}
