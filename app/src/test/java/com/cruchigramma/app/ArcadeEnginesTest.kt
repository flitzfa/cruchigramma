package com.cruchigramma.app

import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.games.circuitos.CircuitosEngine
import com.cruchigramma.app.games.combinadas.CombinadasEngine
import com.cruchigramma.app.games.common.CuratedBanks
import com.cruchigramma.app.games.common.LexiconData
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.criptograma.CriptogramaEngine
import com.cruchigramma.app.games.cuadramente.CuadramenteEngine
import com.cruchigramma.app.games.entreletras.EntreLetrasEngine
import com.cruchigramma.app.games.mentemaestra.MastermindEval
import com.cruchigramma.app.games.mentemaestra.MenteMaestraEngine
import com.cruchigramma.app.games.nexos.NexosEngine
import com.cruchigramma.app.games.nexos.NexosEvalResult
import com.cruchigramma.app.games.nuncacuatro.NuncaCuatroEngine
import com.cruchigramma.app.games.panal.PanalEngine
import com.cruchigramma.app.games.panal.PanalRank
import com.cruchigramma.app.games.sopa.SopaEngine
import com.cruchigramma.app.games.sudoku.SudokuDifficulty
import com.cruchigramma.app.games.sudoku.SudokuEngine
import com.cruchigramma.app.games.telar.TelarEngine
import com.cruchigramma.app.games.wordle.LetterFeedback
import com.cruchigramma.app.games.wordle.WordleEngine
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.LexiconEntry
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class ArcadeEnginesTest {

    private val json = Json { ignoreUnknownKeys = true }

    private val realLexiconData: LexiconData by lazy {
        val candidates = listOf(
            File("src/main/assets/lexicon/es_ar_lexicon.json"),
            File("app/src/main/assets/lexicon/es_ar_lexicon.json")
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("es_ar_lexicon.json not found for unit tests")
        val entries: List<LexiconEntry> = json.decodeFromString(file.readText(Charsets.UTF_8))
        LexiconData.fromEntries(entries)
    }

    @Test
    fun `catalog has all 14 games and unique daily seeds per game and date`() {
        assertEquals(14, MiniGameId.entries.size)
        val today = LocalDate.of(2026, 12, 3)
        val tomorrow = today.plusDays(1)
        val todaySeeds = MiniGameId.entries.map { dailySeedFor(it, today) }.toSet()
        val tomorrowSeeds = MiniGameId.entries.map { dailySeedFor(it, tomorrow) }.toSet()
        assertEquals(14, todaySeeds.size)
        assertTrue((todaySeeds intersect tomorrowSeeds).isEmpty())
        assertNotEquals(infiniteSeed(), infiniteSeed())
    }

    @Test
    fun `curated banks pass strict integrity invariants`() {
        assertTrue(CuratedBanks.CRYPTO_QUOTES.size >= 50)
        for (q in CuratedBanks.CRYPTO_QUOTES) {
            assertTrue(q.author.isNotBlank())
            val letters = SpanishNormalizer.normalizeWord(q.text)
            assertTrue("Quote too short: ${q.text}", letters.length >= 12)
        }

        // Nexos: 60 unique categories, 15 per tier 0..3, zero duplicate words across all 60
        assertEquals(60, CuratedBanks.NEXOS_CATEGORIES.size)
        val allNexosWords = HashSet<String>()
        for (tier in 0..3) {
            val cats = CuratedBanks.NEXOS_CATEGORIES.filter { it.tier == tier }
            assertEquals("Expected 15 categories in tier $tier", 15, cats.size)
            for (c in cats) {
                assertEquals(4, c.words.size)
                assertEquals(4, c.words.toSet().size)
                for (w in c.words) {
                    assertTrue("Duplicate Nexos word: $w", allNexosWords.add(w))
                }
            }
        }

        // Entre Letras: 24 themes, exact 8 + 20 + 20 = 48 letters
        assertEquals(24, CuratedBanks.ENTRE_LETRAS_THEMES.size)
        for (t in CuratedBanks.ENTRE_LETRAS_THEMES) {
            val eje = SpanishNormalizer.normalizeWord(t.temaEje)
            val left = t.leftWords.map { SpanishNormalizer.normalizeWord(it) }
            val right = t.rightWords.map { SpanishNormalizer.normalizeWord(it) }
            assertEquals("Tema eje length failed for ${t.themeName}", 8, eje.length)
            assertEquals("Left sum failed for ${t.themeName}", 20, left.sumOf { it.length })
            assertEquals("Right sum failed for ${t.themeName}", 20, right.sumOf { it.length })
            assertTrue((left + right).all { it.length >= 3 })
        }
    }

    @Test
    fun `wordle handles determinism and duplicate letter scoring accurately`() {
        val p1 = WordleEngine.generate(realLexiconData, 1001L)
        val p2 = WordleEngine.generate(realLexiconData, 1001L)
        assertEquals(p1.target, p2.target)
        assertEquals(5, p1.target.length)

        // Duplicate-letter test: target CASTO has one 'A', guess SAUNA has two 'A's -> only exact pos 1 lights up, second A is ABSENT
        val fb = WordleEngine.evaluateGuess("SAUNA", "CASTO")
        assertEquals(
            listOf(
                LetterFeedback.PRESENT,
                LetterFeedback.CORRECT,
                LetterFeedback.ABSENT,
                LetterFeedback.ABSENT,
                LetterFeedback.ABSENT
            ),
            fb
        )
        // Double 'A' present when target CASAS also contains two 'A's
        assertEquals(
            listOf(
                LetterFeedback.PRESENT,
                LetterFeedback.CORRECT,
                LetterFeedback.ABSENT,
                LetterFeedback.ABSENT,
                LetterFeedback.PRESENT
            ),
            WordleEngine.evaluateGuess("SAUNA", "CASAS")
        )
        assertEquals(List(5) { LetterFeedback.CORRECT }, WordleEngine.evaluateGuess("CASAS", "CASAS"))
    }

    @Test
    fun `panal generates rich valid word hives with pangrams`() {
        for (seed in listOf(11L, 22L, 33L, 44L, 55L)) {
            val p = PanalEngine.generate(realLexiconData, seed)
            val hiveSet = (p.outerLetters + p.center).toSet()
            assertEquals(7, hiveSet.size)
            assertEquals(6, p.outerLetters.size)
            assertTrue("Expected >=10 valid words for seed $seed", p.validWords.size >= 10)
            for (w in p.validWords) {
                assertTrue(w.length >= 4)
                assertTrue(p.center in w)
                assertTrue(w.all { it in hiveSet })
            }
            assertEquals(PanalRank.EXPERTO, PanalRank.forScore(p.maxScore, p.maxScore))
        }
    }

    @Test
    fun `sopa places readable straight-line words in 9x9 grid`() {
        val p = SopaEngine.generate(realLexiconData, 777L)
        assertEquals(9, p.size)
        assertEquals(9, p.grid.size)
        assertEquals(8, p.words.size)
        for (pw in p.words) {
            val read = pw.cells.joinToString("") { p.charAt(it.row, it.col).toString() }
            assertEquals(pw.word, read)
        }
    }

    @Test
    fun `combinadas columns align all core words cleanly`() {
        val p = CombinadasEngine.generate(realLexiconData, 2026L)
        assertEquals(5, p.columns.size)
        for (col in p.columns) {
            assertEquals(3, col.distinct().size)
        }
        for (coreWord in p.coreWords) {
            val offsets = List(5) { c -> p.columns[c].indexOf(coreWord[c]) }
            assertTrue(offsets.all { it in 0..2 })
            assertEquals(coreWord, p.centerWord(offsets))
        }
    }

    @Test
    fun `criptograma round-trips quote cleanly through cipher map`() {
        val p = CriptogramaEngine.generate(4242L)
        assertTrue(p.preRevealed.size == 2)
        val reconstructed = p.cells.joinToString("") { c ->
            c.cipherNumber?.let { p.letterByCipher[it]?.toString() } ?: " "
        }
        val expected = p.quote.text.map { SpanishNormalizer.normalizeChar(it) ?: ' ' }.joinToString("")
        assertEquals(expected, reconstructed)
    }

    @Test
    fun `nexos picks 16 unique words across 4 tiers and evaluates one-away correctly`() {
        val p = NexosEngine.generate(888L)
        assertEquals(4, p.categories.size)
        assertEquals(16, p.initialWords.size)
        assertEquals(16, p.initialWords.toSet().size)

        val c0 = p.categories[0]
        assertEquals(NexosEvalResult.SOLVED to c0, p.evaluateSelection(c0.words.toSet()))

        val oneAway = (c0.words.take(3) + p.categories[1].words.first()).toSet()
        assertEquals(NexosEvalResult.ONE_AWAY to null, p.evaluateSelection(oneAway))

        val miss = (c0.words.take(2) + p.categories[1].words.take(2)).toSet()
        assertEquals(NexosEvalResult.MISS to null, p.evaluateSelection(miss))
    }

    @Test
    fun `entre letras covers all 48 cells with valid 8-connected theme paths`() {
        for (seedOffset in 0L until 30L) {
            val p = EntreLetrasEngine.generate(realLexiconData, 5000L + seedOffset * 17L)
            assertEquals(8, p.rows)
            assertEquals(6, p.cols)
            val allCells = HashSet<GridPosition>()
            for (t in p.targets) {
                val read = t.cells.joinToString("") { p.charAt(it.row, it.col).toString() }
                assertEquals(t.word, read)
                for (i in 0 until t.cells.size - 1) {
                    assertTrue(EntreLetrasEngine.areAdjacent(t.cells[i], t.cells[i + 1]))
                }
                for (gp in t.cells) {
                    assertTrue("Overlapping cell $gp", allCells.add(gp))
                }
                if (t.isTemaEje) {
                    val rows = t.cells.map { it.row }.toSet()
                    assertTrue(0 in rows && 7 in rows)
                }
            }
            assertEquals(48, allCells.size)
        }
    }

    @Test
    fun `telar covers all white cells of generated mini grid without overlap`() {
        for (seed in listOf(101L, 202L, 303L)) {
            val p = TelarEngine.generate(realLexiconData, seed)
            val covered = HashSet<GridPosition>()
            for (slot in p.slots) {
                slot.text.forEachIndexed { idx, ch ->
                    val pos = GridPosition(slot.row, slot.startCol + idx)
                    assertFalse(p.isBlock(pos.row, pos.col))
                    assertEquals(p.solutionGrid[pos.row][pos.col], ch)
                    assertTrue(covered.add(pos))
                }
            }
            var whiteCount = 0
            for (r in 0 until p.size) {
                for (c in 0 until p.size) {
                    if (!p.isBlock(r, c)) whiteCount++
                }
            }
            assertEquals(whiteCount, covered.size)
            assertEquals(p.slots.count { !it.prePlaced }, p.trayFragments.size)
        }
    }

    @Test
    fun `sudoku generates unique-solution boards fast across all difficulties`() {
        for (diff in SudokuDifficulty.entries) {
            val start = System.currentTimeMillis()
            val p = SudokuEngine.generate(300L + diff.ordinal * 41L, diff)
            val elapsed = System.currentTimeMillis() - start
            assertTrue("Sudoku $diff too slow: ${elapsed}ms", elapsed < 500L)
            assertEquals(81, p.initial.size)
            assertEquals(81, p.solution.size)
            assertTrue(SudokuEngine.findConflicts(p.solution).isEmpty())
            assertEquals(1, SudokuEngine.countSolutions(p.initial.toIntArray(), limit = 2))
            for (i in 0 until 81) {
                if (p.initial[i] != 0) assertEquals(p.solution[i], p.initial[i])
            }
        }
    }

    @Test
    fun `cuadramente generates exact non-overlapping partitions covering full grid`() {
        for (sz in listOf(6, 7)) {
            for (seed in listOf(11L, 77L, 333L)) {
                val p = CuadramenteEngine.generate(seed, sz)
                assertTrue(CuadramenteEngine.isSolved(p.solutionRects, p))
                assertTrue(p.solutionRects.all { it.area in 2..9 })
            }
        }
    }

    @Test
    fun `nunca cuatro generates valid 6x6 and 8x8 boards without 4-in-a-row`() {
        for (sz in listOf(6, 8)) {
            val p = NuncaCuatroEngine.generate(606L + sz, sz)
            assertEquals(sz * sz, p.solution.size)
            assertTrue(NuncaCuatroEngine.isSolved(p.solution, sz))
            assertTrue(NuncaCuatroEngine.findFourInARowViolations(p.solution, sz).isEmpty())
        }
    }

    @Test
    fun `mente maestra evaluates exact and misplaced pins accurately`() {
        val p = MenteMaestraEngine.generate(1234L, allowDuplicates = false)
        assertEquals(4, p.secret.size)
        assertEquals(4, p.secret.toSet().size)
        assertEquals(MastermindEval(4, 0), MenteMaestraEngine.evaluate(p.secret, p.secret))
        assertEquals(
            MastermindEval(1, 2),
            MenteMaestraEngine.evaluate(listOf(1, 2, 1, 4), listOf(1, 1, 2, 3))
        )
    }

    @Test
    fun `circuitos generates 100 percent full-coverage solvable numberlink grids`() {
        for (sz in listOf(6, 7)) {
            for (seed in 1L..10L) {
                val p = CircuitosEngine.generate(seed * 97L, sz)
                assertTrue("Circuitos failed solve check size=$sz seed=$seed", CircuitosEngine.isSolved(p, p.solutionPaths))
                assertTrue(p.pairs.size >= 5)
            }
        }
    }
}
