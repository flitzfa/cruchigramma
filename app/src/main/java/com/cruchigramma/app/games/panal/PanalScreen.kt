package com.cruchigramma.app.games.panal

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val HexagonShape = GenericShape { size, _ ->
    val cx = size.width / 2f
    val cy = size.height / 2f
    val r = minOf(size.width, size.height) * 0.49f
    for (i in 0 until 6) {
        val angle = (i * 60.0) * PI / 180.0
        val x = cx + (r * cos(angle)).toFloat()
        val y = cy + (r * sin(angle)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PanalScreen(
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
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.PANAL_DE_LETRAS) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<PanalPuzzle?>(null) }
    var outerOrder by remember { mutableStateOf<List<Char>>(emptyList()) }
    var typedWord by remember { mutableStateOf("") }
    var foundWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var score by remember { mutableIntStateOf(0) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        typedWord = ""
        foundWords = emptyList()
        score = 0
        isWon = false
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        val gen = PanalEngine.generate(lex, seed)
        puzzle = gen
        outerOrder = gen.outerLetters
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun finishWin() {
        if (isWon) return
        isWon = true
        showResultDialog = true
        if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
        scope.launch {
            arcadeProgressStore.recordWin(
                gameId = MiniGameId.PANAL_DE_LETRAS,
                isDaily = mode == GameMode.DAILY,
                dateIso = LocalDate.now().toString(),
                elapsedSeconds = elapsed,
                score = score
            )
        }
    }

    fun submitWord() {
        val active = puzzle ?: return
        val w = typedWord.trim()
        typedWord = ""
        if (w.length < 4) {
            notify("Mínimo 4 letras")
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
            return
        }
        if (active.center !in w) {
            notify("Falta la letra central (${active.center})")
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
            return
        }
        if (w in foundWords) {
            notify("Ya encontraste $w")
            return
        }
        if (w !in active.validWords) {
            notify("$w no está en la lista del panal")
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
            return
        }

        val hiveSet = (active.outerLetters + active.center).toSet()
        val pts = PanalEngine.scoreWord(w, hiveSet)
        val newScore = score + pts
        val updatedWords = listOf(w) + foundWords
        score = newScore
        foundWords = updatedWords

        if (w in active.superpacks) {
            notify("¡Superpack! +$pts pts")
        }
        if (settings.soundEffectsEnabled) soundEffectsPlayer.playWordComplete()

        val rank = PanalRank.forScore(newScore, active.maxScore)
        if (updatedWords.size == active.validWords.size || rank == PanalRank.EXPERTO) {
            finishWin()
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.PANAL_DE_LETRAS,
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
        val rank = PanalRank.forScore(score, active.maxScore)
        val progress = if (active.maxScore > 0) (score.toFloat() / active.maxScore).coerceIn(0f, 1f) else 0f

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Score & Rank progress card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rank.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.primary
                        )
                        Text(
                            text = "$score / ${active.maxScore} pts • ${foundWords.size}/${active.validWords.size} palabras",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    LinearWavyProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Current typed display
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = typedWord.ifEmpty { "Tocá el panal para formar palabras" },
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (typedWord.isEmpty()) FontWeight.Normal else FontWeight.ExtraBold,
                        fontSize = if (typedWord.isEmpty()) 14.sp else 24.sp,
                        letterSpacing = if (typedWord.isEmpty()) 0.sp else 2.sp,
                        color = if (typedWord.isEmpty()) cs.onSurfaceVariant else cs.onSurface
                    )
                }
            }

            // 7-Hexagon Honeycomb
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(236.dp),
                contentAlignment = Alignment.Center
            ) {
                val hexSize = 76.dp
                val stepR = 76.dp // center-to-center distance along ring
                HexTile(
                    letter = active.center,
                    isCenter = true,
                    hapticsEnabled = settings.hapticsEnabled,
                    onTap = {
                        typedWord += active.center
                        if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                    },
                    modifier = Modifier.size(hexSize)
                )
                outerOrder.forEachIndexed { idx, ch ->
                    val angleRad = (-90.0 + idx * 60.0) * PI / 180.0
                    HexTile(
                        letter = ch,
                        isCenter = false,
                        hapticsEnabled = settings.hapticsEnabled,
                        onTap = {
                            typedWord += ch
                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                        },
                        modifier = Modifier
                            .offset {
                                val distPx = stepR.toPx()
                                IntOffset(
                                    x = (distPx * cos(angleRad)).roundToInt(),
                                    y = (distPx * sin(angleRad)).roundToInt()
                                )
                            }
                            .size(hexSize)
                    )
                }
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        if (typedWord.isNotEmpty()) {
                            typedWord = typedWord.dropLast(1)
                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playBackspace()
                        }
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Borrar")
                }

                FilledTonalIconButton(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        outerOrder = outerOrder.shuffled()
                    },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Mezclar")
                }

                Button(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        submitWord()
                    },
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Check, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Enviar")
                }

                if (rank.ordinal >= PanalRank.ILUSTRADO.ordinal && !isWon) {
                    FilledTonalButton(
                        onClick = ::finishWin,
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Cerrar")
                    }
                }
            }

            // Found words tray
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cs.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (foundWords.isEmpty()) "Todavía no descubriste palabras" else "Palabras encontradas (${foundWords.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (w in foundWords) {
                            val isSuper = w in active.superpacks
                            Surface(
                                shape = CircleShape,
                                color = if (isSuper) cs.tertiaryContainer else cs.secondaryContainer,
                                contentColor = if (isSuper) cs.onTertiaryContainer else cs.onSecondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isSuper) {
                                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(13.dp))
                                    }
                                    Text(
                                        text = w,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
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
            gameId = MiniGameId.PANAL_DE_LETRAS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Puntuación",
            statValue = "$score pts",
            subtitle = "Rango alcanzado: ${PanalRank.forScore(score, puzzle!!.maxScore).title} • ${foundWords.size} palabras",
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
private fun HexTile(
    letter: Char,
    isCenter: Boolean,
    hapticsEnabled: Boolean,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "hexScale"
    )
    val bg by animateColorAsState(
        targetValue = when {
            isCenter && pressed -> cs.primary
            isCenter -> cs.primaryContainer
            pressed -> cs.secondaryContainer
            else -> cs.surfaceContainerHigh
        },
        label = "hexBg"
    )
    val fg = when {
        isCenter && pressed -> cs.onPrimary
        isCenter -> cs.onPrimaryContainer
        else -> cs.onSurface
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(HexagonShape)
            .background(bg)
            .pointerInput(letter) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        if (hapticsEnabled) view.performLightKeyTick()
                        val released = tryAwaitRelease()
                        pressed = false
                        if (released) onTap()
                    }
                )
            }
    ) {
        Text(
            text = letter.toString(),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            color = fg
        )
    }
}
