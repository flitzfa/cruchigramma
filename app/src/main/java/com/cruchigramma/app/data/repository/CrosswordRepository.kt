package com.cruchigramma.app.data.repository

import android.content.ContentResolver
import android.net.Uri
import com.cruchigramma.app.data.local.AssetPuzzleLoader
import com.cruchigramma.app.data.local.ProgressDao
import com.cruchigramma.app.data.local.PuzzleDao
import com.cruchigramma.app.data.local.PuzzleEntity
import com.cruchigramma.app.data.local.PuzzleProgressEntity
import com.cruchigramma.app.data.local.PuzzleWithProgressTuple
import com.cruchigramma.app.engine.CrosswordGenerator
import com.cruchigramma.app.engine.DailyPuzzleResolver
import com.cruchigramma.app.engine.IpuzParser
import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.DifficultyStats
import com.cruchigramma.app.model.PlayerStats
import com.cruchigramma.app.model.PuzzleProgressState
import com.cruchigramma.app.model.PuzzleSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate

data class PuzzleWithProgress(
    val puzzle: CrosswordPuzzle,
    val progress: PuzzleProgressState?
)

class CrosswordRepository(
    private val puzzleDao: PuzzleDao,
    private val progressDao: ProgressDao,
    private val assetLoader: AssetPuzzleLoader
) {
    private val json = Json { ignoreUnknownKeys = true }
    private val seedMutex = Mutex()
    private val generatorMutex = Mutex()

    @Volatile
    private var catalogSynced = false

    @Volatile
    private var cachedGenerator: CrosswordGenerator? = null

    suspend fun ensureSeeded() {
        if (catalogSynced) return
        seedMutex.withLock {
            if (catalogSynced) return@withLock
            withContext(Dispatchers.IO) {
                val catalog = assetLoader.loadCatalog()
                puzzleDao.insertAllIgnore(catalog.map { it.toEntity() })
                for (puzzle in catalog) {
                    puzzleDao.updateMetadata(
                        id = puzzle.id,
                        title = puzzle.title,
                        subtitle = puzzle.subtitle,
                        author = puzzle.author
                    )
                }
                catalogSynced = true
            }
        }
    }

    private suspend fun getGenerator(): CrosswordGenerator {
        cachedGenerator?.let { return it }
        return generatorMutex.withLock {
            cachedGenerator?.let { return it }
            withContext(Dispatchers.Default) {
                val lexicon = assetLoader.loadLexicon()
                CrosswordGenerator(lexicon).also { cachedGenerator = it }
            }
        }
    }

    suspend fun prewarmGenerator() {
        getGenerator()
    }

    fun observeAllPuzzles(): Flow<List<PuzzleWithProgress>> {
        return puzzleDao.observeAllWithProgress().map { rows ->
            rows.map { it.toDomain() }
        }
    }

    fun observePuzzleWithProgress(puzzleId: String): Flow<PuzzleWithProgress?> {
        return puzzleDao.observeByIdWithProgress(puzzleId).map { it?.toDomain() }
    }

    suspend fun getPuzzleWithProgress(puzzleId: String): PuzzleWithProgress? {
        return withContext(Dispatchers.IO) {
            puzzleDao.getByIdWithProgress(puzzleId)?.toDomain()
        }
    }

    suspend fun getOrCreateDailyPuzzle(
        date: LocalDate,
        difficulty: Difficulty
    ): CrosswordPuzzle {
        ensureSeeded()
        val curatedEntities = withContext(Dispatchers.IO) { puzzleDao.getCuratedPuzzles() }
        val curatedByDiff = curatedEntities.map { it.toPuzzle() }.groupBy { it.difficulty }
        val resolver = DailyPuzzleResolver(curatedByDiff) { getGenerator() }
        val resolved = withContext(Dispatchers.Default) {
            resolver.resolveForDate(date, difficulty)
        }
        withContext(Dispatchers.IO) {
            val existing = puzzleDao.getByIdWithProgress(resolved.id)
            if (existing == null) {
                puzzleDao.upsert(resolved.toEntity())
            }
            // Stamp dailyDateIso onto progress record if already exists or leave for first move
            if (existing?.progress != null && existing.progress.dailyDateIso == null) {
                progressDao.upsert(existing.progress.copy(dailyDateIso = date.toString()))
            }
        }
        return resolved
    }

    suspend fun generateInfinitePuzzle(difficulty: Difficulty): CrosswordPuzzle {
        val generator = getGenerator()
        val seed = System.currentTimeMillis() xor (difficulty.ordinal * 0x9E3779B9L)
        val countExisting = withContext(Dispatchers.IO) {
            puzzleDao.countGenerated()
        } + 1
        val puzzle = withContext(Dispatchers.Default) {
            generator.generate(
                difficulty = difficulty,
                seed = seed,
                titleOverride = "${difficulty.displayName} #$countExisting",
                subtitleOverride = "Modo Infinito • ${difficulty.dimensionLabel}",
                source = PuzzleSource.GENERATED
            )
        }
        withContext(Dispatchers.IO) {
            puzzleDao.upsert(puzzle.toEntity())
        }
        return puzzle
    }

    suspend fun exportIpuzToUri(
        contentResolver: ContentResolver,
        uri: Uri,
        puzzle: CrosswordPuzzle
    ): Result<Unit> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val ipuzContent = withContext(Dispatchers.Default) {
                    IpuzParser.toIpuzJson(puzzle)
                }
                contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                    writer.write(ipuzContent)
                } ?: error("No se pudo escribir en el archivo seleccionado.")
            }
        }
    }

    suspend fun importIpuzFromUri(contentResolver: ContentResolver, uri: Uri): Result<CrosswordPuzzle> {
        return withContext(Dispatchers.IO) {
            runCatching {
                val rawText = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("No se pudo abrir el archivo seleccionado.")
                val puzzle = IpuzParser.parse(rawText).getOrThrow()
                puzzleDao.upsert(puzzle.toEntity())
                puzzle
            }
        }
    }

    suspend fun saveProgress(state: PuzzleProgressState) {
        withContext(Dispatchers.IO) {
            progressDao.upsert(state.toEntity())
        }
    }

    suspend fun resetPuzzleProgress(puzzleId: String) {
        withContext(Dispatchers.IO) {
            progressDao.deleteForPuzzle(puzzleId)
        }
    }

    suspend fun clearAllStatsAndProgress() {
        withContext(Dispatchers.IO) {
            progressDao.deleteAll()
        }
    }

    fun observeStats(): Flow<PlayerStats> {
        return combine(
            puzzleDao.observeAllWithProgress(),
            progressDao.observeAll()
        ) { tuples, _ ->
            computeStats(tuples.map { it.toDomain() })
        }
    }

    private fun computeStats(items: List<PuzzleWithProgress>): PlayerStats {
        val completed = items.filter { it.progress?.isCompleted == true }
        val totalSolved = completed.size
        val totalClean = completed.count { it.progress?.isCleanSolve == true }

        val perDiff = Difficulty.entries.map { diff ->
            val ofDiff = completed.filter { it.puzzle.difficulty == diff }
            val times = ofDiff.mapNotNull { it.progress?.elapsedSeconds }.filter { it > 0 }
            DifficultyStats(
                difficulty = diff,
                solvedCount = ofDiff.size,
                cleanSolvedCount = ofDiff.count { it.progress?.isCleanSolve == true },
                bestTimeSeconds = times.minOrNull(),
                averageTimeSeconds = if (times.isEmpty()) null else times.sum() / times.size
            )
        }

        // Compute consecutive daily streak from completed dailyDateIso or completion dates
        val completedDates = completed
            .mapNotNull { item ->
                val iso = item.progress?.dailyDateIso
                if (!iso.isNullOrBlank()) {
                    runCatching { LocalDate.parse(iso) }.getOrNull()
                } else {
                    item.progress?.completedAtEpochMs?.let { ms ->
                        java.time.Instant.ofEpochMilli(ms)
                            .atZone(java.time.ZoneId.systemDefault())
                            .toLocalDate()
                    }
                }
            }
            .toSortedSet()

        val (currentStreak, bestStreak) = calculateStreaks(completedDates)

        return PlayerStats(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalSolved = totalSolved,
            totalCleanSolves = totalClean,
            perDifficulty = perDiff
        )
    }

    private fun calculateStreaks(dates: Set<LocalDate>): Pair<Int, Int> {
        if (dates.isEmpty()) return 0 to 0
        val sorted = dates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }

        val today = LocalDate.now()
        val anchor = when {
            today in dates -> today
            today.minusDays(1) in dates -> today.minusDays(1)
            else -> return 0 to best
        }

        var current = 0
        var cursor = anchor
        while (cursor in dates) {
            current++
            cursor = cursor.minusDays(1)
        }
        return current to maxOf(best, current)
    }

    private fun CrosswordPuzzle.toEntity(): PuzzleEntity {
        return PuzzleEntity(
            id = id,
            title = title,
            subtitle = subtitle,
            author = author,
            difficulty = difficulty.name,
            width = width,
            height = height,
            gridJson = json.encodeToString(grid),
            cluesJson = json.encodeToString(clues),
            source = source.name,
            dayIndex = dayIndex,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun PuzzleEntity.toPuzzle(): CrosswordPuzzle {
        return CrosswordPuzzle(
            id = id,
            title = title,
            subtitle = subtitle,
            author = author,
            difficulty = Difficulty.valueOf(difficulty),
            width = width,
            height = height,
            grid = json.decodeFromString<List<String>>(gridJson),
            clues = json.decodeFromString<List<Clue>>(cluesJson),
            source = runCatching { PuzzleSource.valueOf(source) }.getOrDefault(PuzzleSource.CURATED),
            dayIndex = dayIndex,
            createdAtEpochMs = createdAtEpochMs
        )
    }

    private fun PuzzleProgressState.toEntity(): PuzzleProgressEntity {
        return PuzzleProgressEntity(
            puzzleId = puzzleId,
            cellsJson = json.encodeToString(cells),
            elapsedSeconds = elapsedSeconds,
            isCompleted = isCompleted,
            usedReveal = usedReveal,
            usedAutoCheck = usedAutoCheck,
            usedCheckCount = usedCheckCount,
            completedAtEpochMs = completedAtEpochMs,
            lastPlayedAtEpochMs = lastPlayedAtEpochMs,
            dailyDateIso = dailyDateIso
        )
    }

    private fun PuzzleProgressEntity.toDomain(): PuzzleProgressState {
        return PuzzleProgressState(
            puzzleId = puzzleId,
            cells = json.decodeFromString<Map<String, CellUserState>>(cellsJson),
            elapsedSeconds = elapsedSeconds,
            isCompleted = isCompleted,
            usedReveal = usedReveal,
            usedAutoCheck = usedAutoCheck,
            usedCheckCount = usedCheckCount,
            completedAtEpochMs = completedAtEpochMs,
            lastPlayedAtEpochMs = lastPlayedAtEpochMs,
            dailyDateIso = dailyDateIso
        )
    }

    private fun PuzzleWithProgressTuple.toDomain(): PuzzleWithProgress {
        return PuzzleWithProgress(
            puzzle = puzzle.toPuzzle(),
            progress = progress?.toDomain()
        )
    }
}
