package com.cruchigramma.app.games.criptograma

import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.games.common.CryptoQuote
import com.cruchigramma.app.games.common.CuratedBanks
import kotlin.random.Random

data class CriptogramaCell(
    val index: Int,
    val displayChar: Char,
    val solutionLetter: Char?, // null for space
    val cipherNumber: Int?     // null for space
)

data class CriptogramaPuzzle(
    val quote: CryptoQuote,
    val cells: List<CriptogramaCell>,
    val preRevealed: Set<Int>,
    val letterByCipher: Map<Int, Char>
)

object CriptogramaEngine {

    fun generate(seed: Long): CriptogramaPuzzle {
        val rng = Random(seed)
        val quotes = CuratedBanks.CRYPTO_QUOTES
        val quote = quotes[rng.nextInt(quotes.size)]
        val normalizedText = quote.text.uppercase()

        val uniqueLetters = normalizedText.mapNotNull { SpanishNormalizer.normalizeChar(it) }.distinct()
        val numbers = (1..27).toList().shuffled(rng)
        val cipherForLetter = uniqueLetters.mapIndexed { idx, ch -> ch to numbers[idx] }.toMap()
        val letterForCipher = cipherForLetter.entries.associate { (ch, num) -> num to ch }

        val cells = normalizedText.mapIndexed { idx, ch ->
            val norm = SpanishNormalizer.normalizeChar(ch)
            CriptogramaCell(
                index = idx,
                displayChar = norm ?: ' ',
                solutionLetter = norm,
                cipherNumber = norm?.let { cipherForLetter[it] }
            )
        }

        val hintNumbers = cipherForLetter.values.shuffled(rng).take(2).toSet()

        return CriptogramaPuzzle(
            quote = quote,
            cells = cells,
            preRevealed = hintNumbers,
            letterByCipher = letterForCipher
        )
    }
}
