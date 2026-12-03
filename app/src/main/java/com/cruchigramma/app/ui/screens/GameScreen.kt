package com.cruchigramma.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.focusable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.engine.ShareResultFormatter
import com.cruchigramma.app.engine.SpanishNormalizer
import com.cruchigramma.app.model.ThemeMode
import com.cruchigramma.app.ui.components.ClueBar
import com.cruchigramma.app.ui.components.CluesBottomSheet
import com.cruchigramma.app.ui.components.CrosswordGrid
import com.cruchigramma.app.ui.components.CrosswordTutorialDialog
import com.cruchigramma.app.ui.components.CruchigrammaShapesCatalog
import com.cruchigramma.app.ui.components.ExpressiveBackButton
import com.cruchigramma.app.ui.components.ExpressiveKeyboard
import com.cruchigramma.app.ui.components.PolygonBadge
import com.cruchigramma.app.ui.components.VictoryCelebrationDialog
import com.cruchigramma.app.ui.theme.TabularMetricStyle
import kotlinx.coroutines.flow.StateFlow

@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onBack: () -> Unit,
    onPlayAnother: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportMessage by viewModel.exportStatusMessage.collectAsStateWithLifecycle()
    val boardFullWithErrors by viewModel.boardFullWithErrorsEvent.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val focusRequester = remember { FocusRequester() }
    val snackbarHostState = remember { SnackbarHostState() }

    var showCluesSheet by remember { mutableStateOf(false) }
    var showHelpMenu by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportIpuz(context.contentResolver, uri)
        }
    }

    LaunchedEffect(exportMessage) {
        val msg = exportMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeExportMessage()
    }

    LaunchedEffect(boardFullWithErrors) {
        if (!boardFullWithErrors) return@LaunchedEffect
        viewModel.consumeBoardFullWithErrorsEvent()
        val result = snackbarHostState.showSnackbar(
            message = "¡Tablero completo! Hay alguna letra para revisar.",
            actionLabel = "Comprobar",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.checkBoard()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppPaused()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.isLoading) {
        if (!uiState.isLoading) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val isDark = when (uiState.settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier
            .fillMaxSize()
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (uiState.showTutorial || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.Backspace -> {
                        viewModel.onBackspace()
                        true
                    }
                    Key.Tab -> {
                        viewModel.moveToNextClue(forward = !event.isShiftPressed)
                        true
                    }
                    Key.DirectionLeft -> {
                        viewModel.moveCursorByArrow(0, -1)
                        true
                    }
                    Key.DirectionRight -> {
                        viewModel.moveCursorByArrow(0, 1)
                        true
                    }
                    Key.DirectionUp -> {
                        viewModel.moveCursorByArrow(-1, 0)
                        true
                    }
                    Key.DirectionDown -> {
                        viewModel.moveCursorByArrow(1, 0)
                        true
                    }
                    Key.Enter, Key.Spacebar -> {
                        viewModel.toggleDirection()
                        true
                    }
                    else -> {
                        val unicode = event.nativeKeyEvent.unicodeChar
                        if (unicode > 0) {
                            val ch = unicode.toChar()
                            if (SpanishNormalizer.isValidLetter(ch)) {
                                viewModel.onLetterInput(ch)
                                return@onPreviewKeyEvent true
                            }
                        }
                        false
                    }
                }
            }
    ) { innerPadding ->
        val puzzle = uiState.puzzle
        val progress = uiState.progress

        if (uiState.isLoading || puzzle == null || progress == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                if (uiState.errorMessage != null) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(uiState.errorMessage ?: "Error", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onBack) { Text("Volver") }
                    }
                } else {
                    ContainedLoadingIndicator()
                }
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Compact Expressive Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ExpressiveBackButton(
                    onClick = onBack,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = puzzle.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${puzzle.difficulty.displayName} ${puzzle.difficulty.dimensionLabel}" +
                            if (progress.isCleanSolve) " • ✨ Limpia"
                            else if (progress.usedReveal || progress.usedAutoCheck) " • Con ayudas"
                            else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (uiState.settings.showTimer) {
                    TimerPill(
                        elapsedSecondsFlow = viewModel.elapsedSeconds,
                        isPaused = uiState.isPaused,
                        onClick = viewModel::togglePause
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }

                // Expressive SplitButton for primary Check Word + Help/Reveal/Export menu
                Box {
                    SplitButtonLayout(
                        leadingButton = {
                            SplitButtonDefaults.TonalLeadingButton(
                                onClick = { viewModel.checkWord() }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircleOutline,
                                    contentDescription = "Comprobar palabra",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        },
                        trailingButton = {
                            SplitButtonDefaults.TonalTrailingButton(
                                checked = showHelpMenu,
                                onCheckedChange = { showHelpMenu = it }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Más ayudas",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )

                    DropdownMenuPopup(
                        expanded = showHelpMenu,
                        onDismissRequest = { showHelpMenu = false }
                    ) {
                        val menuCs = MaterialTheme.colorScheme
                        DropdownMenuGroup(
                            shapes = MenuDefaults.groupShape(0, 3),
                            containerColor = menuCs.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text("Comprobar letra") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, null) },
                                shape = MenuDefaults.itemShape(0, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.checkLetter()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Comprobar palabra") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, null) },
                                shape = MenuDefaults.itemShape(1, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.checkWord()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Comprobar tablero") },
                                leadingIcon = { Icon(Icons.Rounded.CheckCircleOutline, null) },
                                shape = MenuDefaults.itemShape(2, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.checkBoard()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                        DropdownMenuGroup(
                            shapes = MenuDefaults.groupShape(1, 3),
                            containerColor = menuCs.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text("Revelar letra") },
                                leadingIcon = { Icon(Icons.Rounded.Lightbulb, null) },
                                shape = MenuDefaults.itemShape(0, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.revealLetter()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Revelar palabra") },
                                leadingIcon = { Icon(Icons.Rounded.AutoFixHigh, null) },
                                shape = MenuDefaults.itemShape(1, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.revealWord()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Revelar tablero") },
                                leadingIcon = { Icon(Icons.Rounded.Visibility, null) },
                                shape = MenuDefaults.itemShape(2, 3).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.revealBoard()
                                }
                            )
                        }

                        Spacer(modifier = Modifier.height(MenuDefaults.GroupSpacing))

                        DropdownMenuGroup(
                            shapes = MenuDefaults.groupShape(2, 3),
                            containerColor = menuCs.surfaceContainerHigh
                        ) {
                            DropdownMenuItem(
                                text = { Text("Cómo jugar (guía)") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, null) },
                                shape = MenuDefaults.itemShape(0, 4).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.openTutorial()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Exportar .ipuz") },
                                leadingIcon = { Icon(Icons.Rounded.FileUpload, null) },
                                shape = MenuDefaults.itemShape(1, 4).shape,
                                onClick = {
                                    showHelpMenu = false
                                    val slug = puzzle.title.lowercase()
                                        .replace(Regex("[^a-z0-9]+"), "_")
                                        .trim('_')
                                        .ifBlank { "tablero" }
                                    exportLauncher.launch("cruchigramma_$slug.ipuz")
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Limpiar errores") },
                                leadingIcon = { Icon(Icons.Rounded.CleaningServices, null) },
                                shape = MenuDefaults.itemShape(2, 4).shape,
                                onClick = {
                                    showHelpMenu = false
                                    viewModel.clearErrors()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Reiniciar tablero") },
                                leadingIcon = { Icon(Icons.Rounded.Refresh, null) },
                                shape = MenuDefaults.itemShape(3, 4).shape,
                                onClick = {
                                    showHelpMenu = false
                                    showResetConfirm = true
                                }
                            )
                        }
                    }
                }
            }

            // Thin wavy progress indicator
            LinearWavyProgressIndicator(
                progress = { uiState.progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            )

            // Center Crossword Board Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                CrosswordGrid(
                    puzzle = puzzle,
                    progress = progress,
                    selectedPosition = uiState.selectedPosition,
                    activeWordCells = uiState.activeWordCells,
                    celebratingWordCells = uiState.celebratingWordCells,
                    activeDirection = uiState.activeDirection,
                    isPencilMode = uiState.isPencilMode,
                    isDarkTheme = isDark,
                    isPaused = uiState.isPaused,
                    onCellTap = viewModel::onCellTap,
                    modifier = Modifier.fillMaxSize()
                )

                // Pause overlay covering grid letters
                this@Column.AnimatedVisibility(
                    visible = uiState.isPaused,
                    enter = fadeIn() + scaleIn(initialScale = 0.94f),
                    exit = fadeOut() + scaleOut(targetScale = 0.94f)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PolygonBadge(
                                polygon = CruchigrammaShapesCatalog.VictoryBurst,
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                modifier = Modifier.size(80.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Pause,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "Partida en pausa",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tocá continuar cuando quieras retomar el tablero",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = viewModel::resumeGame,
                                shapes = ButtonDefaults.shapes(),
                                contentPadding = ButtonDefaults.ButtonWithIconContentPadding
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Continuar")
                            }
                        }
                    }
                }
            }

            // Active Clue Strip
            ClueBar(
                activeClue = uiState.activeClue,
                clueNavigationDirection = uiState.clueNavigationDirection,
                isPencilMode = uiState.isPencilMode,
                isClueFilled = uiState.isActiveClueFilled,
                hapticsEnabled = uiState.settings.hapticsEnabled,
                onPreviousClue = { viewModel.moveToNextClue(forward = false) },
                onNextClue = { viewModel.moveToNextClue(forward = true) },
                onToggleDirection = viewModel::toggleDirection,
                onOpenAllClues = { showCluesSheet = true },
                onTogglePencilMode = viewModel::togglePencilMode
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Bigger Custom Spanish M3 Expressive Keyboard
            ExpressiveKeyboard(
                activeDirection = uiState.activeDirection,
                isPencilMode = uiState.isPencilMode,
                hapticsEnabled = uiState.settings.hapticsEnabled,
                onLetterPress = viewModel::onLetterInput,
                onBackspace = viewModel::onBackspace,
                onToggleDirection = viewModel::toggleDirection
            )
        }

        if (showCluesSheet) {
            CluesBottomSheet(
                puzzle = puzzle,
                progress = progress,
                activeClue = uiState.activeClue,
                onSelectClue = { clue -> viewModel.selectClue(clue) },
                onDismiss = { showCluesSheet = false }
            )
        }

        if (uiState.showVictoryDialog) {
            VictoryCelebrationDialog(
                puzzle = puzzle,
                progress = progress,
                currentStreak = uiState.currentStreak,
                onShare = {
                    val text = viewModel.buildShareText() ?: return@VictoryCelebrationDialog
                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                        putExtra(Intent.EXTRA_TEXT, text)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "Compartir resultado"))
                },
                onPlayAnother = {
                    viewModel.dismissVictoryDialog()
                    onPlayAnother()
                },
                onDismiss = viewModel::dismissVictoryDialog
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text("¿Reiniciar tablero?") },
                text = { Text("Se borrarán todas las letras ingresadas y el cronómetro volverá a cero.") },
                confirmButton = {
                    Button(
                        shapes = ButtonDefaults.shapes(),
                        onClick = {
                            showResetConfirm = false
                            viewModel.resetBoard()
                        }
                    ) {
                        Text("Reiniciar")
                    }
                },
                dismissButton = {
                    TextButton(
                        shapes = ButtonDefaults.shapes(),
                        onClick = { showResetConfirm = false }
                    ) {
                        Text("Cancelar")
                    }
                }
            )
        }

        if (uiState.showTutorial) {
            CrosswordTutorialDialog(
                finishLabel = "¡A jugar!",
                onFinish = viewModel::completeOrSkipTutorial,
                onSkip = viewModel::completeOrSkipTutorial
            )
        }
    }
}

@Composable
private fun TimerPill(
    elapsedSecondsFlow: StateFlow<Long>,
    isPaused: Boolean,
    onClick: () -> Unit
) {
    val elapsedSeconds by elapsedSecondsFlow.collectAsStateWithLifecycle()
    val corner by animateDpAsState(
        targetValue = if (isPaused) 12.dp else 20.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "timerCorner"
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (isPaused) MaterialTheme.colorScheme.tertiaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (isPaused) MaterialTheme.colorScheme.onTertiaryContainer
        else MaterialTheme.colorScheme.onSurface
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            AnimatedContent(
                targetState = isPaused,
                transitionSpec = {
                    (scaleIn(initialScale = 0.8f) + fadeIn()) togetherWith
                        (scaleOut(targetScale = 0.8f) + fadeOut())
                },
                label = "timerIcon"
            ) { paused ->
                Icon(
                    imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = if (paused) "Reanudar" else "Pausar",
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = ShareResultFormatter.formatTime(elapsedSeconds),
                style = TabularMetricStyle.copy(fontSize = MaterialTheme.typography.labelLarge.fontSize)
            )
        }
    }
}
