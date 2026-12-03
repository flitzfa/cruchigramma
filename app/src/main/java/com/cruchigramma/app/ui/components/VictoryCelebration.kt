package com.cruchigramma.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.PuzzleProgressState
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun VictoryCelebrationDialog(
    puzzle: CrosswordPuzzle,
    progress: PuzzleProgressState,
    currentStreak: Int,
    onShare: () -> Unit,
    onPlayAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "victoryAnim")
    val spinAngle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "badgeSpin"
    )
    val confettiPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "confetti"
    )

    val enterScale = remember { Animatable(0.75f) }
    val enterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        enterScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }
    LaunchedEffect(Unit) {
        enterAlpha.animateTo(1f, animationSpec = tween(220))
    }

    val particles = remember {
        val rng = Random(42)
        List(26) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                rng.nextInt(3)
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = cs.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                    alpha = enterAlpha.value
                }
        ) {
            Box {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val palette = listOf(cs.primary, cs.tertiary, cs.secondary)
                    for ((px, speed, colorIdx) in particles) {
                        val yFrac = (confettiPhase * (0.8f + speed * 0.6f) + speed) % 1f
                        val xDrift = sin((yFrac + px) * 6.28f) * 14f
                        drawRect(
                            color = palette[colorIdx].copy(alpha = 0.25f),
                            topLeft = Offset(px * size.width + xDrift, yFrac * size.height),
                            size = Size(8.dp.toPx(), 5.dp.toPx())
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        PolygonBadge(
                            polygon = CruchigrammaShapesCatalog.VictoryBurst,
                            containerColor = cs.primaryContainer,
                            modifier = Modifier
                                .size(92.dp)
                                .graphicsLayer { rotationZ = spinAngle }
                        ) {}
                        Icon(
                            imageVector = if (progress.isCleanSolve) Icons.Rounded.AutoAwesome else Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = cs.onPrimaryContainer,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = if (progress.isCleanSolve) "¡Impecable!" else "¡Tablero completo!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = cs.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "${puzzle.title} • ${puzzle.difficulty.displayName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = cs.surfaceContainerHigh,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = cs.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ShareResultFormatter.formatTime(progress.elapsedSeconds),
                                    style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                                    color = cs.onSurface
                                )
                                Text(
                                    text = "Tiempo",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurfaceVariant
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (progress.isCleanSolve) cs.tertiaryContainer else cs.secondaryContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (currentStreak > 0) Icons.Rounded.LocalFireDepartment else Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (progress.isCleanSolve) cs.onTertiaryContainer else cs.onSecondaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (progress.isCleanSolve) "Limpia" else "Con ayudas",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (progress.isCleanSolve) cs.onTertiaryContainer else cs.onSecondaryContainer
                                )
                                Text(
                                    text = if (currentStreak > 0) "Racha: $currentStreak d" else "Resolución",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = (if (progress.isCleanSolve) cs.onTertiaryContainer else cs.onSecondaryContainer).copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Button(
                        onClick = onShare,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compartir resultado")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Ver tablero")
                        }
                        FilledTonalButton(
                            onClick = onPlayAnother,
                            shapes = ButtonDefaults.shapes(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Jugar otro")
                        }
                    }
                }
            }
        }
    }
}
