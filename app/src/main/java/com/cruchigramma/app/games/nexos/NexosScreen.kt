package com.cruchigramma.app.games.nexos

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
import com.cruchigramma.app.games.common.NexosCategory
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.common.rememberArcadeTimerSeconds
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import kotlinx.coroutines.launch
import java.time.LocalDate

private val NEXOS_TIER_COLORS = listOf(
    Color(0xFFF6C445) to Color(0xFF2B2000),
    Color(0xFF81C784) to Color(0xFF0A2B0E),
    Color(0xFF7CC6FE) to Color(0xFF06253C),
    Color(0xFFC8A6FF) to Color(0xFF280B4E)
)

@Composable
fun NexosScreen(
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
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.NEXOS) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<NexosPuzzle?>(null) }
    var remainingWords by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedWords by remember { mutableStateOf<Set<String>>(emptySet()) }
    var solvedCategories by remember { mutableStateOf<List<NexosCategory>>(emptyList()) }
    var lives by remember { mutableIntStateOf(NexosEngine.MAX_LIVES) }
    var isWon by remember { mutableStateOf(false) }
    var isLost by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        val gen = NexosEngine.generate(seed)
        puzzle = gen
        remainingWords = gen.initialWords
        selectedWords = emptySet()
        solvedCategories = emptyList()
        lives = NexosEngine.MAX_LIVES
        isWon = false
        isLost = false
        showResultDialog = false
    }

    val isFinished = isWon || isLost
    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isFinished,
        resetKey = seed
    )

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    fun submitSelection() {
        val active = puzzle ?: return
        if (selectedWords.size != 4 || isFinished) return
        val (eval, matchedCat) = active.evaluateSelection(selectedWords)
        when (eval) {
            NexosEvalResult.SOLVED -> {
                val cat = matchedCat!!
                val nextSolved = solvedCategories + cat
                solvedCategories = nextSolved
                remainingWords = remainingWords.filterNot { it in cat.words }
                selectedWords = emptySet()

                if (nextSolved.size == 4) {
                    isWon = true
                    showResultDialog = true
                    if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
                    scope.launch {
                        arcadeProgressStore.recordWin(
                            gameId = MiniGameId.NEXOS,
                            isDaily = mode == GameMode.DAILY,
                            dateIso = LocalDate.now().toString(),
                            elapsedSeconds = elapsed,
                            score = lives
                        )
                    }
                } else if (settings.soundEffectsEnabled) {
                    soundEffectsPlayer.playWordComplete()
                }
            }
            NexosEvalResult.ONE_AWAY -> {
                val nextLives = lives - 1
                lives = nextLives
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
                if (nextLives <= 0) {
                    solvedCategories = active.categories
                    remainingWords = emptyList()
                    selectedWords = emptySet()
                    isLost = true
                    showResultDialog = true
                } else {
                    notify("¡Casi! Tenés 3 de 4 en ese grupo.")
                }
            }
            NexosEvalResult.MISS -> {
                val nextLives = lives - 1
                lives = nextLives
                if (settings.soundEffectsEnabled) soundEffectsPlayer.playError()
                if (nextLives <= 0) {
                    solvedCategories = active.categories
                    remainingWords = emptyList()
                    selectedWords = emptySet()
                    isLost = true
                    showResultDialog = true
                } else {
                    notify("No coinciden en una categoría.")
                }
            }
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.NEXOS,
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
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Lives indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Formá 4 grupos de 4 palabras",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 0 until NexosEngine.MAX_LIVES) {
                        val alive = i < lives
                        Icon(
                            imageVector = if (alive) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = null,
                            tint = if (alive) cs.error else cs.outlineVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Solved category banners
            for (cat in solvedCategories) {
                val (bg, fg) = NEXOS_TIER_COLORS[cat.tier.coerceIn(0, 3)]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = bg,
                    contentColor = fg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = cat.title.uppercase(),
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = cat.words.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Remaining 4-column grid of word tiles
            if (remainingWords.isNotEmpty()) {
                val rows = remainingWords.chunked(4)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (rowWords in rows) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (word in rowWords) {
                                val isSel = word in selectedWords
                                val scale by animateFloatAsState(
                                    targetValue = if (isSel) 0.95f else 1f,
                                    animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                                    label = "nxScale"
                                )
                                val bg by animateColorAsState(
                                    targetValue = if (isSel) cs.primaryContainer else cs.surfaceContainerHigh,
                                    label = "nxBg"
                                )
                                val fg = if (isSel) cs.onPrimaryContainer else cs.onSurface
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(bg)
                                        .border(
                                            width = if (isSel) 2.dp else 0.dp,
                                            color = if (isSel) cs.primary else Color.Transparent,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable(enabled = !isFinished) {
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                            if (isSel) {
                                                selectedWords = selectedWords - word
                                            } else if (selectedWords.size < 4) {
                                                selectedWords = selectedWords + word
                                            }
                                        }
                                        .padding(horizontal = 4.dp)
                                ) {
                                    Text(
                                        text = word,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontSize = if (word.length > 8) 11.5.sp else 13.sp
                                        ),
                                        color = fg,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalButton(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        remainingWords = remainingWords.shuffled()
                    },
                    enabled = remainingWords.isNotEmpty() && !isFinished,
                    shapes = ButtonDefaults.shapes(),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, null, modifier = Modifier.size(18.dp))
                }

                TextButton(
                    onClick = { selectedWords = emptySet() },
                    enabled = selectedWords.isNotEmpty() && !isFinished,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Limpiar")
                }

                Button(
                    onClick = {
                        if (settings.hapticsEnabled) view.performLightKeyTick()
                        submitSelection()
                    },
                    enabled = selectedWords.size == 4 && !isFinished,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Enviar (${selectedWords.size}/4)")
                }
            }
        }
    }

    if (showResultDialog && puzzle != null) {
        ArcadeResultDialog(
            isVictory = isWon,
            gameId = MiniGameId.NEXOS,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Vidas restantes",
            statValue = "$lives/${NexosEngine.MAX_LIVES}",
            subtitle = if (isWon) "¡Las 4 categorías conectadas!" else "Se revelaron los 4 grupos",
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
