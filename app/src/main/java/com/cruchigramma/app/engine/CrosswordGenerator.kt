package com.cruchigramma.app.engine

import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.LexiconEntry
import com.cruchigramma.app.model.PuzzleSource
import kotlin.random.Random

class CrosswordGenerator(lexicon: List<LexiconEntry>) {

    private val entries: List<LexiconEntry>
    private val clueByWord: Map<String, String>
    private val entriesByLength: Map<Int, List<LexiconEntry>>

    // length -> pos -> char -> primitive LongArray bitmask over entriesByLength[length]
    private val posCharBitIndex: Map<Int, Array<Map<Char, LongArray>>>
    private val wordCountByLength: Map<Int, Int>
    private val wordChunkCountByLength: Map<Int, Int>

    init {
        val seen = HashMap<String, LexiconEntry>(lexicon.size)
        for (raw in lexicon) {
            val norm = SpanishNormalizer.normalizeWord(raw.word)
            if (norm.length in 2..13 && !seen.containsKey(norm)) {
                seen[norm] = raw.copy(word = norm)
            }
        }
        entries = seen.values.toList()
        clueByWord = entries.associate { it.word to it.clue }
        entriesByLength = entries.groupBy { it.word.length }

        val idxMap = HashMap<Int, Array<Map<Char, LongArray>>>()
        val countMap = HashMap<Int, Int>()
        val chunkMap = HashMap<Int, Int>()

        for ((len, list) in entriesByLength) {
            val n = list.size
            val chunks = (n + 63) ushr 6
            countMap[len] = n
            chunkMap[len] = chunks
            val arr = Array<Map<Char, LongArray>>(len) { pos ->
                val buckets = HashMap<Char, LongArray>(32)
                for (i in 0 until n) {
                    val ch = list[i].word[pos]
                    val mask = buckets.getOrPut(ch) { LongArray(chunks) }
                    mask[i ushr 6] = mask[i ushr 6] or (1L shl (i and 63))
                }
                buckets
            }
            idxMap[len] = arr
        }
        posCharBitIndex = idxMap
        wordCountByLength = countMap
        wordChunkCountByLength = chunkMap
    }

    fun generate(
        difficulty: Difficulty,
        seed: Long = System.nanoTime(),
        idOverride: String? = null,
        titleOverride: String? = null,
        subtitleOverride: String = "Generado localmente en tu dispositivo",
        source: PuzzleSource = PuzzleSource.GENERATED,
        dayIndex: Int? = null
    ): CrosswordPuzzle {
        val rng = Random(seed)
        val size = difficulty.gridSize
        val templates = templatesFor(difficulty).shuffled(rng)
        val overallStartMs = System.currentTimeMillis()
        val overallBudgetMs = 750L

        // Multi-restart fast CSP: since masks solve in ~20-80ms on most seeds,
        // short bounded restarts practically eliminate timeouts.
        for (restart in 0 until 10) {
            if (System.currentTimeMillis() - overallStartMs > overallBudgetMs) break
            val template = templates[restart % templates.size]
            val solved = solveTemplate(
                mask = template,
                size = size,
                rng = rng,
                maxNodes = 2400,
                deadlineMs = 95L
            )
            if (solved != null) {
                return buildPuzzleFromGrid(
                    id = idOverride ?: "gen_${difficulty.name.lowercase()}_${seed.toULong().toString(16)}",
                    title = titleOverride ?: "${difficulty.displayName} Infinito",
                    subtitle = subtitleOverride,
                    difficulty = difficulty,
                    grid = solved,
                    source = source,
                    dayIndex = dayIndex
                )
            }
        }

        val greedyGrid = generateIntersectingFallback(size, rng)
        return buildPuzzleFromGrid(
            id = idOverride ?: "gen_${difficulty.name.lowercase()}_${seed.toULong().toString(16)}",
            title = titleOverride ?: "${difficulty.displayName} Infinito",
            subtitle = subtitleOverride,
            difficulty = difficulty,
            grid = greedyGrid,
            source = source,
            dayIndex = dayIndex
        )
    }

    private data class Slot(
        val id: Int,
        val direction: Direction,
        val row: Int,
        val col: Int,
        val length: Int
    ) {
        val cells: List<GridPosition> = List(length) { idx ->
            if (direction == Direction.ACROSS) GridPosition(row, col + idx) else GridPosition(row + idx, col)
        }
    }

    private data class Crossing(
        val slotIndex: Int,
        val myOffset: Int,
        val otherOffset: Int
    )

    private fun solveTemplate(
        mask: List<String>,
        size: Int,
        rng: Random,
        maxNodes: Int,
        deadlineMs: Long
    ): List<String>? {
        val slots = extractSlots(mask, size)
        if (slots.isEmpty()) return null
        if (slots.any { (wordCountByLength[it.length] ?: 0) == 0 }) return null

        val cellToSlots = HashMap<GridPosition, MutableList<Pair<Int, Int>>>(size * size)
        slots.forEachIndexed { sIdx, slot ->
            slot.cells.forEachIndexed { offset, pos ->
                cellToSlots.getOrPut(pos) { mutableListOf() }.add(sIdx to offset)
            }
        }

        val crossings = Array(slots.size) { mutableListOf<Crossing>() }
        for ((_, list) in cellToSlots) {
            if (list.size == 2) {
                val (s1, o1) = list[0]
                val (s2, o2) = list[1]
                crossings[s1].add(Crossing(s2, o1, o2))
                crossings[s2].add(Crossing(s1, o2, o1))
            }
        }

        val board = Array(size) { r -> CharArray(size) { c -> if (mask[r][c] == '#') '#' else '.' } }
        val assigned = arrayOfNulls<String>(slots.size)

        // Primitive used bitmasks per word length (zero heap allocations during DFS)
        val usedByLen = HashMap<Int, LongArray>()
        val tailMaskByLen = HashMap<Int, Long>()
        for (slot in slots) {
            if (!usedByLen.containsKey(slot.length)) {
                val n = wordCountByLength[slot.length]!!
                val chunks = wordChunkCountByLength[slot.length]!!
                usedByLen[slot.length] = LongArray(chunks)
                val rem = n and 63
                tailMaskByLen[slot.length] = if (rem == 0) -1L else (1L shl rem) - 1L
            }
        }

        val maxChunks = wordChunkCountByLength.values.maxOrNull() ?: 1
        // Reusable scratch buffers: one per slot check + one per recursion depth
        val tempDomain = LongArray(maxChunks)
        val depthDomainPool = Array(slots.size + 1) { LongArray(maxChunks) }
        val depthCandsPool = Array(slots.size + 1) { IntArray(32) }

        val startTime = System.currentTimeMillis()
        var nodesVisited = 0

        fun computeDomainInto(slotIdx: Int, out: LongArray): Int {
            val slot = slots[slotIdx]
            val len = slot.length
            val chunks = wordChunkCountByLength[len] ?: return 0
            val used = usedByLen[len]!!
            val idxArr = posCharBitIndex[len] ?: return 0
            val tailMask = tailMaskByLen[len]!!

            for (k in 0 until chunks) {
                out[k] = used[k].inv()
            }
            out[chunks - 1] = out[chunks - 1] and tailMask

            for (offset in 0 until len) {
                val pos = slot.cells[offset]
                val ch = board[pos.row][pos.col]
                if (ch != '.') {
                    val bucket = idxArr[offset][ch] ?: return 0
                    var anyBit = 0L
                    for (k in 0 until chunks) {
                        val v = out[k] and bucket[k]
                        out[k] = v
                        anyBit = anyBit or v
                    }
                    if (anyBit == 0L) return 0
                }
            }

            var count = 0
            for (k in 0 until chunks) {
                count += java.lang.Long.bitCount(out[k])
            }
            return count
        }

        fun hasNonEmptyDomain(slotIdx: Int): Boolean {
            return computeDomainInto(slotIdx, tempDomain) > 0
        }

        fun dfs(depth: Int): Boolean {
            nodesVisited++
            if (nodesVisited > maxNodes) return false
            if ((nodesVisited and 63) == 0 && (System.currentTimeMillis() - startTime) > deadlineMs) {
                return false
            }

            var bestSlot = -1
            var bestCount = Int.MAX_VALUE
            val bestDomain = depthDomainPool[depth]

            for (i in slots.indices) {
                if (assigned[i] != null) continue
                val cnt = computeDomainInto(i, tempDomain)
                if (cnt == 0) return false
                if (cnt < bestCount) {
                    bestCount = cnt
                    bestSlot = i
                    val chunks = wordChunkCountByLength[slots[i].length]!!
                    System.arraycopy(tempDomain, 0, bestDomain, 0, chunks)
                    if (cnt == 1) break
                }
            }
            if (bestSlot == -1) return true

            val slot = slots[bestSlot]
            val len = slot.length
            val list = entriesByLength[len] ?: return false
            val chunks = wordChunkCountByLength[len]!!
            val used = usedByLen[len]!!

            // Reservoir sample up to 28 candidates directly from primitive bitmask
            val chosen = depthCandsPool[depth]
            var chosenCount = 0
            var seenCount = 0
            for (k in 0 until chunks) {
                var bits = bestDomain[k]
                val baseIdx = k shl 6
                while (bits != 0L) {
                    val tz = java.lang.Long.numberOfTrailingZeros(bits)
                    val wordIdx = baseIdx + tz
                    seenCount++
                    if (chosenCount < 28) {
                        chosen[chosenCount++] = wordIdx
                    } else {
                        val j = rng.nextInt(seenCount)
                        if (j < 28) chosen[j] = wordIdx
                    }
                    bits = bits and (bits - 1L)
                }
            }
            // Shuffle selected slice in-place
            for (i in chosenCount - 1 downTo 1) {
                val j = rng.nextInt(i + 1)
                val tmp = chosen[i]
                chosen[i] = chosen[j]
                chosen[j] = tmp
            }

            val prevChars = CharArray(len) { offset ->
                val p = slot.cells[offset]
                board[p.row][p.col]
            }

            for (cIdx in 0 until chosenCount) {
                val entryIdx = chosen[cIdx]
                val word = list[entryIdx].word

                for (offset in 0 until len) {
                    val p = slot.cells[offset]
                    board[p.row][p.col] = word[offset]
                }
                assigned[bestSlot] = word
                val chunk = entryIdx ushr 6
                val bitMask = 1L shl (entryIdx and 63)
                used[chunk] = used[chunk] or bitMask

                var consistent = true
                for (cross in crossings[bestSlot]) {
                    if (assigned[cross.slotIndex] == null && !hasNonEmptyDomain(cross.slotIndex)) {
                        consistent = false
                        break
                    }
                }

                if (consistent && dfs(depth + 1)) {
                    return true
                }

                used[chunk] = used[chunk] and bitMask.inv()
                assigned[bestSlot] = null
                for (offset in 0 until len) {
                    val p = slot.cells[offset]
                    board[p.row][p.col] = prevChars[offset]
                }
            }
            return false
        }

        return if (dfs(0)) {
            board.map { String(it) }
        } else {
            null
        }
    }

    private fun extractSlots(mask: List<String>, size: Int): List<Slot> {
        val slots = mutableListOf<Slot>()
        var id = 0
        fun isWhite(r: Int, c: Int): Boolean = r in 0 until size && c in 0 until size && mask[r][c] != '#'
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (!isWhite(r, c)) continue
                if (!isWhite(r, c - 1) && isWhite(r, c + 1)) {
                    var len = 0
                    while (isWhite(r, c + len)) len++
                    slots.add(Slot(id++, Direction.ACROSS, r, c, len))
                }
                if (!isWhite(r - 1, c) && isWhite(r + 1, c)) {
                    var len = 0
                    while (isWhite(r + len, c)) len++
                    slots.add(Slot(id++, Direction.DOWN, r, c, len))
                }
            }
        }
        return slots
    }

    private fun generateIntersectingFallback(size: Int, rng: Random): List<String> {
        val board = Array(size) { CharArray(size) { '#' } }
        val used = HashSet<String>()
        val startMs = System.currentTimeMillis()

        val seedLengths = (minOf(size - 1, 7) downTo 4).toList()
        val seedCandidates = seedLengths.flatMap { entriesByLength[it].orEmpty() }
        val seedEntry = if (seedCandidates.isNotEmpty()) {
            seedCandidates[rng.nextInt(seedCandidates.size)]
        } else {
            entries.first()
        }

        val startCol = (size - seedEntry.word.length) / 2
        val midRow = size / 2
        for (i in seedEntry.word.indices) {
            board[midRow][startCol + i] = seedEntry.word[i]
        }
        used.add(seedEntry.word)

        val candidatePool = entries
            .filter { it.word.length in 3..minOf(size, 7) }
            .shuffled(rng)
            .take(320)

        val targetWords = size + 6
        for (pass in 0 until 2) {
            for (entry in candidatePool) {
                if (used.size >= targetWords || (System.currentTimeMillis() - startMs) > 150L) break
                val w = entry.word
                if (w in used || w.length > size) continue
                val bestPlacement = findBestPlacement(board, size, w)
                if (bestPlacement != null) {
                    val (r, c, dir, _) = bestPlacement
                    for (i in w.indices) {
                        val rr = if (dir == Direction.ACROSS) r else r + i
                        val cc = if (dir == Direction.ACROSS) c + i else c
                        board[rr][cc] = w[i]
                    }
                    used.add(w)
                }
            }
        }
        return board.map { String(it) }
    }

    private data class Placement(val row: Int, val col: Int, val dir: Direction, val intersections: Int)

    private fun findBestPlacement(board: Array<CharArray>, size: Int, word: String): Placement? {
        var best: Placement? = null
        for (dir in Direction.entries) {
            val maxR = if (dir == Direction.ACROSS) size - 1 else size - word.length
            val maxC = if (dir == Direction.ACROSS) size - word.length else size - 1
            for (r in 0..maxR) {
                for (c in 0..maxC) {
                    val score = scorePlacement(board, size, word, r, c, dir)
                    if (score > 0 && (best == null || score > best.intersections)) {
                        best = Placement(r, c, dir, score)
                    }
                }
            }
        }
        return best
    }

    private fun scorePlacement(
        board: Array<CharArray>,
        size: Int,
        word: String,
        r: Int,
        c: Int,
        dir: Direction
    ): Int {
        fun cell(rr: Int, cc: Int): Char = if (rr in 0 until size && cc in 0 until size) board[rr][cc] else '#'

        val beforeR = if (dir == Direction.ACROSS) r else r - 1
        val beforeC = if (dir == Direction.ACROSS) c - 1 else c
        val afterR = if (dir == Direction.ACROSS) r else r + word.length
        val afterC = if (dir == Direction.ACROSS) c + word.length else c
        if (cell(beforeR, beforeC) != '#' || cell(afterR, afterC) != '#') return -1

        var intersections = 0
        for (i in word.indices) {
            val rr = if (dir == Direction.ACROSS) r else r + i
            val cc = if (dir == Direction.ACROSS) c + i else c
            val existing = board[rr][cc]
            if (existing == '#') {
                val side1 = if (dir == Direction.ACROSS) cell(rr - 1, cc) else cell(rr, cc - 1)
                val side2 = if (dir == Direction.ACROSS) cell(rr + 1, cc) else cell(rr, cc + 1)
                if (side1 != '#' || side2 != '#') return -1
            } else if (existing == word[i]) {
                intersections++
            } else {
                return -1
            }
        }
        return intersections
    }

    private fun buildPuzzleFromGrid(
        id: String,
        title: String,
        subtitle: String,
        difficulty: Difficulty,
        grid: List<String>,
        source: PuzzleSource,
        dayIndex: Int?
    ): CrosswordPuzzle {
        val height = grid.size
        val width = grid.first().length
        val clues = mutableListOf<Clue>()
        var number = 1

        fun isWhite(r: Int, c: Int): Boolean =
            r in 0 until height && c in 0 until width && grid[r][c] != '#'

        for (r in 0 until height) {
            for (c in 0 until width) {
                if (!isWhite(r, c)) continue
                val startsAcross = !isWhite(r, c - 1) && isWhite(r, c + 1)
                val startsDown = !isWhite(r - 1, c) && isWhite(r + 1, c)
                if (!startsAcross && !startsDown) continue

                if (startsAcross) {
                    val ans = buildString {
                        var cc = c
                        while (isWhite(r, cc)) {
                            append(grid[r][cc])
                            cc++
                        }
                    }
                    clues.add(
                        Clue(
                            number = number,
                            direction = Direction.ACROSS,
                            text = clueByWord[ans] ?: "Palabra de ${ans.length} letras",
                            answer = ans,
                            startRow = r,
                            startCol = c
                        )
                    )
                }

                if (startsDown) {
                    val ans = buildString {
                        var rr = r
                        while (isWhite(rr, c)) {
                            append(grid[rr][c])
                            rr++
                        }
                    }
                    clues.add(
                        Clue(
                            number = number,
                            direction = Direction.DOWN,
                            text = clueByWord[ans] ?: "Palabra de ${ans.length} letras",
                            answer = ans,
                            startRow = r,
                            startCol = c
                        )
                    )
                }
                number++
            }
        }

        return CrosswordPuzzle(
            id = id,
            title = title,
            subtitle = subtitle,
            author = "Generador Cruchigramma",
            difficulty = difficulty,
            width = width,
            height = height,
            grid = grid,
            clues = clues,
            source = source,
            dayIndex = dayIndex,
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    private fun templatesFor(difficulty: Difficulty): List<List<String>> {
        return when (difficulty) {
            Difficulty.MINI -> listOf(
                listOf(
                    "..#....",
                    ".......",
                    ".......",
                    ".#...#.",
                    ".......",
                    ".......",
                    "....#.."
                ),
                listOf(
                    "....#..",
                    ".......",
                    "...#...",
                    "#.....#",
                    "...#...",
                    ".......",
                    "..#...."
                ),
                listOf(
                    ".#...#.",
                    ".......",
                    ".......",
                    "...#...",
                    ".......",
                    ".......",
                    ".#...#."
                )
            )
            Difficulty.CLASICO -> listOf(
                listOf(
                    ".#.#.#.....",
                    ".....#.#...",
                    ".....#.....",
                    ".#...#.#...",
                    ".##...#....",
                    "#.#.#.#.#.#",
                    "....#...##.",
                    "...#.#...#.",
                    ".....#.....",
                    "...#.#.....",
                    ".....#.#.#."
                ),
                listOf(
                    ".#.#.#...#.",
                    ".....#.#...",
                    ".....#.....",
                    ".#...#.#...",
                    "......#....",
                    "#.#.#.#.#.#",
                    "....#......",
                    "...#.#...#.",
                    ".....#.....",
                    "...#.#.....",
                    ".#...#.#.#."
                ),
                listOf(
                    ".#.#.#.....",
                    "...#.#.#...",
                    ".....#.....",
                    ".#...#.#.#.",
                    "......#....",
                    "#.#.#.#.#.#",
                    "....#......",
                    ".#.#.#...#.",
                    ".....#.....",
                    "...#.#.#...",
                    ".....#.#.#."
                )
            )
            Difficulty.EXPERTO -> listOf(
                listOf(
                    "....#...#....",
                    "....#...#....",
                    "....#...#....",
                    ".###.....###.",
                    ".....#.#.....",
                    "#.##.....#..#",
                    "....#.#.#....",
                    "#..#.....##.#",
                    ".....#.#.....",
                    ".###.....###.",
                    "....#...#....",
                    "....#...#....",
                    "....#...#...."
                ),
                listOf(
                    "....#...#....",
                    "....#...#....",
                    "....#...#....",
                    ".###.....###.",
                    ".....#.#.....",
                    "#..#.....#...",
                    "....#.#.#....",
                    "...#.....#..#",
                    ".....#.#.....",
                    ".###.....###.",
                    "....#...#....",
                    "....#...#....",
                    "....#...#...."
                )
            )
        }
    }
}
