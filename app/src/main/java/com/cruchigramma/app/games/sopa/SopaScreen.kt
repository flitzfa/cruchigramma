package com.cruchigramma.app.games.sopa

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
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
import kotlin.math.abs
import kotlin.math.floor

private val SOPA_HIGHLIGHT_PALETTE = listOf(
    Color(0xFF4F7CAC),
    Color(0xFF2E933C),
    Color(0xFFD97706),
    Color(0xFF8B5CF6),
    Color(0xFFE11D48),
    Color(0xFF0D9488),
    Color(0xFFEA580C),
    Color(0xFF2563EB)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SopaScreen(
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
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.SOPA_DE_LETRAS) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<SopaPuzzle?>(null) }
    var foundWords by remember { mutableStateOf<Set<String>>(emptySet()) }
    var hintCell by remember { mutableStateOf<GridPosition?>(null) }
    var activeSelection by remember { mutableStateOf<List<GridPosition>>(emptyList()) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        foundWords = emptySet()
        hintCell = null
        activeSelection = emptyList()
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        puzzle = SopaEngine.generate(lex, seed)
    }

    val isWon = puzzle != null && foundWords.size == puzzle!!.words.size
    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    ArcadeGameScaffold(
        gameId = MiniGameId.SOPA_DE_LETRAS,
        mode = mode,
        elapsedSeconds = elapsed,
        onBack = onBack,
        onModeChange = {
            mode = it
            refreshNonce++
        },
        onNewInfinite = { refreshNonce++ },
        snackbarHostState = snackbarHostState,
        extraHeaderAction = {
            FilledTonalIconButton(
                onClick = {
                    val active = puzzle ?: return@FilledTonalIconButton
                    val missing = active.words.firstOrNull { it.word !in foundWords } ?: return@FilledTonalIconButton
                    hintCell = missing.cells.first()
                    if (settings.hapticsEnabled) view.performLightKeyTick()
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Rounded.Lightbulb, contentDescription = "Pista", modifier = Modifier.size(19.dp))
            }
        }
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
                fontSize = 18.sp
            )
        }
        val measuredLetters = remember {
            (('A'..'Z').toList() + 'Ñ').associateWith { ch ->
                textMeasurer.measure(ch.toString(), style = letterStyle)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val boardShape = RoundedCornerShape(24.dp)
            Surface(
                shape = boardShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(1.5.dp, cs.outlineVariant.copy(alpha = 0.6f), boardShape)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(active) {
                            fun offsetToCell(off: Offset): GridPosition? {
                                val cellW = size.width.toFloat() / active.size
                                val cellH = size.height.toFloat() / active.size
                                val c = floor(off.x / cellW).toInt()
                                val r = floor(off.y / cellH).toInt()
                                return if (r in 0 until active.size && c in 0 until active.size) {
                                    GridPosition(r, c)
                                } else null
                            }

                            fun snapRay(start: GridPosition, cur: GridPosition): List<GridPosition> {
                                val dr = cur.row - start.row
                                val dc = cur.col - start.col
                                val steps = maxOf(abs(dr), abs(dc))
                                if (steps == 0) return listOf(start)
                                val sr = when {
                                    abs(dr) * 2 < abs(dc) -> 0
                                    dr > 0 -> 1
                                    else -> -1
                                }
                                val sc = when {
                                    abs(dc) * 2 < abs(dr) -> 0
                                    dc > 0 -> 1
                                    else -> -1
                                }
                                return buildList {
                                    for (i in 0..steps) {
                                        val rr = start.row + sr * i
                                        val cc = start.col + sc * i
                                        if (rr !in 0 until active.size || cc !in 0 until active.size) break
                                        add(GridPosition(rr, cc))
                                    }
                                }
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val startCell = offsetToCell(down.position) ?: return@awaitEachGesture
                                activeSelection = listOf(startCell)
                                if (settings.hapticsEnabled) view.performLightKeyTick()
                                var latestCells = activeSelection
                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val target = offsetToCell(change.position)
                                        if (target != null) {
                                            val snapped = snapRay(startCell, target)
                                            if (snapped != latestCells) {
                                                latestCells = snapped
                                                activeSelection = snapped
                                            }
                                        }
                                    }
                                } finally {
                                    activeSelection = emptyList()
                                }

                                val wordForward = latestCells.joinToString("") { active.charAt(it.row, it.col).toString() }
                                val wordBackward = wordForward.reversed()
                                val match = active.words.firstOrNull { pw ->
                                    pw.word !in foundWords && (pw.word == wordForward || pw.word == wordBackward)
                                }
                                if (match != null) {
                                    val updated = foundWords + match.word
                                    foundWords = updated
                                    if (hintCell in match.cells) hintCell = null
                                    if (settings.hapticsEnabled) view.performLightKeyTick()
                                    if (updated.size == active.words.size) {
                                        showResultDialog = true
                                        if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                                        scope.launch {
                                            arcadeProgressStore.recordWin(
                                                gameId = MiniGameId.SOPA_DE_LETRAS,
                                                isDaily = mode == GameMode.DAILY,
                                                dateIso = LocalDate.now().toString(),
                                                elapsedSeconds = elapsed,
                                                score = updated.size
                                            )
                                        }
                                    } else if (settings.soundEffectsEnabled) {
                                        soundEffectsPlayer.playWordComplete()
                                    }
                                }
                            }
                        }
                ) {
                    val cellW = size.width / active.size
                    val cellH = size.height / active.size

                    fun centerOf(pos: GridPosition): Offset {
                        return Offset((pos.col + 0.5f) * cellW, (pos.row + 0.5f) * cellH)
                    }

                    // Hint highlight ring
                    hintCell?.let { hc ->
                        drawCircle(
                            color = cs.tertiary.copy(alpha = 0.28f),
                            radius = minOf(cellW, cellH) * 0.44f,
                            center = centerOf(hc)
                        )
                    }

                    // Found words capsules
                    active.words.forEachIndexed { idx, placed ->
                        if (placed.word in foundWords && placed.cells.isNotEmpty()) {
                            val pColor = SOPA_HIGHLIGHT_PALETTE[idx % SOPA_HIGHLIGHT_PALETTE.size]
                            drawLine(
                                color = pColor.copy(alpha = 0.34f),
                                start = centerOf(placed.cells.first()),
                                end = centerOf(placed.cells.last()),
                                strokeWidth = minOf(cellW, cellH) * 0.72f,
                                cap = StrokeCap.Round
                            )
                        }
                    }

                    // Live drag capsule
                    if (activeSelection.isNotEmpty()) {
                        drawLine(
                            color = cs.primary.copy(alpha = 0.32f),
                            start = centerOf(activeSelection.first()),
                            end = centerOf(activeSelection.last()),
                            strokeWidth = minOf(cellW, cellH) * 0.76f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Letters
                    for (r in 0 until active.size) {
                        for (c in 0 until active.size) {
                            val ch = active.charAt(r, c)
                            val layout = measuredLetters[ch] ?: continue
                            val isSelected = GridPosition(r, c) in activeSelection
                            drawText(
                                textLayoutResult = layout,
                                color = if (isSelected) cs.primary else cs.onSurface,
                                topLeft = Offset(
                                    x = (c + 0.5f) * cellW - layout.size.width / 2f,
                                    y = (r + 0.5f) * cellH - layout.size.height / 2f
                                )
                            )
                        }
                    }
                }
            }

            // Target word chips
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Palabras (${foundWords.size}/${active.words.size})",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        active.words.forEachIndexed { idx, placed ->
                            val found = placed.word in foundWords
                            val colorTint = SOPA_HIGHLIGHT_PALETTE[idx % SOPA_HIGHLIGHT_PALETTE.size]
                            Surface(
                                shape = CircleShape,
                                color = if (found) colorTint.copy(alpha = 0.18f) else cs.surfaceContainerHigh,
                                contentColor = if (found) colorTint else cs.onSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (found) {
                                        Icon(Icons.Rounded.Check, null, modifier = Modifier.size(14.dp))
                                    }
                                    Text(
                                        text = placed.word,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            textDecoration = if (found) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.SOPA_DE_LETRAS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Palabras",
            statValue = "${foundWords.size}/${puzzle!!.words.size}",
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
