package com.cruchigramma.app

import com.cruchigramma.app.engine.IpuzParser
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.Direction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IpuzParserTest {

    @Test
    fun `parses standard ipuz with Spanish accents and Enye`() {
        val sampleIpuz = """
            {
              "version": "http://ipuz.org/v2",
              "kind": ["http://ipuz.org/v1/crossword"],
              "title": "Prueba Porteña",
              "author": "Redacción",
              "dimensions": { "width": 5, "height": 5 },
              "puzzle": [
                [1, 2, 3, "#", 4],
                [5, 0, 0, 0, 0],
                [6, 0, 0, 0, 0],
                [7, 0, 0, 0, 0],
                ["#", 8, 0, 0, 0]
              ],
              "solution": [
                ["M", "A", "T", "#", "S"],
                ["Á", "R", "A", "Ñ", "A"],
                ["T", "I", "N", "T", "O"],
                ["E", "S", "T", "E", "S"],
                ["#", "O", "A", "S", "#"]
              ],
              "clues": {
                "Across": [
                  [1, "Infusión"],
                  {"number": 5, "clue": "Tejedora"},
                  [6, "Vino rojo"]
                ],
                "Down": [
                  [1, "Calabaza y bombilla"],
                  [2, "Ópera"]
                ]
              }
            }
        """.trimIndent()

        val result = IpuzParser.parse(sampleIpuz)
        assertTrue(result.isSuccess)
        val puzzle = result.getOrThrow()
        assertEquals("Prueba Porteña", puzzle.title)
        assertEquals(Difficulty.MINI, puzzle.difficulty)
        assertEquals("ARAÑA", puzzle.acrossClues.first { it.number == 5 }.answer)
        assertEquals("MATE", puzzle.downClues.first { it.number == 1 }.answer)
        assertEquals(Direction.ACROSS, puzzle.acrossClues.first().direction)

        // Round-trip back through toIpuzJson -> parse
        val exported = IpuzParser.toIpuzJson(puzzle)
        val reimported = IpuzParser.parse(exported).getOrThrow()
        assertEquals(puzzle.grid, reimported.grid)
        assertEquals(puzzle.clues.size, reimported.clues.size)
    }

    @Test
    fun `fails cleanly on invalid ipuz JSON`() {
        val bad = """{ "title": "Incompleto" }"""
        val res = IpuzParser.parse(bad)
        assertTrue(res.isFailure)
    }
}
