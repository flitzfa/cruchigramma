package com.cruchigramma.app.games.common

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.arcadeStatsDataStore by preferencesDataStore(name = "cruchigramma_arcade_stats")

@Serializable
data class GameRecord(
    val solvedCount: Int = 0,
    val dailySolvedDates: Set<String> = emptySet(),
    val bestTimeSeconds: Long? = null,
    val bestScore: Int? = null
)

@Serializable
data class ArcadeStatsSnapshot(
    val records: Map<String, GameRecord> = emptyMap()
) {
    fun recordFor(gameId: MiniGameId): GameRecord = records[gameId.id] ?: GameRecord()

    fun isDailySolved(gameId: MiniGameId, dateIso: String): Boolean {
        return records[gameId.id]?.dailySolvedDates?.contains(dateIso) == true
    }

    val totalSolved: Int
        get() = records.values.sumOf { it.solvedCount }

    fun dailySolvedCount(dateIso: String): Int {
        return records.values.count { dateIso in it.dailySolvedDates }
    }
}

class ArcadeProgressStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SNAPSHOT = stringPreferencesKey("arcade_stats_json")
    }

    val statsFlow: Flow<ArcadeStatsSnapshot> = context.arcadeStatsDataStore.data.map { prefs ->
        val raw = prefs[Keys.SNAPSHOT] ?: return@map ArcadeStatsSnapshot()
        runCatching { json.decodeFromString<ArcadeStatsSnapshot>(raw) }
            .getOrDefault(ArcadeStatsSnapshot())
    }

    suspend fun recordWin(
        gameId: MiniGameId,
        isDaily: Boolean,
        dateIso: String,
        elapsedSeconds: Long,
        score: Int? = null
    ) {
        context.arcadeStatsDataStore.edit { prefs ->
            val current = prefs[Keys.SNAPSHOT]?.let { raw ->
                runCatching { json.decodeFromString<ArcadeStatsSnapshot>(raw) }.getOrNull()
            } ?: ArcadeStatsSnapshot()

            val prev = current.records[gameId.id] ?: GameRecord()
            val updatedDates = if (isDaily) prev.dailySolvedDates + dateIso else prev.dailySolvedDates
            val updatedBestTime = when {
                elapsedSeconds <= 0L -> prev.bestTimeSeconds
                prev.bestTimeSeconds == null -> elapsedSeconds
                else -> minOf(prev.bestTimeSeconds, elapsedSeconds)
            }
            val updatedBestScore = when {
                score == null -> prev.bestScore
                prev.bestScore == null -> score
                else -> maxOf(prev.bestScore, score)
            }

            val updatedRecord = prev.copy(
                solvedCount = prev.solvedCount + 1,
                dailySolvedDates = updatedDates,
                bestTimeSeconds = updatedBestTime,
                bestScore = updatedBestScore
            )
            val next = current.copy(records = current.records + (gameId.id to updatedRecord))
            prefs[Keys.SNAPSHOT] = json.encodeToString(next)
        }
    }

    suspend fun clearAll() {
        context.arcadeStatsDataStore.edit { prefs ->
            prefs.remove(Keys.SNAPSHOT)
        }
    }
}
