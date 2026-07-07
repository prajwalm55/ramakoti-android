package com.ramakoti.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.ramakoti.app.R

/**
 * Persistent scaffold used for all non-splash / non-about destinations.
 *
 * Shows a Material 3 [NavigationBar] with icons + labels and applies the
 * scaffold's inner padding to the current screen.
 */
@Composable
fun RamakotiAppScaffold(
    navController: NavHostController,
    currentRoute: String?,
    content: @Composable (PaddingValues) -> Unit
) {
    val showBottomBar = currentRoute in BottomTab.entries.map { it.route }
    Scaffold(
        modifier = Modifier,
        bottomBar = {
            AnimatedVisibility(
                visible = showBottomBar,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                RamakotiBottomBar(navController = navController)
            }
        }
    ) { innerPadding ->
        content(innerPadding)
    }
}

@Composable
private fun RamakotiBottomBar(navController: NavHostController) {
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    NavigationBar {
        BottomTab.entries.forEach { tab ->
            val selected = backStack?.destination
                ?.hierarchy
                ?.any { it.route == tab.route } == true || currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = {
                    if (currentRoute == tab.route) return@NavigationBarItem
                    navController.navigate(tab.route) {
                        popUpTo(navController.graph.startDestinationId) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon() else tab.unselectedIcon(),
                        contentDescription = null
                    )
                },
                label = { Text(stringResource(tab.labelRes())) },
                colors = NavigationBarItemDefaults.colors()
            )
        }
    }
}

private fun BottomTab.labelRes(): Int = when (this) {
    BottomTab.HOME -> R.string.nav_home
    BottomTab.HISTORY -> R.string.nav_history
    BottomTab.STATISTICS -> R.string.nav_statistics
    BottomTab.GOALS -> R.string.nav_goals
    BottomTab.SETTINGS -> R.string.nav_settings
}

private fun BottomTab.selectedIcon() = when (this) {
    BottomTab.HOME -> Icons.Filled.Home
    BottomTab.HISTORY -> Icons.Filled.History
    BottomTab.STATISTICS -> Icons.Filled.QueryStats
    BottomTab.GOALS -> Icons.Filled.EmojiEvents
    BottomTab.SETTINGS -> Icons.Filled.Settings
}

private fun BottomTab.unselectedIcon() = when (this) {
    BottomTab.HOME -> Icons.Outlined.Home
    BottomTab.HISTORY -> Icons.Outlined.History
    BottomTab.STATISTICS -> Icons.Outlined.QueryStats
    BottomTab.GOALS -> Icons.Outlined.EmojiEvents
    BottomTab.SETTINGS -> Icons.Outlined.Settings
}

/** Convenience wrapper so screen composables receive a single [Modifier]. */
@Composable
fun PaddingValues.asModifier(): Modifier = Modifier.padding(this)
