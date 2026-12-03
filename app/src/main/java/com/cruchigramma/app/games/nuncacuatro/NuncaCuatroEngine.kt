package com.cruchigramma.app.games.nuncacuatro

import com.cruchigramma.app.model.GridPosition
import kotlin.random.Random

enum class SymbolMark {
    EMPTY,
    X,
    O;

    fun nextTap(): SymbolMark = when (this) {
        EMPTY -> X
        X -> O
        O -> EMPTY
    }
}

data class NuncaCuatroPuzzle(
    val size: Int,
    val initial: List<SymbolMark>,
    val solution: List<SymbolMark>
)

object NuncaCuatroEngine {

    private val DIRS = listOf(0 to 1, 1 to 0, 1 to 1, 1 to -1)

    fun generate(seed: Long, size: Int = 6): NuncaCuatroPuzzle {
        val rng = Random(seed)
        val total = size * size
        val board = Array(total) { SymbolMark.EMPTY }

        fun createsFourAt(r: Int, c: Int, mark: SymbolMark): Boolean {
            for ((dr, dc) in DIRS) {
                var streak = 1
                var k = 1
                while (k < 4) {
                    val rr = r + dr * k
                    val cc = c + dc * k
                    if (rr !in 0 until size || cc !in 0 until size || board[rr * size + cc] != mark) break
                    streak++
                    k++
                }
                k = 1
                while (k < 4) {
                    val rr = r - dr * k
                    val cc = c - dc * k
                    if (rr !in 0 until size || cc !in 0 until size || board[rr * size + cc] != mark) break
                    streak++
                    k++
                }
                if (streak >= 4) return true
            }
            return false
        }

        fun solve(idx: Int): Boolean {
            if (idx == total) return true
            val r = idx / size
            val c = idx % size
            val opts = if (rng.nextBoolean()) arrayOf(SymbolMark.X, SymbolMark.O) else arrayOf(SymbolMark.O, SymbolMark.X)
            for (m in opts) {
                if (!createsFourAt(r, c, m)) {
                    board[idx] = m
                    if (solve(idx + 1)) return true
                }
            }
            board[idx] = SymbolMark.EMPTY
            return false
        }

        solve(0)
        val solution = board.toList()

        // Keep ~42% clues balanced across board
        val clueCount = (total * 0.42f).toInt().coerceAtLeast(10)
        val clueIndices = (0 until total).shuffled(rng).take(clueCount).toSet()
        val initial = List(total) { idx ->
            if (idx in clueIndices) solution[idx] else SymbolMark.EMPTY
        }

        return NuncaCuatroPuzzle(
            size = size,
            initial = initial,
            solution = solution
        )
    }

    fun findFourInARowViolations(marks: List<SymbolMark>, size: Int): Set<GridPosition> {
        val bad = HashSet<GridPosition>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                val m = marks[r * size + c]
                if (m == SymbolMark.EMPTY) continue
                for ((dr, dc) in DIRS) {
                    val er = r + dr * 3
                    val ec = c + dc * 3
                    if (er !in 0 until size || ec !in 0 until size) continue
                    if ((1..3).all { k -> marks[(r + dr * k) * size + (c + dc * k)] == m }) {
                        for (k in 0..3) bad.add(GridPosition(r + dr * k, c + dc * k))
                    }
                }
            }
        }
        return bad
    }

    fun isSolved(marks: List<SymbolMark>, size: Int): Boolean {
        if (marks.any { it == SymbolMark.EMPTY }) return false
        return findFourInARowViolations(marks, size).isEmpty()
    }
}
