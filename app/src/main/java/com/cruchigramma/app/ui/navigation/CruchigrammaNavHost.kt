package com.cruchigramma.app.ui.navigation

import android.net.Uri
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.cruchigramma.app.AppContainer
import com.cruchigramma.app.games.circuitos.CircuitosScreen
import com.cruchigramma.app.games.combinadas.CombinadasScreen
import com.cruchigramma.app.games.common.ArcadeStatsSnapshot
import com.cruchigramma.app.games.common.GameMode
import com.cruchigramma.app.games.common.MiniGameId
import com.cruchigramma.app.games.criptograma.CriptogramaScreen
import com.cruchigramma.app.games.cuadramente.CuadramenteScreen
import com.cruchigramma.app.games.entreletras.EntreLetrasScreen
import com.cruchigramma.app.games.mentemaestra.MenteMaestraScreen
import com.cruchigramma.app.games.nexos.NexosScreen
import com.cruchigramma.app.games.nuncacuatro.NuncaCuatroScreen
import com.cruchigramma.app.games.panal.PanalScreen
import com.cruchigramma.app.games.sopa.SopaScreen
import com.cruchigramma.app.games.sudoku.SudokuScreen
import com.cruchigramma.app.games.telar.TelarScreen
import com.cruchigramma.app.games.wordle.WordleScreen
import com.cruchigramma.app.ui.screens.ArchiveScreen
import com.cruchigramma.app.ui.screens.ArchiveViewModel
import com.cruchigramma.app.ui.screens.GameScreen
import com.cruchigramma.app.ui.screens.GameViewModel
import com.cruchigramma.app.ui.screens.HomeScreen
import com.cruchigramma.app.ui.screens.HomeViewModel
import com.cruchigramma.app.ui.screens.HubScreen
import com.cruchigramma.app.ui.screens.SettingsScreen
import com.cruchigramma.app.ui.screens.SettingsViewModel
import com.cruchigramma.app.ui.screens.StatsScreen
import com.cruchigramma.app.ui.screens.StatsViewModel
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : TopTab("home", "Crucigrama", Icons.Rounded.GridOn, Icons.Outlined.GridOn)
    data object Hub : TopTab("hub", "Juegos", Icons.Rounded.Apps, Icons.Outlined.Apps)
    data object Archive : TopTab("archive", "Archivo", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy)
    data object Stats : TopTab("stats", "Estadísticas", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

private val topTabs = listOf(TopTab.Home, TopTab.Hub, TopTab.Archive, TopTab.Stats)

@Composable
fun CruchigrammaNavHost(appContainer: AppContainer) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val showBottomBar = topTabs.any { tab ->
        currentDestination?.hierarchy?.any { it.route == tab.route } == true
    }

    val spatialIntOffset = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val spatialFloat = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()

    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            appContainer.wordBankProvider.getLexiconData()
        }
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openPuzzle: (String, String?) -> Unit = { puzzleId, dailyIso ->
        val encodedId = Uri.encode(puzzleId)
        val route = if (dailyIso != null) {
            "game/$encodedId?daily=$dailyIso"
        } else {
            "game/$encodedId"
        }
        navController.navigate(route)
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp
                ) {
                    ShortNavigationBar(
                        containerColor = Color.Transparent
                    ) {
                        topTabs.forEach { tab ->
                            val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                            ShortNavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Crossfade(targetState = selected, label = "navIcon_${tab.route}") { isSel ->
                                        Icon(
                                            imageVector = if (isSel) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopTab.Home.route,
            enterTransition = {
                fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spatialFloat)
            },
            exitTransition = {
                fadeOut(animationSpec = tween(160))
            },
            popEnterTransition = {
                fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.96f, animationSpec = spatialFloat)
            },
            popExitTransition = {
                fadeOut(animationSpec = tween(160))
            },
            modifier = Modifier.padding(bottom = if (showBottomBar) innerPadding.calculateBottomPadding() else 0.dp)
        ) {
            composable(TopTab.Hub.route) {
                HubScreen(
                    repository = appContainer.repository,
                    arcadeProgressStore = appContainer.arcadeProgressStore,
                    wordBankProvider = appContainer.wordBankProvider,
                    onOpenArcadeGame = { gameId, gameMode ->
                        navController.navigate("arcade/${gameId.id}/${gameMode.routeKey}")
                    },
                    onOpenCrosswordTab = { navigateToTab(TopTab.Home.route) },
                    onOpenCrosswordPuzzle = openPuzzle,
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable(TopTab.Home.route) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(appContainer.repository)
                )
                val arcadeStats by appContainer.arcadeProgressStore.statsFlow
                    .collectAsStateWithLifecycle(initialValue = ArcadeStatsSnapshot())
                val todayIso = remember { LocalDate.now().toString() }
                val companionGamesCount = remember {
                    MiniGameId.entries.count { it != MiniGameId.CRUCIGRAMA }
                }
                HomeScreen(
                    viewModel = vm,
                    otherGamesSolvedToday = arcadeStats.dailySolvedCount(todayIso),
                    otherGamesTotalCount = companionGamesCount,
                    onOpenGamesHub = { navigateToTab(TopTab.Hub.route) },
                    onOpenPuzzle = openPuzzle,
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable(TopTab.Archive.route) {
                val vm: ArchiveViewModel = viewModel(
                    factory = ArchiveViewModel.Factory(appContainer.repository)
                )
                ArchiveScreen(
                    viewModel = vm,
                    onOpenPuzzle = { id -> openPuzzle(id, null) }
                )
            }

            composable(TopTab.Stats.route) {
                val vm: StatsViewModel = viewModel(
                    factory = StatsViewModel.Factory(
                        appContainer.repository,
                        appContainer.arcadeProgressStore
                    )
                )
                StatsScreen(viewModel = vm)
            }

            composable(
                route = "settings",
                enterTransition = {
                    slideInHorizontally(animationSpec = spatialIntOffset) { it / 3 } + fadeIn(tween(220))
                },
                exitTransition = {
                    slideOutHorizontally(animationSpec = spatialIntOffset) { it / 3 } + fadeOut(tween(180))
                },
                popEnterTransition = {
                    fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutHorizontally(animationSpec = spatialIntOffset) { it / 3 } + fadeOut(tween(180))
                }
            ) {
                val vm: SettingsViewModel = viewModel(
                    factory = SettingsViewModel.Factory(
                        appContainer.settingsDataStore,
                        appContainer.repository,
                        appContainer.arcadeProgressStore
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenPuzzle = { id -> openPuzzle(id, null) }
                )
            }

            composable(
                route = "arcade/{gameId}/{mode}",
                arguments = listOf(
                    navArgument("gameId") { type = NavType.StringType },
                    navArgument("mode") { type = NavType.StringType }
                ),
                enterTransition = {
                    slideInVertically(animationSpec = spatialIntOffset) { it / 8 } +
                        scaleIn(initialScale = 0.94f, animationSpec = spatialFloat) +
                        fadeIn(tween(220))
                },
                exitTransition = {
                    fadeOut(tween(160))
                },
                popEnterTransition = {
                    fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutVertically(animationSpec = spatialIntOffset) { it / 10 } +
                        scaleOut(targetScale = 0.95f, animationSpec = spatialFloat) +
                        fadeOut(tween(180))
                }
            ) { entry ->
                val gameId = MiniGameId.fromId(entry.arguments?.getString("gameId"))
                val initialMode = GameMode.fromRouteKey(entry.arguments?.getString("mode"))
                val back: () -> Unit = { navController.popBackStack() }

                when (gameId) {
                    MiniGameId.PALABRA_OCULTA -> WordleScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.PANAL_DE_LETRAS -> PanalScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.SOPA_DE_LETRAS -> SopaScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.COMBINADAS -> CombinadasScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.CRIPTOGRAMA -> CriptogramaScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.NEXOS -> NexosScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.ENTRE_LETRAS -> EntreLetrasScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.EL_TELAR -> TelarScreen(
                        initialMode = initialMode,
                        wordBankProvider = appContainer.wordBankProvider,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.SUDOKU -> SudokuScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.CUADRAMENTE -> CuadramenteScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.NUNCA_CUATRO -> NuncaCuatroScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.MENTE_MAESTRA -> MenteMaestraScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.CIRCUITOS -> CircuitosScreen(
                        initialMode = initialMode,
                        arcadeProgressStore = appContainer.arcadeProgressStore,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer,
                        onBack = back
                    )
                    MiniGameId.CRUCIGRAMA, null -> back()
                }
            }

            composable(
                route = "game/{puzzleId}?daily={daily}",
                arguments = listOf(
                    navArgument("puzzleId") { type = NavType.StringType },
                    navArgument("daily") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                ),
                enterTransition = {
                    slideInVertically(animationSpec = spatialIntOffset) { it / 8 } +
                        scaleIn(initialScale = 0.94f, animationSpec = spatialFloat) +
                        fadeIn(tween(220))
                },
                exitTransition = {
                    fadeOut(tween(160))
                },
                popEnterTransition = {
                    fadeIn(tween(200))
                },
                popExitTransition = {
                    slideOutVertically(animationSpec = spatialIntOffset) { it / 10 } +
                        scaleOut(targetScale = 0.95f, animationSpec = spatialFloat) +
                        fadeOut(tween(180))
                }
            ) { backStackEntry ->
                val rawId = backStackEntry.arguments?.getString("puzzleId") ?: return@composable
                val puzzleId = Uri.decode(rawId)
                val dailyIso = backStackEntry.arguments?.getString("daily")
                val vm: GameViewModel = viewModel(
                    key = "game_$puzzleId",
                    factory = GameViewModel.Factory(
                        puzzleId = puzzleId,
                        dailyDateIso = dailyIso,
                        repository = appContainer.repository,
                        settingsDataStore = appContainer.settingsDataStore,
                        soundEffectsPlayer = appContainer.soundEffectsPlayer
                    )
                )
                GameScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onPlayAnother = {
                        navController.popBackStack(TopTab.Home.route, inclusive = false)
                    }
                )
            }
        }
    }
}
