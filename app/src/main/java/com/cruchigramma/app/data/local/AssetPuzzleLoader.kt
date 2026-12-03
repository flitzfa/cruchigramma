package com.cruchigramma.app.data.local

import android.content.Context
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.LexiconEntry
import kotlinx.serialization.json.Json

class AssetPuzzleLoader(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedLexicon: List<LexiconEntry>? = null

    fun loadCatalog(): List<CrosswordPuzzle> {
        val raw = context.assets.open("puzzles/catalog.json").bufferedReader().use { it.readText() }
        return json.decodeFromString<List<CrosswordPuzzle>>(raw)
    }

    fun loadLexicon(): List<LexiconEntry> {
        cachedLexicon?.let { return it }
        val raw = context.assets.open("lexicon/es_ar_lexicon.json").bufferedReader().use { it.readText() }
        val parsed = json.decodeFromString<List<LexiconEntry>>(raw)
        cachedLexicon = parsed
        return parsed
    }
}
