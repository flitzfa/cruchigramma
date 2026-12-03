package com.cruchigramma.app.games.telar

import com.cruchigramma.app.games.common.LexiconData
import com.cruchigramma.app.model.Difficulty
import kotlin.random.Random

data class TelarFragmentSlot(
    val id: Int,
    val row: Int,
    val startCol: Int,
    val text: String,
    val prePlaced: Boolean
)

data class TelarPuzzle(
    val size: Int,
    val solutionGrid: List<String>,
    val slots: List<TelarFragmentSlot>,
    val trayFragments: List<TelarFragmentSlot>
) {
    fun isBlock(row: Int, col: Int): Boolean = solutionGrid[row][col] == '#'
}

object TelarEngine {

    fun generate(lexicon: LexiconData, seed: Long): TelarPuzzle {
        val rng = Random(seed)
        val generated = lexicon.crosswordGenerator.generate(
            difficulty = Difficulty.MINI,
            seed = seed
        )
        val size = generated.width
        val grid = generated.grid
        val slots = mutableListOf<TelarFragmentSlot>()
        var nextId = 0

        for (r in 0 until generated.height) {
            var c = 0
            while (c < size) {
                if (grid[r][c] == '#') {
                    c++
                    continue
                }
                val start = c
                while (c < size && grid[r][c] != '#') c++
                val word = grid[r].substring(start, c)
                if (word.length == 1) {
                    slots.add(
                        TelarFragmentSlot(
                            id = nextId++,
                            row = r,
                            startCol = start,
                            text = word,
                            prePlaced = true
                        )
                    )
                } else if (word.length >= 2) {
                    val chunks = splitIntoFragments(word, rng)
                    var curCol = start
                    for (chunk in chunks) {
                        slots.add(
                            TelarFragmentSlot(
                                id = nextId++,
                                row = r,
                                startCol = curCol,
                                text = chunk,
                                prePlaced = false
                            )
                        )
                        curCol += chunk.length
                    }
                }
            }
        }

        // Pre-place 2 anchor fragments on distinct rows so the player starts with context
        val anchorCount = minOf(2, maxOf(1, slots.size / 6))
        val anchorIds = slots.shuffled(rng).distinctBy { it.row }.take(anchorCount).map { it.id }.toSet()
        val resolvedSlots = slots.map { slot ->
            slot.copy(prePlaced = slot.id in anchorIds)
        }
        val tray = resolvedSlots.filterNot { it.prePlaced }.shuffled(rng)

        return TelarPuzzle(
            size = size,
            solutionGrid = grid,
            slots = resolvedSlots,
            trayFragments = tray
        )
    }

    private fun splitIntoFragments(word: String, rng: Random): List<String> {
        val result = mutableListOf<String>()
        var i = 0
        while (i < word.length) {
            val rem = word.length - i
            val take = when {
                rem <= 3 -> rem
                rem == 4 -> 2
                rem == 5 -> if (rng.nextBoolean()) 3 else 2
                else -> if (rng.nextBoolean()) 3 else 2
            }
            result.add(word.substring(i, i + take))
            i += take
        }
        return result
    }
}
