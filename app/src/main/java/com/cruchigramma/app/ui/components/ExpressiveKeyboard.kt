package com.cruchigramma.app.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val KEYBOARD_ROW_1 = listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P')
private val KEYBOARD_ROW_2 = listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L', 'Ñ')
private val KEYBOARD_ROW_3 = listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')

private data class KeyPreviewData(
    val letter: Char,
    val centerXInRoot: Float,
    val topYInRoot: Float
)

@Composable
fun ExpressiveKeyboard(
    activeDirection: Direction,
    isPencilMode: Boolean,
    hapticsEnabled: Boolean,
    onLetterPress: (Char) -> Unit,
    onBackspace: () -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current

    var rootOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var rootWidthPx by remember { mutableFloatStateOf(0f) }
    var activePreview by remember { mutableStateOf<KeyPreviewData?>(null) }
    var displayedPreview by remember { mutableStateOf<KeyPreviewData?>(null) }
    if (activePreview != null) {
        displayedPreview = activePreview
    }

    val bubbleAlpha by animateFloatAsState(
        targetValue = if (activePreview != null) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "keyBubbleAlpha"
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (activePreview != null) 1f else 0.76f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyBubbleScale"
    )

    // Unclipped outer Box so floating keycap preview bubble renders above the keyboard cleanly without layout shift
    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords ->
                rootOriginInRoot = coords.positionInRoot()
                rootWidthPx = coords.size.width.toFloat()
            }
    ) {
        Surface(
            color = cs.surfaceContainer,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 5.dp, vertical = 10.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Subtle Pencil Mode cue bar when drafting tentative letters
                AnimatedVisibility(
                    visible = isPencilMode,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(cs.tertiary)
                    )
                }

                // Row 1: Q..P (10 keys)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                ) {
                    for (letter in KEYBOARD_ROW_1) {
                        LetterKeyCap(
                            letter = letter,
                            isPencilMode = isPencilMode,
                            hapticsEnabled = hapticsEnabled,
                            containerColor = cs.surfaceContainerLowest,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f),
                            onPreviewStart = { activePreview = it },
                            onPreviewEnd = { ended ->
                                if (activePreview?.letter == ended) {
                                    activePreview = null
                                }
                            },
                            onLetterPress = onLetterPress
                        )
                    }
                }

                // Row 2: A..Ñ (10 uniform keys — Ñ shares identical color with A..Z)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                ) {
                    for (letter in KEYBOARD_ROW_2) {
                        LetterKeyCap(
                            letter = letter,
                            isPencilMode = isPencilMode,
                            hapticsEnabled = hapticsEnabled,
                            containerColor = cs.surfaceContainerLowest,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f),
                            onPreviewStart = { activePreview = it },
                            onPreviewEnd = { ended ->
                                if (activePreview?.letter == ended) {
                                    activePreview = null
                                }
                            },
                            onLetterPress = onLetterPress
                        )
                    }
                }

                // Row 3: [H/V] + Z..M + [Backspace]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DirectionKeyCap(
                        direction = activeDirection,
                        modifier = Modifier.weight(1.5f),
                        onClick = {
                            if (hapticsEnabled) view.performLightKeyTick()
                            onToggleDirection()
                        }
                    )

                    for (letter in KEYBOARD_ROW_3) {
                        LetterKeyCap(
                            letter = letter,
                            isPencilMode = isPencilMode,
                            hapticsEnabled = hapticsEnabled,
                            containerColor = cs.surfaceContainerLowest,
                            contentColor = cs.onSurface,
                            modifier = Modifier.weight(1f),
                            onPreviewStart = { activePreview = it },
                            onPreviewEnd = { ended ->
                                if (activePreview?.letter == ended) {
                                    activePreview = null
                                }
                            },
                            onLetterPress = onLetterPress
                        )
                    }

                    BackspaceKeyCap(
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1.5f),
                        onBackspace = onBackspace
                    )
                }
            }
        }

        // Pure Compose floating keycap preview bubble
        val bubblePreview = displayedPreview
        if (bubblePreview != null && bubbleAlpha > 0.01f && rootWidthPx > 0f) {
            val bubbleW = 52.dp
            val bubbleH = 60.dp
            val bubbleWPx = with(density) { bubbleW.toPx() }
            val bubbleHPx = with(density) { bubbleH.toPx() }
            val gapPx = with(density) { 8.dp.toPx() }
            val edgePadPx = with(density) { 6.dp.toPx() }

            val relX = bubblePreview.centerXInRoot - rootOriginInRoot.x
            val relY = bubblePreview.topYInRoot - rootOriginInRoot.y
            val clampedX = (relX - bubbleWPx / 2f).coerceIn(
                edgePadPx,
                (rootWidthPx - bubbleWPx - edgePadPx).coerceAtLeast(edgePadPx)
            )
            val targetY = relY - bubbleHPx - gapPx

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .zIndex(10f)
                    .offset { IntOffset(clampedX.roundToInt(), targetY.roundToInt()) }
                    .size(width = bubbleW, height = bubbleH)
                    .graphicsLayer {
                        alpha = bubbleAlpha
                        scaleX = bubbleScale
                        scaleY = bubbleScale
                        transformOrigin = TransformOrigin(0.5f, 1f)
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = bubblePreview.letter.toString(),
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (isPencilMode) FontWeight.SemiBold else FontWeight.ExtraBold,
                        fontStyle = if (isPencilMode) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 28.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LetterKeyCap(
    letter: Char,
    isPencilMode: Boolean,
    hapticsEnabled: Boolean,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onPreviewStart: (KeyPreviewData) -> Unit,
    onPreviewEnd: (Char) -> Unit,
    onLetterPress: (Char) -> Unit
) {
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    var keyCenterX by remember { mutableFloatStateOf(0f) }
    var keyTopY by remember { mutableFloatStateOf(0f) }

    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnPreviewStart by rememberUpdatedState(onPreviewStart)
    val currentOnPreviewEnd by rememberUpdatedState(onPreviewEnd)
    val currentOnLetterPress by rememberUpdatedState(onLetterPress)

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 20.dp else 12.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "keyRadius"
    )
    val bgColor = if (pressed) MaterialTheme.colorScheme.primaryContainer else containerColor
    val fgColor = if (pressed) MaterialTheme.colorScheme.onPrimaryContainer else contentColor
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(55.dp)
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                keyCenterX = pos.x + coords.size.width / 2f
                keyTopY = pos.y
            }
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(elevation = if (pressed) 0.dp else 1.dp, shape = shape, clip = false)
            .clip(shape)
            .background(bgColor)
            .pointerInput(letter) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    if (currentHaptics) {
                        view.performLightKeyTick()
                    }
                    currentOnPreviewStart(KeyPreviewData(letter, keyCenterX, keyTopY))
                    var inside = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                            val p = change.position
                            val tol = 14f
                            val nowInside = p.x >= -tol &&
                                p.x <= size.width + tol &&
                                p.y >= -tol &&
                                p.y <= size.height + tol
                            if (nowInside != inside) {
                                inside = nowInside
                                pressed = inside
                                if (inside) {
                                    currentOnPreviewStart(KeyPreviewData(letter, keyCenterX, keyTopY))
                                } else {
                                    currentOnPreviewEnd(letter)
                                }
                            }
                        }
                    } finally {
                        pressed = false
                        currentOnPreviewEnd(letter)
                    }
                    if (inside) {
                        currentOnLetterPress(letter)
                    }
                }
            }
    ) {
        Text(
            text = letter.toString(),
            color = fgColor,
            fontFamily = PlusJakartaSans,
            fontWeight = if (isPencilMode) FontWeight.SemiBold else FontWeight.Bold,
            fontStyle = if (isPencilMode) FontStyle.Italic else FontStyle.Normal,
            fontSize = 20.5.sp
        )
    }
}

@Composable
private fun DirectionKeyCap(
    direction: Direction,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "dirScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (pressed) 22.dp else 15.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "dirRadius"
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier
            .height(55.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        AnimatedContent(
            targetState = direction,
            transitionSpec = {
                (scaleIn(initialScale = 0.82f) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 0.82f) + fadeOut())
            },
            label = "dirSwitchAnim"
        ) { targetDir ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (targetDir == Direction.ACROSS) Icons.Rounded.SwapHoriz else Icons.Rounded.SwapVert,
                    contentDescription = "Cambiar dirección",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                    text = targetDir.shortCode,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun BackspaceKeyCap(
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    onBackspace: () -> Unit
) {
    val view = LocalView.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var isVisuallyPressed by remember { mutableStateOf(false) }
    var releasePulseJob by remember { mutableStateOf<Job?>(null) }

    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnBackspace by rememberUpdatedState(onBackspace)

    val scale by animateFloatAsState(
        targetValue = if (isVisuallyPressed) 0.89f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "bkScale"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (isVisuallyPressed) 22.dp else 15.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "bkRadius"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isVisuallyPressed) cs.errorContainer else cs.secondaryContainer,
        animationSpec = tween(durationMillis = if (isVisuallyPressed) 40 else 150),
        label = "bkBgColor"
    )
    val fgColor by animateColorAsState(
        targetValue = if (isVisuallyPressed) cs.onErrorContainer else cs.onSecondaryContainer,
        animationSpec = tween(durationMillis = if (isVisuallyPressed) 40 else 150),
        label = "bkFgColor"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(55.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(cornerRadius))
            .background(bgColor)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    releasePulseJob?.cancel()
                    val downAtMs = SystemClock.uptimeMillis()
                    isVisuallyPressed = true
                    var holding = true
                    if (currentHaptics) view.performLightKeyTick()
                    currentOnBackspace()
                    val repeatJob = scope.launch {
                        delay(380L)
                        while (holding) {
                            if (currentHaptics) view.performLightKeyTick()
                            currentOnBackspace()
                            delay(85L)
                        }
                    }
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                                ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                        }
                    } finally {
                        holding = false
                        repeatJob.cancel()
                        val elapsed = SystemClock.uptimeMillis() - downAtMs
                        val remaining = 115L - elapsed
                        if (remaining > 0L) {
                            releasePulseJob = scope.launch {
                                delay(remaining)
                                isVisuallyPressed = false
                            }
                        } else {
                            isVisuallyPressed = false
                        }
                    }
                }
            }
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.Backspace,
            contentDescription = "Borrar letra",
            tint = fgColor,
            modifier = Modifier.size(22.dp)
        )
    }
}
