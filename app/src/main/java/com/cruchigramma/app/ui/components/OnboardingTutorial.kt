package com.cruchigramma.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import com.cruchigramma.app.ui.theme.rememberGridColors
import kotlinx.coroutines.launch

private data class TutorialStep(
    val title: String,
    val description: String,
    val chips: List<String>
)

private val TUTORIAL_STEPS = listOf(
    TutorialStep(
        title = "Tocá para elegir y girar",
        description = "Tocá cualquier casilla para seleccionarla. Si volvés a tocar la misma casilla —o presionás H/V en el teclado— alternás entre Horizontal y Vertical.",
        chips = listOf("1 toque · Elegir", "2.º toque · Girar H/V")
    ),
    TutorialStep(
        title = "Deslizá pistas y escribí fluido",
        description = "Deslizá la barra de pistas hacia los costados para cambiar de palabra, o tocala para girar. Al completar una palabra, el cursor salta solo a la siguiente.",
        chips = listOf("Deslizar pista ← →", "Mantener borrar · Limpiar")
    ),
    TutorialStep(
        title = "Zoom y encuadre inteligente",
        description = "En tableros grandes (11×11 o 13×13), pellizcá con dos dedos para acercar, arrastrá para moverte y tocá «Encuadrar» para volver.",
        chips = listOf("Pellizcar · Zoom", "Botón «Encuadrar»")
    ),
    TutorialStep(
        title = "Modo Lápiz, lista y ayudas",
        description = "Activá el Lápiz para probar letras en cursiva, abrí la lista numerada para ver todas las pistas y usá el menú superior para comprobar o revelar.",
        chips = listOf("Lápiz · Borrador", "Lista de pistas", "Sin ayudas · Partida limpia")
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CrosswordTutorialDialog(
    finishLabel: String = "¡A jugar!",
    onFinish: () -> Unit,
    onSkip: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val pagerState = rememberPagerState(pageCount = { TUTORIAL_STEPS.size })
    val scope = rememberCoroutineScope()
    val currentPage = pagerState.currentPage
    val isLastPage = currentPage == TUTORIAL_STEPS.lastIndex

    val headerPolygon = when (currentPage) {
        0 -> CruchigrammaShapesCatalog.ModeMini
        1 -> CruchigrammaShapesCatalog.ModeClasico
        2 -> CruchigrammaShapesCatalog.ModeExperto
        else -> CruchigrammaShapesCatalog.CleanMedal
    }

    Dialog(
        onDismissRequest = onSkip,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = cs.surfaceContainerLow,
            tonalElevation = 6.dp,
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
                .widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header row with morphing step badge + Skip button always within reach
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MorphingPolygonBadge(
                            targetPolygon = headerPolygon,
                            containerColor = cs.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Text(
                                text = "${currentPage + 1}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = cs.onPrimaryContainer
                            )
                        }
                        Text(
                            text = "Guía rápida • ${currentPage + 1}/${TUTORIAL_STEPS.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = cs.primary
                        )
                    }

                    TextButton(onClick = onSkip) {
                        Text(
                            text = if (isLastPage) "Cerrar" else "Saltar",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Pager with animated demonstration stages + concise guidance
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val step = TUTORIAL_STEPS[page]
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = cs.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                        ) {
                            when (page) {
                                0 -> MiniGridTapDemo()
                                1 -> MiniClueSwipeDemo()
                                2 -> MiniZoomDemo()
                                else -> MiniToolsDemo()
                            }
                        }

                        Text(
                            text = step.title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = step.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.heightIn(min = 56.dp)
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            for (chip in step.chips) {
                                Surface(
                                    shape = CircleShape,
                                    color = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer
                                ) {
                                    Text(
                                        text = chip,
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Animated M3 Expressive pill page indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(TUTORIAL_STEPS.size) { index ->
                        val selected = index == currentPage
                        val pillWidth by animateDpAsState(
                            targetValue = if (selected) 24.dp else 8.dp,
                            animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                            label = "tutorialDotW"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) cs.primary else cs.outlineVariant,
                            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                            label = "tutorialDotC"
                        )
                        Box(
                            modifier = Modifier
                                .width(pillWidth)
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(pillColor)
                        )
                    }
                }

                // Bottom navigation row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentPage > 0) {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    pagerState.animateScrollToPage(currentPage - 1)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Anterior")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(88.dp))
                    }

                    val ctaInteraction = remember { MutableInteractionSource() }
                    Button(
                        onClick = {
                            if (isLastPage) {
                                onFinish()
                            } else {
                                scope.launch {
                                    pagerState.animateScrollToPage(currentPage + 1)
                                }
                            }
                        },
                        interactionSource = ctaInteraction,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.expressivePressMotion(ctaInteraction)
                    ) {
                        Text(if (isLastPage) finishLabel else "Siguiente")
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniGridTapDemo() {
    val gridColors = rememberGridColors()
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "tapDemo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "tapPhase"
    )
    val isAcross = phase < 0.5f
    // Pulse ripple right around 0.44 and 0.94 when direction toggles
    val pulseProgress = when {
        phase in 0.40f..0.56f -> (phase - 0.40f) / 0.16f
        phase >= 0.84f -> (phase - 0.84f) / 0.16f
        else -> -1f
    }

    val textMeasurer = rememberTextMeasurer()
    val letterStyle = remember {
        TextStyle(
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp
        )
    }
    val letters = remember {
        mapOf(
            (0 to 0) to "M",
            (0 to 1) to "A",
            (0 to 2) to "T",
            (1 to 0) to "A",
            (2 to 0) to "Ñ"
        ).mapValues { (_, ch) -> textMeasurer.measure(ch, letterStyle) }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = gridColors.boardFrameBackground,
                modifier = Modifier
                    .size(124.dp)
                    .border(1.2.dp, gridColors.boardFrameBorder, RoundedCornerShape(18.dp))
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                ) {
                    val cols = 3
                    val cellW = size.width / cols
                    val cellH = size.height / cols
                    val gap = 2.dp.toPx()
                    val cr = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    val borderStroke = Stroke(width = 0.8.dp.toPx())

                    for (r in 0 until cols) {
                        for (c in 0 until cols) {
                            val isBlock = r > 0 && c > 0
                            val isFocus = r == 0 && c == 0
                            val isWord = if (isAcross) r == 0 else c == 0
                            val bg = when {
                                isBlock -> gridColors.blockCell
                                isFocus -> gridColors.focusedCell
                                isWord -> gridColors.activeWordCell
                                else -> gridColors.emptyCell
                            }
                            val x = c * cellW + gap * 0.5f
                            val y = r * cellH + gap * 0.5f
                            val w = cellW - gap
                            val h = cellH - gap
                            drawRoundRect(bg, Offset(x, y), Size(w, h), cr)
                            if (!isBlock) {
                                drawRoundRect(gridColors.gridLine, Offset(x, y), Size(w, h), cr, style = borderStroke)
                            }
                            letters[r to c]?.let { layout ->
                                val txtColor = if (isFocus) cs.onPrimaryContainer else gridColors.letterInk
                                drawText(
                                    textLayoutResult = layout,
                                    color = txtColor,
                                    topLeft = Offset(x + (w - layout.size.width) / 2f, y + (h - layout.size.height) / 2f)
                                )
                            }
                        }
                    }

                    // Gliding focus border + direction capsule on cell (0,0)
                    val fx = gap * 0.5f
                    val fy = gap * 0.5f
                    val fw = cellW - gap
                    val fh = cellH - gap
                    drawRoundRect(
                        color = gridColors.focusedBorder,
                        topLeft = Offset(fx, fy),
                        size = Size(fw, fh),
                        cornerRadius = cr,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                    val capThick = 2.6.dp.toPx()
                    val capInset = 2.6.dp.toPx()
                    if (isAcross) {
                        val capH = fh * 0.34f
                        drawRoundRect(
                            color = gridColors.focusedBorder,
                            topLeft = Offset(fx + fw - capInset - capThick, fy + (fh - capH) / 2f),
                            size = Size(capThick, capH),
                            cornerRadius = CornerRadius(capThick / 2f, capThick / 2f)
                        )
                    } else {
                        val capW = fw * 0.34f
                        drawRoundRect(
                            color = gridColors.focusedBorder,
                            topLeft = Offset(fx + (fw - capW) / 2f, fy + fh - capInset - capThick),
                            size = Size(capW, capThick),
                            cornerRadius = CornerRadius(capThick / 2f, capThick / 2f)
                        )
                    }

                    // Simulated tap ripple on intersection (0,0)
                    if (pulseProgress >= 0f) {
                        drawCircle(
                            color = cs.primary.copy(alpha = (1f - pulseProgress) * 0.5f),
                            radius = (fw * 0.25f) + pulseProgress * (fw * 0.45f),
                            center = Offset(fx + fw / 2f, fy + fh / 2f),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }

            // Direction indicator badge syncing with tap toggle
            AnimatedContent(
                targetState = isAcross,
                transitionSpec = {
                    (scaleIn(initialScale = 0.85f) + fadeIn()) togetherWith
                        (scaleOut(targetScale = 0.85f) + fadeOut())
                },
                label = "tapDirBadge"
            ) { across ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (across) cs.primaryContainer else cs.tertiaryContainer,
                    contentColor = if (across) cs.onPrimaryContainer else cs.onTertiaryContainer
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (across) Icons.Rounded.SwapHoriz else Icons.Rounded.SwapVert,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (across) "Horizontal (H)" else "Vertical (V)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniClueSwipeDemo() {
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "swipeDemo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "swipePhase"
    )

    val showSecondClue = phase >= 0.5f
    val showKeyPreview = phase in 0.16f..0.44f || phase in 0.66f..0.94f
    val bubbleAlpha by animateFloatAsState(
        targetValue = if (showKeyPreview) 1f else 0f,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "demoBubbleAlpha"
    )
    val bubbleScale by animateFloatAsState(
        targetValue = if (showKeyPreview) 1f else 0.78f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "demoBubbleScale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Animated mini ClueBar showing slide left/right clue change
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = cs.surfaceContainerHighest,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                AnimatedContent(
                    targetState = showSecondClue,
                    transitionSpec = {
                        (slideInHorizontally { w -> w / 3 } + fadeIn()) togetherWith
                            (slideOutHorizontally { w -> -w / 3 } + fadeOut())
                    },
                    modifier = Modifier.weight(1f),
                    label = "demoClueText"
                ) { second ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer
                        ) {
                            Text(
                                text = if (second) "1V" else "1H",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = if (second) "Destreza manual (4)" else "Infusión criolla (4)",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = cs.onSurface,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Animated mini keycap with floating preview bubble
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            MiniDemoKey("A", highlighted = false, cs = cs)
            Box(contentAlignment = Alignment.BottomCenter) {
                if (bubbleAlpha > 0.02f) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = cs.primaryContainer,
                        contentColor = cs.onPrimaryContainer,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .padding(bottom = 44.dp)
                            .size(width = 38.dp, height = 42.dp)
                            .graphicsLayer {
                                alpha = bubbleAlpha
                                scaleX = bubbleScale
                                scaleY = bubbleScale
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "M",
                                fontFamily = PlusJakartaSans,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp
                            )
                        }
                    }
                }
                MiniDemoKey("M", highlighted = showKeyPreview, cs = cs)
            }
            MiniDemoKey("Ñ", highlighted = false, cs = cs)
        }
    }
}

@Composable
private fun MiniDemoKey(
    letter: String,
    highlighted: Boolean,
    cs: androidx.compose.material3.ColorScheme
) {
    val scale by animateFloatAsState(
        targetValue = if (highlighted) 0.92f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "demoKeyScale"
    )
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (highlighted) cs.primaryContainer else cs.surfaceContainerLowest,
        contentColor = if (highlighted) cs.onPrimaryContainer else cs.onSurface,
        shadowElevation = if (highlighted) 0.dp else 1.dp,
        modifier = Modifier
            .size(width = 40.dp, height = 38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = letter,
                fontFamily = PlusJakartaSans,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
private fun MiniZoomDemo() {
    val gridColors = rememberGridColors()
    val cs = MaterialTheme.colorScheme
    val transition = rememberInfiniteTransition(label = "zoomDemo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zoomPhase"
    )

    val rawZoomFactor = when {
        phase < 0.35f -> FastOutSlowInEasing.transform(phase / 0.35f)
        phase < 0.72f -> 1f
        else -> 1f - FastOutSlowInEasing.transform((phase - 0.72f) / 0.28f)
    }
    val zoomScale = 1f + 0.45f * rawZoomFactor
    val showEncuadrar = rawZoomFactor > 0.35f
    val demoGrid = remember {
        listOf(
            "MATE#",
            "A#A##",
            "TANGO",
            "##R#L",
            "ASADO"
        )
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = gridColors.boardFrameBackground,
            modifier = Modifier
                .size(136.dp)
                .border(1.2.dp, gridColors.boardFrameBorder, RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(8.dp)
                        .graphicsLayer {
                            scaleX = zoomScale
                            scaleY = zoomScale
                            translationX = -10f * rawZoomFactor
                            translationY = -8f * rawZoomFactor
                        }
                ) {
                    val cols = 5
                    val cellW = size.width / cols
                    val cellH = size.height / cols
                    val gap = 1.6.dp.toPx()
                    val cr = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())
                    for (r in 0 until cols) {
                        for (c in 0 until cols) {
                            val isBlock = demoGrid[r][c] == '#'
                            val bg = when {
                                isBlock -> gridColors.blockCell
                                r == 2 && c == 2 -> gridColors.focusedCell
                                r == 2 -> gridColors.activeWordCell
                                else -> gridColors.emptyCell
                            }
                            drawRoundRect(
                                color = bg,
                                topLeft = Offset(c * cellW + gap * 0.5f, r * cellH + gap * 0.5f),
                                size = Size(cellW - gap, cellH - gap),
                                cornerRadius = cr
                            )
                        }
                    }

                    // Pinch gesture fingers moving apart during zoom-in phase
                    if (phase in 0.05f..0.40f) {
                        val spread = (phase - 0.05f) / 0.35f
                        val c = Offset(size.width * 0.5f, size.height * 0.5f)
                        val delta = Offset(22.dp.toPx() * spread + 8.dp.toPx(), -22.dp.toPx() * spread - 8.dp.toPx())
                        drawCircle(cs.primary.copy(alpha = 0.35f), radius = 8.dp.toPx(), center = c + delta)
                        drawCircle(cs.primary.copy(alpha = 0.35f), radius = 8.dp.toPx(), center = c - delta)
                    }
                }

                if (showEncuadrar) {
                    Surface(
                        shape = CircleShape,
                        color = cs.secondaryContainer,
                        contentColor = cs.onSecondaryContainer,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.FitScreen, contentDescription = null, modifier = Modifier.size(11.dp))
                            Text(
                                text = "Encuadrar",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniToolsDemo() {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val transition = rememberInfiniteTransition(label = "toolsDemo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "toolsPhase"
    )
    val pencilActive = phase >= 0.5f

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Card 1: Pencil mode cell preview
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLowest,
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (pencilActive) cs.tertiaryContainer else cs.surfaceContainerHigh,
                    contentColor = if (pencilActive) cs.onTertiaryContainer else cs.onSurfaceVariant
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(44.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cr = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        drawRoundRect(
                            color = cs.primaryContainer,
                            cornerRadius = cr
                        )
                        val stroke = if (pencilActive) {
                            with(density) {
                                Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()), 0f)
                                )
                            }
                        } else {
                            Stroke(width = 2.dp.toPx())
                        }
                        drawRoundRect(
                            color = if (pencilActive) cs.tertiary else cs.primary,
                            cornerRadius = cr,
                            style = stroke
                        )
                    }
                    Text(
                        text = "A",
                        fontFamily = PlusJakartaSans,
                        fontWeight = if (pencilActive) FontWeight.Medium else FontWeight.ExtraBold,
                        fontStyle = if (pencilActive) FontStyle.Italic else FontStyle.Normal,
                        fontSize = 18.sp,
                        color = cs.onPrimaryContainer
                    )
                }

                Text(
                    text = if (pencilActive) "Lápiz" else "Tinta",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Card 2: Clue list icon preview
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLowest,
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatListNumbered,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.primary.copy(alpha = 0.7f))
                    )
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.outlineVariant)
                    )
                    Box(
                        modifier = Modifier
                            .width(52.dp)
                            .height(8.dp)
                            .clip(CircleShape)
                            .background(cs.tertiary.copy(alpha = 0.65f))
                    )
                }
                Text(
                    text = "Lista",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurfaceVariant
                )
            }
        }

        // Card 3: Clean medal & Check menu
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = cs.surfaceContainerLowest,
            modifier = Modifier
                .weight(1f)
                .height(126.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = CircleShape,
                    color = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircleOutline,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(16.dp)
                    )
                }
                PolygonBadge(
                    polygon = CruchigrammaShapesCatalog.CleanMedal,
                    containerColor = cs.tertiaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = cs.onTertiaryContainer,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = "Limpia",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}
