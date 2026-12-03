package com.cruchigramma.app.engine

import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleSource
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.util.UUID

object IpuzParser {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }
    private val prettyJson = Json { prettyPrint = true }

    fun parse(rawJson: String, idOverride: String? = null, source: PuzzleSource = PuzzleSource.IMPORTED): Result<CrosswordPuzzle> {
        return runCatching {
            val root = json.parseToJsonElement(rawJson).jsonObject
            val title = root["title"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Crucigrama importado"
            val author = root["author"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Archivo .ipuz"
            val notes = root["notes"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: "Importado en formato .ipuz"

            val dimsObj = root["dimensions"]?.jsonObject
                ?: error("Falta el campo 'dimensions' en el archivo .ipuz")
            val width = dimsObj["width"]?.jsonPrimitive?.intOrNull
                ?: error("Ancho inválido en 'dimensions'")
            val height = dimsObj["height"]?.jsonPrimitive?.intOrNull
                ?: error("Alto inválido en 'dimensions'")

            if (width !in 4..21 || height !in 4..21) {
                error("Dimensiones fuera de rango ($width×$height). Se admiten tableros entre 4×4 y 21×21.")
            }

            val blockToken = root["block"]?.jsonPrimitive?.contentOrNull ?: "#"
            val emptyToken = root["empty"]?.jsonPrimitive?.contentOrNull ?: "0"

            val solutionMatrix = root["solution"]?.jsonArray
                ?: error("El archivo .ipuz no incluye la matriz 'solution' para verificar respuestas.")
            val puzzleMatrix = root["puzzle"]?.jsonArray

            if (solutionMatrix.size < height) {
                error("La matriz 'solution' tiene menos filas ($height requeridas).")
            }

            val gridRows = ArrayList<String>(height)
            val explicitNumbers = mutableMapOf<GridPosition, Int>()

            for (r in 0 until height) {
                val solRow = solutionMatrix[r].jsonArray
                if (solRow.size < width) {
                    error("La fila $r de 'solution' tiene menos columnas ($width requeridas).")
                }
                val puzRow = puzzleMatrix?.getOrNull(r)?.jsonArray
                val rowChars = StringBuilder(width)

                for (c in 0 until width) {
                    val solEl = solRow[c]
                    val puzEl = puzRow?.getOrNull(c)

                    val isBlocked = isBlockElement(solEl, blockToken) || (puzEl != null && isBlockElement(puzEl, blockToken))
                    if (isBlocked) {
                        rowChars.append('#')
                    } else {
                        val rawSolText = extractCellText(solEl)
                        val normalized = rawSolText?.let { SpanishNormalizer.normalizeWord(it) }?.firstOrNull()
                            ?: error("Casilla ($r, $c) en 'solution' no contiene una letra válida en español.")
                        rowChars.append(normalized)

                        val cellNumber = extractCellNumber(puzEl, emptyToken)
                        if (cellNumber != null && cellNumber > 0) {
                            explicitNumbers[GridPosition(r, c)] = cellNumber
                        }
                    }
                }
                gridRows.add(rowChars.toString())
            }

            val cluesObj = root["clues"]?.jsonObject
                ?: error("Falta la sección 'clues' en el archivo .ipuz")
            val acrossRaw = cluesObj["Across"]?.jsonArray ?: cluesObj["Horizontales"]?.jsonArray ?: JsonArray(emptyList())
            val downRaw = cluesObj["Down"]?.jsonArray ?: cluesObj["Verticales"]?.jsonArray ?: JsonArray(emptyList())

            val acrossClueTexts = parseClueMap(acrossRaw)
            val downClueTexts = parseClueMap(downRaw)

            val derivedClues = buildCluesFromGrid(
                grid = gridRows,
                width = width,
                height = height,
                explicitNumbers = explicitNumbers,
                acrossTexts = acrossClueTexts,
                downTexts = downClueTexts
            )

            if (derivedClues.isEmpty()) {
                error("No se pudieron extraer palabras válidas del tablero.")
            }

            CrosswordPuzzle(
                id = idOverride ?: "imp_${UUID.randomUUID().toString().take(8)}",
                title = title,
                subtitle = notes,
                author = author,
                difficulty = Difficulty.fromDimensions(width, height),
                width = width,
                height = height,
                grid = gridRows,
                clues = derivedClues,
                source = source,
                dayIndex = null,
                createdAtEpochMs = System.currentTimeMillis()
            )
        }
    }

    fun toIpuzJson(puzzle: CrosswordPuzzle): String {
        val obj = buildJsonObject {
            put("version", "http://ipuz.org/v2")
            put("kind", buildJsonArray { add(JsonPrimitive("http://ipuz.org/v1/crossword")) })
            put("title", puzzle.title)
            put("author", puzzle.author)
            if (puzzle.subtitle.isNotBlank()) {
                put("notes", puzzle.subtitle)
            }
            put("block", "#")
            put("empty", "0")
            put("dimensions", buildJsonObject {
                put("width", puzzle.width)
                put("height", puzzle.height)
            })
            val clueNums = puzzle.clueNumbers
            put("puzzle", buildJsonArray {
                for (r in 0 until puzzle.height) {
                    add(buildJsonArray {
                        for (c in 0 until puzzle.width) {
                            if (puzzle.isBlock(r, c)) {
                                add(JsonPrimitive("#"))
                            } else {
                                val num = clueNums[GridPosition(r, c)] ?: 0
                                add(JsonPrimitive(num))
                            }
                        }
                    })
                }
            })
            put("solution", buildJsonArray {
                for (r in 0 until puzzle.height) {
                    add(buildJsonArray {
                        for (c in 0 until puzzle.width) {
                            val ch = puzzle.grid[r][c]
                            add(JsonPrimitive(ch.toString()))
                        }
                    })
                }
            })
            put("clues", buildJsonObject {
                put("Across", buildJsonArray {
                    puzzle.acrossClues.forEach { clue ->
                        add(buildJsonArray {
                            add(JsonPrimitive(clue.number))
                            add(JsonPrimitive(clue.text))
                        })
                    }
                })
                put("Down", buildJsonArray {
                    puzzle.downClues.forEach { clue ->
                        add(buildJsonArray {
                            add(JsonPrimitive(clue.number))
                            add(JsonPrimitive(clue.text))
                        })
                    }
                })
            })
        }
        return prettyJson.encodeToString(JsonObject.serializer(), obj)
    }

    private fun isBlockElement(el: JsonElement, blockToken: String): Boolean {
        return when (el) {
            is JsonPrimitive -> {
                val content = el.contentOrNull
                content == null || content == blockToken || content == "#"
            }
            is JsonObject -> {
                val cellVal = el["cell"]?.jsonPrimitive?.contentOrNull
                cellVal == blockToken || cellVal == "#"
            }
            else -> true
        }
    }

    private fun extractCellText(el: JsonElement): String? {
        return when (el) {
            is JsonPrimitive -> el.contentOrNull
            is JsonObject -> el["value"]?.jsonPrimitive?.contentOrNull ?: el["cell"]?.jsonPrimitive?.contentOrNull
            else -> null
        }
    }

    private fun extractCellNumber(el: JsonElement?, emptyToken: String): Int? {
        if (el == null) return null
        return when (el) {
            is JsonPrimitive -> {
                val s = el.contentOrNull ?: return null
                if (s == emptyToken || s == "0") null else s.toIntOrNull()
            }
            is JsonObject -> {
                el["cell"]?.jsonPrimitive?.intOrNull
            }
            else -> null
        }
    }

    private fun parseClueMap(arr: JsonArray): Map<Int, String> {
        val map = mutableMapOf<Int, String>()
        for (item in arr) {
            when (item) {
                is JsonArray -> {
                    if (item.size >= 2) {
                        val num = item[0].jsonPrimitive.intOrNull
                        val text = item[1].jsonPrimitive.contentOrNull
                        if (num != null && !text.isNullOrBlank()) {
                            map[num] = text.trim()
                        }
                    }
                }
                is JsonObject -> {
                    val num = item["number"]?.jsonPrimitive?.intOrNull
                    val text = item["clue"]?.jsonPrimitive?.contentOrNull
                    if (num != null && !text.isNullOrBlank()) {
                        map[num] = text.trim()
                    }
                }
                else -> Unit
            }
        }
        return map
    }

    private fun buildCluesFromGrid(
        grid: List<String>,
        width: Int,
        height: Int,
        explicitNumbers: Map<GridPosition, Int>,
        acrossTexts: Map<Int, String>,
        downTexts: Map<Int, String>
    ): List<Clue> {
        val clues = mutableListOf<Clue>()
        var autoNum = 1

        fun isWhite(r: Int, c: Int): Boolean =
            r in 0 until height && c in 0 until width && grid[r][c] != '#'

        for (r in 0 until height) {
            for (c in 0 until width) {
                if (!isWhite(r, c)) continue
                val startsAcross = !isWhite(r, c - 1) && isWhite(r, c + 1)
                val startsDown = !isWhite(r - 1, c) && isWhite(r + 1, c)
                if (!startsAcross && !startsDown) continue

                val number = explicitNumbers[GridPosition(r, c)] ?: autoNum
                autoNum = maxOf(autoNum + 1, number + 1)

                if (startsAcross) {
                    val ans = buildString {
                        var cc = c
                        while (isWhite(r, cc)) {
                            append(grid[r][cc])
                            cc++
                        }
                    }
                    clues.add(
                        Clue(
                            number = number,
                            direction = Direction.ACROSS,
                            text = acrossTexts[number] ?: "Palabra horizontal $number (${ans.length} letras)",
                            answer = ans,
                            startRow = r,
                            startCol = c
                        )
                    )
                }

                if (startsDown) {
                    val ans = buildString {
                        var rr = r
                        while (isWhite(rr, c)) {
                            append(grid[rr][c])
                            rr++
                        }
                    }
                    clues.add(
                        Clue(
                            number = number,
                            direction = Direction.DOWN,
                            text = downTexts[number] ?: "Palabra vertical $number (${ans.length} letras)",
                            answer = ans,
                            startRow = r,
                            startCol = c
                        )
                    )
                }
            }
        }
        return clues
    }
}
