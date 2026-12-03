package com.cruchigramma.app.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FactCheck
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cruchigramma.app.model.ThemeMode
import com.cruchigramma.app.ui.components.CrosswordTutorialDialog
import com.cruchigramma.app.ui.components.ExpressiveBackButton
import com.cruchigramma.app.ui.components.ExpressiveLeadingIconBadge
import com.cruchigramma.app.ui.components.ExpressiveSectionHeader
import com.cruchigramma.app.ui.components.ExpressiveSegmentedCard
import com.cruchigramma.app.ui.components.ExpressiveThumbSwitch
import com.cruchigramma.app.ui.components.SegmentedPosition

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
    onOpenPuzzle: (String) -> Unit
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val msg by viewModel.message.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var showResetDialog by remember { mutableStateOf(false) }
    var showTutorial by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importIpuz(context.contentResolver, uri, onOpenPuzzle)
        }
    }

    LaunchedEffect(msg) {
        val m = msg ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(m)
        viewModel.consumeMessage()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = cs.background,
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text("Ajustes") },
                subtitle = { Text("Personalizá tu experiencia") },
                navigationIcon = {
                    ExpressiveBackButton(
                        onClick = onBack,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = cs.background,
                    scrolledContainerColor = cs.surfaceContainer
                ),
                scrollBehavior = scrollBehavior
            )
        },
        modifier = Modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Apariencia
            item {
                Column {
                    ExpressiveSectionHeader("Apariencia")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ExpressiveSegmentedCard(position = SegmentedPosition.Top) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ExpressiveLeadingIconBadge(
                                        icon = Icons.Rounded.Palette,
                                        containerColor = cs.primaryContainer,
                                        contentColor = cs.onPrimaryContainer
                                    )
                                    Column {
                                        Text("Tema", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "Elegí claro, oscuro o automático",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = cs.onSurfaceVariant
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                                ) {
                                    ThemeMode.entries.forEachIndexed { idx, mode ->
                                        val shapes = when (idx) {
                                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                            ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                        }
                                        ToggleButton(
                                            checked = settings.themeMode == mode,
                                            onCheckedChange = { if (it) viewModel.setThemeMode(mode) },
                                            shapes = shapes,
                                            colors = ToggleButtonDefaults.colors(
                                                containerColor = cs.surfaceContainerHighest
                                            ),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(mode.label)
                                        }
                                    }
                                }
                            }
                        }

                        SegmentedSwitchItem(
                            position = SegmentedPosition.Bottom,
                            icon = Icons.Rounded.ColorLens,
                            title = "Color Dinámico (Material You)",
                            subtitle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                "Adapta la paleta entera al fondo de pantalla"
                            } else {
                                "Requiere Android 12 o superior (paleta expresiva)"
                            },
                            checked = settings.useDynamicColor,
                            onCheckedChange = viewModel::setUseDynamicColor
                        )
                    }
                }
            }

            // Tablero y escritura
            item {
                Column {
                    ExpressiveSectionHeader("Tablero y escritura")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Top,
                            icon = Icons.Rounded.FastForward,
                            title = "Avance automático",
                            subtitle = "Pasa automáticamente a la siguiente casilla al escribir",
                            checked = settings.autoAdvance,
                            onCheckedChange = viewModel::setAutoAdvance
                        )
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Middle,
                            icon = Icons.Rounded.SkipNext,
                            title = "Saltar casillas ya escritas",
                            subtitle = "Evita sobrescribir letras al avanzar dentro de una palabra",
                            checked = settings.skipFilledCells,
                            onCheckedChange = viewModel::setSkipFilled
                        )
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Middle,
                            icon = Icons.AutoMirrored.Rounded.FactCheck,
                            title = "Autoverificar al escribir",
                            subtitle = "Marca aciertos o errores al instante (desactiva 'Partida limpia')",
                            checked = settings.autoCheck,
                            onCheckedChange = viewModel::setAutoCheck
                        )
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Middle,
                            icon = Icons.Rounded.Timer,
                            title = "Mostrar cronómetro",
                            subtitle = "Muestra el reloj arriba del tablero durante la partida",
                            checked = settings.showTimer,
                            onCheckedChange = viewModel::setShowTimer
                        )
                        SegmentedActionItem(
                            position = SegmentedPosition.Bottom,
                            icon = Icons.AutoMirrored.Rounded.HelpOutline,
                            title = "Guía rápida y gestos",
                            subtitle = "Repasá cómo girar, deslizar pistas, hacer zoom y usar el lápiz",
                            badgeContainer = cs.tertiaryContainer,
                            badgeContent = cs.onTertiaryContainer,
                            onClick = { showTutorial = true }
                        )
                    }
                }
            }

            // Sensaciones
            item {
                Column {
                    ExpressiveSectionHeader("Sensaciones")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Top,
                            icon = Icons.Rounded.Vibration,
                            title = "Vibración háptica",
                            subtitle = "Respuesta táctil sutil al presionar teclas y botones",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = viewModel::setHaptics
                        )
                        SegmentedSwitchItem(
                            position = SegmentedPosition.Bottom,
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = "Efectos de sonido suaves",
                            subtitle = "Tonos ligeros para teclado, borrado, palabra completa y victoria",
                            checked = settings.soundEffectsEnabled,
                            onCheckedChange = viewModel::setSounds
                        )
                    }
                }
            }

            // Datos locales
            item {
                Column {
                    ExpressiveSectionHeader("Datos locales")
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        SegmentedActionItem(
                            position = SegmentedPosition.Top,
                            icon = Icons.Rounded.FileOpen,
                            title = "Importar crucigrama (.ipuz)",
                            subtitle = "Abrí un archivo .ipuz guardado en tu dispositivo",
                            badgeContainer = cs.primaryContainer,
                            badgeContent = cs.onPrimaryContainer,
                            onClick = { importLauncher.launch(arrayOf("*/*")) }
                        )
                        SegmentedActionItem(
                            position = SegmentedPosition.Bottom,
                            icon = Icons.Rounded.DeleteOutline,
                            title = "Reiniciar estadísticas y partidas",
                            subtitle = "Borra tu progreso local manteniendo el catálogo",
                            badgeContainer = cs.errorContainer,
                            badgeContent = cs.onErrorContainer,
                            titleColor = cs.error,
                            showChevron = false,
                            onClick = { showResetDialog = true }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("¿Reiniciar todo el progreso?") },
            text = { Text("Se borrarán tus partidas guardadas, rachas y mejores tiempos de este dispositivo.") },
            confirmButton = {
                Button(
                    shapes = ButtonDefaults.shapes(),
                    colors = ButtonDefaults.buttonColors(containerColor = cs.error),
                    onClick = {
                        showResetDialog = false
                        viewModel.resetAllStats()
                    }
                ) {
                    Text("Borrar progreso")
                }
            },
            dismissButton = {
                TextButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = { showResetDialog = false }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }

    if (showTutorial) {
        CrosswordTutorialDialog(
            finishLabel = "¡Entendido!",
            onFinish = { showTutorial = false },
            onSkip = { showTutorial = false }
        )
    }
}

@Composable
private fun SegmentedSwitchItem(
    position: SegmentedPosition,
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    ExpressiveSegmentedCard(
        position = position,
        onClick = { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExpressiveLeadingIconBadge(
                icon = icon,
                containerColor = if (checked) cs.secondaryContainer else cs.surfaceContainerHighest,
                contentColor = if (checked) cs.onSecondaryContainer else cs.onSurfaceVariant
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            ExpressiveThumbSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}

@Composable
private fun SegmentedActionItem(
    position: SegmentedPosition,
    icon: ImageVector,
    title: String,
    subtitle: String,
    badgeContainer: Color,
    badgeContent: Color,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    ExpressiveSegmentedCard(
        position = position,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ExpressiveLeadingIconBadge(
                icon = icon,
                containerColor = badgeContainer,
                contentColor = badgeContent
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = titleColor
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }
            if (showChevron) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant
                )
            }
        }
    }
}
