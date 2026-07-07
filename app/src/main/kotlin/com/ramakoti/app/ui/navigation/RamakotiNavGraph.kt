package com.ramakoti.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.ramakoti.app.ui.about.AboutScreen
import com.ramakoti.app.ui.goal.GoalsScreen
import com.ramakoti.app.ui.history.HistoryScreen
import com.ramakoti.app.ui.home.HomeScreen
import com.ramakoti.app.ui.settings.SettingsScreen
import com.ramakoti.app.ui.splash.SplashScreen
import com.ramakoti.app.ui.statistics.StatisticsScreen

/**
 * Root navigation graph.
 *
 * Splash is the entry destination and cannot be returned to via back-stack.
 * All other screens live under the bottom-navigation shell managed in
 * `RamakotiAppScaffold`.
 */
@Composable
fun RamakotiNavGraph(
    navController: NavHostController,
    startDestination: String = RamakotiDestinations.SPLASH,
    onNavigateToAbout: () -> Unit
) {
    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(RamakotiDestinations.SPLASH) {
            SplashScreen(
                onFinished = {
                    navController.navigate(RamakotiDestinations.HOME) {
                        popUpTo(RamakotiDestinations.SPLASH) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            )
        }
        composable(RamakotiDestinations.HOME) { HomeScreen() }
        composable(RamakotiDestinations.HISTORY) { HistoryScreen() }
        composable(RamakotiDestinations.STATISTICS) { StatisticsScreen() }
        composable(RamakotiDestinations.GOALS) { GoalsScreen() }
        composable(RamakotiDestinations.SETTINGS) {
            SettingsScreen(onNavigateToAbout = onNavigateToAbout)
        }
        composable(RamakotiDestinations.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
