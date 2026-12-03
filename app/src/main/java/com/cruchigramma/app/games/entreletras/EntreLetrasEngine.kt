package com.cruchigramma.app.games.entreletras

import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.games.common.CuratedBanks
import com.cruchigramma.app.games.common.LexiconData
import com.cruchigramma.app.model.GridPosition
import kotlin.random.Random

data class ThemeWordTarget(
    val word: String,
    val cells: List<GridPosition>,
    val isTemaEje: Boolean
)

data class EntreLetrasPuzzle(
    val themeName: String,
    val rows: Int,
    val cols: Int,
    val grid: List<String>,
    val targets: List<ThemeWordTarget>,
    val bonusWords: Set<String>
) {
    fun charAt(row: Int, col: Int): Char = grid[row][col]
}

object EntreLetrasEngine {

    const val ROWS = 8
    const val COLS = 6

    fun generate(lexicon: LexiconData, seed: Long): EntreLetrasPuzzle {
        val rng = Random(seed)
        val themes = CuratedBanks.ENTRE_LETRAS_THEMES
        val theme = themes[rng.nextInt(themes.size)]

        // Build seam of four '2's and four '3's so sum(L)=20 and sum(R)=20 and |seam[r+1]-seam[r]| <= 1
        val seamBase = mutableListOf(2, 2, 2, 2, 3, 3, 3, 3).shuffled(rng).toIntArray()
        val mirrorHorizontal = rng.nextBoolean()
        val mirrorVertical = rng.nextBoolean()

        fun transformPos(r: Int, c: Int): GridPosition {
            val rr = if (mirrorVertical) ROWS - 1 - r else r
            val cc = if (mirrorHorizontal) COLS - 1 - c else c
            return GridPosition(rr, cc)
        }

        val board = Array(ROWS) { CharArray(COLS) { '.' } }

        // 1. Place Tema Eje (8 letters, one per row along seam)
        val rawEje = SpanishNormalizer.normalizeWord(theme.temaEje)
        val ejeChars = if (rng.nextBoolean()) rawEje else rawEje
        val ejeCells = mutableListOf<GridPosition>()
        for (r in 0 until ROWS) {
            val p = transformPos(r, seamBase[r])
            board[p.row][p.col] = ejeChars[r]
            ejeCells.add(p)
        }

        // 2. Build boustrophedon 8-connected left path (20 cells) and right path (20 cells)
        val leftPath = mutableListOf<GridPosition>()
        val rightPath = mutableListOf<GridPosition>()
        val flipLeft = rng.nextBoolean()
        val flipRight = rng.nextBoolean()

        for (r in 0 until ROWS) {
            val s = seamBase[r]
            val goRightL = if (flipLeft) (r % 2 == 1) else (r % 2 == 0)
            val lRange = if (goRightL) (0 until s) else (s - 1 downTo 0)
            for (c in lRange) leftPath.add(transformPos(r, c))

            val goLeftR = if (flipRight) (r % 2 == 1) else (r % 2 == 0)
            val rRange = if (goLeftR) (COLS - 1 downTo s + 1) else (s + 1 until COLS)
            for (c in rRange) rightPath.add(transformPos(r, c))
        }

        val normLeft = theme.leftWords.map { SpanishNormalizer.normalizeWord(it) }.shuffled(rng)
        val normRight = theme.rightWords.map { SpanishNormalizer.normalizeWord(it) }.shuffled(rng)

        val targets = mutableListOf<ThemeWordTarget>()
        targets.add(ThemeWordTarget(rawEje, ejeCells, isTemaEje = true))

        fun fillSnake(path: List<GridPosition>, words: List<String>) {
            var cursor = 0
            for (w in words) {
                val slice = path.subList(cursor, cursor + w.length).toList()
                val orderedSlice = if (rng.nextBoolean()) slice.reversed() else slice
                orderedSlice.forEachIndexed { idx, p ->
                    board[p.row][p.col] = w[idx]
                }
                targets.add(ThemeWordTarget(w, orderedSlice, isTemaEje = false))
                cursor += w.length
            }
        }

        fillSnake(leftPath, normLeft)
        fillSnake(rightPath, normRight)

        val themeWordSet = targets.map { it.word }.toSet()
        val bonusSet = lexicon.words4Plus.filterNot { it in themeWordSet }.toSet()

        return EntreLetrasPuzzle(
            themeName = theme.themeName,
            rows = ROWS,
            cols = COLS,
            grid = board.map { String(it) },
            targets = targets,
            bonusWords = bonusSet
        )
    }

    fun areAdjacent(a: GridPosition, b: GridPosition): Boolean {
        val dr = kotlin.math.abs(a.row - b.row)
        val dc = kotlin.math.abs(a.col - b.col)
        return (dr <= 1 && dc <= 1) && (dr + dc > 0)
    }
}
