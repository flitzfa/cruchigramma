package com.cruchigramma.app

import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.CellValidationState
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrosswordValidatorTest {

    private fun samplePuzzle(): CrosswordPuzzle {
        return CrosswordPuzzle(
            id = "test_1",
            title = "Mini Test",
            difficulty = Difficulty.MINI,
            width = 4,
            height = 4,
            grid = listOf(
                "MATE",
                "A#A#",
                "ÑAND",
                "A#O#"
            ),
            clues = listOf(
                Clue(1, Direction.ACROSS, "Infusión", "MATE", 0, 0),
                Clue(1, Direction.DOWN, "Costumbre", "MAÑA", 0, 0),
                Clue(2, Direction.DOWN, "De tiempo", "TANO", 0, 2),
                Clue(3, Direction.ACROSS, "Ave corredora", "ÑAND", 2, 0)
            )
        )
    }

    @Test
    fun `validates check, reveal, clear errors, and completion cleanly`() {
        val puzzle = samplePuzzle()
        var prog = PuzzleProgressState(puzzleId = puzzle.id)
        prog = prog.withCell(GridPosition(0, 0), CellUserState('M'))
        prog = prog.withCell(GridPosition(0, 1), CellUserState('X')) // wrong

        val checked = CrosswordValidator.checkCells(
            puzzle,
            prog,
            listOf(GridPosition(0, 0), GridPosition(0, 1))
        )
        assertEquals(CellValidationState.CHECKED_CORRECT, checked.cellAt(GridPosition(0, 0)).validation)
        assertEquals(CellValidationState.CHECKED_WRONG, checked.cellAt(GridPosition(0, 1)).validation)

        val cleared = CrosswordValidator.clearErrors(puzzle, checked)
        assertEquals(null, cleared.cellAt(GridPosition(0, 1)).letter)
        assertEquals('M', cleared.cellAt(GridPosition(0, 0)).letter)

        // Reveal remaining cells -> board becomes complete, but not clean solve
        val allWhite = buildList {
            for (r in 0 until puzzle.height) {
                for (c in 0 until puzzle.width) {
                    if (!puzzle.isBlock(r, c)) add(GridPosition(r, c))
                }
            }
        }
        val revealed = CrosswordValidator.revealCells(puzzle, cleared, allWhite).copy(isCompleted = true)
        assertTrue(CrosswordValidator.isBoardComplete(puzzle, revealed))
        assertFalse(revealed.isCleanSolve)
    }
}
