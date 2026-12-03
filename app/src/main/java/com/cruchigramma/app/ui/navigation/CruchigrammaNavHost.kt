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
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FolderCopy
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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
import com.cruchigramma.app.ui.screens.ArchiveScreen
import com.cruchigramma.app.ui.screens.ArchiveViewModel
import com.cruchigramma.app.ui.screens.GameScreen
import com.cruchigramma.app.ui.screens.GameViewModel
import com.cruchigramma.app.ui.screens.HomeScreen
import com.cruchigramma.app.ui.screens.HomeViewModel
import com.cruchigramma.app.ui.screens.SettingsScreen
import com.cruchigramma.app.ui.screens.SettingsViewModel
import com.cruchigramma.app.ui.screens.StatsScreen
import com.cruchigramma.app.ui.screens.StatsViewModel

sealed class TopTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : TopTab("home", "Hoy", Icons.Rounded.Today, Icons.Outlined.Today)
    data object Archive : TopTab("archive", "Archivo", Icons.Rounded.FolderCopy, Icons.Outlined.FolderCopy)
    data object Stats : TopTab("stats", "Estadísticas", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
}

private val topTabs = listOf(TopTab.Home, TopTab.Archive, TopTab.Stats)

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
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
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
            composable(TopTab.Home.route) {
                val vm: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(appContainer.repository)
                )
                HomeScreen(
                    viewModel = vm,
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
                    factory = StatsViewModel.Factory(appContainer.repository)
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
                        appContainer.repository
                    )
                )
                SettingsScreen(
                    viewModel = vm,
                    onBack = { navController.popBackStack() },
                    onOpenPuzzle = { id -> openPuzzle(id, null) }
                )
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
