package com.cruchigramma.app.games.circuitos

import com.cruchigramma.app.model.GridPosition
import kotlin.math.abs
import kotlin.random.Random

data class CircuitPair(
    val id: Int, // 1..N
    val start: GridPosition,
    val end: GridPosition
)

data class CircuitosPuzzle(
    val size: Int,
    val pairs: List<CircuitPair>,
    val solutionPaths: Map<Int, List<GridPosition>>
) {
    val endpointsByPos: Map<GridPosition, Int> = buildMap {
        for (p in pairs) {
            put(p.start, p.id)
            put(p.end, p.id)
        }
    }
}

object CircuitosEngine {

    private val ORTHO = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)

    fun generate(seed: Long, size: Int = 6): CircuitosPuzzle {
        val rng = Random(seed)
        val total = size * size
        val pairCount = if (size <= 6) 5 else 6

        // Generate randomized Hamiltonian path via snake + backbite endpoint reversals
        val path = ArrayList<GridPosition>(total)
        for (r in 0 until size) {
            val cols = if (r % 2 == 0) (0 until size) else (size - 1 downTo 0)
            for (c in cols) path.add(GridPosition(r, c))
        }

        val posIndex = HashMap<GridPosition, Int>(total * 2)
        path.forEachIndexed { idx, p -> posIndex[p] = idx }

        fun reverseSlice(from: Int, to: Int) {
            var l = from
            var r = to
            while (l < r) {
                val a = path[l]
                val b = path[r]
                path[l] = b
                path[r] = a
                posIndex[b] = l
                posIndex[a] = r
                l++
                r--
            }
        }

        val backbiteSteps = total * 12
        for (step in 0 until backbiteSteps) {
            val atEnd = rng.nextBoolean()
            val endPos = if (atEnd) path.last() else path.first()
            val neighbors = ORTHO.mapNotNull { (dr, dc) ->
                val nr = endPos.row + dr
                val nc = endPos.col + dc
                if (nr in 0 until size && nc in 0 until size) GridPosition(nr, nc) else null
            }
            if (neighbors.isEmpty()) continue
            val pick = neighbors[rng.nextInt(neighbors.size)]
            val k = posIndex[pick] ?: continue
            if (atEnd) {
                if (k < total - 2) reverseSlice(k + 1, total - 1)
            } else {
                if (k > 1) reverseSlice(0, k - 1)
            }
        }

        // Apply random transpose + flips for visual variety
        val transpose = rng.nextBoolean()
        val flipH = rng.nextBoolean()
        val flipV = rng.nextBoolean()
        val finalPath = path.map { gp ->
            var r = if (transpose) gp.col else gp.row
            var c = if (transpose) gp.row else gp.col
            if (flipV) r = size - 1 - r
            if (flipH) c = size - 1 - c
            GridPosition(r, c)
        }

        // Partition Hamiltonian path cleanly into pairCount segments each >= 4 cells
        val minLen = 4
        val extra = total - pairCount * minLen
        val lengths = IntArray(pairCount) { minLen }
        for (i in 0 until extra) {
            lengths[rng.nextInt(pairCount)]++
        }

        var cursor = 0
        val pairs = ArrayList<CircuitPair>(pairCount)
        val solutionMap = LinkedHashMap<Int, List<GridPosition>>()
        for (idx in 0 until pairCount) {
            val segLen = lengths[idx]
            val seg = finalPath.subList(cursor, cursor + segLen).toList()
            val id = idx + 1
            pairs.add(CircuitPair(id = id, start = seg.first(), end = seg.last()))
            solutionMap[id] = seg
            cursor += segLen
        }

        return CircuitosPuzzle(
            size = size,
            pairs = pairs,
            solutionPaths = solutionMap
        )
    }

    fun isAdjacentOrtho(a: GridPosition, b: GridPosition): Boolean {
        return abs(a.row - b.row) + abs(a.col - b.col) == 1
    }

    fun isSolved(puzzle: CircuitosPuzzle, drawnPaths: Map<Int, List<GridPosition>>): Boolean {
        val covered = HashSet<GridPosition>()
        for (pair in puzzle.pairs) {
            val p = drawnPaths[pair.id] ?: return false
            if (p.size < 2) return false
            val matchesEndpoints = (p.first() == pair.start && p.last() == pair.end) ||
                (p.first() == pair.end && p.last() == pair.start)
            if (!matchesEndpoints) return false
            for (i in 0 until p.size - 1) {
                if (!isAdjacentOrtho(p[i], p[i + 1])) return false
            }
            for (cell in p) {
                if (!covered.add(cell)) return false
            }
        }
        return covered.size == puzzle.size * puzzle.size
    }
}
