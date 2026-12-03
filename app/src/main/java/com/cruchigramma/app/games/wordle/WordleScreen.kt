package com.cruchigramma.app.games.wordle

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.data.local.SettingsDataStore
import com.cruchigramma.app.feedback.SoundEffectsPlayer
import com.cruchigramma.app.games.common.ArcadeGameScaffold
import com.cruchigramma.app.games.common.ArcadeMiniKeyboard
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.games.common.ArcadeResultDialog
import com.cruchigramma.app.games.common.GameMode
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.games.common.MiniKeyTone
import com.cruchigramma.app.games.common.WordBankProvider
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.common.rememberArcadeTimerSeconds
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class SubmittedRow(
    val guess: String,
    val feedback: List<LetterFeedback>
)

@Composable
fun WordleScreen(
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

    var mode by remember { mutableStateOf(initialMode) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, refreshNonce) {
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.PALABRA_OCULTA) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<WordlePuzzle?>(null) }
    var submittedRows by remember { mutableStateOf<List<SubmittedRow>>(emptyList()) }
    var currentInput by remember { mutableStateOf("") }
    var isWon by remember { mutableStateOf(false) }
    var isLost by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    val shakeAnim = remember { Animatable(0f) }

    LaunchedEffect(seed) {
        puzzle = null
        submittedRows = emptyList()
        currentInput = ""
        isWon = false
        isLost = false
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        puzzle = WordleEngine.generate(lex, seed)
    }

    val isFinished = isWon || isLost
    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isFinished,
        resetKey = seed
    )

    val keyTones = remember(submittedRows) {
        val map = mutableMapOf<Char, MiniKeyTone>()
        for (row in submittedRows) {
            row.guess.forEachIndexed { idx, ch ->
                val fb = row.feedback[idx]
                val tone = when (fb) {
                    LetterFeedback.CORRECT -> MiniKeyTone.CORRECT
                    LetterFeedback.PRESENT -> MiniKeyTone.PRESENT
                    LetterFeedback.ABSENT -> MiniKeyTone.ABSENT
                    else -> MiniKeyTone.DEFAULT
                }
                val prev = map[ch]
                val rank = when (tone) {
                    MiniKeyTone.CORRECT -> 3
                    MiniKeyTone.PRESENT -> 2
                    MiniKeyTone.ABSENT -> 1
                    MiniKeyTone.DEFAULT -> 0
                }
                val prevRank = when (prev) {
                    MiniKeyTone.CORRECT -> 3
                    MiniKeyTone.PRESENT -> 2
                    MiniKeyTone.ABSENT -> 1
                    null, MiniKeyTone.DEFAULT -> 0
                }
                if (rank > prevRank) map[ch] = tone
            }
        }
        map
    }

    fun triggerInvalidShake(message: String) {
        if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            launch { snackbarHostState.showSnackbar(message) }
            shakeAnim.snapTo(0f)
            for (delta in listOf(-18f, 18f, -12f, 12f, -6f, 0f)) {
                shakeAnim.animateTo(delta, tween(42))
            }
        }
    }

    fun submitCurrentGuess() {
        val activePuzzle = puzzle ?: return
        if (isFinished) return
        if (currentInput.length < WordleEngine.WORD_LENGTH) {
            triggerInvalidShake("Completá las 5 letras")
            return
        }
        if (!WordleEngine.isAcceptedGuess(currentInput, activePuzzle)) {
            triggerInvalidShake("Palabra no encontrada en el diccionario")
            return
        }

        val fb = WordleEngine.evaluateGuess(currentInput, activePuzzle.target)
        val updated = submittedRows + SubmittedRow(currentInput, fb)
        submittedRows = updated
        val wonNow = currentInput == activePuzzle.target
        currentInput = ""

        if (wonNow) {
            isWon = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
            scope.launch {
                arcadeProgressStore.recordWin(
                    gameId = MiniGameId.PALABRA_OCULTA,
                    isDaily = mode == GameMode.DAILY,
                    dateIso = LocalDate.now().toString(),
                    elapsedSeconds = elapsed,
                    score = WordleEngine.MAX_ATTEMPTS - updated.size + 1
                )
            }
        } else if (updated.size >= WordleEngine.MAX_ATTEMPTS) {
            isLost = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
        } else if (settings.soundEffectsEnabled) {
            soundEffectsPlayer.playWordComplete()
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.PALABRA_OCULTA,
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
        val activePuzzle = puzzle
        if (activePuzzle == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
            return@ArcadeGameScaffold
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 340.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (rowIdx in 0 until WordleEngine.MAX_ATTEMPTS) {
                    val submitted = submittedRows.getOrNull(rowIdx)
                    val isActiveRow = rowIdx == submittedRows.size && !isFinished
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = if (isActiveRow) shakeAnim.value else 0f
                            },
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (colIdx in 0 until WordleEngine.WORD_LENGTH) {
                            val ch = when {
                                submitted != null -> submitted.guess[colIdx]
                                isActiveRow -> currentInput.getOrNull(colIdx)
                                else -> null
                            }
                            val feedback = when {
                                submitted != null -> submitted.feedback[colIdx]
                                isActiveRow && ch != null -> LetterFeedback.TYPING
                                else -> LetterFeedback.EMPTY
                            }
                            WordleCell(
                                letter = ch,
                                feedback = feedback,
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                            )
                        }
                    }
                }
            }
        }

        ArcadeMiniKeyboard(
            hapticsEnabled = settings.hapticsEnabled,
            showSubmit = true,
            keyTones = keyTones,
            onLetter = { ch ->
                if (!isFinished && currentInput.length < WordleEngine.WORD_LENGTH) {
                    currentInput += ch
                    if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                }
            },
            onBackspace = {
                if (!isFinished && currentInput.isNotEmpty()) {
                    currentInput = currentInput.dropLast(1)
                    if (settings.soundEffectsEnabled) soundEffectsPlayer.playBackspace()
                }
            },
            onSubmit = ::submitCurrentGuess
        )
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = isWon,
            gameId = MiniGameId.PALABRA_OCULTA,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Intentos",
            statValue = if (isWon) "${submittedRows.size}/6" else "X/6",
            subtitle = if (isWon) "Palabra: ${puzzle!!.target}" else "La palabra era ${puzzle!!.target}",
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

@Composable
private fun WordleCell(
    letter: Char?,
    feedback: LetterFeedback,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val scale by animateFloatAsState(
        targetValue = if (feedback == LetterFeedback.TYPING) 1.05f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "wScale"
    )
    val targetBg = when (feedback) {
        LetterFeedback.CORRECT -> Color(0xFF2E7D32)
        LetterFeedback.PRESENT -> Color(0xFFC78D18)
        LetterFeedback.ABSENT -> cs.surfaceContainerHighest
        LetterFeedback.TYPING -> cs.surfaceContainerLow
        LetterFeedback.EMPTY -> cs.surfaceContainerLowest
    }
    val targetBorder = when (feedback) {
        LetterFeedback.CORRECT -> Color(0xFF2E7D32)
        LetterFeedback.PRESENT -> Color(0xFFC78D18)
        LetterFeedback.ABSENT -> cs.outlineVariant.copy(alpha = 0.5f)
        LetterFeedback.TYPING -> cs.primary
        LetterFeedback.EMPTY -> cs.outlineVariant
    }
    val targetFg = when (feedback) {
        LetterFeedback.CORRECT, LetterFeedback.PRESENT -> Color.White
        LetterFeedback.ABSENT -> cs.onSurfaceVariant
        else -> cs.onSurface
    }
    val bg by animateColorAsState(targetBg, tween(200), label = "wBg")
    val border by animateColorAsState(targetBorder, tween(200), label = "wBd")
    val fg by animateColorAsState(targetFg, tween(200), label = "wFg")
    val shape = RoundedCornerShape(14.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(bg)
            .border(width = if (feedback == LetterFeedback.TYPING) 2.dp else 1.4.dp, color = border, shape = shape)
    ) {
        Text(
            text = letter?.toString() ?: "",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = fg
        )
    }
}
