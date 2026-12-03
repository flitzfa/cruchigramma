package com.cruchigramma.app.games.common

import com.cruchigramma.app.data.local.AssetPuzzleLoader
import com.cruchigramma.app.engine.CrosswordGenerator
import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.model.LexiconEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class LexiconData(
    val entries: List<LexiconEntry>,
    val allWords: List<String>,
    val allWordSet: Set<String>,
    val wordsByLength: Map<Int, List<String>>,
    val words4Plus: List<String>,
    val pangramCandidates: List<String>,
    val clueByWord: Map<String, String>
) {
    val crosswordGenerator: CrosswordGenerator by lazy {
        CrosswordGenerator(entries)
    }

    companion object {
        fun fromEntries(rawEntries: List<LexiconEntry>): LexiconData {
            val seen = LinkedHashMap<String, LexiconEntry>(rawEntries.size)
            for (raw in rawEntries) {
                val norm = SpanishNormalizer.normalizeWord(raw.word)
                if (norm.length in 2..13 && !seen.containsKey(norm)) {
                    seen[norm] = raw.copy(word = norm)
                }
            }
            val entries = seen.values.toList()
            val allWords = entries.map { it.word }
            val words4Plus = allWords.filter { it.length >= 4 }
            val pangramCandidates = words4Plus.filter { it.toSet().size == 7 }
            val wordsByLength = allWords.groupBy { it.length }
            val clueByWord = entries.associate { it.word to it.clue }

            return LexiconData(
                entries = entries,
                allWords = allWords,
                allWordSet = allWords.toHashSet(),
                wordsByLength = wordsByLength,
                words4Plus = words4Plus,
                pangramCandidates = pangramCandidates,
                clueByWord = clueByWord
            )
        }
    }
}

class WordBankProvider(
    private val assetLoader: AssetPuzzleLoader
) {
    private val mutex = Mutex()

    @Volatile
    private var cached: LexiconData? = null

    suspend fun getLexiconData(): LexiconData {
        cached?.let { return it }
        return mutex.withLock {
            cached?.let { return it }
            withContext(Dispatchers.Default) {
                val raw = assetLoader.loadLexicon()
                LexiconData.fromEntries(raw).also { cached = it }
            }
        }
    }
}
