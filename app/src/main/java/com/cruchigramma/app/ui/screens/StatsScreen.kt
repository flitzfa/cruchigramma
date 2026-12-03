package com.cruchigramma.app.ui.screens

import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.RoundedPolygon
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.model.Difficulty
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.ExpressiveSectionHeader
import com.cruchigramma.app.ui.components.ExpressiveSegmentedCard
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.segmentedPosition
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import java.time.LocalDate

@Composable
fun StatsScreen(
    viewModel: StatsViewModel,
    modifier: Modifier = Modifier
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val arcadeStats by viewModel.arcadeStats.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    val animStreak by animateIntAsState(stats.currentStreak, label = "streak")
    val animBestStreak by animateIntAsState(stats.bestStreak, label = "bestStreak")
    val animSolved by animateIntAsState(stats.totalSolved, label = "solved")
    val animCleanPct by animateIntAsState(stats.cleanSolvePercentage, label = "cleanPct")

    Scaffold(
        containerColor = cs.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Estadísticas") },
                subtitle = { Text("Tu historial 100% privado en este dispositivo") },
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
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Bento Grid 2x2
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoStatCard(
                            value = "$animStreak",
                            label = "Racha actual",
                            icon = Icons.Rounded.LocalFireDepartment,
                            polygon = CruchigrammaShapesCatalog.StreakBadge,
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        BentoStatCard(
                            value = "$animBestStreak",
                            label = "Mejor racha",
                            icon = Icons.Rounded.EmojiEvents,
                            polygon = CruchigrammaShapesCatalog.ModeClasico,
                            containerColor = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BentoStatCard(
                            value = "$animSolved",
                            label = "Resueltos",
                            icon = Icons.Rounded.CheckCircle,
                            polygon = CruchigrammaShapesCatalog.ModeMini,
                            containerColor = cs.surfaceContainerHigh,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f)
                        )

                        // Expressive Circular Wavy ring card for Clean Solves
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = cs.tertiaryContainer,
                            contentColor = cs.onTertiaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(50.dp)
                                ) {
                                    CircularWavyProgressIndicator(
                                        progress = { stats.cleanSolvePercentage / 100f },
                                        color = cs.onTertiaryContainer,
                                        trackColor = cs.onTertiaryContainer.copy(alpha = 0.2f),
                                        modifier = Modifier.size(50.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = cs.onTertiaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = "$animCleanPct%",
                                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.displayMedium.fontSize),
                                    color = cs.onTertiaryContainer
                                )
                                Text(
                                    text = "Partidas limpias",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = cs.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // Segmented List per difficulty
            item {
                Column {
                    ExpressiveSectionHeader("Por tamaño de tablero")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        stats.perDifficulty.forEachIndexed { idx, ds ->
                            val cleanRatio = if (ds.solvedCount == 0) 0f else (ds.cleanSolvedCount.toFloat() / ds.solvedCount)
                            val poly = when (ds.difficulty) {
                                Difficulty.MINI -> CruchigrammaShapesCatalog.ModeMini
                                Difficulty.CLASICO -> CruchigrammaShapesCatalog.ModeClasico
                                Difficulty.EXPERTO -> CruchigrammaShapesCatalog.ModeExperto
                            }
                            ExpressiveSegmentedCard(
                                position = segmentedPosition(idx, stats.perDifficulty.size)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        PolygonBadge(
                                            polygon = poly,
                                            containerColor = cs.secondaryContainer,
                                            modifier = Modifier.size(38.dp)
                                        ) {
                                            Text(
                                                text = "${ds.difficulty.gridSize}",
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = cs.onSecondaryContainer
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "${ds.difficulty.displayName} (${ds.difficulty.dimensionLabel})",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = cs.onSurface
                                            )
                                            Text(
                                                text = "${ds.solvedCount} resueltos",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = cs.primary
                                            )
                                        }
                                    }

                                    LinearWavyProgressIndicator(
                                        progress = { cleanRatio },
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        MetricColumn(
                                            label = "Limpias",
                                            value = "${ds.cleanSolvedCount}"
                                        )
                                        MetricColumn(
                                            label = "Mejor tiempo",
                                            value = ds.bestTimeSeconds?.let { ShareResultFormatter.formatTime(it) } ?: "--:--"
                                        )
                                        MetricColumn(
                                            label = "Promedio",
                                            value = ds.averageTimeSeconds?.let { ShareResultFormatter.formatTime(it) } ?: "--:--"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Arcade & Daily Suite Stats
            item {
                val todayIso = LocalDate.now().toString()
                val arcadeGames = MiniGameId.entries.filter { it != MiniGameId.CRUCIGRAMA }
                val playedGames = arcadeGames.filter { arcadeStats.recordFor(it).solvedCount > 0 }
                Column {
                    ExpressiveSectionHeader("Juegos de letras y números")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ExpressiveSegmentedCard(
                            position = if (playedGames.isEmpty()) com.cruchigramma.app.ui.components.SegmentedPosition.Single
                            else com.cruchigramma.app.ui.components.SegmentedPosition.Top
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                MetricColumn(
                                    label = "Partidas resueltas",
                                    value = "${arcadeStats.totalSolved}"
                                )
                                MetricColumn(
                                    label = "Diarios de hoy",
                                    value = "${arcadeStats.dailySolvedCount(todayIso)}/${arcadeGames.size}"
                                )
                                MetricColumn(
                                    label = "Juegos probados",
                                    value = "${playedGames.size}/${arcadeGames.size}"
                                )
                            }
                        }

                        playedGames.forEachIndexed { idx, gId ->
                            val rec = arcadeStats.recordFor(gId)
                            ExpressiveSegmentedCard(
                                position = if (idx == playedGames.lastIndex) com.cruchigramma.app.ui.components.SegmentedPosition.Bottom
                                else com.cruchigramma.app.ui.components.SegmentedPosition.Middle
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = gId.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = cs.onSurface
                                        )
                                        Text(
                                            text = "${rec.solvedCount} resueltas",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = cs.primary
                                        )
                                    }
                                    Text(
                                        text = rec.bestTimeSeconds?.let { ShareResultFormatter.formatTime(it) } ?: "--:--",
                                        style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleSmall.fontSize),
                                        color = cs.onSurfaceVariant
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

@Composable
private fun BentoStatCard(
    value: String,
    label: String,
    icon: ImageVector,
    polygon: RoundedPolygon,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PolygonBadge(
                polygon = polygon,
                containerColor = contentColor.copy(alpha = 0.14f),
                modifier = Modifier.size(50.dp)
            ) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            }
            Text(
                text = value,
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.displayMedium.fontSize),
                color = contentColor
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun MetricColumn(label: String, value: String) {
    Column {
        Text(
            text = value,
            style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize),
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
