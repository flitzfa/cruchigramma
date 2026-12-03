package com.cruchigramma.app.games.wordle

import com.cruchigramma.app.games.common.LexiconData
import kotlin.random.Random

enum class LetterFeedback {
    EMPTY,
    TYPING,
    ABSENT,
    PRESENT,
    CORRECT
}

data class WordlePuzzle(
    val target: String,
    val validTargets: List<String>,
    val dictionarySet: Set<String>
)

object WordleEngine {

    const val WORD_LENGTH = 5
    const val MAX_ATTEMPTS = 6

    fun generate(lexicon: LexiconData, seed: Long): WordlePuzzle {
        val candidates = lexicon.wordsByLength[WORD_LENGTH].orEmpty()
        val pool = candidates.ifEmpty {
            listOf("CAMPO", "PLAYA", "NUBES", "LIBRO", "SOLAR", "VERDE", "MUNDO", "PIANO")
        }
        val rng = Random(seed)
        val target = pool[rng.nextInt(pool.size)]
        return WordlePuzzle(
            target = target,
            validTargets = pool,
            dictionarySet = lexicon.allWordSet + pool
        )
    }

    fun isAcceptedGuess(guess: String, puzzle: WordlePuzzle): Boolean {
        if (guess.length != WORD_LENGTH) return false
        if (guess in puzzle.dictionarySet) return true
        // Accept common Spanish plural/inflection forms derived from lexicon stems
        if (guess.endsWith('S') && guess.dropLast(1) in puzzle.dictionarySet) return true
        if (guess.endsWith("ES") && guess.dropLast(2) in puzzle.dictionarySet) return true
        if (guess.endsWith('A')) {
            val masc = guess.dropLast(1) + 'O'
            if (masc in puzzle.dictionarySet) return true
        }
        if (guess.endsWith('O')) {
            val fem = guess.dropLast(1) + 'A'
            if (fem in puzzle.dictionarySet) return true
        }
        return false
    }

    fun evaluateGuess(guess: String, target: String): List<LetterFeedback> {
        val len = target.length
        val result = Array(len) { LetterFeedback.ABSENT }
        val remainingCounts = IntArray(32)

        fun charBucket(c: Char): Int = if (c == 'Ñ') 26 else (c - 'A').coerceIn(0, 25)

        for (i in 0 until len) {
            if (i < guess.length && guess[i] == target[i]) {
                result[i] = LetterFeedback.CORRECT
            } else {
                val idx = charBucket(target[i])
                remainingCounts[idx]++
            }
        }

        for (i in 0 until len) {
            if (result[i] == LetterFeedback.CORRECT || i >= guess.length) continue
            val idx = charBucket(guess[i])
            if (remainingCounts[idx] > 0) {
                result[i] = LetterFeedback.PRESENT
                remainingCounts[idx]--
            }
        }
        return result.toList()
    }
}
