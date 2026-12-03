package com.cruchigramma.app.games.combinadas

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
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
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.launch
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CombinadasScreen(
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
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.COMBINADAS) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<CombinadasPuzzle?>(null) }
    var offsets by remember { mutableStateOf<List<Int>>(listOf(0, 0, 0, 0, 0)) }
    // set of Pair(col, rowIdx) liberated
    var liberatedCells by remember { mutableStateOf<Set<Pair<Int, Int>>>(emptySet()) }
    var discoveredWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        liberatedCells = emptySet()
        discoveredWords = emptyList()
        isWon = false
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        val gen = CombinadasEngine.generate(lex, seed)
        puzzle = gen
        offsets = gen.initialOffsets
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    fun shiftColumn(col: Int, delta: Int) {
        val active = puzzle ?: return
        if (isWon) return
        if (settings.hapticsEnabled) view.performLightKeyTick()
        val updated = offsets.toMutableList()
        updated[col] = (updated[col] + delta + 3) % 3
        offsets = updated

        val center = active.centerWord(updated)
        if (center in active.validWords5) {
            val newCells = (0 until 5).map { c -> c to updated[c] }.toSet()
            val prevLibCount = liberatedCells.size
            val nextLib = liberatedCells + newCells
            val isNewWord = center !in discoveredWords
            if (isNewWord) discoveredWords = listOf(center) + discoveredWords
            liberatedCells = nextLib

            if (nextLib.size == 15) {
                isWon = true
                showResultDialog = true
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                scope.launch {
                    arcadeProgressStore.recordWin(
                        gameId = MiniGameId.COMBINADAS,
                        isDaily = mode == GameMode.DAILY,
                        dateIso = LocalDate.now().toString(),
                        elapsedSeconds = elapsed,
                        score = discoveredWords.size
                    )
                }
            } else if ((nextLib.size > prevLibCount || isNewWord) && settings.soundEffectsEnabled) {
                soundEffectsPlayer.playWordComplete()
            }
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.COMBINADAS,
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
        val centerWord = active.centerWord(offsets)
        val centerIsCore = centerWord in active.coreWords
        val centerIsExtra = !centerIsCore && centerWord in active.validWords5

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Liberation progress bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Letras liberadas: ${liberatedCells.size}/15",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary
                        )
                        Text(
                            text = "${discoveredWords.size} palabras",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    LinearWavyProgressIndicator(
                        progress = { liberatedCells.size / 15f },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Central status readout
            val bannerBg by animateColorAsState(
                targetValue = when {
                    centerIsCore -> Color(0xFFFFD54F).copy(alpha = 0.35f)
                    centerIsExtra -> cs.tertiaryContainer
                    else -> cs.surfaceContainerLow
                },
                label = "combBanner"
            )
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = bannerBg,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = centerWord,
                        fontFamily = PlusJakartaSans,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 22.sp,
                        letterSpacing = 4.sp,
                        color = cs.onSurface
                    )
                    Text(
                        text = when {
                            centerIsCore -> "Palabra núcleo"
                            centerIsExtra -> "Palabra extra"
                            else -> "Alineá en el centro"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (centerIsCore || centerIsExtra) cs.primary else cs.onSurfaceVariant
                    )
                }
            }

            // 5 interactive sliding letter columns
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = cs.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Center row highlight band behind the 5 columns
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                when {
                                    centerIsCore -> Color(0xFFFFCA28).copy(alpha = 0.28f)
                                    centerIsExtra -> cs.tertiary.copy(alpha = 0.16f)
                                    else -> cs.primary.copy(alpha = 0.10f)
                                }
                            )
                            .border(
                                width = 2.dp,
                                color = when {
                                    centerIsCore -> Color(0xFFD97706)
                                    centerIsExtra -> cs.tertiary
                                    else -> cs.primary.copy(alpha = 0.45f)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (col in 0 until 5) {
                            var dragAccumulator by remember(col, seed) { mutableFloatStateOf(0f) }
                            val centerRowIdx = offsets[col]
                            val topRowIdx = (centerRowIdx + 2) % 3
                            val bottomRowIdx = (centerRowIdx + 1) % 3
                            val displayRows = listOf(topRowIdx, centerRowIdx, bottomRowIdx)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .pointerInput(col, seed) {
                                        detectVerticalDragGestures(
                                            onDragEnd = { dragAccumulator = 0f },
                                            onDragCancel = { dragAccumulator = 0f },
                                            onVerticalDrag = { _, dragAmount ->
                                                dragAccumulator += dragAmount
                                                val stepPx = 58f
                                                if (dragAccumulator > stepPx) {
                                                    dragAccumulator = 0f
                                                    shiftColumn(col, -1)
                                                } else if (dragAccumulator < -stepPx) {
                                                    dragAccumulator = 0f
                                                    shiftColumn(col, +1)
                                                }
                                            }
                                        )
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { shiftColumn(col, -1) },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Subir", modifier = Modifier.size(18.dp))
                                }

                                displayRows.forEachIndexed { visualSlot, rowIdx ->
                                    val isCenterSlot = visualSlot == 1
                                    val isLiberated = (col to rowIdx) in liberatedCells
                                    val tileBg = when {
                                        isLiberated -> cs.primaryContainer
                                        isCenterSlot -> cs.surfaceContainerLowest
                                        else -> cs.surfaceContainerHigh.copy(alpha = 0.7f)
                                    }
                                    val tileFg = when {
                                        isLiberated -> cs.onPrimaryContainer
                                        isCenterSlot -> cs.onSurface
                                        else -> cs.onSurfaceVariant
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(if (isCenterSlot) 54.dp else 46.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(tileBg)
                                    ) {
                                        Text(
                                            text = active.columns[col][rowIdx].toString(),
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = if (isCenterSlot || isLiberated) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = if (isCenterSlot) 23.sp else 18.sp,
                                            color = tileFg
                                        )
                                    }
                                }

                                FilledTonalIconButton(
                                    onClick = { shiftColumn(col, +1) },
                                    shapes = IconButtonDefaults.shapes(),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Bajar", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Discovered words list
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Palabras descubiertas",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = cs.primary
                    )
                    if (discoveredWords.isEmpty()) {
                        Text(
                            text = "Deslizá las columnas verticalmente o tocá las flechas para alinear palabras en la fila central.",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant
                        )
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (w in discoveredWords) {
                                val isCore = w in active.coreWords
                                Surface(
                                    shape = CircleShape,
                                    color = if (isCore) cs.primaryContainer else cs.tertiaryContainer,
                                    contentColor = if (isCore) cs.onPrimaryContainer else cs.onTertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (isCore) Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = w,
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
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
            gameId = MiniGameId.COMBINADAS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Palabras",
            statValue = "${discoveredWords.size}",
            subtitle = "Todas las letras liberadas",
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
