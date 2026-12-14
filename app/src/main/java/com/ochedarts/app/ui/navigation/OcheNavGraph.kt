package com.ochedarts.app.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.ochedarts.app.AppContainer
import com.ochedarts.app.ui.screens.history.MatchHistoryScreen
import com.ochedarts.app.ui.screens.leaderboard.LeaderboardScreen
import com.ochedarts.app.ui.screens.match.MatchScreen
import com.ochedarts.app.ui.screens.players.PlayerDetailScreen
import com.ochedarts.app.ui.screens.players.PlayersScreen
import com.ochedarts.app.ui.screens.settings.SettingsScreen
import com.ochedarts.app.ui.screens.setup.NewMatchScreen
import com.ochedarts.app.ui.screens.summary.MatchSummaryScreen
import com.ochedarts.app.ui.theme.OcheColors

private enum class BottomTab(
    val route: String,
    val label: String,
    val icon: ImageVector
) {
    PLAY("play", "Play", Icons.Rounded.GpsFixed),
    HISTORY("history", "Matches", Icons.Rounded.History),
    PLAYERS("players", "Players", Icons.Rounded.Groups),
    LEADERBOARD("leaderboard", "Ranks", Icons.Rounded.EmojiEvents)
}

@Composable
fun OcheNavHost(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination
    val bottomRoutes = BottomTab.entries.map { it.route }.toSet()
    val showBottomBar = currentDestination?.route in bottomRoutes

    Scaffold(
        containerColor = OcheColors.Background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = OcheColors.Surface,
                    tonalElevation = 0.dp
                ) {
                    BottomTab.entries.forEach { tab ->
                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                        NavigationBarItem(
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
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = {
                                Text(
                                    text = tab.label,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = OcheColors.Emerald,
                                selectedTextColor = OcheColors.Emerald,
                                indicatorColor = OcheColors.EmeraldDark,
                                unselectedIconColor = OcheColors.TextMuted,
                                unselectedTextColor = OcheColors.TextMuted
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomTab.PLAY.route,
            modifier = if (showBottomBar) Modifier.padding(innerPadding) else Modifier
        ) {
            composable(BottomTab.PLAY.route) {
                NewMatchScreen(
                    repository = container.repository,
                    onStartMatch = { matchId -> navController.navigate("match/$matchId") },
                    onResumeMatch = { matchId -> navController.navigate("match/$matchId") },
                    onOpenSettings = { navController.navigate("settings") }
                )
            }

            composable(BottomTab.HISTORY.route) {
                MatchHistoryScreen(
                    repository = container.repository,
                    onOpenSummary = { matchId -> navController.navigate("summary/$matchId") },
                    onResumeMatch = { matchId -> navController.navigate("match/$matchId") }
                )
            }

            composable(BottomTab.PLAYERS.route) {
                PlayersScreen(
                    repository = container.repository,
                    onOpenPlayerDetail = { playerId -> navController.navigate("player/$playerId") }
                )
            }

            composable(BottomTab.LEADERBOARD.route) {
                LeaderboardScreen(
                    repository = container.repository,
                    onOpenPlayerDetail = { playerId -> navController.navigate("player/$playerId") }
                )
            }

            composable(
                route = "match/{matchId}",
                arguments = listOf(navArgument("matchId") { type = NavType.LongType })
            ) { entry ->
                val matchId = entry.arguments?.getLong("matchId") ?: return@composable
                MatchScreen(
                    matchId = matchId,
                    container = container,
                    onMatchFinished = { finishedId ->
                        navController.navigate("summary/$finishedId") {
                            popUpTo("match/$matchId") { inclusive = true }
                        }
                    },
                    onExit = { navController.popBackStack() }
                )
            }

            composable(
                route = "summary/{matchId}",
                arguments = listOf(navArgument("matchId") { type = NavType.LongType })
            ) { entry ->
                val matchId = entry.arguments?.getLong("matchId") ?: return@composable
                MatchSummaryScreen(
                    matchId = matchId,
                    repository = container.repository,
                    onRematch = { newMatchId ->
                        navController.navigate("match/$newMatchId") {
                            popUpTo("summary/$matchId") { inclusive = true }
                        }
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = "player/{playerId}",
                arguments = listOf(navArgument("playerId") { type = NavType.LongType })
            ) { entry ->
                val playerId = entry.arguments?.getLong("playerId") ?: return@composable
                PlayerDetailScreen(
                    playerId = playerId,
                    repository = container.repository,
                    onOpenMatchSummary = { matchId -> navController.navigate("summary/$matchId") },
                    onBack = { navController.popBackStack() }
                )
            }

            composable("settings") {
                SettingsScreen(
                    container = container,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
