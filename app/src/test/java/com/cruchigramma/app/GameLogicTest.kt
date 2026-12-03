package com.cruchigramma.app

import com.cruchigramma.app.engine.CrosswordNavigator
import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.CellValidationState
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState
import com.cruchigramma.app.model.UserSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicTest {

    private val puzzle = CrosswordPuzzle(
        id = "logic_test",
        title = "Sobremesa",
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
            Clue(1, Direction.DOWN, "Destreza", "MAÑA", 0, 0),
            Clue(2, Direction.DOWN, "Italiano porteño", "TANO", 0, 2),
            Clue(3, Direction.ACROSS, "Ave sin fin", "ÑAND", 2, 0)
        )
    )

    @Test
    fun `availableDirections and clueAt resolve intersections accurately`() {
        val intersection = GridPosition(0, 0)
        val dirs = puzzle.availableDirections(intersection)
        assertEquals(listOf(Direction.ACROSS, Direction.DOWN), dirs)
        assertEquals("MATE", puzzle.clueAt(intersection, Direction.ACROSS)?.answer)
        assertEquals("MAÑA", puzzle.clueAt(intersection, Direction.DOWN)?.answer)

        val singleDirCell = GridPosition(0, 1)
        assertEquals(listOf(Direction.ACROSS), puzzle.availableDirections(singleDirCell))
    }

    @Test
    fun `share formatter includes clean badge and grid summary`() {
        var prog = PuzzleProgressState(puzzleId = puzzle.id, elapsedSeconds = 75L)
        for (r in 0 until puzzle.height) {
            for (c in 0 until puzzle.width) {
                val ch = puzzle.solutionChar(r, c) ?: continue
                prog = prog.withCell(GridPosition(r, c), CellUserState(ch, isPencil = false))
            }
        }
        prog = prog.copy(isCompleted = true)

        assertTrue(CrosswordValidator.isBoardComplete(puzzle, prog))
        assertTrue(prog.isCleanSolve)

        val share = ShareResultFormatter.formatShareText(puzzle, prog, currentStreak = 4)
        assertTrue(share.contains("Cruchigramma"))
        assertTrue(share.contains("01:15"))
        assertTrue(share.contains("Partida limpia"))
        assertTrue(share.contains("Racha: 4"))
        assertTrue(share.contains("🟩"))
        assertTrue(share.contains("⬛"))
    }

    @Test
    fun `autoCheck or reveal disables clean solve`() {
        val p1 = PuzzleProgressState(puzzleId = "a", isCompleted = true, usedAutoCheck = true)
        val p2 = PuzzleProgressState(puzzleId = "b", isCompleted = true, usedReveal = true)
        val p3 = PuzzleProgressState(puzzleId = "c", isCompleted = true, usedCheckCount = 2)

        assertFalse(p1.isCleanSolve)
        assertFalse(p2.isCleanSolve)
        assertTrue(p3.isCleanSolve)
        assertEquals(CellValidationState.NONE, p3.cellAt(GridPosition(0, 0)).validation)
    }

    @Test
    fun `completing a word auto-jumps to next incomplete clue`() {
        val clueAcross = puzzle.acrossClues.first() // 1 Across: MATE
        val clue3Across = puzzle.acrossClues.last() // 3 Across: ÑAND
        // Pre-fill 1 Across except final E, and pre-fill 3 Across completely so jump skips it to 1 Down
        var prev = PuzzleProgressState(puzzleId = puzzle.id)
        for (c in 0..2) {
            prev = prev.withCell(GridPosition(0, c), CellUserState("MAT"[c]))
        }
        for (pos in puzzle.wordCells(clue3Across)) {
            prev = prev.withCell(pos, CellUserState('X'))
        }
        val updated = prev.withCell(GridPosition(0, 3), CellUserState('E'))

        val target = CrosswordNavigator.nextCellAfterInput(
            puzzle = puzzle,
            previousProgress = prev,
            updatedProgress = updated,
            activeClue = clueAcross,
            typedPos = GridPosition(0, 3),
            autoAdvance = true,
            skipFilled = true
        )

        assertTrue(target.jumpedToNextClue)
        assertEquals(Direction.DOWN, target.direction)
        assertEquals(GridPosition(1, 0), target.position)
    }

    @Test
    fun `overwriting inside an already-filled word stays inside word`() {
        val clueAcross = puzzle.acrossClues.first()
        var prev = PuzzleProgressState(puzzleId = puzzle.id)
        for (pos in puzzle.wordCells(clueAcross)) {
            prev = prev.withCell(pos, CellUserState('X'))
        }
        val updated = prev.withCell(GridPosition(0, 1), CellUserState('A'))

        val target = CrosswordNavigator.nextCellAfterInput(
            puzzle = puzzle,
            previousProgress = prev,
            updatedProgress = updated,
            activeClue = clueAcross,
            typedPos = GridPosition(0, 1),
            autoAdvance = true,
            skipFilled = true
        )

        assertFalse(target.jumpedToNextClue)
        assertEquals(Direction.ACROSS, target.direction)
        assertEquals(GridPosition(0, 2), target.position)
    }

    @Test
    fun `isBoardFullWithErrors detects full incorrect board vs solved board`() {
        var wrongFull = PuzzleProgressState(puzzleId = puzzle.id)
        var rightFull = PuzzleProgressState(puzzleId = puzzle.id)
        for (r in 0 until puzzle.height) {
            for (c in 0 until puzzle.width) {
                val ch = puzzle.solutionChar(r, c) ?: continue
                val pos = GridPosition(r, c)
                rightFull = rightFull.withCell(pos, CellUserState(ch))
                wrongFull = wrongFull.withCell(pos, CellUserState(if (r == 0 && c == 0) 'Z' else ch))
            }
        }

        assertFalse(CrosswordNavigator.isBoardFullWithErrors(puzzle, PuzzleProgressState(puzzleId = puzzle.id)))
        assertTrue(CrosswordNavigator.isBoardFullWithErrors(puzzle, wrongFull))
        assertFalse(CrosswordNavigator.isBoardFullWithErrors(puzzle, rightFull))
    }

    @Test
    fun `user settings defaults tutorial to incomplete`() {
        assertFalse(UserSettings().hasCompletedTutorial)
    }
}
