package com.cruchigramma.app.games.nuncacuatro

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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

@Composable
fun NuncaCuatroScreen(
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
        val base = if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.NUNCA_CUATRO) else infiniteSeed()
        base xor (boardSize.toLong() * 10007L)
    }

    var puzzle by remember { mutableStateOf<NuncaCuatroPuzzle?>(null) }
    var marks by remember { mutableStateOf<List<SymbolMark>>(emptyList()) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        isWon = false
        showResultDialog = false
        val gen = withContext(Dispatchers.Default) {
            NuncaCuatroEngine.generate(seed, boardSize)
        }
        puzzle = gen
        marks = gen.initial
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    val violations = remember(marks, puzzle) {
        val sz = puzzle?.size ?: return@remember emptySet()
        NuncaCuatroEngine.findFourInARowViolations(marks, sz)
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.NUNCA_CUATRO,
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
                    if (isWon) return@FilledTonalIconButton
                    if (settings.hapticsEnabled) view.performLightKeyTick()
                    marks = active.initial
                },
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(38.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reiniciar tablero", modifier = Modifier.size(19.dp))
            }
        }
    ) {
        val active = puzzle
        if (active == null || marks.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
            return@ArcadeGameScaffold
        }

        val cs = MaterialTheme.colorScheme
        val filledCount = marks.count { it != SymbolMark.EMPTY }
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
                listOf(6 to "6×6", 8 to "8×8").forEachIndexed { idx, (sz, label) ->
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
                color = if (violations.isNotEmpty()) cs.errorContainer else cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (violations.isNotEmpty()) "¡Hay 4 símbolos iguales seguidos!" else "Tocá cada celda: × → ○ → vacío",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = if (violations.isNotEmpty()) cs.onErrorContainer else cs.onSurface
                    )
                    Text(
                        text = "$filledCount/$totalCells",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (violations.isNotEmpty()) cs.onErrorContainer else cs.primary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (r in 0 until active.size) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until active.size) {
                                val idx = r * active.size + c
                                val mark = marks[idx]
                                val isLocked = active.initial[idx] != SymbolMark.EMPTY
                                val isViolation = GridPosition(r, c) in violations

                                val scale by animateFloatAsState(
                                    targetValue = if (mark == SymbolMark.EMPTY) 0.96f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessHigh
                                    ),
                                    label = "n4Scale"
                                )
                                val bg by animateColorAsState(
                                    targetValue = when {
                                        isViolation -> cs.errorContainer
                                        isLocked -> cs.surfaceContainerHighest
                                        mark == SymbolMark.X -> cs.primaryContainer.copy(alpha = 0.65f)
                                        mark == SymbolMark.O -> cs.tertiaryContainer.copy(alpha = 0.65f)
                                        else -> cs.surfaceContainerLowest
                                    },
                                    label = "n4Bg"
                                )
                                val fg = when {
                                    isViolation -> cs.onErrorContainer
                                    mark == SymbolMark.X -> cs.primary
                                    mark == SymbolMark.O -> cs.tertiary
                                    else -> Color.Transparent
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(bg)
                                        .border(
                                            width = if (isViolation) 1.8.dp else 0.dp,
                                            color = if (isViolation) cs.error else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable(enabled = !isLocked && !isWon) {
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                                            val next = marks.toMutableList()
                                            next[idx] = mark.nextTap()
                                            marks = next
                                            if (NuncaCuatroEngine.isSolved(next, active.size)) {
                                                isWon = true
                                                showResultDialog = true
                                                if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                                                scope.launch {
                                                    arcadeProgressStore.recordWin(
                                                        gameId = MiniGameId.NUNCA_CUATRO,
                                                        isDaily = mode == GameMode.DAILY,
                                                        dateIso = LocalDate.now().toString(),
                                                        elapsedSeconds = elapsed,
                                                        score = active.size
                                                    )
                                                }
                                            }
                                        }
                                ) {
                                    if (mark != SymbolMark.EMPTY) {
                                        Text(
                                            text = if (mark == SymbolMark.X) "×" else "○",
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = if (active.size <= 6) 28.sp else 21.sp,
                                            color = fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LinearWavyProgressIndicator(
                progress = { filledCount.toFloat() / totalCells.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.weight(1f))
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.NUNCA_CUATRO,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Tablero",
            statValue = "${boardSize}×${boardSize}",
            subtitle = "¡Cero líneas de cuatro!",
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
