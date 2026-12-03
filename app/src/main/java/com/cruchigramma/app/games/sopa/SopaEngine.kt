package com.cruchigramma.app.games.sopa

import com.cruchigramma.app.games.common.LexiconData
import com.cruchigramma.app.model.GridPosition
import kotlin.random.Random

data class PlacedWord(
    val word: String,
    val cells: List<GridPosition>
)

data class SopaPuzzle(
    val size: Int,
    val grid: List<String>,
    val words: List<PlacedWord>
) {
    fun charAt(row: Int, col: Int): Char = grid[row][col]
}

object SopaEngine {

    private val DIRECTIONS = listOf(
        0 to 1,
        0 to -1,
        1 to 0,
        -1 to 0,
        1 to 1,
        1 to -1,
        -1 to 1,
        -1 to -1
    )

    private const val SPANISH_FILL_POOL =
        "EEEEEEEEEEAAAAAAAAAAOOOOOOOSSSSSSSRRRRRRNNNNNNIIIIIILLLLLDDDDTTUUUMMCPBGYVHFJQÑXZ"

    fun generate(
        lexicon: LexiconData,
        seed: Long,
        size: Int = 9,
        targetCount: Int = 8
    ): SopaPuzzle {
        val rng = Random(seed)
        val candidates = lexicon.allWords
            .filter { it.length in 4..8 }
            .shuffled(rng)

        val fallbackWords = listOf("SOLAR", "PLAYA", "NUBE", "LIBRO", "PIANO", "FARO", "MONTE", "ROSA")
        val pool = if (candidates.size >= targetCount) candidates else fallbackWords

        val board = Array(size) { CharArray(size) { '.' } }
        val placed = mutableListOf<PlacedWord>()
        val usedWords = HashSet<String>()

        for (word in pool) {
            if (placed.size >= targetCount) break
            if (word in usedWords) continue
            if (tryPlaceWord(board, size, word, rng)?.also {
                    placed.add(it)
                    usedWords.add(word)
                } != null
            ) continue
        }

        // Fill leftovers with weighted Spanish letters
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (board[r][c] == '.') {
                    board[r][c] = SPANISH_FILL_POOL[rng.nextInt(SPANISH_FILL_POOL.length)]
                }
            }
        }

        return SopaPuzzle(
            size = size,
            grid = board.map { String(it) },
            words = placed.sortedBy { it.word }
        )
    }

    private fun tryPlaceWord(
        board: Array<CharArray>,
        size: Int,
        word: String,
        rng: Random
    ): PlacedWord? {
        val dirs = DIRECTIONS.shuffled(rng)
        val positions = (0 until size * size).shuffled(rng)
        var fallbackCandidate: Pair<List<GridPosition>, Int>? = null

        for (pIdx in positions) {
            val sr = pIdx / size
            val sc = pIdx % size
            for ((dr, dc) in dirs) {
                val er = sr + dr * (word.length - 1)
                val ec = sc + dc * (word.length - 1)
                if (er !in 0 until size || ec !in 0 until size) continue

                var valid = true
                var overlaps = 0
                val cells = ArrayList<GridPosition>(word.length)
                for (i in word.indices) {
                    val r = sr + dr * i
                    val c = sc + dc * i
                    val existing = board[r][c]
                    if (existing != '.' && existing != word[i]) {
                        valid = false
                        break
                    }
                    if (existing == word[i]) overlaps++
                    cells.add(GridPosition(r, c))
                }
                if (!valid) continue

                if (overlaps > 0) {
                    for (i in word.indices) {
                        board[cells[i].row][cells[i].col] = word[i]
                    }
                    return PlacedWord(word, cells)
                } else if (fallbackCandidate == null) {
                    fallbackCandidate = cells to overlaps
                }
            }
        }

        val fb = fallbackCandidate?.first ?: return null
        for (i in word.indices) {
            board[fb[i].row][fb[i].col] = word[i]
        }
        return PlacedWord(word, fb)
    }

    fun lineCells(start: GridPosition, end: GridPosition): List<GridPosition>? {
        val dr = end.row - start.row
        val dc = end.col - start.col
        val absR = kotlin.math.abs(dr)
        val absC = kotlin.math.abs(dc)
        if (dr == 0 && dc == 0) return listOf(start)
        if (dr != 0 && dc != 0 && absR != absC) return null
        val steps = maxOf(absR, absC)
        val stepR = dr.compareTo(0)
        val stepC = dc.compareTo(0)
        return List(steps + 1) { i ->
            GridPosition(start.row + stepR * i, start.col + stepC * i)
        }
    }
}
