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
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.rahil.islamic.core.designsystem.components.FloatingNavPill
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.feature.hadith.BooksScreen
import com.rahil.islamic.feature.home.HomeScreen
import com.rahil.islamic.feature.qibla.QiblaScreen
import com.rahil.islamic.feature.quran.OfflineDownloadsScreen
import com.rahil.islamic.feature.quran.QuranReaderScreen
import com.rahil.islamic.feature.quran.QuranScreen
import com.rahil.islamic.feature.quran.QuranSearchScreen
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
                    onOpenQuranReader = { surahId, ayahNumber ->
                        navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
                    },
                )
            }
            composable(BottomNavDestination.QURAN.route) {
                QuranScreen(
                    onOpenSearch = { navController.navigate(AppRoutes.QURAN_SEARCH) },
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                    onOpenSurah = { surahId, ayahNumber ->
                        navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
                    },
                    onOpenJuz = { juzNumber ->
                        navController.navigate(AppRoutes.quranReaderJuz(juzNumber))
                    },
                )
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
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                )
            }
            composable(AppRoutes.TASBIH) {
                TasbihScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.QURAN_DOWNLOADS) {
                OfflineDownloadsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.QURAN_SEARCH) {
                QuranSearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenSurah = { surahId, ayahNumber ->
                        navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
                    },
                    onOpenJuz = { juzNumber ->
                        navController.navigate(AppRoutes.quranReaderJuz(juzNumber))
                    },
                )
            }
            composable(
                route = AppRoutes.QURAN_READER_SURAH,
                arguments = listOf(
                    navArgument("surahId") { type = NavType.IntType },
                    navArgument("ayahNumber") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) {
                QuranReaderScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                )
            }
            composable(
                route = AppRoutes.QURAN_READER_JUZ,
                arguments = listOf(
                    navArgument("juzNumber") { type = NavType.IntType },
                ),
            ) {
                QuranReaderScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                )
            }
        }
    }
}
