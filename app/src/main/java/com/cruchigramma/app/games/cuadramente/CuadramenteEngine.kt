package com.cruchigramma.app.games.cuadramente

import com.cruchigramma.app.model.GridPosition
import kotlin.random.Random

data class ShikakuRect(
    val top: Int,
    val left: Int,
    val bottom: Int,
    val right: Int
) {
    val height: Int get() = bottom - top + 1
    val width: Int get() = right - left + 1
    val area: Int get() = width * height

    fun contains(r: Int, c: Int): Boolean = r in top..bottom && c in left..right

    fun overlaps(other: ShikakuRect): Boolean {
        return !(right < other.left || other.right < left || bottom < other.top || other.bottom < top)
    }
}

data class ShikakuClue(
    val row: Int,
    val col: Int,
    val area: Int
)

data class CuadramentePuzzle(
    val size: Int,
    val clues: List<ShikakuClue>,
    val solutionRects: List<ShikakuRect>
)

object CuadramenteEngine {

    fun generate(seed: Long, size: Int = 6): CuadramentePuzzle {
        val rng = Random(seed)

        for (attempt in 0 until 80) {
            val covered = Array(size) { BooleanArray(size) }
            val rects = mutableListOf<ShikakuRect>()

            fun backtrack(): Boolean {
                var firstR = -1
                var firstC = -1
                outer@ for (r in 0 until size) {
                    for (c in 0 until size) {
                        if (!covered[r][c]) {
                            firstR = r
                            firstC = c
                            break@outer
                        }
                    }
                }
                if (firstR == -1) return true

                val candidates = mutableListOf<ShikakuRect>()
                for (h in 1..minOf(size - firstR, 5)) {
                    for (w in 1..minOf(size - firstC, 5)) {
                        val area = w * h
                        if (area !in 2..9) continue
                        var ok = true
                        for (rr in firstR until firstR + h) {
                            for (cc in firstC until firstC + w) {
                                if (covered[rr][cc]) {
                                    ok = false
                                    break
                                }
                            }
                            if (!ok) break
                        }
                        if (ok) {
                            candidates.add(ShikakuRect(firstR, firstC, firstR + h - 1, firstC + w - 1))
                        }
                    }
                }
                if (candidates.isEmpty()) return false
                candidates.shuffle(rng)

                for (rect in candidates) {
                    for (rr in rect.top..rect.bottom) {
                        for (cc in rect.left..rect.right) covered[rr][cc] = true
                    }
                    rects.add(rect)
                    if (backtrack()) return true
                    rects.removeAt(rects.lastIndex)
                    for (rr in rect.top..rect.bottom) {
                        for (cc in rect.left..rect.right) covered[rr][cc] = false
                    }
                }
                return false
            }

            if (backtrack()) {
                val clues = rects.map { rect ->
                    val cr = rng.nextInt(rect.top, rect.bottom + 1)
                    val cc = rng.nextInt(rect.left, rect.right + 1)
                    ShikakuClue(cr, cc, rect.area)
                }
                return CuadramentePuzzle(size = size, clues = clues, solutionRects = rects)
            }
        }

        // Guaranteed deterministic fallback (row strips of size 2/3/2...)
        val fallbackRects = mutableListOf<ShikakuRect>()
        for (r in 0 until size) {
            if (size % 2 == 0) {
                for (c in 0 until size step 2) fallbackRects.add(ShikakuRect(r, c, r, c + 1))
            } else {
                fallbackRects.add(ShikakuRect(r, 0, r, 2))
                for (c in 3 until size step 2) fallbackRects.add(ShikakuRect(r, c, r, c + 1))
            }
        }
        val clues = fallbackRects.map { ShikakuClue(it.top, it.left, it.area) }
        return CuadramentePuzzle(size, clues, fallbackRects)
    }

    fun isRectValidForClues(rect: ShikakuRect, clues: List<ShikakuClue>): Boolean {
        val enclosed = clues.filter { rect.contains(it.row, it.col) }
        return enclosed.size == 1 && enclosed[0].area == rect.area
    }

    fun isSolved(rects: List<ShikakuRect>, puzzle: CuadramentePuzzle): Boolean {
        val totalCovered = rects.sumOf { it.area }
        if (totalCovered != puzzle.size * puzzle.size) return false
        for (i in rects.indices) {
            if (!isRectValidForClues(rects[i], puzzle.clues)) return false
            for (j in i + 1 until rects.size) {
                if (rects[i].overlaps(rects[j])) return false
            }
        }
        return true
    }

    fun rectFromCorners(a: GridPosition, b: GridPosition): ShikakuRect {
        return ShikakuRect(
            top = minOf(a.row, b.row),
            left = minOf(a.col, b.col),
            bottom = maxOf(a.row, b.row),
            right = maxOf(a.col, b.col)
        )
    }
}
