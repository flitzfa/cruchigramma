package com.cruchigramma.app.games.nexos

import com.cruchigramma.app.games.common.CuratedBanks
import com.cruchigramma.app.games.common.NexosCategory
import kotlin.random.Random

enum class NexosEvalResult {
    SOLVED,
    ONE_AWAY,
    MISS
}

data class NexosPuzzle(
    val categories: List<NexosCategory>, // 4 tiers: 0..3
    val initialWords: List<String>       // 16 shuffled words
) {
    fun evaluateSelection(selected: Set<String>): Pair<NexosEvalResult, NexosCategory?> {
        if (selected.size != 4) return NexosEvalResult.MISS to null
        for (cat in categories) {
            val overlap = selected.count { it in cat.words }
            if (overlap == 4) return NexosEvalResult.SOLVED to cat
            if (overlap == 3) return NexosEvalResult.ONE_AWAY to null
        }
        return NexosEvalResult.MISS to null
    }
}

object NexosEngine {

    const val MAX_LIVES = 4

    fun generate(seed: Long): NexosPuzzle {
        val rng = Random(seed)
        val byTier = CuratedBanks.NEXOS_CATEGORIES.groupBy { it.tier }
        val chosen = mutableListOf<NexosCategory>()
        val usedWords = HashSet<String>()

        for (tier in 0..3) {
            val pool = byTier[tier].orEmpty().shuffled(rng)
            val pick = pool.first { cat -> cat.words.none { it in usedWords } }
            chosen.add(pick)
            usedWords.addAll(pick.words)
        }

        return NexosPuzzle(
            categories = chosen,
            initialWords = chosen.flatMap { it.words }.shuffled(rng)
        )
    }
}
