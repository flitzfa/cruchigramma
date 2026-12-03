package com.cruchigramma.app.ui.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Segment
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Grid4x4
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Hexagon
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Pin
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.data.repository.CrosswordRepository
import com.cruchigramma.app.games.common.ArcadeProgressStore
import com.cruchigramma.app.games.common.ArcadeStatsSnapshot
import com.cruchigramma.app.games.common.GameCategory
import com.cruchigramma.app.games.common.GameMode
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.games.common.WordBankProvider
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.expressivePressMotion
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HubScreen(
    repository: CrosswordRepository,
    arcadeProgressStore: ArcadeProgressStore,
    wordBankProvider: WordBankProvider,
    onOpenArcadeGame: (MiniGameId, GameMode) -> Unit,
    onOpenCrosswordTab: () -> Unit,
    onOpenCrosswordPuzzle: (puzzleId: String, dailyDateIso: String?) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val today = remember { LocalDate.now() }
    val todayIso = remember(today) { today.toString() }
    val formattedDate = remember(today) {
        val locale = Locale.forLanguageTag("es")
        today.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale))
            .replaceFirstChar { it.uppercaseChar() }
    }

    val arcadeStats by arcadeProgressStore.statsFlow.collectAsStateWithLifecycle(initialValue = ArcadeStatsSnapshot())
    val allCrosswords by repository.observeAllPuzzles().collectAsStateWithLifecycle(initialValue = emptyList())
    var selectedCategory by remember { mutableStateOf(GameCategory.ALL) }

    // Pre-warm both CrosswordGenerator and WordBankProvider lexicon once on background thread
    LaunchedEffect(Unit) {
        launch(Dispatchers.Default) {
            repository.ensureSeeded()
            wordBankProvider.getLexiconData()
        }
    }

    val isDailyCrosswordSolved = remember(allCrosswords, todayIso) {
        allCrosswords.any { item ->
            item.progress?.dailyDateIso == todayIso && item.progress.isCompleted
        }
    }

    val totalGamesCount = MiniGameId.entries.size
    val solvedTodayCount = arcadeStats.dailySolvedCount(todayIso) + if (isDailyCrosswordSolved) 1 else 0

    val filteredGames = remember(selectedCategory) {
        if (selectedCategory == GameCategory.ALL) {
            MiniGameId.entries
        } else {
            MiniGameId.entries.filter { it.category == selectedCategory }
        }
    }

    val nextPendingDaily = remember(arcadeStats, isDailyCrosswordSolved, todayIso) {
        if (!isDailyCrosswordSolved) MiniGameId.CRUCIGRAMA
        else MiniGameId.entries.firstOrNull {
            it != MiniGameId.CRUCIGRAMA && !arcadeStats.isDailySolved(it, todayIso)
        }
    }

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = { Text("Cruchigramma") },
                subtitle = { Text(formattedDate) },
                actions = {
                    FilledTonalIconButton(
                        onClick = onOpenSettings,
                        shapes = IconButtonDefaults.shapes(),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface
                        ),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Ajustes"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.background,
                    scrolledContainerColor = cs.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Daily Challenge Summary Card
            item {
                Card(
                    shape = RoundedCornerShape(30.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Desafíos de hoy",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "$totalGamesCount juegos de letras, números y lógica",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = cs.primaryContainer,
                                contentColor = cs.onPrimaryContainer
                            ) {
                                Text(
                                    text = "$solvedTodayCount/$totalGamesCount",
                                    style = TabularMetricStyle.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = MaterialTheme.typography.titleMedium.fontSize
                                    ),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        LinearWavyProgressIndicator(
                            progress = { solvedTodayCount.toFloat() / totalGamesCount },
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                val target = nextPendingDaily
                                when (target) {
                                    null, MiniGameId.CRUCIGRAMA -> onOpenCrosswordTab()
                                    else -> onOpenArcadeGame(target, GameMode.DAILY)
                                }
                            },
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                        ) {
                            Icon(
                                imageVector = if (nextPendingDaily == null) Icons.Rounded.AutoAwesome else Icons.Rounded.PlayArrow,
                                contentDescription = null
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (nextPendingDaily) {
                                    null -> "Ir a Crucigrama"
                                    MiniGameId.CRUCIGRAMA -> "Jugar Crucigrama de hoy"
                                    else -> "Siguiente diario: ${nextPendingDaily.title}"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            // Connected M3 Expressive Category Toggle Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                ) {
                    GameCategory.entries.forEachIndexed { idx, cat ->
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            GameCategory.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        val count = if (cat == GameCategory.ALL) MiniGameId.entries.size
                        else MiniGameId.entries.count { it.category == cat }
                        ToggleButton(
                            checked = selectedCategory == cat,
                            onCheckedChange = { if (it) selectedCategory = cat },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.colors(
                                containerColor = cs.surfaceContainerHigh
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (cat == GameCategory.NUMBERS) "Números ($count)" else "${cat.label} ($count)",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 2-Column Bento Game Cards
            val rows = filteredGames.chunked(2)
            items(rows.size, key = { rIdx -> rows[rIdx].joinToString("_") { it.id } }) { rowIdx ->
                val pair = rows[rowIdx]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (game in pair) {
                        val dailyDone = if (game == MiniGameId.CRUCIGRAMA) {
                            isDailyCrosswordSolved
                        } else {
                            arcadeStats.isDailySolved(game, todayIso)
                        }
                        val solvedCount = if (game == MiniGameId.CRUCIGRAMA) {
                            allCrosswords.count { it.progress?.isCompleted == true }
                        } else {
                            arcadeStats.recordFor(game).solvedCount
                        }

                        HubGameCard(
                            game = game,
                            dailyDone = dailyDone,
                            solvedCount = solvedCount,
                            onOpenDaily = {
                                if (game == MiniGameId.CRUCIGRAMA) {
                                    onOpenCrosswordTab()
                                } else {
                                    onOpenArcadeGame(game, GameMode.DAILY)
                                }
                            },
                            onOpenInfinite = {
                                if (game == MiniGameId.CRUCIGRAMA) {
                                    scope.launch {
                                        val gen = repository.generateInfinitePuzzle(Difficulty.MINI)
                                        onOpenCrosswordPuzzle(gen.id, null)
                                    }
                                } else {
                                    onOpenArcadeGame(game, GameMode.INFINITE)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HubGameCard(
    game: MiniGameId,
    dailyDone: Boolean,
    solvedCount: Int,
    onOpenDaily: () -> Unit,
    onOpenInfinite: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val (poly, icon) = remember(game) { badgeForGame(game) }
    val usePrimaryContainer = game.category == GameCategory.WORDS

    Surface(
        onClick = onOpenDaily,
        interactionSource = interaction,
        shape = RoundedCornerShape(26.dp),
        color = cs.surfaceContainer,
        modifier = modifier.expressivePressMotion(interaction)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    PolygonBadge(
                        polygon = poly,
                        containerColor = if (usePrimaryContainer) cs.primaryContainer else cs.tertiaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (usePrimaryContainer) cs.onPrimaryContainer else cs.onTertiaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    if (dailyDone) {
                        Surface(
                            shape = CircleShape,
                            color = cs.tertiaryContainer,
                            contentColor = cs.onTertiaryContainer
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Completado hoy",
                                modifier = Modifier
                                    .padding(4.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = game.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = game.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (solvedCount > 0) "$solvedCount jug." else "Diario",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.primary
                )

                Surface(
                    onClick = onOpenInfinite,
                    shape = CircleShape,
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AllInclusive,
                            contentDescription = "Modo Infinito",
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun badgeForGame(game: MiniGameId): Pair<RoundedPolygon, ImageVector> = when (game) {
    MiniGameId.CRUCIGRAMA -> CruchigrammaShapesCatalog.ModeMini to Icons.Rounded.GridOn
    MiniGameId.PALABRA_OCULTA -> CruchigrammaShapesCatalog.ModeClasico to Icons.Rounded.Spellcheck
    MiniGameId.PANAL_DE_LETRAS -> CruchigrammaShapesCatalog.CleanMedal to Icons.Rounded.Hexagon
    MiniGameId.SOPA_DE_LETRAS -> CruchigrammaShapesCatalog.ModeExperto to Icons.Rounded.Search
    MiniGameId.COMBINADAS -> CruchigrammaShapesCatalog.StreakBadge to Icons.Rounded.ViewColumn
    MiniGameId.CRIPTOGRAMA -> CruchigrammaShapesCatalog.VictoryBurst to Icons.Rounded.Key
    MiniGameId.NEXOS -> CruchigrammaShapesCatalog.ModeMini to Icons.Rounded.GridView
    MiniGameId.ENTRE_LETRAS -> CruchigrammaShapesCatalog.ModeClasico to Icons.AutoMirrored.Rounded.Segment
    MiniGameId.EL_TELAR -> CruchigrammaShapesCatalog.CleanMedal to Icons.Rounded.Widgets
    MiniGameId.SUDOKU -> CruchigrammaShapesCatalog.ModeExperto to Icons.Rounded.Grid4x4
    MiniGameId.CUADRAMENTE -> CruchigrammaShapesCatalog.ModeMini to Icons.Rounded.Apps
    MiniGameId.NUNCA_CUATRO -> CruchigrammaShapesCatalog.ModeClasico to Icons.Rounded.Pin
    MiniGameId.MENTE_MAESTRA -> CruchigrammaShapesCatalog.VictoryBurst to Icons.Rounded.Hub
    MiniGameId.CIRCUITOS -> CruchigrammaShapesCatalog.StreakBadge to Icons.Rounded.Route
}
