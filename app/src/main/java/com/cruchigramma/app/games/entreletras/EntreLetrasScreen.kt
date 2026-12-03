package com.cruchigramma.app.games.entreletras

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.data.local.SettingsDataStore
import com.cruchigramma.app.feedback.SoundEffectsPlayer
import com.cruchigramma.app.games.common.ArcadeGameScaffold
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.games.common.ArcadeResultDialog
import com.cruchigramma.app.games.common.GameMode
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.games.common.WordBankProvider
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.common.rememberArcadeTimerSeconds
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.floor

private data class FoundStrandPath(
    val word: String,
    val cells: List<GridPosition>,
    val isTemaEje: Boolean
)

@Composable
fun EntreLetrasScreen(
    initialMode: GameMode,
    wordBankProvider: WordBankProvider,
    arcadeProgressStore: ArcadeProgressStore,
    settingsDataStore: SettingsDataStore,
    soundEffectsPlayer: SoundEffectsPlayer,
    onBack: () -> Unit
) {
    val settings by settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = UserSettings())
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    var mode by remember { mutableStateOf(initialMode) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, refreshNonce) {
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.ENTRE_LETRAS) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<EntreLetrasPuzzle?>(null) }
    var foundStrands by remember { mutableStateOf<List<FoundStrandPath>>(emptyList()) }
    var bonusCount by remember { mutableIntStateOf(0) }
    var usedBonusWords by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hintCells by remember { mutableStateOf<Set<GridPosition>>(emptySet()) }
    var livePath by remember { mutableStateOf<List<GridPosition>>(emptyList()) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        foundStrands = emptyList()
        bonusCount = 0
        usedBonusWords = emptySet()
        hintCells = emptySet()
        livePath = emptyList()
        statusText = null
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        puzzle = EntreLetrasEngine.generate(lex, seed)
    }

    val isWon = puzzle != null && foundStrands.size == puzzle!!.targets.size
    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    val foundWordsSet = remember(foundStrands) { foundStrands.map { it.word }.toSet() }
    val liveWord = remember(livePath, puzzle) {
        val active = puzzle ?: return@remember ""
        livePath.joinToString("") { active.charAt(it.row, it.col).toString() }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.ENTRE_LETRAS,
        mode = mode,
        elapsedSeconds = elapsed,
        onBack = onBack,
        onModeChange = {
            mode = it
            refreshNonce++
        },
        onNewInfinite = { refreshNonce++ },
        snackbarHostState = snackbarHostState
    ) {
        val active = puzzle
        if (active == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
            return@ArcadeGameScaffold
        }

        val cs = MaterialTheme.colorScheme
        val textMeasurer = rememberTextMeasurer(cacheSize = 64)
        val letterStyle = remember {
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
        }
        val measuredLetters = remember {
            (('A'..'Z').toList() + 'Ñ').associateWith { ch ->
                textMeasurer.measure(ch.toString(), style = letterStyle)
            }
        }
        val hintsReady = bonusCount >= 3

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Theme header & progress
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "TEMA: ${active.themeName.uppercase()}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = if (liveWord.isNotEmpty()) liveWord else (statusText ?: "${foundStrands.size}/${active.targets.size} palabras temáticas"),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }

                    FilledTonalButton(
                        onClick = {
                            if (!hintsReady) return@FilledTonalButton
                            val nextTarget = active.targets.firstOrNull { it.word !in foundWordsSet }
                                ?: return@FilledTonalButton
                            hintCells = nextTarget.cells.toSet()
                            bonusCount -= 3
                            statusText = if (nextTarget.isTemaEje) "Pista: Tema eje" else "Pista revelada (${nextTarget.word.length} letras)"
                            if (settings.hapticsEnabled) view.performLightKeyTick()
                        },
                        enabled = hintsReady && !isWon
                    ) {
                        Icon(Icons.Rounded.Lightbulb, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pista ${bonusCount.coerceAtMost(3)}/3", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // 6x8 interactive board
            val boardShape = RoundedCornerShape(24.dp)
            Surface(
                shape = boardShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(6f / 8f)
                    .border(1.5.dp, cs.outlineVariant.copy(alpha = 0.6f), boardShape)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(active) {
                            fun offsetToCell(off: Offset): GridPosition? {
                                val cw = size.width.toFloat() / active.cols
                                val ch = size.height.toFloat() / active.rows
                                val c = floor(off.x / cw).toInt()
                                val r = floor(off.y / ch).toInt()
                                if (r !in 0 until active.rows || c !in 0 until active.cols) return null
                                // Slight center hit test prevents accidental diagonal skips
                                val dx = off.x - (c + 0.5f) * cw
                                val dy = off.y - (r + 0.5f) * ch
                                return if (dx * dx + dy * dy <= (cw * 0.46f) * (cw * 0.46f)) {
                                    GridPosition(r, c)
                                } else null
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val start = offsetToCell(down.position) ?: return@awaitEachGesture
                                var path = listOf(start)
                                livePath = path
                                if (settings.hapticsEnabled) view.performLightKeyTick()
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val cell = offsetToCell(change.position) ?: continue
                                        val last = path.last()
                                        if (cell == last) continue
                                        if (path.size >= 2 && cell == path[path.size - 2]) {
                                            path = path.dropLast(1)
                                            livePath = path
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                        } else if (cell !in path && EntreLetrasEngine.areAdjacent(last, cell)) {
                                            path = path + cell
                                            livePath = path
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                        }
                                    }
                                } finally {
                                    livePath = emptyList()
                                }

                                if (path.size < 3) return@awaitEachGesture
                                val word = path.joinToString("") { active.charAt(it.row, it.col).toString() }
                                val reversedWord = word.reversed()
                                val match = active.targets.firstOrNull { t ->
                                    t.word !in foundWordsSet && (t.word == word || t.word == reversedWord)
                                }
                                if (match != null) {
                                    val updated = foundStrands + FoundStrandPath(match.word, path, match.isTemaEje)
                                    foundStrands = updated
                                    hintCells = emptySet()
                                    statusText = if (match.isTemaEje) "¡Tema eje: ${match.word}!" else "Encontraste: ${match.word}"
                                    if (settings.hapticsEnabled) view.performLightKeyTick()
                                    if (updated.size == active.targets.size) {
                                        showResultDialog = true
                                        if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                                        scope.launch {
                                            arcadeProgressStore.recordWin(
                                                gameId = MiniGameId.ENTRE_LETRAS,
                                                isDaily = mode == GameMode.DAILY,
                                                dateIso = LocalDate.now().toString(),
                                                elapsedSeconds = elapsed,
                                                score = updated.size
                                            )
                                        }
                                    } else if (settings.soundEffectsEnabled) {
                                        soundEffectsPlayer.playWordComplete()
                                    }
                                } else if (word in active.bonusWords && word !in usedBonusWords) {
                                    usedBonusWords = usedBonusWords + word
                                    bonusCount += 1
                                    statusText = "$word (+1 pista)"
                                    if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                                } else {
                                    statusText = null
                                }
                            }
                        }
                ) {
                    val cw = size.width / active.cols
                    val ch = size.height / active.rows
                    val nodeR = minOf(cw, ch) * 0.36f

                    fun centerOf(pos: GridPosition): Offset {
                        return Offset((pos.col + 0.5f) * cw, (pos.row + 0.5f) * ch)
                    }

                    fun drawStrand(cells: List<GridPosition>, color: Color, strokeScale: Float = 0.62f) {
                        if (cells.size == 1) {
                            drawCircle(color = color, radius = nodeR, center = centerOf(cells[0]))
                            return
                        }
                        val p = Path()
                        cells.forEachIndexed { idx, gp ->
                            val c = centerOf(gp)
                            if (idx == 0) p.moveTo(c.x, c.y) else p.lineTo(c.x, c.y)
                        }
                        drawPath(
                            path = p,
                            color = color,
                            style = Stroke(
                                width = minOf(cw, ch) * strokeScale,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    val themeColor = Color(0xFF3B82F6)
                    val temaEjeColor = Color(0xFFF59E0B)

                    for (s in foundStrands) {
                        val c = if (s.isTemaEje) temaEjeColor else themeColor
                        drawStrand(s.cells, c.copy(alpha = 0.28f), 0.72f)
                    }

                    for (hc in hintCells) {
                        drawCircle(
                            color = cs.tertiary.copy(alpha = 0.24f),
                            radius = nodeR * 1.05f,
                            center = centerOf(hc),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    if (livePath.isNotEmpty()) {
                        drawStrand(livePath, cs.primary.copy(alpha = 0.34f), 0.72f)
                    }

                    for (r in 0 until active.rows) {
                        for (c in 0 until active.cols) {
                            val gp = GridPosition(r, c)
                            val letter = active.charAt(r, c)
                            val layout = measuredLetters[letter] ?: continue
                            val inFound = foundStrands.firstOrNull { gp in it.cells }
                            val inLive = gp in livePath
                            val color = when {
                                inFound?.isTemaEje == true -> Color(0xFFD97706)
                                inFound != null -> themeColor
                                inLive -> cs.primary
                                else -> cs.onSurface
                            }
                            drawText(
                                textLayoutResult = layout,
                                color = color,
                                topLeft = Offset(
                                    x = (c + 0.5f) * cw - layout.size.width / 2f,
                                    y = (r + 0.5f) * ch - layout.size.height / 2f
                                )
                            )
                        }
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { foundStrands.size.toFloat() / active.targets.size.coerceAtLeast(1) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
            )
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.ENTRE_LETRAS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Palabras",
            statValue = "${puzzle!!.targets.size}/${puzzle!!.targets.size}",
            subtitle = "Tema: ${puzzle!!.themeName}",
            onPlayInfinite = {
                showResultDialog = false
                mode = GameMode.INFINITE
                refreshNonce++
            },
            onBackToHub = {
                showResultDialog = false
                onBack()
            },
            onDismiss = { showResultDialog = false }
        )
    }
}
