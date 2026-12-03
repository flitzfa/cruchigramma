package com.cruchigramma.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cruchigramma.app.model.CellUserState
import com.cruchigramma.app.model.CellValidationState
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.GridPosition
import com.cruchigramma.app.model.PuzzleProgressState
import com.cruchigramma.app.ui.theme.LocalCruchigrammaDarkTheme
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import com.cruchigramma.app.ui.theme.rememberGridColors
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor

private val SPANISH_GLYPHS = ('A'..'Z').toList() + 'Ñ'
private const val ENTER_DURATION_NS = 240_000_000L
private const val EXIT_DURATION_NS = 165_000_000L

private enum class GlyphAnimKind {
    ENTER,
    EXIT
}

private class GlyphTransition(
    val pos: GridPosition,
    val letter: Char,
    val isPencil: Boolean,
    val isWrong: Boolean,
    val kind: GlyphAnimKind,
    val delayNanos: Long = 0L,
    var startTimeNanos: Long = -1L
)

private class GridGlyphAnimator {
    private var initialized = false
    private var lastCells: Map<String, CellUserState> = emptyMap()
    val transitions = mutableListOf<GlyphTransition>()
    var hasActiveAnimations by mutableStateOf(false)
        private set
    var frameNanos by mutableLongStateOf(0L)
        private set

    fun syncCells(currentCells: Map<String, CellUserState>) {
        if (!initialized) {
            lastCells = currentCells
            initialized = true
            return
        }
        if (currentCells === lastCells) return

        val candidateKeys = buildList {
            for (k in lastCells.keys) {
                val oldS = lastCells[k]
                val newS = currentCells[k]
                if (oldS?.letter != newS?.letter || oldS?.isPencil != newS?.isPencil) {
                    add(k)
                }
            }
            for (k in currentCells.keys) {
                if (k !in lastCells && currentCells[k]?.letter != null) {
                    add(k)
                }
            }
        }

        if (candidateKeys.isEmpty()) {
            lastCells = currentCells
            return
        }

        // Bulk updates (Reset / Reveal full board) settle immediately without stagger clutter
        if (candidateKeys.size > 18) {
            transitions.clear()
            lastCells = currentCells
            hasActiveAnimations = false
            return
        }

        val sortedChanged = candidateKeys.mapNotNull { key ->
            parseGridKey(key)?.let { pos -> pos to key }
        }.sortedWith(compareBy({ it.first.row }, { it.first.col }))

        val staggerStepNs = if (sortedChanged.size > 2) 24_000_000L else 0L
        sortedChanged.forEachIndexed { idx, (pos, key) ->
            val oldS = lastCells[key]
            val newS = currentCells[key]
            val oldLetter = oldS?.letter
            val newLetter = newS?.letter
            val delayNs = idx * staggerStepNs

            if (oldLetter != newLetter) {
                transitions.removeAll { it.pos == pos && it.kind == GlyphAnimKind.EXIT }
                if (oldLetter != null) {
                    transitions.add(
                        GlyphTransition(
                            pos = pos,
                            letter = oldLetter,
                            isPencil = oldS.isPencil,
                            isWrong = oldS.validation == CellValidationState.CHECKED_WRONG,
                            kind = GlyphAnimKind.EXIT,
                            delayNanos = delayNs
                        )
                    )
                }
            }

            transitions.removeAll { it.pos == pos && it.kind == GlyphAnimKind.ENTER }
            if (newLetter != null && (oldS == null || oldS.letter != newLetter || oldS.isPencil != newS.isPencil)) {
                transitions.add(
                    GlyphTransition(
                        pos = pos,
                        letter = newLetter,
                        isPencil = newS.isPencil,
                        isWrong = newS.validation == CellValidationState.CHECKED_WRONG,
                        kind = GlyphAnimKind.ENTER,
                        delayNanos = delayNs
                    )
                )
            }
        }

        lastCells = currentCells
        hasActiveAnimations = transitions.isNotEmpty()
    }

    fun onFrame(nowNanos: Long) {
        val iterator = transitions.iterator()
        while (iterator.hasNext()) {
            val t = iterator.next()
            if (t.startTimeNanos < 0L) {
                // Start slightly ahead so the first frame callback already advances smoothly
                t.startTimeNanos = nowNanos - 10_000_000L
            }
            val duration = if (t.kind == GlyphAnimKind.ENTER) ENTER_DURATION_NS else EXIT_DURATION_NS
            if (nowNanos - t.startTimeNanos - t.delayNanos >= duration) {
                iterator.remove()
            }
        }
        frameNanos = nowNanos
        hasActiveAnimations = transitions.isNotEmpty()
    }

    fun findTransition(pos: GridPosition, kind: GlyphAnimKind): GlyphTransition? {
        for (i in 0 until transitions.size) {
            val t = transitions[i]
            if (t.pos == pos && t.kind == kind) return t
        }
        return null
    }

    private fun parseGridKey(key: String): GridPosition? {
        val comma = key.indexOf(',')
        if (comma <= 0 || comma >= key.length - 1) return null
        val r = key.substring(0, comma).toIntOrNull() ?: return null
        val c = key.substring(comma + 1).toIntOrNull() ?: return null
        return GridPosition(r, c)
    }
}

@Composable
fun CrosswordGrid(
    puzzle: CrosswordPuzzle,
    progress: PuzzleProgressState,
    selectedPosition: GridPosition?,
    activeWordCells: Set<GridPosition>,
    celebratingWordCells: List<GridPosition>,
    activeDirection: Direction = Direction.ACROSS,
    isPencilMode: Boolean = false,
    isDarkTheme: Boolean = LocalCruchigrammaDarkTheme.current,
    isPaused: Boolean = false,
    onCellTap: (GridPosition) -> Unit,
    modifier: Modifier = Modifier
) {
    val gridColors = rememberGridColors(isDarkTheme)
    val cs = MaterialTheme.colorScheme
    val clueNumbers = remember(puzzle) { puzzle.clueNumbers }
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val textMeasurer = rememberTextMeasurer(cacheSize = 256)

    val scaleAnim = remember(puzzle.id) { Animatable(1f) }
    val panAnim = remember(puzzle.id) { Animatable(Offset.Zero, Offset.VectorConverter) }

    // Zero-flicker frame animator driving simultaneous typing, overwriting, and deleting glyph transitions
    val glyphAnimator = remember(puzzle.id) { GridGlyphAnimator() }
    SideEffect {
        glyphAnimator.syncCells(progress.cells)
    }
    LaunchedEffect(glyphAnimator, glyphAnimator.hasActiveAnimations) {
        if (!glyphAnimator.hasActiveAnimations) return@LaunchedEffect
        while (glyphAnimator.hasActiveAnimations) {
            withFrameNanos { nowNanos ->
                glyphAnimator.onFrame(nowNanos)
            }
        }
    }

    // Smoothly gliding spring focus cursor (both fill & border)
    val hasSelection = selectedPosition != null && !isPaused
    val targetRow = selectedPosition?.row?.toFloat() ?: 0f
    val targetCol = selectedPosition?.col?.toFloat() ?: 0f
    val focusSpring = remember {
        spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 1200f
        )
    }
    val animatedRow by animateFloatAsState(
        targetValue = targetRow,
        animationSpec = focusSpring,
        label = "focusRow"
    )
    val animatedCol by animateFloatAsState(
        targetValue = targetCol,
        animationSpec = focusSpring,
        label = "focusCol"
    )

    // Staggered word-completion wave
    val waveProgress = remember { Animatable(0f) }
    LaunchedEffect(celebratingWordCells) {
        if (celebratingWordCells.isNotEmpty()) {
            waveProgress.snapTo(0f)
            waveProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
        } else {
            waveProgress.snapTo(0f)
        }
    }

    val numberFontSize = remember(puzzle.width) {
        when {
            puzzle.width <= 8 -> 10.sp
            puzzle.width <= 11 -> 8.5.sp
            else -> 7.5.sp
        }
    }
    val letterFontSize = remember(puzzle.width) {
        when {
            puzzle.width <= 8 -> 22.sp
            puzzle.width <= 11 -> 17.sp
            else -> 14.sp
        }
    }
    val baseNumberStyle = remember(numberFontSize) {
        TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = numberFontSize,
            lineHeight = numberFontSize
        )
    }
    val baseInkStyle = remember(letterFontSize) {
        TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = letterFontSize
        )
    }
    val basePencilStyle = remember(letterFontSize) {
        TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Medium,
            fontStyle = FontStyle.Italic,
            fontSize = (letterFontSize.value * 0.86f).sp
        )
    }

    // Pre-measure clue numbers and all Spanish glyphs once for 0-allocation 120 FPS draw frames
    val measuredNumbers = remember(clueNumbers, baseNumberStyle) {
        clueNumbers.values.distinct().associateWith { num ->
            textMeasurer.measure(num.toString(), style = baseNumberStyle)
        }
    }
    val measuredInkLetters = remember(baseInkStyle) {
        SPANISH_GLYPHS.associateWith { ch ->
            textMeasurer.measure(ch.toString(), style = baseInkStyle)
        }
    }
    val measuredPencilLetters = remember(basePencilStyle) {
        SPANISH_GLYPHS.associateWith { ch ->
            textMeasurer.measure(ch.toString(), style = basePencilStyle)
        }
    }

    val dashedFocusStroke = remember(density) {
        with(density) {
            Stroke(
                width = 2.4.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.5.dp.toPx()), 0f)
            )
        }
    }
    val solidFocusStroke = remember(density) {
        with(density) { Stroke(width = 2.4.dp.toPx()) }
    }

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val boardMaxSidePx = with(density) { minOf(maxWidth, maxHeight).toPx() }
        val boardSideDp = minOf(maxWidth, maxHeight)
        val innerPadDp = 6.dp
        val innerPadPx = with(density) { innerPadDp.toPx() }
        val gridAreaPx = (boardMaxSidePx - innerPadPx * 2f).coerceAtLeast(1f)

        val cellWidthPx = gridAreaPx / puzzle.width
        val cellHeightPx = gridAreaPx / puzzle.height

        fun clampOffset(candidate: Offset, targetScale: Float): Offset {
            val maxPan = ((targetScale - 1f) * boardMaxSidePx) / 2f
            return Offset(
                x = candidate.x.coerceIn(-maxPan, maxPan),
                y = candidate.y.coerceIn(-maxPan, maxPan)
            )
        }

        // Auto-pan zoomed viewport smoothly if active selection steps near/past edge
        LaunchedEffect(selectedPosition, puzzle.id) {
            val currentScale = scaleAnim.value
            if (currentScale > 1.04f && selectedPosition != null && !isPaused) {
                val cellCenterLocalX = innerPadPx + (selectedPosition.col + 0.5f) * cellWidthPx
                val cellCenterLocalY = innerPadPx + (selectedPosition.row + 0.5f) * cellHeightPx
                val halfBoard = boardMaxSidePx / 2f
                val relX = cellCenterLocalX - halfBoard
                val relY = cellCenterLocalY - halfBoard
                val curPan = panAnim.value
                val screenRelX = relX * currentScale + curPan.x
                val screenRelY = relY * currentScale + curPan.y
                val safeHalfExtent = halfBoard * 0.68f
                var targetPanX = curPan.x
                var targetPanY = curPan.y
                if (screenRelX > safeHalfExtent) targetPanX -= (screenRelX - safeHalfExtent)
                else if (screenRelX < -safeHalfExtent) targetPanX -= (screenRelX + safeHalfExtent)
                if (screenRelY > safeHalfExtent) targetPanY -= (screenRelY - safeHalfExtent)
                else if (screenRelY < -safeHalfExtent) targetPanY -= (screenRelY + safeHalfExtent)
                val clamped = clampOffset(Offset(targetPanX, targetPanY), currentScale)
                if ((clamped - curPan).getDistanceSquared() > 4f) {
                    panAnim.animateTo(
                        targetValue = clamped,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(boardSideDp)
                .clip(RoundedCornerShape(22.dp))
                .background(gridColors.boardFrameBackground)
                .border(1.5.dp, gridColors.boardFrameBorder, RoundedCornerShape(22.dp))
                .pointerInput(puzzle.id, boardMaxSidePx) {
                    detectTransformGestures { centroid, pan, zoom, _ ->
                        val prevScale = scaleAnim.value
                        val prevPan = panAnim.value
                        val nextScale = (prevScale * zoom).coerceIn(1f, 2.6f)
                        val center = Offset(boardMaxSidePx / 2f, boardMaxSidePx / 2f)
                        val centroidDelta = centroid - center
                        val zoomShift = if (prevScale > 0f) {
                            (centroidDelta - prevPan) * (1f - nextScale / prevScale)
                        } else {
                            Offset.Zero
                        }
                        val nextOffset = if (nextScale <= 1.01f) {
                            Offset.Zero
                        } else {
                            clampOffset(prevPan + pan + zoomShift, nextScale)
                        }
                        scope.launch(start = CoroutineStart.UNDISPATCHED) {
                            scaleAnim.snapTo(nextScale)
                            panAnim.snapTo(nextOffset)
                        }
                    }
                }
                .pointerInput(puzzle.id, boardMaxSidePx, puzzle.width, puzzle.height) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val curScale = scaleAnim.value
                            val curPan = panAnim.value
                            val center = Offset(boardMaxSidePx / 2f, boardMaxSidePx / 2f)
                            val untransformed = (tapOffset - center - curPan) / curScale + center
                            val localX = untransformed.x - innerPadPx
                            val localY = untransformed.y - innerPadPx
                            if (localX >= 0f && localY >= 0f && localX < gridAreaPx && localY < gridAreaPx) {
                                val col = floor(localX / cellWidthPx).toInt().coerceIn(0, puzzle.width - 1)
                                val row = floor(localY / cellHeightPx).toInt().coerceIn(0, puzzle.height - 1)
                                val tapped = GridPosition(row, col)
                                if (!puzzle.isBlock(row, col)) {
                                    onCellTap(tapped)
                                }
                            }
                        }
                    )
                }
                .padding(innerPadDp)
        ) {
            val revealPath = remember { Path() }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = scaleAnim.value
                        val p = panAnim.value
                        scaleX = s
                        scaleY = s
                        translationX = p.x
                        translationY = p.y
                        transformOrigin = TransformOrigin.Center
                    }
            ) {
                val clockNanos = glyphAnimator.frameNanos
                val cellW = size.width / puzzle.width
                val cellH = size.height / puzzle.height
                val gap = (if (puzzle.width >= 12) 1.dp else 1.5.dp).toPx()
                val cellCorner = (if (puzzle.width >= 12) 4.dp else 6.dp).toPx()
                val cr = CornerRadius(cellCorner, cellCorner)
                val borderStroke = Stroke(width = 0.75.dp.toPx())
                val numberPadX = 2.5.dp.toPx()
                val numberPadY = 1.5.dp.toPx()
                val letterTopShift = 3.dp.toPx()
                val wrongStroke = 2.0.dp.toPx()
                val enterMaxOffsetY = 4.dp.toPx()
                val exitMaxOffsetY = 3.5.dp.toPx()
                val boxW = cellW - gap
                val boxH = cellH - gap
                val hasActiveTransitions = glyphAnimator.hasActiveAnimations

                fun waveScaleFor(pos: GridPosition): Float {
                    if (celebratingWordCells.isEmpty()) return 1f
                    val wave = waveProgress.value
                    if (wave <= 0f || wave >= 1f) return 1f
                    val wIdx = celebratingWordCells.indexOf(pos)
                    if (wIdx < 0) return 1f
                    val peakCenter = (wIdx.toFloat() / maxOf(1, celebratingWordCells.size - 1)) * 0.65f + 0.12f
                    val dist = wave - peakCenter
                    val bump = exp(-(dist * dist) * 55f)
                    return 1f + 0.14f * bump
                }

                // Pass 1: Base cell backgrounds & borders (focused cell uses activeWordCell underneath gliding focus fill)
                for (r in 0 until puzzle.height) {
                    for (c in 0 until puzzle.width) {
                        val pos = GridPosition(r, c)
                        val isBlock = puzzle.isBlock(r, c)
                        val cellState = progress.cellAt(pos)
                        val isInActiveWord = pos in activeWordCells

                        val baseLeft = c * cellW + gap * 0.5f
                        val baseTop = r * cellH + gap * 0.5f
                        val cellScale = if (!isBlock) waveScaleFor(pos) else 1f

                        val cellBg = when {
                            isBlock -> gridColors.blockCell
                            cellState.validation == CellValidationState.CHECKED_WRONG -> gridColors.wrongCell
                            isInActiveWord -> gridColors.activeWordCell
                            else -> gridColors.emptyCell
                        }

                        withTransform({
                            if (cellScale != 1f) {
                                scale(
                                    scaleX = cellScale,
                                    scaleY = cellScale,
                                    pivot = Offset(baseLeft + boxW / 2f, baseTop + boxH / 2f)
                                )
                            }
                        }) {
                            drawRoundRect(
                                color = cellBg,
                                topLeft = Offset(baseLeft, baseTop),
                                size = Size(boxW, boxH),
                                cornerRadius = cr
                            )
                            if (!isBlock) {
                                drawRoundRect(
                                    color = gridColors.gridLine,
                                    topLeft = Offset(baseLeft, baseTop),
                                    size = Size(boxW, boxH),
                                    cornerRadius = cr,
                                    style = borderStroke
                                )
                            }
                        }
                    }
                }

                // Pass 2: Smoothly gliding focus fill background
                val focusLeft = animatedCol * cellW + gap * 0.5f
                val focusTop = animatedRow * cellH + gap * 0.5f
                val activePos = selectedPosition
                if (activePos != null && !isPaused) {
                    val selectedIsWrong =
                        progress.cellAt(activePos).validation == CellValidationState.CHECKED_WRONG
                    drawRoundRect(
                        color = gridColors.focusedCell.copy(alpha = if (selectedIsWrong) 0.52f else 0.94f),
                        topLeft = Offset(focusLeft, focusTop),
                        size = Size(boxW, boxH),
                        cornerRadius = cr
                    )
                }

                // Pass 3: Validation markers, ink-bloom/erase washes, clue numbers, active & exiting letters
                if (!isPaused) {
                    for (r in 0 until puzzle.height) {
                        for (c in 0 until puzzle.width) {
                            if (puzzle.isBlock(r, c)) continue
                            val pos = GridPosition(r, c)
                            val cellState = progress.cellAt(pos)
                            val isFocused = pos == selectedPosition
                            val baseLeft = c * cellW + gap * 0.5f
                            val baseTop = r * cellH + gap * 0.5f
                            val cellScale = waveScaleFor(pos)

                            val enterTrans = if (hasActiveTransitions) {
                                glyphAnimator.findTransition(pos, GlyphAnimKind.ENTER)
                            } else null
                            val exitTrans = if (hasActiveTransitions) {
                                glyphAnimator.findTransition(pos, GlyphAnimKind.EXIT)
                            } else null

                            withTransform({
                                if (cellScale != 1f) {
                                    scale(
                                        scaleX = cellScale,
                                        scaleY = cellScale,
                                        pivot = Offset(baseLeft + boxW / 2f, baseTop + boxH / 2f)
                                    )
                                }
                            }) {
                                // Validation mark behind letter
                                when (cellState.validation) {
                                    CellValidationState.CHECKED_WRONG -> {
                                        drawLine(
                                            color = cs.error.copy(alpha = 0.54f),
                                            start = Offset(baseLeft + boxW * 0.85f, baseTop + boxH * 0.15f),
                                            end = Offset(baseLeft + boxW * 0.15f, baseTop + boxH * 0.85f),
                                            strokeWidth = wrongStroke,
                                            cap = StrokeCap.Round
                                        )
                                    }
                                    CellValidationState.REVEALED -> {
                                        revealPath.reset()
                                        revealPath.moveTo(baseLeft + boxW, baseTop)
                                        revealPath.lineTo(baseLeft + boxW * 0.72f, baseTop)
                                        revealPath.lineTo(baseLeft + boxW, baseTop + boxH * 0.28f)
                                        revealPath.close()
                                        drawPath(revealPath, color = gridColors.revealedAccent)
                                    }
                                    CellValidationState.CHECKED_CORRECT -> {
                                        drawCircle(
                                            color = gridColors.correctDot,
                                            radius = minOf(boxW, boxH) * 0.08f,
                                            center = Offset(baseLeft + boxW * 0.84f, baseTop + boxH * 0.18f)
                                        )
                                    }
                                    CellValidationState.NONE -> Unit
                                }

                                val clueNum = clueNumbers[pos]
                                val extraY = if (clueNum != null) letterTopShift else 0f

                                // Exiting ghost glyph animation (erased or overwritten letter melting cleanly away)
                                if (exitTrans != null) {
                                    val rawElapsed = if (exitTrans.startTimeNanos < 0L) 0L
                                    else (clockNanos - exitTrans.startTimeNanos - exitTrans.delayNanos)
                                    if (rawElapsed >= 0L) {
                                        val p = (rawElapsed.toFloat() / EXIT_DURATION_NS).coerceIn(0f, 1f)
                                        val eased = 1f - (1f - p) * (1f - p) * (1f - p)
                                        val exitAlpha = (1f - eased).coerceIn(0f, 1f)
                                        val exitScale = 1f - 0.50f * eased
                                        val exitOffsetY = eased * exitMaxOffsetY

                                        if (cellState.letter == null && exitAlpha > 0.02f) {
                                            drawRoundRect(
                                                color = cs.outlineVariant.copy(alpha = exitAlpha * 0.15f),
                                                topLeft = Offset(baseLeft, baseTop),
                                                size = Size(boxW, boxH),
                                                cornerRadius = cr
                                            )
                                        }

                                        if (exitAlpha > 0.01f) {
                                            val ghostLayout = if (exitTrans.isPencil) {
                                                measuredPencilLetters[exitTrans.letter]
                                                    ?: textMeasurer.measure(exitTrans.letter.toString(), style = basePencilStyle)
                                            } else {
                                                measuredInkLetters[exitTrans.letter]
                                                    ?: textMeasurer.measure(exitTrans.letter.toString(), style = baseInkStyle)
                                            }
                                            val ghostBaseColor = when {
                                                exitTrans.isWrong -> gridColors.wrongInk
                                                exitTrans.isPencil -> gridColors.letterPencil
                                                isFocused -> cs.onPrimaryContainer
                                                else -> gridColors.letterInk
                                            }
                                            val gx = baseLeft + (boxW - ghostLayout.size.width) / 2f
                                            val gy = baseTop + (boxH - ghostLayout.size.height) / 2f + extraY + exitOffsetY
                                            withTransform({
                                                scale(
                                                    scaleX = exitScale,
                                                    scaleY = exitScale,
                                                    pivot = Offset(
                                                        baseLeft + boxW / 2f,
                                                        baseTop + boxH / 2f + extraY + exitOffsetY
                                                    )
                                                )
                                            }) {
                                                drawText(
                                                    textLayoutResult = ghostLayout,
                                                    color = ghostBaseColor.copy(alpha = ghostBaseColor.alpha * exitAlpha),
                                                    topLeft = Offset(gx, gy)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Clue number
                                if (clueNum != null) {
                                    val numLayout = measuredNumbers[clueNum]
                                    if (numLayout != null) {
                                        val numColor = if (isFocused) {
                                            cs.onPrimaryContainer.copy(alpha = 0.88f)
                                        } else {
                                            gridColors.clueNumber
                                        }
                                        drawText(
                                            textLayoutResult = numLayout,
                                            color = numColor,
                                            topLeft = Offset(baseLeft + numberPadX, baseTop + numberPadY)
                                        )
                                    }
                                }

                                // Active typed glyph with fluid spring pop-in + subtle ink bloom
                                val displayLetter = cellState.letter
                                if (displayLetter != null) {
                                    var enterScale = 1f
                                    var enterAlpha = 1f
                                    var enterOffsetY = 0f
                                    var bloomAlpha = 0f

                                    if (enterTrans != null) {
                                        val rawElapsed = if (enterTrans.startTimeNanos < 0L) 0L
                                        else (clockNanos - enterTrans.startTimeNanos - enterTrans.delayNanos)
                                        if (rawElapsed <= 0L) {
                                            enterScale = 0.48f
                                            enterAlpha = 0.15f
                                            enterOffsetY = enterMaxOffsetY
                                            bloomAlpha = 0.16f
                                        } else {
                                            val p = (rawElapsed.toFloat() / ENTER_DURATION_NS).coerceIn(0f, 1f)
                                            val rawSpring = 1f - exp(-7.5f * p) * cos(10.0f * p)
                                            val tailBlend = ((p - 0.80f) / 0.20f).coerceIn(0f, 1f)
                                            val springVal = rawSpring * (1f - tailBlend) + 1f * tailBlend
                                            enterScale = 0.48f + 0.52f * springVal
                                            enterAlpha = (0.15f + 0.85f * (p / 0.32f).coerceIn(0f, 1f))
                                            enterOffsetY = (1f - springVal) * enterMaxOffsetY
                                            bloomAlpha = (1f - p) * (1f - p) * 0.16f
                                        }
                                    }

                                    if (bloomAlpha > 0.005f) {
                                        drawRoundRect(
                                            color = cs.primary.copy(alpha = bloomAlpha),
                                            topLeft = Offset(baseLeft, baseTop),
                                            size = Size(boxW, boxH),
                                            cornerRadius = cr
                                        )
                                    }

                                    val letterColor = when {
                                        cellState.validation == CellValidationState.CHECKED_WRONG -> gridColors.wrongInk
                                        cellState.isPencil && isFocused -> cs.onPrimaryContainer.copy(alpha = 0.78f)
                                        cellState.isPencil -> gridColors.letterPencil
                                        isFocused -> cs.onPrimaryContainer
                                        else -> gridColors.letterInk
                                    }
                                    val letterLayout = if (cellState.isPencil) {
                                        measuredPencilLetters[displayLetter]
                                            ?: textMeasurer.measure(displayLetter.toString(), style = basePencilStyle)
                                    } else {
                                        measuredInkLetters[displayLetter]
                                            ?: textMeasurer.measure(displayLetter.toString(), style = baseInkStyle)
                                    }

                                    val lx = baseLeft + (boxW - letterLayout.size.width) / 2f
                                    val ly = baseTop + (boxH - letterLayout.size.height) / 2f + extraY + enterOffsetY
                                    val finalColor = letterColor.copy(alpha = letterColor.alpha * enterAlpha)

                                    if (enterScale != 1f) {
                                        withTransform({
                                            scale(
                                                scaleX = enterScale,
                                                scaleY = enterScale,
                                                pivot = Offset(
                                                    baseLeft + boxW / 2f,
                                                    baseTop + boxH / 2f + extraY
                                                )
                                            )
                                        }) {
                                            drawText(
                                                textLayoutResult = letterLayout,
                                                color = finalColor,
                                                topLeft = Offset(lx, ly)
                                            )
                                        }
                                    } else {
                                        drawText(
                                            textLayoutResult = letterLayout,
                                            color = finalColor,
                                            topLeft = Offset(lx, ly)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Pass 4: Gliding M3 Expressive focus ring (dashed in Pencil Mode) + subtle H/V direction indicator
                if (hasSelection) {
                    val ringColor = if (isPencilMode) cs.tertiary else gridColors.focusedBorder
                    val ringStroke = if (isPencilMode) dashedFocusStroke else solidFocusStroke
                    drawRoundRect(
                        color = ringColor,
                        topLeft = Offset(focusLeft, focusTop),
                        size = Size(boxW, boxH),
                        cornerRadius = cr,
                        style = ringStroke
                    )

                    val capInset = 3.dp.toPx()
                    val capThick = 2.8.dp.toPx()
                    val capCorner = CornerRadius(capThick / 2f, capThick / 2f)
                    if (activeDirection == Direction.ACROSS) {
                        val capH = boxH * 0.30f
                        drawRoundRect(
                            color = ringColor,
                            topLeft = Offset(
                                x = focusLeft + boxW - capInset - capThick,
                                y = focusTop + (boxH - capH) / 2f
                            ),
                            size = Size(capThick, capH),
                            cornerRadius = capCorner
                        )
                    } else {
                        val capW = boxW * 0.30f
                        drawRoundRect(
                            color = ringColor,
                            topLeft = Offset(
                                x = focusLeft + (boxW - capW) / 2f,
                                y = focusTop + boxH - capInset - capThick
                            ),
                            size = Size(capW, capThick),
                            cornerRadius = capCorner
                        )
                    }
                }
            }

            // Reset zoom pill ("Encuadrar")
            val showResetZoom by remember(isPaused) {
                derivedStateOf { scaleAnim.value > 1.05f && !isPaused }
            }
            AnimatedVisibility(
                visible = showResetZoom,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Surface(
                    onClick = {
                        scope.launch {
                            launch { scaleAnim.animateTo(1f, spring(stiffness = Spring.StiffnessMedium)) }
                            launch { panAnim.animateTo(Offset.Zero, spring(stiffness = Spring.StiffnessMedium)) }
                        }
                    },
                    shape = CircleShape,
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    tonalElevation = 4.dp,
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitScreen,
                            contentDescription = "Encuadrar tablero",
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Encuadrar",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}
