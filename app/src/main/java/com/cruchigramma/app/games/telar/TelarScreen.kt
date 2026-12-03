package com.cruchigramma.app.games.telar

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import com.cruchigramma.app.games.common.WordBankProvider
import com.cruchigramma.app.games.common.dailySeedFor
import com.cruchigramma.app.games.common.infiniteSeed
import com.cruchigramma.app.games.common.rememberArcadeTimerSeconds
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.UserSettings
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.launch
import java.time.LocalDate

private data class PlacedTelar(
    val fragmentId: Int,
    val row: Int,
    val startCol: Int,
    val text: String,
    val isLocked: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TelarScreen(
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
        if (mode == GameMode.DAILY) dailySeedFor(MiniGameId.EL_TELAR) else infiniteSeed()
    }

    var puzzle by remember { mutableStateOf<TelarPuzzle?>(null) }
    var placed by remember { mutableStateOf<List<PlacedTelar>>(emptyList()) }
    var selectedTrayId by remember { mutableStateOf<Int?>(null) }
    var hintsUsed by remember { mutableIntStateOf(0) }
    var isWon by remember { mutableStateOf(false) }
    var showResultDialog by remember { mutableStateOf(false) }

    LaunchedEffect(seed) {
        puzzle = null
        placed = emptyList()
        selectedTrayId = null
        hintsUsed = 0
        isWon = false
        showResultDialog = false
        val lex = wordBankProvider.getLexiconData()
        val gen = TelarEngine.generate(lex, seed)
        puzzle = gen
        placed = gen.slots.filter { it.prePlaced }.map {
            PlacedTelar(it.id, it.row, it.startCol, it.text, isLocked = true)
        }
    }

    val elapsed = rememberArcadeTimerSeconds(
        isRunning = puzzle != null && !isWon,
        resetKey = seed
    )

    // Map each occupied cell -> Pair(Char, PlacedTelar)
    val cellOwners = remember(placed) {
        val map = HashMap<GridPosition, Pair<Char, PlacedTelar>>()
        for (p in placed) {
            p.text.forEachIndexed { idx, ch ->
                map[GridPosition(p.row, p.startCol + idx)] = ch to p
            }
        }
        map
    }

    val placedFragmentIds = remember(placed) { placed.map { it.fragmentId }.toSet() }
    val remainingTray = remember(puzzle, placedFragmentIds) {
        puzzle?.trayFragments?.filter { it.id !in placedFragmentIds }.orEmpty()
    }

    fun checkSolved(nextOwners: Map<GridPosition, Pair<Char, PlacedTelar>>) {
        val active = puzzle ?: return
        var allFilledCorrect = true
        for (r in 0 until active.size) {
            for (c in 0 until active.size) {
                if (!active.isBlock(r, c)) {
                    val ch = nextOwners[GridPosition(r, c)]?.first
                    if (ch != active.solutionGrid[r][c]) {
                        allFilledCorrect = false
                        break
                    }
                }
            }
            if (!allFilledCorrect) break
        }
        if (allFilledCorrect) {
            isWon = true
            showResultDialog = true
            if (settings.soundEffectsEnabled) soundEffectsPlayer.playVictory()
            scope.launch {
                arcadeProgressStore.recordWin(
                    gameId = MiniGameId.EL_TELAR,
                    isDaily = mode == GameMode.DAILY,
                    dateIso = LocalDate.now().toString(),
                    elapsedSeconds = elapsed,
                    score = hintsUsed
                )
            }
        }
    }

    fun notify(msg: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
        }
    }

    ArcadeGameScaffold(
        gameId = MiniGameId.EL_TELAR,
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
                    val missingSlot = active.slots.firstOrNull { it.id !in placedFragmentIds }
                        ?: return@FilledTonalIconButton
                    // Clear any overlapping fragments before locking hint fragment
                    val targetCells = (0 until missingSlot.text.length).map { GridPosition(missingSlot.row, missingSlot.startCol + it) }.toSet()
                    val filtered = placed.filterNot { p ->
                        (0 until p.text.length).any { GridPosition(p.row, p.startCol + it) in targetCells }
                    }
                    val updated = filtered + PlacedTelar(missingSlot.id, missingSlot.row, missingSlot.startCol, missingSlot.text, isLocked = true)
                    placed = updated
                    selectedTrayId = null
                    hintsUsed++
                    if (settings.hapticsEnabled) view.performLightKeyTick()
                    val map = HashMap<GridPosition, Pair<Char, PlacedTelar>>()
                    updated.forEach { p -> p.text.forEachIndexed { idx, ch -> map[GridPosition(p.row, p.startCol + idx)] = ch to p } }
                    checkSolved(map)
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 7x7 Grid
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
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (r in 0 until active.size) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            for (c in 0 until active.size) {
                                val isBlk = active.isBlock(r, c)
                                val pos = GridPosition(r, c)
                                val occupant = cellOwners[pos]

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            when {
                                                isBlk -> cs.onSurface.copy(alpha = 0.85f)
                                                occupant?.second?.isLocked == true -> cs.tertiaryContainer
                                                occupant != null -> cs.primaryContainer
                                                else -> cs.surfaceContainerLowest
                                            }
                                        )
                                        .clickable(enabled = !isBlk && !isWon) {
                                            if (occupant != null && !occupant.second.isLocked && selectedTrayId == null) {
                                                // Remove non-locked placed fragment back to tray
                                                if (settings.hapticsEnabled) view.performLightKeyTick()
                                                placed = placed.filterNot { it.fragmentId == occupant.second.fragmentId }
                                                return@clickable
                                            }
                                            val selId = selectedTrayId ?: return@clickable
                                            val trayFrag = active.slots.firstOrNull { it.id == selId } ?: return@clickable
                                            val len = trayFrag.text.length
                                            if (c + len > active.size) {
                                                notify("No cabe desde esa casilla")
                                                return@clickable
                                            }
                                            val fitsCells = (0 until len).all { k ->
                                                !active.isBlock(r, c + k) && cellOwners[GridPosition(r, c + k)] == null
                                            }
                                            if (!fitsCells) {
                                                notify("Casillas bloqueadas u ocupadas")
                                                return@clickable
                                            }
                                            if (settings.hapticsEnabled) view.performLightKeyTick()
                                            if (settings.soundEffectsEnabled) soundEffectsPlayer.playKeyTap()
                                            val nextPlaced = placed + PlacedTelar(trayFrag.id, r, c, trayFrag.text, isLocked = false)
                                            placed = nextPlaced
                                            selectedTrayId = null
                                            val nextMap = HashMap<GridPosition, Pair<Char, PlacedTelar>>()
                                            nextPlaced.forEach { p -> p.text.forEachIndexed { idx, ch -> nextMap[GridPosition(p.row, p.startCol + idx)] = ch to p } }
                                            checkSolved(nextMap)
                                        }
                                ) {
                                    if (!isBlk && occupant != null) {
                                        Text(
                                            text = occupant.first.toString(),
                                            fontFamily = PlusJakartaSans,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 19.sp,
                                            color = if (occupant.second.isLocked) cs.onTertiaryContainer else cs.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Fragment Tray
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
                        text = if (selectedTrayId != null) {
                            "Tocá la casilla inicial en el esquema"
                        } else {
                            "Bloques disponibles (${remainingTray.size})"
                        },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selectedTrayId != null) cs.primary else cs.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (frag in remainingTray) {
                            val isSel = frag.id == selectedTrayId
                            val bg by animateColorAsState(
                                targetValue = if (isSel) cs.primary else cs.surfaceContainerHigh,
                                label = "telFragBg"
                            )
                            Surface(
                                onClick = {
                                    if (settings.hapticsEnabled) view.performLightKeyTick()
                                    selectedTrayId = if (isSel) null else frag.id
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                contentColor = if (isSel) cs.onPrimary else cs.onSurface
                            ) {
                                Text(
                                    text = frag.text,
                                    fontFamily = PlusJakartaSans,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    letterSpacing = 1.5.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                )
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
            gameId = MiniGameId.EL_TELAR,
            mode = mode,
            elapsedSeconds = elapsed,
            statLabel = "Pistas usadas",
            statValue = "$hintsUsed",
            subtitle = "¡Tejido completo!",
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
