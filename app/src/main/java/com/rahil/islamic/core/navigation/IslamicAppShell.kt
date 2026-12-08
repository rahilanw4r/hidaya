package com.rahil.islamic.core.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.rahil.islamic.core.designsystem.components.FloatingNavPill
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.feature.hadith.BooksScreen
import com.rahil.islamic.feature.home.HomeScreen
import com.rahil.islamic.feature.qibla.QiblaScreen
import com.rahil.islamic.feature.quran.QuranScreen
import com.rahil.islamic.feature.reciters.RecitersScreen
import com.rahil.islamic.feature.settings.SettingsScreen
import com.rahil.islamic.feature.tools.TasbihScreen

/**
 * Root navigation shell hosting the 5 primary bottom tabs and secondary routes.
 */
@Composable
fun IslamicAppShell(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val destinations = BottomNavDestination.entries
    val showBottomBar = destinations.any { it.route == currentRoute }
    val reduceMotion = IslamicThemeTokens.reduceMotion

    val navigateToTab: (BottomNavDestination) -> Unit = { destination ->
        navController.navigate(destination.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = IslamicThemeTokens.colors.background,
        bottomBar = {
            if (showBottomBar) {
                FloatingNavPill(
                    destinations = destinations,
                    currentRoute = currentRoute,
                    onSelect = navigateToTab,
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = BottomNavDestination.HOME.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            enterTransition = {
                if (reduceMotion) EnterTransition.None else fadeIn(animationSpec = tween(180))
            },
            exitTransition = {
                if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(140))
            },
        ) {
            composable(BottomNavDestination.HOME.route) {
                HomeScreen(
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                    onNavigateToQibla = { navigateToTab(BottomNavDestination.QIBLA) },
                    onOpenTasbih = { navController.navigate(AppRoutes.TASBIH) },
                )
            }
            composable(BottomNavDestination.QURAN.route) {
                QuranScreen()
            }
            composable(BottomNavDestination.RECITERS.route) {
                RecitersScreen()
            }
            composable(BottomNavDestination.BOOKS.route) {
                BooksScreen()
            }
            composable(BottomNavDestination.QIBLA.route) {
                QiblaScreen()
            }
            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.TASBIH) {
                TasbihScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
