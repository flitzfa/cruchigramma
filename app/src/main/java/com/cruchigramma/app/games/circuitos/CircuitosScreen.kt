package com.cruchigramma.app.games.circuitos

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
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
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.common.rememberArcadeTimerSeconds
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.floor

private val CIRCUIT_COLORS = listOf(
    Color(0xFFE53935),
    Color(0xFF1E88E5),
    Color(0xFF2E7D32),
    Color(0xFFF59E0B),
    Color(0xFF8E24AA),
    Color(0xFF00897B)
)

@Composable
fun CircuitosScreen(
    initialMode: GameMode,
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
    var boardSize by remember { mutableIntStateOf(6) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, boardSize, refreshNonce) {
        val base = if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.CIRCUITOS) else infiniteSeed()
        base xor (boardSize.toLong() * 5113L)
    }

    var puzzle by remember { mutableStateOf<CircuitosPuzzle?>(null) }
    var paths by remember { mutableStateOf<Map<Int, List<GridPosition>>>(emptyMap()) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        paths = emptyMap()
        isWon = false
        showResultDialog = false
        puzzle = withContext(Dispatchers.Default) {
            CircuitosEngine.generate(seed, boardSize)
        }
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    ArcadeGameScaffold(
        gameId = MiniGameId.CIRCUITOS,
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
                    if (isWon) return@FilledTonalIconButton
                    if (settings.hapticsEnabled) view.performLightKeyTick()
                    paths = emptyMap()
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Limpiar circuitos", modifier = Modifier.size(19.dp))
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
        val textMeasurer = rememberTextMeasurer(cacheSize = 16)
        val badgeStyle = remember {
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 17.sp,
                color = Color.White
            )
        }
        val measuredIds = remember {
            (1..6).associateWith { textMeasurer.measure(it.toString(), style = badgeStyle) }
        }

        val coveredCells = remember(paths) { paths.values.flatten().toSet().size }
        val connectedPairs = remember(paths, active) {
            active.pairs.count { pair ->
                val p = paths[pair.id].orEmpty()
                p.size >= 2 && ((p.first() == pair.start && p.last() == pair.end) ||
                    (p.first() == pair.end && p.last() == pair.start))
            }
        }
        val totalCells = active.size * active.size

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                listOf(6 to "6×6", 7 to "7×7").forEachIndexed { idx, (sz, label) ->
                    ToggleButton(
                        checked = boardSize == sz,
                        onCheckedChange = { if (it && boardSize != sz) { boardSize = sz; refreshNonce++ } },
                        shapes = if (idx == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pares: $connectedPairs/${active.pairs.size}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    Text(
                        text = "Tablero: $coveredCells/$totalCells",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            val boardShape = RoundedCornerShape(22.dp)
            Surface(
                shape = boardShape,
                color = cs.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(1.5.dp, cs.outlineVariant.copy(alpha = 0.7f), boardShape)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(active) {
                            fun toCell(off: Offset): GridPosition? {
                                val cw = size.width.toFloat() / active.size
                                val ch = size.height.toFloat() / active.size
                                val c = floor(off.x / cw).toInt()
                                val r = floor(off.y / ch).toInt()
                                return if (r in 0 until active.size && c in 0 until active.size) GridPosition(r, c) else null
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                if (isWon) return@awaitEachGesture
                                val start = toCell(down.position) ?: return@awaitEachGesture

                                // Determine which circuit ID is touched (either endpoint or existing path cell)
                                val epId = active.endpointsByPos[start]
                                val existingId = paths.entries.firstOrNull { start in it.value }?.key
                                val activeId = epId ?: existingId ?: return@awaitEachGesture

                                var curMap = paths.toMutableMap()
                                if (epId != null) {
                                    curMap[activeId] = listOf(start)
                                } else {
                                    val old = curMap[activeId].orEmpty()
                                    val cutIdx = old.indexOf(start)
                                    if (cutIdx >= 0) {
                                        curMap[activeId] = old.subList(0, cutIdx + 1).toList()
                                    }
                                }
                                paths = curMap.toMap()
                                if (settings.hapticsEnabled) view.performLightKeyTick()

                                val pair = active.pairs.first { it.id == activeId }

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                    if (change == null || !change.pressed) break

                                    val cell = toCell(change.position) ?: continue
                                    val curPath = curMap[activeId].orEmpty()
                                    if (curPath.isEmpty()) continue
                                    val last = curPath.last()
                                    if (cell == last) continue

                                    // Backtrack on self
                                    val backIdx = curPath.indexOf(cell)
                                    if (backIdx >= 0 && backIdx < curPath.size - 1) {
                                        curMap[activeId] = curPath.subList(0, backIdx + 1).toList()
                                        paths = curMap.toMap()
                                        continue
                                    }

                                    // If path already closed on target endpoint, only allow backtracking
                                    val isAlreadyComplete = curPath.size >= 2 &&
                                        ((curPath.first() == pair.start && curPath.last() == pair.end) ||
                                            (curPath.first() == pair.end && curPath.last() == pair.start))
                                    if (isAlreadyComplete) continue

                                    // Don't cross another pair's endpoint
                                    val otherEp = active.endpointsByPos[cell]
                                    if (otherEp != null && otherEp != activeId) continue

                                    if (CircuitosEngine.isAdjacentOrtho(last, cell)) {
                                        // Trim any other color's pipe passing through cell
                                        for (otherId in curMap.keys.toList()) {
                                            if (otherId == activeId) continue
                                            val op = curMap[otherId].orEmpty()
                                            val hit = op.indexOf(cell)
                                            if (hit >= 0) {
                                                curMap[otherId] = if (hit == 0) emptyList() else op.subList(0, hit).toList()
                                            }
                                        }
                                        val nextPath = curPath + cell
                                        curMap[activeId] = nextPath
                                        paths = curMap.toMap()
                                        if (settings.hapticsEnabled) view.performLightKeyTick()

                                        val justCompleted = (nextPath.first() == pair.start && nextPath.last() == pair.end) ||
                                            (nextPath.first() == pair.end && nextPath.last() == pair.start)
                                        if (justCompleted) {
                                            if (CircuitosEngine.isSolved(active, curMap)) {
                                                isWon = true
                                                showResultDialog = true
                                                if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                                                scope.launch {
                                                    arcadeProgressStore.recordWin(
                                                        gameId = MiniGameId.CIRCUITOS,
                                                        isDaily = mode == GameMode.DAILY,
                                                        dateIso = LocalDate.now().toString(),
                                                        elapsedSeconds = elapsed,
                                                        score = active.size
                                                    )
                                                }
                                                break
                                            } else if (settings.soundEffectsEnabled) {
                                                soundEffectsPlayer.playWordComplete()
                                            }
                                        }
                                    }
                                }
                            }
                        }
                ) {
                    val cw = size.width / active.size
                    val ch = size.height / active.size

                    fun centerOf(pos: GridPosition): Offset {
                        return Offset((pos.col + 0.5f) * cw, (pos.row + 0.5f) * ch)
                    }

                    // Subtle grid lines
                    for (i in 0..active.size) {
                        val x = i * cw
                        val y = i * ch
                        drawLine(cs.outlineVariant.copy(alpha = 0.5f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(cs.outlineVariant.copy(alpha = 0.5f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    // Subtle cell tint under pipes
                    for ((id, cells) in paths) {
                        val color = CIRCUIT_COLORS[(id - 1) % CIRCUIT_COLORS.size]
                        for (gp in cells) {
                            drawRect(
                                color = color.copy(alpha = 0.14f),
                                topLeft = Offset(gp.col * cw, gp.row * ch),
                                size = androidx.compose.ui.geometry.Size(cw, ch)
                            )
                        }
                        if (cells.size >= 2) {
                            val p = Path()
                            cells.forEachIndexed { idx, gp ->
                                val c = centerOf(gp)
                                if (idx == 0) p.moveTo(c.x, c.y) else p.lineTo(c.x, c.y)
                            }
                            drawPath(
                                path = p,
                                color = color,
                                style = Stroke(
                                    width = minOf(cw, ch) * 0.34f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    // Endpoint circles with digits
                    val nodeR = minOf(cw, ch) * 0.36f
                    for (pair in active.pairs) {
                        val color = CIRCUIT_COLORS[(pair.id - 1) % CIRCUIT_COLORS.size]
                        val layout = measuredIds[pair.id]
                        for (pos in listOf(pair.start, pair.end)) {
                            val center = centerOf(pos)
                            drawCircle(color = color, radius = nodeR, center = center)
                            if (layout != null) {
                                drawText(
                                    textLayoutResult = layout,
                                    topLeft = Offset(
                                        x = center.x - layout.size.width / 2f,
                                        y = center.y - layout.size.height / 2f
                                    )
                                )
                            }
                        }
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { coveredCells.toFloat() / totalCells.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.weight(1f))
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.CIRCUITOS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Circuitos",
            statValue = "${puzzle!!.pairs.size}/${puzzle!!.pairs.size}",
            subtitle = "Tablero ${boardSize}×${boardSize} al 100 %",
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
