package com.cruchigramma.app.engine

import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState

data class CursorTarget(
    val position: GridPosition,
    val direction: Direction,
    val jumpedToNextClue: Boolean = false
)

object CrosswordNavigator {

    /**
     * Computes the next cursor cell and active direction after typing a letter.
     *
     * Mirrors NYT Games / Puzzmo ergonomics:
     * - Completing a previously unfinished word jumps straight to the first empty cell
     *   of the next incomplete clue.
     * - Overwriting an already-filled word stays inside that word so editing feels predictable.
     */
    fun nextCellAfterInput(
        puzzle: CrosswordPuzzle,
        previousProgress: PuzzleProgressState,
        updatedProgress: PuzzleProgressState,
        activeClue: Clue,
        typedPos: GridPosition,
        autoAdvance: Boolean,
        skipFilled: Boolean
    ): CursorTarget {
        if (!autoAdvance) {
            return CursorTarget(
                position = typedPos,
                direction = activeClue.direction,
                jumpedToNextClue = false
            )
        }

        val wasWordAlreadyFilled = CrosswordValidator.isClueFilled(puzzle, previousProgress, activeClue)
        val isWordNowFilled = CrosswordValidator.isClueFilled(puzzle, updatedProgress, activeClue)
        val cells = puzzle.wordCells(activeClue)
        val curIdx = cells.indexOf(typedPos)

        if (!wasWordAlreadyFilled && isWordNowFilled) {
            val nextClue = findNextIncompleteClue(puzzle, updatedProgress, activeClue)
            if (nextClue != null) {
                val nextCells = puzzle.wordCells(nextClue)
                val targetPos = nextCells.firstOrNull { updatedProgress.cellAt(it).letter == null }
                    ?: nextCells.firstOrNull()
                    ?: typedPos
                return CursorTarget(
                    position = targetPos,
                    direction = nextClue.direction,
                    jumpedToNextClue = true
                )
            }
            return CursorTarget(
                position = typedPos,
                direction = activeClue.direction,
                jumpedToNextClue = false
            )
        }

        if (skipFilled && !wasWordAlreadyFilled && curIdx >= 0) {
            for (i in (curIdx + 1) until cells.size) {
                if (updatedProgress.cellAt(cells[i]).letter == null) {
                    return CursorTarget(
                        position = cells[i],
                        direction = activeClue.direction,
                        jumpedToNextClue = false
                    )
                }
            }
            for (i in 0 until curIdx) {
                if (updatedProgress.cellAt(cells[i]).letter == null) {
                    return CursorTarget(
                        position = cells[i],
                        direction = activeClue.direction,
                        jumpedToNextClue = false
                    )
                }
            }
        }

        val nextPos = if (curIdx >= 0 && curIdx + 1 < cells.size) cells[curIdx + 1] else typedPos
        return CursorTarget(
            position = nextPos,
            direction = activeClue.direction,
            jumpedToNextClue = false
        )
    }

    fun isBoardFullWithErrors(puzzle: CrosswordPuzzle, progress: PuzzleProgressState): Boolean {
        val total = puzzle.totalWhiteCells
        return total > 0 &&
            CrosswordValidator.filledCellCount(puzzle, progress) == total &&
            !CrosswordValidator.isBoardComplete(puzzle, progress)
    }

    private fun findNextIncompleteClue(
        puzzle: CrosswordPuzzle,
        progress: PuzzleProgressState,
        currentClue: Clue
    ): Clue? {
        val ordered = puzzle.acrossClues + puzzle.downClues
        if (ordered.isEmpty()) return null
        val currentIdx = ordered.indexOf(currentClue)
        if (currentIdx == -1) {
            return ordered.firstOrNull { !CrosswordValidator.isClueFilled(puzzle, progress, it) }
        }
        for (offset in 1 until ordered.size) {
            val candidate = ordered[(currentIdx + offset) % ordered.size]
            if (!CrosswordValidator.isClueFilled(puzzle, progress, candidate)) {
                return candidate
            }
        }
        return null
    }
}
