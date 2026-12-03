package com.cruchigramma.app.games.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.ExpressiveBackButton
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.performLightKeyTick
import com.cruchigramma.app.ui.theme.PlusJakartaSans
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import kotlinx.coroutines.delay

@Composable
fun rememberArcadeTimerSeconds(
    isRunning: Boolean,
    resetKey: Any?
): Long {
    var elapsed by remember(resetKey) { mutableLongStateOf(0L) }
    LaunchedEffect(isRunning, resetKey) {
        while (isRunning) {
            delay(1000L)
            elapsed += 1L
        }
    }
    return elapsed
}

@Composable
fun ArcadeGameScaffold(
    gameId: MiniGameId,
    mode: GameMode,
    elapsedSeconds: Long,
    onBack: () -> Unit,
    onModeChange: (GameMode) -> Unit,
    onNewInfinite: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    modifier: Modifier = Modifier,
    extraHeaderAction: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var showRules by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = cs.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier.fillMaxSize()
    ) { _ ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpressiveBackButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = gameId.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (mode == GameMode.DAILY) "Desafío del día" else "Modo Infinito",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.primary,
                        maxLines = 1
                    )
                }

                // Compact Timer
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cs.surfaceContainerHigh,
                    contentColor = cs.onSurface
                ) {
                    Text(
                        text = ShareResultFormatter.formatTime(elapsedSeconds),
                        style = TabularMetricStyle.copy(fontSize = 13.sp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                if (extraHeaderAction != null) {
                    extraHeaderAction()
                }

                if (mode == GameMode.INFINITE) {
                    FilledTonalIconButton(
                        onClick = onNewInfinite,
                        shapes = IconButtonDefaults.shapes(),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Nuevo tablero",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                FilledTonalIconButton(
                    onClick = { showRules = true },
                    shapes = IconButtonDefaults.shapes(),
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = "Reglas",
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            // Connected Daily / Infinite Switcher Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
            ) {
                GameMode.entries.forEachIndexed { idx, candidate ->
                    val shapes = when (idx) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    }
                    ToggleButton(
                        checked = mode == candidate,
                        onCheckedChange = { checked ->
                            if (checked && mode != candidate) onModeChange(candidate)
                        },
                        shapes = shapes,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (candidate == GameMode.DAILY) Icons.Rounded.Today else Icons.Rounded.AllInclusive,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = candidate.label,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            content()
        }
    }

    if (showRules) {
        AlertDialog(
            onDismissRequest = { showRules = false },
            title = { Text("Cómo jugar · ${gameId.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    gameId.rules.forEachIndexed { index, rule ->
                        Text(
                            text = "${index + 1}. $rule",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = { showRules = false }
                ) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
fun ArcadeResultDialog(
    isVictory: Boolean,
    gameId: MiniGameId,
    mode: GameMode,
    elapsedSeconds: Long,
    statLabel: String,
    statValue: String,
    subtitle: String? = null,
    onPlayInfinite: () -> Unit,
    onBackToHub: () -> Unit,
    onDismiss: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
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
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                PolygonBadge(
                    polygon = CruchigrammaShapesCatalog.VictoryBurst,
                    containerColor = if (isVictory) cs.primaryContainer else cs.errorContainer,
                    modifier = Modifier.size(82.dp)
                ) {
                    Icon(
                        imageVector = if (isVictory) Icons.Rounded.AutoAwesome else Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = if (isVictory) cs.onPrimaryContainer else cs.onErrorContainer,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (isVictory) "¡Desafío resuelto!" else "Fin de la partida",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = subtitle ?: gameId.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp)
                )

                if (isVictory && mode == GameMode.DAILY) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = CircleShape,
                        color = cs.tertiaryContainer,
                        contentColor = cs.onTertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(15.dp))
                            Text("Desafío diario completado", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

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
                            Icon(Icons.Rounded.Timer, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = ShareResultFormatter.formatTime(elapsedSeconds),
                                style = TabularMetricStyle.copy(fontSize = 18.sp),
                                color = cs.onSurface
                            )
                            Text("Tiempo", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.secondaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = statValue,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSecondaryContainer,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = statLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSecondaryContainer.copy(alpha = 0.8f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onPlayInfinite,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Rounded.AllInclusive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Jugar otro (∞)")
                }

                Spacer(modifier = Modifier.height(6.dp))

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
                        onClick = onBackToHub,
                        shapes = ButtonDefaults.shapes(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Volver a juegos")
                    }
                }
            }
        }
    }
}

enum class MiniKeyTone {
    DEFAULT,
    CORRECT,
    PRESENT,
    ABSENT
}

private val MINI_ROW_1 = listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P')
private val MINI_ROW_2 = listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L', 'Ñ')
private val MINI_ROW_3 = listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')

@Composable
fun ArcadeMiniKeyboard(
    hapticsEnabled: Boolean,
    showSubmit: Boolean = true,
    submitLabel: String = "Enviar",
    keyTones: Map<Char, MiniKeyTone> = emptyMap(),
    onLetter: (Char) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current

    Surface(
        color = cs.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (ch in MINI_ROW_1) {
                    MiniLetterKey(
                        letter = ch,
                        tone = keyTones[ch] ?: MiniKeyTone.DEFAULT,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f),
                        onPress = { onLetter(ch) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (ch in MINI_ROW_2) {
                    MiniLetterKey(
                        letter = ch,
                        tone = keyTones[ch] ?: MiniKeyTone.DEFAULT,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f),
                        onPress = { onLetter(ch) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showSubmit) {
                    Surface(
                        onClick = {
                            if (hapticsEnabled) view.performLightKeyTick()
                            onSubmit()
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = cs.primary,
                        contentColor = cs.onPrimary,
                        modifier = Modifier
                            .weight(1.65f)
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardReturn,
                                contentDescription = submitLabel,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(0.7f))
                }

                for (ch in MINI_ROW_3) {
                    MiniLetterKey(
                        letter = ch,
                        tone = keyTones[ch] ?: MiniKeyTone.DEFAULT,
                        hapticsEnabled = hapticsEnabled,
                        modifier = Modifier.weight(1f),
                        onPress = { onLetter(ch) }
                    )
                }

                Surface(
                    onClick = {
                        if (hapticsEnabled) view.performLightKeyTick()
                        onBackspace()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Backspace,
                            contentDescription = "Borrar",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniLetterKey(
    letter: Char,
    tone: MiniKeyTone,
    hapticsEnabled: Boolean,
    modifier: Modifier = Modifier,
    onPress: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    var pressed by remember { mutableStateOf(false) }
    val curHaptics by rememberUpdatedState(hapticsEnabled)
    val curOnPress by rememberUpdatedState(onPress)

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mkScale"
    )
    val corner by animateDpAsState(
        targetValue = if (pressed) 18.dp else 11.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "mkCorner"
    )
    val targetBg = when {
        pressed -> cs.primaryContainer
        tone == MiniKeyTone.CORRECT -> Color(0xFF2E7D32)
        tone == MiniKeyTone.PRESENT -> Color(0xFFC78D18)
        tone == MiniKeyTone.ABSENT -> cs.surfaceContainerHighest.copy(alpha = 0.55f)
        else -> cs.surfaceContainerLowest
    }
    val targetFg = when {
        pressed -> cs.onPrimaryContainer
        tone == MiniKeyTone.CORRECT -> Color.White
        tone == MiniKeyTone.PRESENT -> Color.White
        tone == MiniKeyTone.ABSENT -> cs.onSurfaceVariant.copy(alpha = 0.65f)
        else -> cs.onSurface
    }
    val bg by animateColorAsState(targetBg, label = "mkBg")
    val fg by animateColorAsState(targetFg, label = "mkFg")

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(corner))
            .background(bg)
            .pointerInput(letter) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    if (curHaptics) view.performLightKeyTick()
                    var inside = true
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                            if (change == null || !change.pressed) break
                            val p = change.position
                            inside = p.x >= -12f && p.x <= size.width + 12f && p.y >= -12f && p.y <= size.height + 12f
                            pressed = inside
                        }
                    } finally {
                        pressed = false
                    }
                    if (inside) curOnPress()
                }
            }
    ) {
        Text(
            text = letter.toString(),
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.Bold,
            fontSize = 17.5.sp,
            color = fg
        )
    }
}
