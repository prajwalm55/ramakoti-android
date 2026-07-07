package com.ramakoti.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.ramakoti.app.domain.model.ThemeMode
import com.ramakoti.app.ui.MainViewModel
import com.ramakoti.app.ui.navigation.RamakotiAppScaffold
import com.ramakoti.app.ui.navigation.RamakotiDestinations
import com.ramakoti.app.ui.navigation.RamakotiNavGraph
import com.ramakoti.app.ui.theme.RamakotiTheme
import dagger.hilt.android.AndroidEntryPoint

/**
 * Single activity host — hosts the entire Compose UI including navigation.
 *
 * Uses the AndroidX splash screen library so the launcher animation stays
 * visible until the initial theme state is loaded from DataStore.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        var keepSplash = true
        splash.setKeepOnScreenCondition { keepSplash }

        setContent {
            val viewModel: MainViewModel = hiltViewModel()
            val state by viewModel.state.collectAsState()

            if (!state.isLoading) keepSplash = false

            val darkTheme = when (state.themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
            }

            RamakotiTheme(
                darkTheme = darkTheme,
                dynamicColor = state.useDynamicColor
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = androidx.compose.material3.MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    val backStack by navController.currentBackStackEntryAsState()
                    val currentRoute = backStack?.destination?.route

                    RamakotiAppScaffold(
                        navController = navController,
                        currentRoute = currentRoute
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            RamakotiNavGraph(
                                navController = navController,
                                onNavigateToAbout = {
                                    navController.navigate(RamakotiDestinations.ABOUT)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
