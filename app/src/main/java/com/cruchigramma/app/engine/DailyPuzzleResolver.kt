package com.cruchigramma.app.engine

import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.PuzzleSource
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

class DailyPuzzleResolver(
    private val curatedByDifficulty: Map<Difficulty, List<CrosswordPuzzle>>,
    private val generatorProvider: suspend () -> CrosswordGenerator
) {
    constructor(
        curatedByDifficulty: Map<Difficulty, List<CrosswordPuzzle>>,
        generator: CrosswordGenerator
    ) : this(curatedByDifficulty, { generator })

    companion object {
        val EPOCH_DATE: LocalDate = LocalDate.of(2026, 11, 20)
        private val SPANISH_AR_LOCALE = Locale.Builder().setLanguage("es").setRegion("AR").build()
        private val TITLE_DATE_FORMAT = DateTimeFormatter.ofPattern("d 'de' MMMM", SPANISH_AR_LOCALE)
    }

    suspend fun resolveForDate(date: LocalDate, difficulty: Difficulty): CrosswordPuzzle {
        val rawOffset = ChronoUnit.DAYS.between(EPOCH_DATE, date)
        val positiveIndex = if (rawOffset >= 0) rawOffset.toInt() else (-rawOffset).toInt()
        val curatedList = curatedByDifficulty[difficulty].orEmpty()

        if (rawOffset >= 0 && positiveIndex < curatedList.size) {
            return curatedList[positiveIndex]
        }

        val dailyId = "daily_${date}_${difficulty.name.lowercase()}"
        val seed = date.toEpochDay() * 31L + (difficulty.ordinal + 1) * 9973L
        val formattedDate = date.format(TITLE_DATE_FORMAT)

        return generatorProvider().generate(
            difficulty = difficulty,
            seed = seed,
            idOverride = dailyId,
            titleOverride = "${difficulty.displayName} del $formattedDate",
            subtitleOverride = "Crucigrama diario • ${difficulty.dimensionLabel}",
            source = PuzzleSource.CURATED,
            dayIndex = positiveIndex
        )
    }
}
