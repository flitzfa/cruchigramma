package com.cruchigramma.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.ui.components.CrosswordTutorialDialog
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.GridMiniPreview
import com.cruchigramma.app.ui.components.MorphingPolygonBadge
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.expressivePressMotion
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import com.cruchigramma.app.ui.theme.rememberGridColors

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenPuzzle: (puzzleId: String, dailyDateIso: String?) -> Unit,
    onOpenSettings: () -> Unit,
    otherGamesSolvedToday: Int = 0,
    otherGamesTotalCount: Int = 13,
    onOpenGamesHub: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val gridColors = rememberGridColors()
    val selectedDaily = uiState.dailyPuzzles[uiState.selectedDifficulty]
    var showTutorial by remember { mutableStateOf(false) }

    val animatedStreak by animateIntAsState(
        targetValue = uiState.currentStreak,
        label = "homeStreak"
    )
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val heroShapePolygon = when (uiState.selectedDifficulty) {
        Difficulty.MINI -> CruchigrammaShapesCatalog.ModeMini
        Difficulty.CLASICO -> CruchigrammaShapesCatalog.ModeClasico
        Difficulty.EXPERTO -> CruchigrammaShapesCatalog.ModeExperto
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            containerColor = cs.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                MediumFlexibleTopAppBar(
                    title = { Text("Cruchigramma") },
                    subtitle = { Text(uiState.formattedDate) },
                    actions = {
                        Surface(
                            shape = CircleShape,
                            color = if (uiState.currentStreak > 0) cs.tertiaryContainer else cs.surfaceContainerHigh,
                            contentColor = if (uiState.currentStreak > 0) cs.onTertiaryContainer else cs.onSurfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PolygonBadge(
                                    polygon = CruchigrammaShapesCatalog.StreakBadge,
                                    containerColor = if (uiState.currentStreak > 0) cs.tertiary else cs.outlineVariant,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = if (uiState.currentStreak > 0) cs.onTertiary else cs.onSurfaceVariant,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = "$animatedStreak",
                                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        FilledTonalIconButton(
                            onClick = { showTutorial = true },
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = cs.surfaceContainerHigh,
                                contentColor = cs.onSurface
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                contentDescription = "Cómo jugar"
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        FilledTonalIconButton(
                            onClick = onOpenSettings,
                            shapes = IconButtonDefaults.shapes(),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = cs.surfaceContainerHigh,
                                contentColor = cs.onSurface
                            ),
                            modifier = Modifier.padding(end = 6.dp)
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
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection)
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = innerPadding.calculateTopPadding()),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Daily Hero Card ("Crucigrama del Día")
                item {
                    Card(
                        shape = RoundedCornerShape(32.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = cs.surfaceContainerHigh
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MorphingPolygonBadge(
                                        targetPolygon = heroShapePolygon,
                                        containerColor = cs.primaryContainer,
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Text(
                                            text = uiState.selectedDifficulty.gridSize.toString(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = cs.onPrimaryContainer
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = cs.primaryContainer,
                                        contentColor = cs.onPrimaryContainer
                                    ) {
                                        Text(
                                            text = "CRUCIGRAMA DEL DÍA",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                if (selectedDaily?.item?.progress?.isCleanSolve == true) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cs.tertiaryContainer,
                                        contentColor = cs.onTertiaryContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(13.dp))
                                            Text("Partida limpia", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Expressive Connected Difficulty Selector Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                            ) {
                                Difficulty.entries.forEachIndexed { idx, diff ->
                                    val checked = uiState.selectedDifficulty == diff
                                    val shapes = when (idx) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        Difficulty.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = checked,
                                        onCheckedChange = { if (it) viewModel.selectDifficulty(diff) },
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.colors(
                                            containerColor = cs.surfaceContainerLow
                                        ),
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = "${diff.displayName}\n${diff.dimensionLabel}",
                                            style = MaterialTheme.typography.labelMedium,
                                            textAlign = TextAlign.Center,
                                            lineHeight = MaterialTheme.typography.labelSmall.lineHeight,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = uiState.selectedDifficulty to selectedDaily,
                                transitionSpec = {
                                    val dir = if (targetState.first.ordinal >= initialState.first.ordinal) 1 else -1
                                    (slideInHorizontally { w -> dir * (w / 6) } + fadeIn()) togetherWith
                                        (slideOutHorizontally { w -> -dir * (w / 6) } + fadeOut())
                                },
                                label = "heroDailyAnim"
                            ) { (_, cardModel) ->
                                if (cardModel != null) {
                                    val puz = cardModel.item.puzzle
                                    val prog = cardModel.item.progress
                                    val filledKeys = prog?.cells?.keys ?: emptySet()
                                    val fraction = cardModel.filledFraction

                                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(20.dp),
                                                color = cs.surfaceContainerLowest,
                                                modifier = Modifier.size(100.dp)
                                            ) {
                                                GridMiniPreview(
                                                    grid = puz.grid,
                                                    filledKeys = filledKeys,
                                                    blockColor = gridColors.blockCell,
                                                    emptyColor = gridColors.emptyCell,
                                                    filledColor = cs.primary.copy(alpha = 0.72f),
                                                    modifier = Modifier.padding(9.dp)
                                                )
                                            }

                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = puz.title,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    color = cs.onSurface,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${puz.clues.size} palabras • ${puz.difficulty.dimensionLabel}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = cs.onSurfaceVariant
                                                )
                                                if (prog != null && (prog.cells.isNotEmpty() || prog.isCompleted)) {
                                                    LinearWavyProgressIndicator(
                                                        progress = { fraction },
                                                        modifier = Modifier.fillMaxWidth()
                                                    )
                                                    Text(
                                                        text = if (prog.isCompleted) {
                                                            "Resuelto en ${ShareResultFormatter.formatTime(prog.elapsedSeconds)}"
                                                        } else {
                                                            "${(fraction * 100).toInt()}% completado • ${ShareResultFormatter.formatTime(prog.elapsedSeconds)}"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.primary
                                                    )
                                                }
                                            }
                                        }

                                        Button(
                                            onClick = { onOpenPuzzle(puz.id, viewModel.getTodayIso()) },
                                            shapes = ButtonDefaults.shapes(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = when {
                                                    prog?.isCompleted == true -> "Ver tablero resuelto"
                                                    prog != null && prog.cells.isNotEmpty() -> "Continuar partida"
                                                    else -> "Jugar ahora"
                                                },
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                        }
                                    }
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(152.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        ContainedLoadingIndicator()
                                    }
                                }
                            }
                        }
                    }
                }

                // "Seguí jugando" Carousel
                if (uiState.inProgressPuzzles.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Seguí jugando",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onBackground
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(uiState.inProgressPuzzles, key = { it.item.puzzle.id }) { cardModel ->
                                    val puz = cardModel.item.puzzle
                                    val prog = cardModel.item.progress!!
                                    val frac = cardModel.filledFraction
                                    val cardInteraction = remember { MutableInteractionSource() }
                                    Surface(
                                        onClick = { onOpenPuzzle(puz.id, prog.dailyDateIso) },
                                        interactionSource = cardInteraction,
                                        shape = RoundedCornerShape(26.dp),
                                        color = cs.surfaceContainer,
                                        modifier = Modifier
                                            .width(214.dp)
                                            .expressivePressMotion(cardInteraction)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                GridMiniPreview(
                                                    grid = puz.grid,
                                                    filledKeys = prog.cells.keys,
                                                    blockColor = gridColors.blockCell,
                                                    emptyColor = gridColors.emptyCell,
                                                    filledColor = cs.primary,
                                                    modifier = Modifier.size(44.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = puz.title,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${puz.difficulty.displayName} • ${(frac * 100).toInt()}%",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = cs.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            LinearWavyProgressIndicator(
                                                progress = { frac },
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Infinite Mode Trio ("Modo Infinito")
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = cs.primary
                            )
                            Text(
                                text = "Modo Infinito",
                                style = MaterialTheme.typography.titleLarge,
                                color = cs.onBackground
                            )
                        }
                        Text(
                            text = "Generá crucigramas nuevos al instante.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val cards = listOf(
                                Triple(Difficulty.MINI, CruchigrammaShapesCatalog.ModeMini, cs.primaryContainer to cs.onPrimaryContainer),
                                Triple(Difficulty.CLASICO, CruchigrammaShapesCatalog.ModeClasico, cs.secondaryContainer to cs.onSecondaryContainer),
                                Triple(Difficulty.EXPERTO, CruchigrammaShapesCatalog.ModeExperto, cs.tertiaryContainer to cs.onTertiaryContainer)
                            )
                            for ((diff, poly, colors) in cards) {
                                val (bg, fg) = colors
                                val interaction = remember { MutableInteractionSource() }
                                Surface(
                                    onClick = {
                                        viewModel.startInfinitePuzzle(diff) { generated ->
                                            onOpenPuzzle(generated.id, null)
                                        }
                                    },
                                    interactionSource = interaction,
                                    shape = RoundedCornerShape(28.dp),
                                    color = bg,
                                    contentColor = fg,
                                    modifier = Modifier
                                        .weight(1f)
                                        .expressivePressMotion(interaction)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PolygonBadge(
                                            polygon = poly,
                                            containerColor = fg.copy(alpha = 0.14f),
                                            modifier = Modifier.size(52.dp)
                                        ) {
                                            Text(
                                                text = diff.dimensionLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = fg
                                            )
                                        }
                                        Text(
                                            text = diff.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "Generar",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fg.copy(alpha = 0.82f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Subtle footer card linking to the 13 companion games
                item {
                    val gamesInteraction = remember { MutableInteractionSource() }
                    Surface(
                        onClick = onOpenGamesHub,
                        interactionSource = gamesInteraction,
                        shape = RoundedCornerShape(26.dp),
                        color = cs.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .expressivePressMotion(gamesInteraction)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PolygonBadge(
                                polygon = CruchigrammaShapesCatalog.ModeClasico,
                                containerColor = cs.secondaryContainer,
                                modifier = Modifier.size(44.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Apps,
                                    contentDescription = null,
                                    tint = cs.onSecondaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "Otros juegos",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "$otherGamesSolvedToday/$otherGamesTotalCount diarios hoy • Letras, números y lógica",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = "Ver otros juegos",
                                tint = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isGeneratingInfinite,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.scrim.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = cs.surfaceContainerHigh,
                    tonalElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        ContainedLoadingIndicator()
                        Text(
                            text = "Armando nuevo tablero…",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        if (showTutorial) {
            CrosswordTutorialDialog(
                finishLabel = "¡Entendido!",
                onFinish = { showTutorial = false },
                onSkip = { showTutorial = false }
            )
        }
    }
}
