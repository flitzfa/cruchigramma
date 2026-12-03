package com.cruchigramma.app.games.sudoku

import kotlin.random.Random

enum class SudokuDifficulty(val label: String, val cluesTarget: Int) {
    FACIL("Fácil", 40),
    MEDIO("Medio", 32),
    DIFICIL("Difícil", 26)
}

data class SudokuPuzzle(
    val difficulty: SudokuDifficulty,
    val initial: List<Int>,  // 81 ints, 0 = empty
    val solution: List<Int>  // 81 ints, 1..9
)

object SudokuEngine {

    fun generate(seed: Long, difficulty: SudokuDifficulty = SudokuDifficulty.MEDIO): SudokuPuzzle {
        val rng = Random(seed)
        val board = IntArray(81)
        fillFullBoard(board, rng)
        val solution = board.toList()

        // Carve clues symmetrically while guaranteeing unique solution (countSolutions(limit=2) == 1)
        val work = board.clone()
        val indices = (0..40).toList().shuffled(rng)
        var filledCount = 81

        for (idx in indices) {
            if (filledCount <= difficulty.cluesTarget) break
            val symIdx = 80 - idx
            val v1 = work[idx]
            val v2 = work[symIdx]
            if (v1 == 0) continue

            work[idx] = 0
            work[symIdx] = 0
            val removed = if (idx == symIdx) 1 else 2

            if (filledCount - removed >= difficulty.cluesTarget - 1 && countSolutions(work.clone(), limit = 2) == 1) {
                filledCount -= removed
            } else {
                work[idx] = v1
                work[symIdx] = v2
            }
        }

        return SudokuPuzzle(
            difficulty = difficulty,
            initial = work.toList(),
            solution = solution
        )
    }

    private fun fillFullBoard(board: IntArray, rng: Random): Boolean {
        var bestCell = -1
        var bestMask = 0
        var bestCount = 10

        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        for (i in 0 until 81) {
            val v = board[i]
            if (v != 0) {
                val bit = 1 shl v
                val r = i / 9
                val c = i % 9
                val b = (r / 3) * 3 + (c / 3)
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        for (i in 0 until 81) {
            if (board[i] != 0) continue
            val r = i / 9
            val c = i % 9
            val b = (r / 3) * 3 + (c / 3)
            val used = rowMask[r] or colMask[c] or boxMask[b]
            val avail = 0b1111111110 and used.inv()
            val cnt = Integer.bitCount(avail)
            if (cnt == 0) return false
            if (cnt < bestCount) {
                bestCount = cnt
                bestCell = i
                bestMask = avail
                if (cnt == 1) break
            }
        }
        if (bestCell == -1) return true

        val candidates = ArrayList<Int>(bestCount)
        for (d in 1..9) {
            if ((bestMask and (1 shl d)) != 0) candidates.add(d)
        }
        candidates.shuffle(rng)

        for (d in candidates) {
            board[bestCell] = d
            if (fillFullBoard(board, rng)) return true
            board[bestCell] = 0
        }
        return false
    }

    fun countSolutions(board: IntArray, limit: Int = 2): Int {
        val rowMask = IntArray(9)
        val colMask = IntArray(9)
        val boxMask = IntArray(9)
        for (i in 0 until 81) {
            val v = board[i]
            if (v != 0) {
                val bit = 1 shl v
                val r = i / 9
                val c = i % 9
                val b = (r / 3) * 3 + (c / 3)
                if ((rowMask[r] and bit) != 0 || (colMask[c] and bit) != 0 || (boxMask[b] and bit) != 0) {
                    return 0
                }
                rowMask[r] = rowMask[r] or bit
                colMask[c] = colMask[c] or bit
                boxMask[b] = boxMask[b] or bit
            }
        }

        fun dfs(): Int {
            var bestCell = -1
            var bestAvail = 0
            var bestCount = 10
            for (i in 0 until 81) {
                if (board[i] != 0) continue
                val r = i / 9
                val c = i % 9
                val b = (r / 3) * 3 + (c / 3)
                val avail = 0b1111111110 and (rowMask[r] or colMask[c] or boxMask[b]).inv()
                val cnt = Integer.bitCount(avail)
                if (cnt == 0) return 0
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestCell = i
                    bestAvail = avail
                    if (cnt == 1) break
                }
            }
            if (bestCell == -1) return 1

            val r = bestCell / 9
            val c = bestCell % 9
            val b = (r / 3) * 3 + (c / 3)
            var found = 0
            for (d in 1..9) {
                val bit = 1 shl d
                if ((bestAvail and bit) != 0) {
                    board[bestCell] = d
                    rowMask[r] = rowMask[r] or bit
                    colMask[c] = colMask[c] or bit
                    boxMask[b] = boxMask[b] or bit
                    found += dfs()
                    board[bestCell] = 0
                    rowMask[r] = rowMask[r] and bit.inv()
                    colMask[c] = colMask[c] and bit.inv()
                    boxMask[b] = boxMask[b] and bit.inv()
                    if (found >= limit) return found
                }
            }
            return found
        }

        return dfs()
    }

    fun findConflicts(values: List<Int>): Set<Int> {
        val bad = HashSet<Int>()
        for (r in 0 until 9) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (c in 0 until 9) {
                val idx = r * 9 + c
                val v = values[idx]
                if (v != 0) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
        }
        for (c in 0 until 9) {
            val seen = HashMap<Int, MutableList<Int>>()
            for (r in 0 until 9) {
                val idx = r * 9 + c
                val v = values[idx]
                if (v != 0) seen.getOrPut(v) { mutableListOf() }.add(idx)
            }
            seen.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
        }
        for (br in 0 until 3) {
            for (bc in 0 until 3) {
                val seen = HashMap<Int, MutableList<Int>>()
                for (dr in 0 until 3) {
                    for (dc in 0 until 3) {
                        val idx = (br * 3 + dr) * 9 + (bc * 3 + dc)
                        val v = values[idx]
                        if (v != 0) seen.getOrPut(v) { mutableListOf() }.add(idx)
                    }
                }
                seen.values.filter { it.size > 1 }.forEach { bad.addAll(it) }
            }
        }
        return bad
    }
}
