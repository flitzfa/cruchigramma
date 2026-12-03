package com.cruchigramma.app.engine

import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.CellValidationState
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState

object CrosswordValidator {

    fun isCellCorrect(puzzle: CrosswordPuzzle, progress: PuzzleProgressState, pos: GridPosition): Boolean {
        val expected = puzzle.solutionChar(pos.row, pos.col) ?: return false
        val actual = progress.cellAt(pos).letter?.let { SpanishNormalizer.normalizeChar(it) } ?: return false
        return actual == expected
    }

    fun isClueFilled(puzzle: CrosswordPuzzle, progress: PuzzleProgressState, clue: Clue): Boolean {
        return puzzle.wordCells(clue).all { pos -> progress.cellAt(pos).letter != null }
    }

    fun isClueCorrect(puzzle: CrosswordPuzzle, progress: PuzzleProgressState, clue: Clue): Boolean {
        return puzzle.wordCells(clue).all { pos -> isCellCorrect(puzzle, progress, pos) }
    }

    fun isBoardComplete(puzzle: CrosswordPuzzle, progress: PuzzleProgressState): Boolean {
        for (r in 0 until puzzle.height) {
            for (c in 0 until puzzle.width) {
                val expected = puzzle.solutionChar(r, c) ?: continue
                val actual = progress.cellAt(GridPosition(r, c)).letter?.let {
                    SpanishNormalizer.normalizeChar(it)
                } ?: return false
                if (actual != expected) return false
            }
        }
        return puzzle.totalWhiteCells > 0
    }

    fun filledCellCount(puzzle: CrosswordPuzzle, progress: PuzzleProgressState): Int {
        var count = 0
        for (r in 0 until puzzle.height) {
            for (c in 0 until puzzle.width) {
                if (!puzzle.isBlock(r, c) && progress.cellAt(GridPosition(r, c)).letter != null) {
                    count++
                }
            }
        }
        return count
    }

    fun checkCells(
        puzzle: CrosswordPuzzle,
        progress: PuzzleProgressState,
        positions: Collection<GridPosition>
    ): PuzzleProgressState {
        var updated = progress
        for (pos in positions) {
            val expected = puzzle.solutionChar(pos.row, pos.col) ?: continue
            val current = updated.cellAt(pos)
            if (current.validation == CellValidationState.REVEALED) continue
            val letter = current.letter ?: continue
            val normalized = SpanishNormalizer.normalizeChar(letter)
            val newValidation = if (normalized == expected) {
                CellValidationState.CHECKED_CORRECT
            } else {
                CellValidationState.CHECKED_WRONG
            }
            updated = updated.withCell(
                pos,
                current.copy(
                    isPencil = if (newValidation == CellValidationState.CHECKED_CORRECT) false else current.isPencil,
                    validation = newValidation
                )
            )
        }
        return updated.copy(usedCheckCount = updated.usedCheckCount + 1)
    }

    fun revealCells(
        puzzle: CrosswordPuzzle,
        progress: PuzzleProgressState,
        positions: Collection<GridPosition>
    ): PuzzleProgressState {
        var updated = progress
        var revealedAny = false
        for (pos in positions) {
            val expected = puzzle.solutionChar(pos.row, pos.col) ?: continue
            val current = updated.cellAt(pos)
            val alreadyLocked = current.letter == expected &&
                (current.validation == CellValidationState.REVEALED ||
                    current.validation == CellValidationState.CHECKED_CORRECT)
            if (!alreadyLocked) {
                revealedAny = true
            }
            updated = updated.withCell(
                pos,
                CellUserState(
                    letter = expected,
                    isPencil = false,
                    validation = if (current.validation == CellValidationState.CHECKED_CORRECT && current.letter == expected) {
                        CellValidationState.CHECKED_CORRECT
                    } else {
                        CellValidationState.REVEALED
                    }
                )
            )
        }
        return if (revealedAny) updated.copy(usedReveal = true) else updated
    }

    fun clearErrors(puzzle: CrosswordPuzzle, progress: PuzzleProgressState): PuzzleProgressState {
        var updated = progress
        for (r in 0 until puzzle.height) {
            for (c in 0 until puzzle.width) {
                if (puzzle.isBlock(r, c)) continue
                val pos = GridPosition(r, c)
                val cell = updated.cellAt(pos)
                if (cell.validation == CellValidationState.CHECKED_WRONG) {
                    updated = updated.withCell(pos, CellUserState())
                }
            }
        }
        return updated
    }
}
