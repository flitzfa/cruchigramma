package com.cruchigramma.app.games.mentemaestra

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.launch
import java.time.LocalDate

private val MM_COLORS = listOf(
    Color(0xFFE53935), // 1 - Coral/Red
    Color(0xFFFB8C00), // 2 - Amber
    Color(0xFF2E7D32), // 3 - Emerald
    Color(0xFF1E88E5), // 4 - Cobalt
    Color(0xFF8E24AA), // 5 - Plum
    Color(0xFF00897B)  // 6 - Teal
)

private data class MastermindRow(
    val guess: List<Int>,
    val eval: MastermindEval
)

@Composable
fun MenteMaestraScreen(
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
    var allowDuplicates by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, allowDuplicates, refreshNonce) {
        val base = if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.MENTE_MAESTRA) else infiniteSeed()
        base xor (if (allowDuplicates) 991L else 0L)
    }

    var puzzle by remember { mutableStateOf<MenteMaestraPuzzle?>(null) }
    var history by remember { mutableStateOf<List<MastermindRow>>(emptyList()) }
    var currentGuess by remember { mutableStateOf<List<Int>>(emptyList()) }
    var isWon by remember { mutableStateOf(false) }
    var isLost by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = MenteMaestraEngine.generate(seed, allowDuplicates)
        history = emptyList()
        currentGuess = emptyList()
        isWon = false
        isLost = false
        showResultDialog = false
    }

    val isFinished = isWon || isLost
    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isFinished,
        resetKey = seed
    )

    fun submitGuess() {
        val active = puzzle ?: return
        if (currentGuess.size != MenteMaestraEngine.CODE_LENGTH || isFinished) return
        if (settings.hapticsEnabled) view.performLightKeyTick()
        val eval = MenteMaestraEngine.evaluate(currentGuess, active.secret)
        val updated = history + MastermindRow(currentGuess, eval)
        history = updated
        currentGuess = emptyList()

        if (eval.exact == MenteMaestraEngine.CODE_LENGTH) {
            isWon = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
            scope.launch {
                arcadeProgressStore.recordWin(
                    gameId = MiniGameId.MENTE_MAESTRA,
                    isDaily = mode == GameMode.DAILY,
                    dateIso = LocalDate.now().toString(),
                    elapsedSeconds = elapsed,
                    score = MenteMaestraEngine.MAX_ATTEMPTS - updated.size + 1
                )
            }
        } else if (updated.size >= MenteMaestraEngine.MAX_ATTEMPTS) {
            isLost = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
        } else if (settings.soundEffectsEnabled) {
            soundEffectsPlayer.playWordComplete()
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.MENTE_MAESTRA,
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Mode: unique vs duplicate digits
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                listOf(false to "Sin repetir", true to "Con repetidos").forEachIndexed { idx, (dup, label) ->
                    ToggleButton(
                        checked = allowDuplicates == dup,
                        onCheckedChange = { if (it && allowDuplicates != dup) { allowDuplicates = dup; refreshNonce++ } },
                        shapes = if (idx == 0) ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else ButtonGroupDefaults.connectedTrailingButtonShapes(),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // 8 Attempt Rows
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                for (r in 0 until MenteMaestraEngine.MAX_ATTEMPTS) {
                    val past = history.getOrNull(r)
                    val isCurrent = r == history.size && !isFinished
                    val slots = past?.guess ?: if (isCurrent) currentGuess else emptyList()

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isCurrent) cs.surfaceContainerHigh else cs.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "${r + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isCurrent) cs.primary else cs.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                for (col in 0 until MenteMaestraEngine.CODE_LENGTH) {
                                    val digit = slots.getOrNull(col)
                                    val pegColor = digit?.let { MM_COLORS[it - 1] }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(36.dp)
                                            .clip(CircleShape)
                                            .background(pegColor ?: cs.surfaceContainerHighest.copy(alpha = 0.65f))
                                            .border(
                                                width = if (isCurrent && col == currentGuess.size) 2.dp else 0.dp,
                                                color = if (isCurrent && col == currentGuess.size) cs.primary else Color.Transparent,
                                                shape = CircleShape
                                            )
                                    ) {
                                        if (digit != null) {
                                            Text(
                                                text = digit.toString(),
                                                fontFamily = PlusJakartaSans,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }

                            // 2x2 feedback pins
                            val exact = past?.eval?.exact ?: 0
                            val misplaced = past?.eval?.misplaced ?: 0
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (pr in 0 until 2) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        for (pc in 0 until 2) {
                                            val pinIdx = pr * 2 + pc
                                            val isEx = pinIdx < exact
                                            val isMis = !isEx && pinIdx < exact + misplaced
                                            Box(
                                                modifier = Modifier
                                                    .size(11.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isEx -> Color(0xFF2E7D32)
                                                            isMis -> Color(0xFFF59E0B)
                                                            else -> cs.outlineVariant.copy(alpha = 0.35f)
                                                        }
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

            // Digit picker 1..6 + actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (d in 1..6) {
                    val blockedDup = !allowDuplicates && d in currentGuess
                    Surface(
                        onClick = {
                            if (!isFinished && currentGuess.size < MenteMaestraEngine.CODE_LENGTH && !blockedDup) {
                                if (settings.hapticsEnabled) view.performLightKeyTick()
                                if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                                currentGuess = currentGuess + d
                            }
                        },
                        enabled = !blockedDup && !isFinished,
                        shape = RoundedCornerShape(14.dp),
                        color = if (blockedDup) cs.surfaceContainerHighest.copy(alpha = 0.4f) else MM_COLORS[d - 1],
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = d.toString(),
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = if (blockedDup) cs.onSurfaceVariant else Color.White
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (currentGuess.isNotEmpty() && !isFinished) {
                            if (settings.hapticsEnabled) view.performLightKeyTick()
                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playBackspace()
                            currentGuess = currentGuess.dropLast(1)
                        }
                    },
                    enabled = currentGuess.isNotEmpty() && !isFinished,
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Borrar")
                }

                Button(
                    onClick = ::submitGuess,
                    enabled = currentGuess.size == MenteMaestraEngine.CODE_LENGTH && !isFinished,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                    Text("  Probar secuencia")
                }
            }
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = isWon,
            gameId = MiniGameId.MENTE_MAESTRA,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Intentos",
            statValue = if (isWon) "${history.size}/8" else "X/8",
            subtitle = "Código: ${puzzle!!.secret.joinToString("-")}",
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
