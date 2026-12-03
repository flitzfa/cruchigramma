package com.cruchigramma.app.games.mentemaestra

import kotlin.random.Random

data class MastermindEval(
    val exact: Int,
    val misplaced: Int
)

data class MenteMaestraPuzzle(
    val secret: List<Int>, // 4 digits in 1..6
    val allowDuplicates: Boolean
)

object MenteMaestraEngine {

    const val CODE_LENGTH = 4
    const val MAX_ATTEMPTS = 8
    const val MAX_DIGIT = 6

    fun generate(seed: Long, allowDuplicates: Boolean = false): MenteMaestraPuzzle {
        val rng = Random(seed)
        val secret = if (allowDuplicates) {
            List(CODE_LENGTH) { rng.nextInt(1, MAX_DIGIT + 1) }
        } else {
            (1..MAX_DIGIT).toList().shuffled(rng).take(CODE_LENGTH)
        }
        return MenteMaestraPuzzle(secret = secret, allowDuplicates = allowDuplicates)
    }

    fun evaluate(guess: List<Int>, secret: List<Int>): MastermindEval {
        var exact = 0
        val remSecret = IntArray(MAX_DIGIT + 1)
        val remGuess = IntArray(MAX_DIGIT + 1)

        for (i in 0 until CODE_LENGTH) {
            if (guess[i] == secret[i]) {
                exact++
            } else {
                remSecret[secret[i]]++
                remGuess[guess[i]]++
            }
        }

        var misplaced = 0
        for (d in 1..MAX_DIGIT) {
            misplaced += minOf(remSecret[d], remGuess[d])
        }
        return MastermindEval(exact = exact, misplaced = misplaced)
    }
}
