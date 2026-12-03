package com.cruchigramma.app.games.cuadramente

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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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

private val SHIKAKU_PALETTE = listOf(
    Color(0xFF4F7CAC),
    Color(0xFF2E933C),
    Color(0xFFD97706),
    Color(0xFF8B5CF6),
    Color(0xFFE11D48),
    Color(0xFF0D9488),
    Color(0xFFEA580C),
    Color(0xFF6366F1)
)

@Composable
fun CuadramenteScreen(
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
        val base = if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.CUADRAMENTE) else infiniteSeed()
        base xor (boardSize.toLong() * 7919L)
    }

    var puzzle by remember { mutableStateOf<CuadramentePuzzle?>(null) }
    var placedRects by remember { mutableStateOf<List<ShikakuRect>>(emptyList()) }
    var dragRect by remember { mutableStateOf<ShikakuRect?>(null) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        placedRects = emptyList()
        dragRect = null
        isWon = false
        showResultDialog = false
        puzzle = withContext(Dispatchers.Default) {
            CuadramenteEngine.generate(seed, boardSize)
        }
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    ArcadeGameScaffold(
        gameId = MiniGameId.CUADRAMENTE,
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
                    placedRects = emptyList()
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Limpiar todo", modifier = Modifier.size(19.dp))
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
        val clueStyle = remember {
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp
            )
        }
        val measuredNumbers = remember {
            (2..9).associateWith { textMeasurer.measure(it.toString(), style = clueStyle) }
        }
        val coveredCount = placedRects.sumOf { it.area }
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
                    val liveArea = dragRect?.area
                    Text(
                        text = if (liveArea != null) "Rectángulo: ${dragRect!!.width}×${dragRect!!.height} = $liveArea"
                        else "Cubierto: $coveredCount/$totalCells casillas",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    Text(
                        text = "${placedRects.size}/${active.clues.size} bloques",
                        style = MaterialTheme.typography.labelMedium,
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
                            fun toCell(off: Offset): GridPosition {
                                val cw = size.width.toFloat() / active.size
                                val ch = size.height.toFloat() / active.size
                                return GridPosition(
                                    row = floor(off.y / ch).toInt().coerceIn(0, active.size - 1),
                                    col = floor(off.x / cw).toInt().coerceIn(0, active.size - 1)
                                )
                            }

                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val start = toCell(down.position)
                                var curRect = CuadramenteEngine.rectFromCorners(start, start)
                                dragRect = curRect
                                var moved = false

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                            ?: event.changes.firstOrNull()
                                        if (change == null || !change.pressed) break
                                        val end = toCell(change.position)
                                        if (end != start) moved = true
                                        val nextRect = CuadramenteEngine.rectFromCorners(start, end)
                                        if (nextRect != curRect) {
                                            curRect = nextRect
                                            dragRect = curRect
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                        }
                                    }
                                } finally {
                                    dragRect = null
                                }

                                if (isWon) return@awaitEachGesture

                                // Tap (single 1x1 cell without drag) removes tapped rectangle
                                if (!moved && curRect.area == 1) {
                                    val hit = placedRects.firstOrNull { it.contains(start.row, start.col) }
                                    if (hit != null) {
                                        if (settings.hapticsEnabled) view.performLightKeyTick()
                                        placedRects = placedRects - hit
                                        return@awaitEachGesture
                                    }
                                }

                                if (curRect.area >= 2) {
                                    val remaining = placedRects.filterNot { it.overlaps(curRect) }
                                    val updated = remaining + curRect
                                    placedRects = updated
                                    if (settings.hapticsEnabled) view.performLightKeyTick()
                                    if (CuadramenteEngine.isRectValidForClues(curRect, active.clues)) {
                                        if (CuadramenteEngine.isSolved(updated, active)) {
                                            isWon = true
                                            showResultDialog = true
                                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                                            scope.launch {
                                                arcadeProgressStore.recordWin(
                                                    gameId = MiniGameId.CUADRAMENTE,
                                                    isDaily = mode == GameMode.DAILY,
                                                    dateIso = LocalDate.now().toString(),
                                                    elapsedSeconds = elapsed,
                                                    score = active.size
                                                )
                                            }
                                        } else if (settings.soundEffectsEnabled) {
                                            soundEffectsPlayer.playWordComplete()
                                        }
                                    } else if (settings.soundEffectsEnabled) {
                                        soundEffectsPlayer.playKeyTap()
                                    }
                                }
                            }
                        }
                ) {
                    val cw = size.width / active.size
                    val ch = size.height / active.size
                    val pad = 3.dp.toPx()

                    // Grid lines
                    for (i in 0..active.size) {
                        val x = i * cw
                        val y = i * ch
                        drawLine(cs.outlineVariant.copy(alpha = 0.55f), Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
                        drawLine(cs.outlineVariant.copy(alpha = 0.55f), Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    // Placed rectangles
                    placedRects.forEachIndexed { idx, rect ->
                        val valid = CuadramenteEngine.isRectValidForClues(rect, active.clues)
                        val baseColor = if (valid) SHIKAKU_PALETTE[idx % SHIKAKU_PALETTE.size] else cs.error
                        val left = rect.left * cw + pad
                        val top = rect.top * ch + pad
                        val rw = rect.width * cw - pad * 2
                        val rh = rect.height * ch - pad * 2
                        drawRoundRect(
                            color = baseColor.copy(alpha = 0.24f),
                            topLeft = Offset(left, top),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = baseColor,
                            topLeft = Offset(left, top),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(width = 2.2.dp.toPx())
                        )
                    }

                    // Live drag preview
                    dragRect?.let { rect ->
                        val valid = CuadramenteEngine.isRectValidForClues(rect, active.clues)
                        val col = if (valid) Color(0xFF2E7D32) else cs.primary
                        val left = rect.left * cw + pad
                        val top = rect.top * ch + pad
                        val rw = rect.width * cw - pad * 2
                        val rh = rect.height * ch - pad * 2
                        drawRoundRect(
                            color = col.copy(alpha = 0.22f),
                            topLeft = Offset(left, top),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx())
                        )
                        drawRoundRect(
                            color = col,
                            topLeft = Offset(left, top),
                            size = Size(rw, rh),
                            cornerRadius = CornerRadius(10.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }

                    // Numbers
                    for (clue in active.clues) {
                        val layout = measuredNumbers[clue.area] ?: continue
                        drawText(
                            textLayoutResult = layout,
                            color = cs.onSurface,
                            topLeft = Offset(
                                x = (clue.col + 0.5f) * cw - layout.size.width / 2f,
                                y = (clue.row + 0.5f) * ch - layout.size.height / 2f
                            )
                        )
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { coveredCount.toFloat() / totalCells.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.weight(1f))
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.CUADRAMENTE,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Tablero",
            statValue = "${boardSize}×${boardSize}",
            subtitle = "¡Partición geométrica completa!",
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
