package com.cruchigramma.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon

@Composable
fun rememberExpressiveShape(polygon: RoundedPolygon): Shape {
    return polygon.toShape()
}

@Composable
fun PolygonBadge(
    polygon: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = rememberExpressiveShape(polygon)
    Box(
        modifier = modifier.clip(shape),
        contentAlignment = contentAlignment
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(color = containerColor)
        }
        content()
    }
}

@Composable
fun MorphingPolygonBadge(
    targetPolygon: RoundedPolygon,
    containerColor: Color,
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    var startPolygon by remember { mutableStateOf(targetPolygon) }
    var endPolygon by remember { mutableStateOf(targetPolygon) }
    val morph = remember(startPolygon, endPolygon) { Morph(startPolygon, endPolygon) }
    val progress = remember { Animatable(1f) }
    val path = remember { Path() }
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(targetPolygon) {
        if (targetPolygon !== endPolygon) {
            startPolygon = endPolygon
            endPolygon = targetPolygon
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = spatialSpec)
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = contentAlignment
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            path.reset()
            morph.toPath(progress = progress.value.coerceIn(0f, 1f), path = path)
            withTransform({
                scale(scaleX = size.width, scaleY = size.height, pivot = Offset.Zero)
            }) {
                drawPath(path = path, color = containerColor)
            }
        }
        content()
    }
}

@Composable
fun rememberExpressivePressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pressScale"
    )
    return scale
}

@Composable
fun Modifier.expressivePressMotion(interactionSource: MutableInteractionSource): Modifier {
    val scale = rememberExpressivePressScale(interactionSource)
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun GridMiniPreview(
    grid: List<String>,
    filledKeys: Set<String> = emptySet(),
    blockColor: Color,
    emptyColor: Color,
    filledColor: Color,
    modifier: Modifier = Modifier
) {
    val rows = grid.size
    val cols = grid.firstOrNull()?.length ?: 0
    if (rows == 0 || cols == 0) return

    val ratio = remember(cols, rows) { cols.toFloat() / rows.toFloat() }
    Canvas(modifier = modifier.aspectRatio(ratio)) {
        val gap = (size.width / cols) * 0.12f
        val cellW = (size.width - gap * (cols - 1)) / cols
        val cellH = (size.height - gap * (rows - 1)) / rows
        val radius = CornerRadius(cellW * 0.22f, cellH * 0.22f)

        for (r in 0 until rows) {
            val rowStr = grid[r]
            for (c in 0 until cols) {
                val ch = rowStr.getOrNull(c) ?: '#'
                val color = when {
                    ch == '#' -> blockColor
                    filledKeys.contains("$r,$c") -> filledColor
                    else -> emptyColor
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * (cellW + gap), r * (cellH + gap)),
                    size = Size(cellW, cellH),
                    cornerRadius = radius
                )
            }
        }
    }
}

object CruchigrammaShapesCatalog {
    val StreakBadge: RoundedPolygon get() = MaterialShapes.Sunny
    val CleanMedal: RoundedPolygon get() = MaterialShapes.Cookie9Sided
    val VictoryBurst: RoundedPolygon get() = MaterialShapes.SoftBurst
    val ModeMini: RoundedPolygon get() = MaterialShapes.Clover4Leaf
    val ModeClasico: RoundedPolygon get() = MaterialShapes.Cookie6Sided
    val ModeExperto: RoundedPolygon get() = MaterialShapes.Gem
}
