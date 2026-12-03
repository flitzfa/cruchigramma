package com.cruchigramma.app.games.combinadas

import com.cruchigramma.app.games.common.LexiconData
import kotlin.random.Random

data class CombinadasPuzzle(
    val columns: List<List<Char>>, // 5 columns, each 3 distinct letters
    val coreWords: Set<String>,    // 3 seed 5-letter words
    val validWords5: Set<String>,  // all valid 5-letter dictionary words
    val initialOffsets: List<Int>  // 0..2 per column
) {
    fun centerWord(offsets: List<Int>): String {
        return buildString(5) {
            for (c in 0 until 5) {
                append(columns[c][offsets[c]])
            }
        }
    }
}

object CombinadasEngine {

    fun generate(lexicon: LexiconData, seed: Long): CombinadasPuzzle {
        val rng = Random(seed)
        val pool5 = lexicon.wordsByLength[5].orEmpty()
        var chosenCore: List<String>? = null

        if (pool5.size >= 3) {
            val shuffled = pool5.shuffled(rng)
            val sampleCap = minOf(shuffled.size, 80)
            for (attempt in 0 until 150) {
                val w0 = shuffled[rng.nextInt(sampleCap)]
                val w1 = shuffled[rng.nextInt(sampleCap)]
                val w2 = shuffled[rng.nextInt(sampleCap)]
                if (w0 == w1 || w1 == w2 || w0 == w2) continue
                val distinctCols = (0 until 5).all { col ->
                    val a = w0[col]
                    val b = w1[col]
                    val c = w2[col]
                    a != b && b != c && a != c
                }
                if (distinctCols) {
                    chosenCore = listOf(w0, w1, w2)
                    break
                }
            }
        }

        val core = chosenCore ?: listOf("CASAS", "PIANO", "METRO")
        val columns = List(5) { col ->
            listOf(core[0][col], core[1][col], core[2][col]).shuffled(rng)
        }
        val coreSet = core.toSet()
        val valid5 = (pool5.toSet() + coreSet + (lexicon.allWordSet.filter { it.length == 5 }))

        var initialOffsets = List(5) { rng.nextInt(3) }
        for (i in 0 until 15) {
            val candidate = List(5) { rng.nextInt(3) }
            val center = buildString { for (c in 0 until 5) append(columns[c][candidate[c]]) }
            if (center !in valid5) {
                initialOffsets = candidate
                break
            }
        }

        return CombinadasPuzzle(
            columns = columns,
            coreWords = coreSet,
            validWords5 = valid5,
            initialOffsets = initialOffsets
        )
    }
}
