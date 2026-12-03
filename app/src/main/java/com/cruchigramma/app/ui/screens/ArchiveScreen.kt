package com.cruchigramma.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.ExpressiveSegmentedCard
import com.cruchigramma.app.ui.components.GridMiniPreview
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.segmentedPosition
import com.cruchigramma.app.ui.theme.rememberGridColors

@Composable
fun ArchiveScreen(
    viewModel: ArchiveViewModel,
    onOpenPuzzle: (puzzleId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val gridColors = rememberGridColors()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importIpuz(context.contentResolver, uri) { importedId ->
                onOpenPuzzle(importedId)
            }
        }
    }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeMessage()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Archivo") },
                subtitle = { Text("${uiState.items.size} crucigramas disponibles") },
                actions = {
                    FilledTonalButton(
                        onClick = { importLauncher.launch(arrayOf("*/*")) },
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Importar .ipuz")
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            // Connected Expressive ButtonGroup for difficulty
            val diffOptions: List<Pair<Difficulty?, String>> = listOf(
                null to "Todos",
                Difficulty.MINI to Difficulty.MINI.displayName,
                Difficulty.CLASICO to Difficulty.CLASICO.displayName,
                Difficulty.EXPERTO to Difficulty.EXPERTO.displayName
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                diffOptions.forEachIndexed { idx, (diff, label) ->
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        diffOptions.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    }
                    ToggleButton(
                        checked = uiState.selectedDifficulty == diff,
                        onCheckedChange = { checked ->
                            if (checked) {
                                viewModel.selectDifficulty(diff)
                            } else if (diff != null) {
                                viewModel.selectDifficulty(null)
                            }
                        },
                        shapes = shapes,
                        colors = ToggleButtonDefaults.colors(
                            containerColor = cs.surfaceContainerHigh
                        ),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(ArchiveStatusFilter.entries) { status ->
                    val selected = uiState.selectedStatus == status
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectStatus(status) },
                        leadingIcon = if (selected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        label = { Text(status.label) }
                    )
                }
            }

            if (uiState.items.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        PolygonBadge(
                            polygon = CruchigrammaShapesCatalog.VictoryBurst,
                            containerColor = cs.secondaryContainer,
                            modifier = Modifier.size(76.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GridOn,
                                contentDescription = null,
                                tint = cs.onSecondaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "No hay tableros en este filtro",
                            style = MaterialTheme.typography.titleMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    itemsIndexed(uiState.items, key = { _, m -> m.item.puzzle.id }) { idx, model ->
                        val puz = model.item.puzzle
                        val prog = model.item.progress
                        val filled = prog?.cells?.keys ?: emptySet()
                        val frac = model.filledFraction

                        ExpressiveSegmentedCard(
                            position = segmentedPosition(idx, uiState.items.size),
                            onClick = { onOpenPuzzle(puz.id) },
                            modifier = Modifier.animateItem()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = cs.surfaceContainerLowest,
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    GridMiniPreview(
                                        grid = puz.grid,
                                        filledKeys = filled,
                                        blockColor = gridColors.blockCell,
                                        emptyColor = gridColors.emptyCell,
                                        filledColor = cs.primary,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cs.secondaryContainer,
                                            contentColor = cs.onSecondaryContainer
                                        ) {
                                            Text(
                                                text = puz.difficulty.displayName,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = puz.source.badgeLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = puz.title,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (prog != null && (prog.cells.isNotEmpty() || prog.isCompleted)) {
                                        LinearWavyProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Text(
                                            text = if (prog.isCompleted) {
                                                "Resuelto • ${ShareResultFormatter.formatTime(prog.elapsedSeconds)}"
                                            } else {
                                                "${(frac * 100).toInt()}% • ${ShareResultFormatter.formatTime(prog.elapsedSeconds)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary
                                        )
                                    } else {
                                        Text(
                                            text = "${puz.clues.size} pistas • ${puz.difficulty.dimensionLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }

                                if (prog?.isCompleted == true) {
                                    if (prog.isCleanSolve) {
                                        PolygonBadge(
                                            polygon = CruchigrammaShapesCatalog.CleanMedal,
                                            containerColor = cs.tertiaryContainer,
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = "Partida limpia",
                                                tint = cs.onTertiaryContainer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Completado",
                                            tint = cs.tertiary,
                                            modifier = Modifier.size(22.dp)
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
}
