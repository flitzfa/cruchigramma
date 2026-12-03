package com.cruchigramma.app.games.sudoku

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Size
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
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.floor

private data class SudokuSnapshot(
    val values: List<Int>,
    val notes: Map<Int, Set<Int>>
)

@Composable
fun SudokuScreen(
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
    var difficulty by remember { mutableStateOf(SudokuDifficulty.MEDIO) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, difficulty, refreshNonce) {
        val base = if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.SUDOKU) else infiniteSeed()
        base xor (difficulty.ordinal.toLong() * 31337L)
    }

    var puzzle by remember { mutableStateOf<SudokuPuzzle?>(null) }
    var values by remember { mutableStateOf<List<Int>>(List(81) { 0 }) }
    var notes by remember { mutableStateOf<Map<Int, Set<Int>>>(emptyMap()) }
    var undoStack by remember { mutableStateOf<List<SudokuSnapshot>>(emptyList()) }
    var selectedCell by remember { mutableStateOf<Int?>(null) }
    var isNoteMode by remember { mutableStateOf(false) }
    var hintsUsed by remember { mutableIntStateOf(0) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        undoStack = emptyList()
        notes = emptyMap()
        selectedCell = null
        isNoteMode = false
        hintsUsed = 0
        isWon = false
        showResultDialog = false
        val gen = withContext(Dispatchers.Default) {
            SudokuEngine.generate(seed, difficulty)
        }
        puzzle = gen
        values = gen.initial
        selectedCell = gen.initial.indexOfFirst { it == 0 }.takeIf { it >= 0 }
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    val conflicts = remember(values) { SudokuEngine.findConflicts(values) }

    fun pushUndo() {
        undoStack = (undoStack + SudokuSnapshot(values, notes)).takeLast(40)
    }

    fun checkSolved(nextValues: List<Int>) {
        val active = puzzle ?: return
        if (nextValues.none { it == 0 } && SudokuEngine.findConflicts(nextValues).isEmpty()) {
            // Uniquely generated puzzle guarantees matching unique solution
            if (nextValues == active.solution) {
                isWon = true
                showResultDialog = true
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                scope.launch {
                    arcadeProgressStore.recordWin(
                        gameId = MiniGameId.SUDOKU,
                        isDaily = mode == GameMode.DAILY,
                        dateIso = LocalDate.now().toString(),
                        elapsedSeconds = elapsed,
                        score = hintsUsed
                    )
                }
            }
        }
    }

    fun applyDigit(digit: Int) {
        val active = puzzle ?: return
        val cell = selectedCell ?: return
        if (isWon || active.initial[cell] != 0) return
        if (settings.hapticsEnabled) view.performLightKeyTick()

        pushUndo()
        if (isNoteMode) {
            val curSet = notes[cell].orEmpty()
            val nextSet = if (digit in curSet) curSet - digit else curSet + digit
            notes = if (nextSet.isEmpty()) notes - cell else notes + (cell to nextSet)
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
        } else {
            val nextVal = if (values[cell] == digit) 0 else digit
            val updated = values.toMutableList()
            updated[cell] = nextVal
            values = updated
            if (nextVal != 0) {
                notes = notes - cell
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
            } else if (settings.soundEffectsEnabled) {
                soundEffectsPlayer.playBackspace()
            }
            checkSolved(updated)
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.SUDOKU,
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
        val textMeasurer = rememberTextMeasurer(cacheSize = 32)
        val mainStyle = remember {
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        }
        val noteStyle = remember {
            TextStyle(
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.SemiBold,
                fontSize = 8.5.sp
            )
        }
        val measuredMain = remember {
            (1..9).associateWith { textMeasurer.measure(it.toString(), style = mainStyle) }
        }
        val measuredNote = remember {
            (1..9).associateWith { textMeasurer.measure(it.toString(), style = noteStyle) }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Difficulty selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                SudokuDifficulty.entries.forEachIndexed { idx, diff ->
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        SudokuDifficulty.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = difficulty == diff,
                        onCheckedChange = { if (it && difficulty != diff) { difficulty = diff; refreshNonce++ } },
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(diff.label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 9x9 Sudoku Grid Canvas
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                val selIdx = selectedCell
                val selR = selIdx?.div(9) ?: -1
                val selC = selIdx?.rem(9) ?: -1
                val selBox = if (selR >= 0) (selR / 3) * 3 + (selC / 3) else -1
                val selVal = selIdx?.let { values[it] } ?: 0

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .pointerInput(seed) {
                            detectTapGestures { off ->
                                val cw = size.width.toFloat() / 9f
                                val ch = size.height.toFloat() / 9f
                                val c = floor(off.x / cw).toInt().coerceIn(0, 8)
                                val r = floor(off.y / ch).toInt().coerceIn(0, 8)
                                selectedCell = r * 9 + c
                                if (settings.hapticsEnabled) view.performLightKeyTick()
                            }
                        }
                ) {
                    val cw = size.width / 9f
                    val ch = size.height / 9f

                    for (r in 0 until 9) {
                        for (c in 0 until 9) {
                            val idx = r * 9 + c
                            val box = (r / 3) * 3 + (c / 3)
                            val v = values[idx]
                            val isSelected = idx == selIdx
                            val isConflict = idx in conflicts
                            val isSameNum = selVal != 0 && v == selVal && !isSelected
                            val isPeer = !isSelected && selIdx != null && (r == selR || c == selC || box == selBox)

                            val bg = when {
                                isSelected -> cs.primaryContainer
                                isConflict -> cs.errorContainer
                                isSameNum -> cs.tertiaryContainer.copy(alpha = 0.72f)
                                isPeer -> cs.surfaceContainerHigh
                                else -> cs.surfaceContainerLowest
                            }
                            drawRect(
                                color = bg,
                                topLeft = Offset(c * cw, r * ch),
                                size = Size(cw, ch)
                            )

                            if (v != 0) {
                                val layout = measuredMain[v] ?: continue
                                val isGiven = active.initial[idx] != 0
                                val fg = when {
                                    isConflict -> cs.onErrorContainer
                                    isSelected -> cs.onPrimaryContainer
                                    isGiven -> cs.onSurface
                                    else -> cs.primary
                                }
                                drawText(
                                    textLayoutResult = layout,
                                    color = fg,
                                    topLeft = Offset(
                                        x = (c + 0.5f) * cw - layout.size.width / 2f,
                                        y = (r + 0.5f) * ch - layout.size.height / 2f
                                    )
                                )
                            } else {
                                val cellNotes = notes[idx].orEmpty()
                                for (n in cellNotes) {
                                    val nl = measuredNote[n] ?: continue
                                    val nr = (n - 1) / 3
                                    val nc = (n - 1) % 3
                                    drawText(
                                        textLayoutResult = nl,
                                        color = cs.onSurfaceVariant,
                                        topLeft = Offset(
                                            x = c * cw + (nc + 0.5f) * (cw / 3f) - nl.size.width / 2f,
                                            y = r * ch + (nr + 0.5f) * (ch / 3f) - nl.size.height / 2f
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Thin & bold 3x3 grid lines
                    for (i in 0..9) {
                        val bold = i % 3 == 0
                        val stroke = if (bold) 2.2.dp.toPx() else 0.75.dp.toPx()
                        val colLine = if (bold) cs.onSurfaceVariant else cs.outlineVariant.copy(alpha = 0.65f)
                        val x = i * cw
                        val y = i * ch
                        drawLine(colLine, Offset(x, 0f), Offset(x, size.height), strokeWidth = stroke)
                        drawLine(colLine, Offset(0f, y), Offset(size.width, y), strokeWidth = stroke)
                    }
                }
            }

            // Tools row: Undo, Erase, Notes, Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = {
                        val last = undoStack.lastOrNull() ?: return@FilledTonalButton
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        undoStack = undoStack.dropLast(1)
                        values = last.values
                        notes = last.notes
                    },
                    enabled = undoStack.isNotEmpty() && !isWon,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, null, modifier = Modifier.size(18.dp))
                }

                FilledTonalButton(
                    onClick = {
                        val cell = selectedCell ?: return@FilledTonalButton
                        if (isWon || active.initial[cell] != 0) return@FilledTonalButton
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        pushUndo()
                        val updated = values.toMutableList()
                        updated[cell] = 0
                        values = updated
                        notes = notes - cell
                    },
                    enabled = selectedCell != null && active.initial[selectedCell!!] == 0 && !isWon,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, null, modifier = Modifier.size(18.dp))
                }

                FilledTonalButton(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        isNoteMode = !isNoteMode
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Icon(
                        Icons.Rounded.Edit,
                        null,
                        tint = if (isNoteMode) cs.primary else cs.onSecondaryContainer,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isNoteMode) "Notas ON" else "Notas",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isNoteMode) cs.primary else cs.onSecondaryContainer
                    )
                }

                FilledTonalButton(
                    onClick = {
                        if (isWon) return@FilledTonalButton
                        val targetCell = selectedCell?.takeIf { values[it] != active.solution[it] }
                            ?: values.indices.firstOrNull { values[it] != active.solution[it] }
                            ?: return@FilledTonalButton
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        pushUndo()
                        val updated = values.toMutableList()
                        updated[targetCell] = active.solution[targetCell]
                        values = updated
                        notes = notes - targetCell
                        selectedCell = targetCell
                        hintsUsed++
                        checkSolved(updated)
                    },
                    enabled = !isWon,
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Lightbulb, null, modifier = Modifier.size(18.dp))
                }
            }

            // 1..9 Digit Keypad with remaining counts
            val digitCounts = remember(values) {
                IntArray(10).also { arr ->
                    for (v in values) if (v in 1..9) arr[v]++
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (d in 1..9) {
                    val done = digitCounts[d] >= 9
                    Surface(
                        onClick = { applyDigit(d) },
                        enabled = !isWon,
                        shape = RoundedCornerShape(14.dp),
                        color = if (done) cs.surfaceContainerHigh.copy(alpha = 0.45f) else cs.primaryContainer,
                        contentColor = if (done) cs.onSurfaceVariant.copy(alpha = 0.5f) else cs.onPrimaryContainer,
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = d.toString(),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp
                            )
                            Text(
                                text = "${(9 - digitCounts[d]).coerceAtLeast(0)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.SUDOKU,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Dificultad",
            statValue = difficulty.label,
            subtitle = if (hintsUsed == 0) "Resuelto sin pistas" else "Pistas usadas: $hintsUsed",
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
