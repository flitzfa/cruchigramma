package com.cruchigramma.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cruchigramma.app.engine.CrosswordValidator
import com.cruchigramma.app.model.Clue
import com.cruchigramma.app.model.CrosswordPuzzle
import com.cruchigramma.app.model.Direction
import com.cruchigramma.app.model.PuzzleProgressState
import kotlinx.coroutines.launch

@Composable
fun ClueBar(
    activeClue: Clue?,
    clueNavigationDirection: Int = 1,
    isPencilMode: Boolean,
    isClueFilled: Boolean = false,
    hapticsEnabled: Boolean = true,
    onPreviousClue: () -> Unit,
    onNextClue: () -> Unit,
    onToggleDirection: () -> Unit,
    onOpenAllClues: () -> Unit,
    onTogglePencilMode: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val pencilCorner by animateDpAsState(
        targetValue = if (isPencilMode) 22.dp else 11.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "pencilCorner"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isClueFilled) cs.tertiaryContainer else cs.primaryContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "clueBadgeBg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (isClueFilled) cs.onTertiaryContainer else cs.onPrimaryContainer,
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "clueBadgeFg"
    )

    val dragOffsetX = remember { Animatable(0f) }
    val maxDragPx = with(density) { 26.dp.toPx() }
    val swipeThresholdPx = with(density) { 44.dp.toPx() }
    val currentOnPrev by rememberUpdatedState(onPreviousClue)
    val currentOnNext by rememberUpdatedState(onNextClue)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)

    Surface(
        color = cs.surfaceContainerHigh,
        shape = RoundedCornerShape(18.dp),
        tonalElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilledTonalIconButton(
                onClick = onPreviousClue,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(32.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = cs.surfaceContainerHighest,
                    contentColor = cs.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = "Pista anterior",
                    modifier = Modifier.size(18.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .pointerInput(Unit) {
                        var cumulativeDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { cumulativeDrag = 0f },
                            onDragCancel = {
                                scope.launch {
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            },
                            onDragEnd = {
                                if (cumulativeDrag < -swipeThresholdPx) {
                                    if (currentHaptics) view.performLightKeyTick()
                                    currentOnNext()
                                } else if (cumulativeDrag > swipeThresholdPx) {
                                    if (currentHaptics) view.performLightKeyTick()
                                    currentOnPrev()
                                }
                                scope.launch {
                                    dragOffsetX.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                cumulativeDrag += dragAmount
                                val rubberBanded = (cumulativeDrag * 0.45f).coerceIn(-maxDragPx, maxDragPx)
                                scope.launch { dragOffsetX.snapTo(rubberBanded) }
                            }
                        )
                    }
                    .clickable(onClick = onToggleDirection)
                    .graphicsLayer { translationX = dragOffsetX.value }
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (activeClue != null) {
                    Surface(
                        color = badgeBg,
                        contentColor = badgeFg,
                        shape = RoundedCornerShape(9.dp)
                    ) {
                        Text(
                            text = "${activeClue.number}${activeClue.direction.shortCode}",
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                        )
                    }
                    AnimatedContent(
                        targetState = activeClue,
                        transitionSpec = {
                            val dir = if (clueNavigationDirection >= 0) 1 else -1
                            (slideInHorizontally { width -> dir * (width / 5) } + fadeIn()) togetherWith
                                (slideOutHorizontally { width -> -dir * (width / 5) } + fadeOut())
                        },
                        label = "clueTextAnim",
                        modifier = Modifier.weight(1f)
                    ) { targetClue ->
                        val annotated = remember(targetClue, cs.onSurfaceVariant) {
                            buildAnnotatedString {
                                append(targetClue.text)
                                append(" ")
                                withStyle(
                                    SpanStyle(
                                        color = cs.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp
                                    )
                                ) {
                                    append("(${targetClue.length})")
                                }
                            }
                        }
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                lineHeight = 16.5.sp
                            ),
                            color = cs.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = "Tocá cualquier casilla para empezar",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Inline Pencil mode toggle with morphing shape
            Surface(
                onClick = onTogglePencilMode,
                shape = RoundedCornerShape(pencilCorner),
                color = if (isPencilMode) cs.tertiaryContainer else cs.surfaceContainerHighest,
                contentColor = if (isPencilMode) cs.onTertiaryContainer else cs.onSurfaceVariant,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = if (isPencilMode) "Desactivar Modo Lápiz" else "Activar Modo Lápiz",
                    modifier = Modifier.padding(7.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onOpenAllClues,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(32.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = cs.surfaceContainerHighest,
                    contentColor = cs.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.FormatListNumbered,
                    contentDescription = "Ver todas las pistas",
                    modifier = Modifier.size(17.dp)
                )
            }

            FilledTonalIconButton(
                onClick = onNextClue,
                shapes = IconButtonDefaults.shapes(),
                modifier = Modifier.size(32.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(
                    containerColor = cs.surfaceContainerHighest,
                    contentColor = cs.onSurface
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = "Siguiente pista",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CluesBottomSheet(
    puzzle: CrosswordPuzzle,
    progress: PuzzleProgressState,
    activeClue: Clue?,
    onSelectClue: (Clue) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(activeClue) {
        mutableIntStateOf(if (activeClue?.direction == Direction.DOWN) 1 else 0)
    }
    val listState = rememberLazyListState()

    val acrossFilled = remember(puzzle, progress.cells) {
        puzzle.acrossClues.count { CrosswordValidator.isClueFilled(puzzle, progress, it) }
    }
    val downFilled = remember(puzzle, progress.cells) {
        puzzle.downClues.count { CrosswordValidator.isClueFilled(puzzle, progress, it) }
    }

    val list = if (selectedTab == 0) puzzle.acrossClues else puzzle.downClues
    LaunchedEffect(selectedTab, activeClue) {
        val activeIdx = if (activeClue != null &&
            ((selectedTab == 0) == (activeClue.direction == Direction.ACROSS))
        ) {
            list.indexOf(activeClue)
        } else {
            -1
        }
        if (activeIdx >= 0) {
            listState.scrollToItem(activeIdx)
        } else {
            listState.scrollToItem(0)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
        ) {
            Text(
                text = "Pistas • ${puzzle.title}",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )

            PrimaryTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Horizontales ($acrossFilled/${puzzle.acrossClues.size})") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Verticales ($downFilled/${puzzle.downClues.size})") }
                )
            }

            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                itemsIndexed(list, key = { _, clue -> "${clue.direction}_${clue.number}" }) { idx, clue ->
                    val isActive = clue == activeClue
                    val isFilled = remember(progress.cells, clue) {
                        CrosswordValidator.isClueFilled(puzzle, progress, clue)
                    }
                    ExpressiveSegmentedCard(
                        position = segmentedPosition(idx, list.size),
                        onClick = {
                            onSelectClue(clue)
                            onDismiss()
                        },
                        containerColor = when {
                            isActive -> MaterialTheme.colorScheme.primaryContainer
                            isFilled -> MaterialTheme.colorScheme.surfaceContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = if (isActive) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSecondaryContainer
                            ) {
                                Text(
                                    text = clue.number.toString(),
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = clue.text,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                                        textDecoration = if (isFilled && !isActive) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (isFilled && !isActive) MaterialTheme.colorScheme.onSurfaceVariant
                                    else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${clue.length} letras",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (isFilled) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = "Completa",
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
