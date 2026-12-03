package com.cruchigramma.app

import com.cruchigramma.app.engine.CrosswordGenerator
import com.cruchigramma.app.engine.DailyPuzzleResolver
import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.LexiconEntry
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class CrosswordGeneratorTest {

    private fun loadRealLexicon(): List<LexiconEntry> {
        val candidates = listOf(
            File("src/main/assets/lexicon/es_ar_lexicon.json"),
            File("app/src/main/assets/lexicon/es_ar_lexicon.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("es_ar_lexicon.json not found for unit tests")
        return Json { ignoreUnknownKeys = true }.decodeFromString(file.readText(Charsets.UTF_8))
    }

    @Test
    fun `generates valid MINI CLASICO and EXPERTO puzzles fast across multiple seeds`() {
        val lexicon = loadRealLexicon()
        val generator = CrosswordGenerator(lexicon)

        for (diff in Difficulty.entries) {
            for (seedOffset in 0 until 5) {
                val seed = 9001L + diff.ordinal * 100L + seedOffset * 37L
                val startMs = System.currentTimeMillis()
                val puzzle = generator.generate(difficulty = diff, seed = seed)
                val elapsed = System.currentTimeMillis() - startMs

                assertEquals(diff.gridSize, puzzle.width)
                assertEquals(diff.gridSize, puzzle.height)
                assertTrue("Expected clues for $diff seed $seed", puzzle.clues.isNotEmpty())
                assertTrue("Expected substantial white cells for $diff ($seed)", puzzle.totalWhiteCells > 10)
                assertTrue(
                    "Generation for $diff (seed $seed) took too long (${elapsed}ms)",
                    elapsed < 950L
                )

                val answersSeen = HashSet<String>()
                for (clue in puzzle.clues) {
                    assertTrue("Duplicate word ${clue.answer} in $diff", answersSeen.add(clue.answer))
                    assertTrue("Clue missing text", clue.text.isNotBlank())
                    for (i in clue.answer.indices) {
                        val rr = if (clue.direction.name == "ACROSS") clue.startRow else clue.startRow + i
                        val cc = if (clue.direction.name == "ACROSS") clue.startCol + i else clue.startCol
                        val ch = puzzle.grid[rr][cc]
                        assertEquals(clue.answer[i], ch)
                        assertTrue(SpanishNormalizer.isValidLetter(ch))
                    }
                }
            }
        }
    }

    @Test
    fun `daily resolver is deterministic for any past or future date`() = runTest {
        val lexicon = loadRealLexicon()
        val generator = CrosswordGenerator(lexicon)
        val resolver = DailyPuzzleResolver(emptyMap(), generator)

        val date = LocalDate.of(2028, 5, 25)
        val p1 = resolver.resolveForDate(date, Difficulty.MINI)
        val p2 = resolver.resolveForDate(date, Difficulty.MINI)

        assertEquals(p1.id, p2.id)
        assertEquals(p1.grid, p2.grid)
        assertEquals(p1.clues.size, p2.clues.size)
    }
}
