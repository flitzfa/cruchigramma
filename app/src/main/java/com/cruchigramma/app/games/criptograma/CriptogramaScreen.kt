package com.cruchigramma.app.games.criptograma

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
fun CriptogramaScreen(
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
    var refreshNonce by remember { mutableIntStateOf(0) }
    val seed = remember(mode, refreshNonce) {
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.CRIPTOGRAMA) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<CriptogramaPuzzle?>(null) }
    var guesses by remember { mutableStateOf<Map<Int, Char>>(emptyMap()) }
    var lockedNumbers by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var selectedCipherNum by remember { mutableStateOf<Int?>(null) }
    var hintsUsed by remember { mutableIntStateOf(0) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        val gen = CriptogramaEngine.generate(seed)
        puzzle = gen
        val initGuesses = gen.preRevealed.mapNotNull { num ->
            gen.letterByCipher[num]?.let { num to it }
        }.toMap()
        guesses = initGuesses
        lockedNumbers = gen.preRevealed
        hintsUsed = 0
        isWon = false
        showResultDialog = false
        selectedCipherNum = gen.cells.firstOrNull {
            it.cipherNumber != null && it.cipherNumber !in gen.preRevealed
        }?.cipherNumber
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    fun checkCompletion(nextGuesses: Map<Int, Char>) {
        val active = puzzle ?: return
        val solved = active.letterByCipher.all { (num, ans) -> nextGuesses[num] == ans }
        if (solved) {
            isWon = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
            scope.launch {
                arcadeProgressStore.recordWin(
                    gameId = MiniGameId.CRIPTOGRAMA,
                    isDaily = mode == GameMode.DAILY,
                    dateIso = LocalDate.now().toString(),
                    elapsedSeconds = elapsed
                )
            }
        }
    }

    fun selectNextUnfilledAfter(curNum: Int, currentGuesses: Map<Int, Char>) {
        val active = puzzle ?: return
        val nums = active.cells.mapNotNull { it.cipherNumber }.distinct()
        val curIdx = nums.indexOf(curNum).coerceAtLeast(0)
        for (step in 1..nums.size) {
            val cand = nums[(curIdx + step) % nums.size]
            if (cand !in lockedNumbers && currentGuesses[cand] == null) {
                selectedCipherNum = cand
                return
            }
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.CRIPTOGRAMA,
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
                    val targetNum = selectedCipherNum?.takeIf {
                        it !in lockedNumbers && guesses[it] != active.letterByCipher[it]
                    } ?: active.letterByCipher.keys.firstOrNull {
                        it !in lockedNumbers && guesses[it] != active.letterByCipher[it]
                    } ?: return@FilledTonalIconButton
                    val ch = active.letterByCipher[targetNum] ?: return@FilledTonalIconButton
                    val next = guesses + (targetNum to ch)
                    guesses = next
                    lockedNumbers = lockedNumbers + targetNum
                    hintsUsed++
                    if (settings.hapticsEnabled) view.performLightKeyTick()
                    selectNextUnfilledAfter(targetNum, next)
                    checkCompletion(next)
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
        // Split quote cells into words so lines wrap nicely between words
        val wordGroups = remember(active) {
            val result = mutableListOf<List<CriptogramaCell>>()
            var current = mutableListOf<CriptogramaCell>()
            for (c in active.cells) {
                if (c.cipherNumber == null) {
                    if (current.isNotEmpty()) {
                        result.add(current)
                        current = mutableListOf()
                    }
                } else {
                    current.add(c)
                }
            }
            if (current.isNotEmpty()) result.add(current)
            result
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        for (wordCells in wordGroups) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                for (cell in wordCells) {
                                    val cNum = cell.cipherNumber!!
                                    val isLocked = cNum in lockedNumbers
                                    val isSelected = cNum == selectedCipherNum
                                    val userCh = guesses[cNum]

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                when {
                                                    isSelected -> cs.primaryContainer
                                                    isLocked -> cs.tertiaryContainer.copy(alpha = 0.7f)
                                                    else -> cs.surfaceContainerLowest
                                                }
                                            )
                                            .border(
                                                width = if (isSelected) 1.8.dp else 1.dp,
                                                color = if (isSelected) cs.primary else cs.outlineVariant,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable(enabled = !isWon) {
                                                if (settings.hapticsEnabled) view.performLightKeyTick()
                                                selectedCipherNum = cNum
                                            }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = userCh?.toString() ?: " ",
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 16.sp,
                                            color = when {
                                                isLocked -> cs.onTertiaryContainer
                                                isSelected -> cs.onPrimaryContainer
                                                else -> cs.onSurface
                                            }
                                        )
                                        Text(
                                            text = cNum.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "— ${active.quote.author}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.primary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        ArcadeMiniKeyboard(
            hapticsEnabled = settings.hapticsEnabled,
            showSubmit = false,
            onLetter = { ch ->
                val target = selectedCipherNum ?: return@ArcadeMiniKeyboard
                if (isWon || target in lockedNumbers) return@ArcadeMiniKeyboard
                val next = guesses + (target to ch)
                guesses = next
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                selectNextUnfilledAfter(target, next)
                checkCompletion(next)
            },
            onBackspace = {
                val target = selectedCipherNum ?: return@ArcadeMiniKeyboard
                if (isWon || target in lockedNumbers) return@ArcadeMiniKeyboard
                if (target in guesses) {
                    guesses = guesses - target
                    if (settings.soundEffectsEnabled) soundEffectsPlayer.playBackspace()
                }
            }
        )
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = true,
            gameId = MiniGameId.CRIPTOGRAMA,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Pistas extra",
            statValue = "$hintsUsed",
            subtitle = puzzle!!.quote.author,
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
