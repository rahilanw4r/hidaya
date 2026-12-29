package com.bootscreen.hidaya.core.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bootscreen.hidaya.core.designsystem.components.FloatingNavPill
import com.bootscreen.hidaya.core.designsystem.components.LocalScaffoldBottomPadding
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.feature.hadith.BooksScreen
import com.bootscreen.hidaya.feature.hadith.HadithChapterReaderScreen
import com.bootscreen.hidaya.feature.hadith.HadithChaptersScreen
import com.bootscreen.hidaya.feature.hadith.HadithSearchScreen
import com.bootscreen.hidaya.feature.guide.HidayaGuideScreen
import com.bootscreen.hidaya.feature.home.HomeScreen
import com.bootscreen.hidaya.feature.pro.ProScreen
import com.bootscreen.hidaya.feature.qibla.QiblaScreen
import com.bootscreen.hidaya.feature.quran.OfflineDownloadsScreen
import com.bootscreen.hidaya.feature.quran.QuranReaderScreen
import com.bootscreen.hidaya.feature.quran.QuranRemindersScreen
import com.bootscreen.hidaya.feature.quran.QuranScreen
import com.bootscreen.hidaya.feature.quran.QuranSearchScreen
import com.bootscreen.hidaya.feature.reciters.AudioPlayerViewModel
import com.bootscreen.hidaya.feature.reciters.FullAudioPlayerSheet
import com.bootscreen.hidaya.feature.reciters.MiniPlayerBar
import com.bootscreen.hidaya.feature.reciters.ReciterDetailScreen
import com.bootscreen.hidaya.feature.reciters.RecitersScreen
import com.bootscreen.hidaya.feature.settings.FiqhPreferenceScreen
import com.bootscreen.hidaya.feature.settings.PrivacyPolicyScreen
import com.bootscreen.hidaya.feature.settings.SettingsScreen
import com.bootscreen.hidaya.feature.tools.AdhkarScreen
import com.bootscreen.hidaya.feature.tools.HijriCalendarScreen
import com.bootscreen.hidaya.feature.tools.HisnulMuslimScreen
import com.bootscreen.hidaya.feature.tools.NamesOfAllahScreen
import com.bootscreen.hidaya.feature.tools.NearbyMosquesScreen
import com.bootscreen.hidaya.feature.tools.SalahGuideScreen
import com.bootscreen.hidaya.feature.tools.SukoonScreen
import com.bootscreen.hidaya.feature.tools.SunniSchoolsScreen
import com.bootscreen.hidaya.feature.tools.TasbihScreen
import com.bootscreen.hidaya.feature.tools.ToolsHubScreen
import com.bootscreen.hidaya.feature.tools.ZakatScreen

/**
 * Root navigation shell hosting the 5 primary bottom tabs, secondary routes,
 * and persistent audio mini player + full player sheet.
 */
@Composable
fun IslamicAppShell(
    pendingQuranTarget: Pair<Int, Int>? = null,
    onConsumedPendingQuranTarget: () -> Unit = {},
    pendingRoute: String? = null,
    onConsumedPendingRoute: () -> Unit = {},
    modifier: Modifier = Modifier,
    audioPlayerViewModel: AudioPlayerViewModel = hiltViewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val destinations = BottomNavDestination.entries
    val showBottomBar = destinations.any { it.route == currentRoute }
    val reduceMotion = IslamicThemeTokens.reduceMotion
    val playbackState by audioPlayerViewModel.playbackState.collectAsStateWithLifecycle()
    val lyricsState by audioPlayerViewModel.lyricsState.collectAsStateWithLifecycle()
    var showFullPlayer by remember { mutableStateOf(false) }

    androidx.compose.runtime.LaunchedEffect(pendingQuranTarget) {
        if (pendingQuranTarget != null) {
            val (surahId, ayahNumber) = pendingQuranTarget
            navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
            onConsumedPendingQuranTarget()
        }
    }

    androidx.compose.runtime.LaunchedEffect(pendingRoute) {
        if (!pendingRoute.isNullOrBlank()) {
            navController.navigate(pendingRoute) {
                launchSingleTop = true
            }
            onConsumedPendingRoute()
        }
    }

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
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (showBottomBar || playbackState.hasActiveTrack) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AnimatedVisibility(
                        visible = playbackState.hasActiveTrack,
                        enter = if (reduceMotion) {
                            EnterTransition.None
                        } else {
                            slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(220))
                        },
                        exit = if (reduceMotion) {
                            ExitTransition.None
                        } else {
                            slideOutVertically(tween(180)) { it / 2 } + fadeOut(tween(160))
                        },
                    ) {
                        MiniPlayerBar(
                            playbackState = playbackState,
                            onOpenFullPlayer = { showFullPlayer = true },
                            onTogglePlayPause = audioPlayerViewModel::togglePlayPause,
                            onSkipNext = audioPlayerViewModel::skipNext,
                            onClose = {
                                showFullPlayer = false
                                audioPlayerViewModel.closePlayer()
                            },
                            modifier = if (showBottomBar) {
                                Modifier
                            } else {
                                Modifier
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                            },
                        )
                    }
                    if (showBottomBar) {
                        FloatingNavPill(
                            destinations = destinations,
                            currentRoute = currentRoute,
                            onSelect = navigateToTab,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        val navHostModifier = if (!showBottomBar && playbackState.hasActiveTrack) {
            Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        } else {
            Modifier.fillMaxSize()
        }
        val contentBottomPadding = if (showBottomBar) {
            innerPadding.calculateBottomPadding()
        } else {
            0.dp
        }
        CompositionLocalProvider(LocalScaffoldBottomPadding provides contentBottomPadding) {
            NavHost(
                navController = navController,
                startDestination = BottomNavDestination.HOME.route,
                modifier = navHostModifier,
            enterTransition = {
                if (reduceMotion) {
                    EnterTransition.None
                } else {
                    fadeIn(animationSpec = tween(220)) + scaleIn(
                        initialScale = 0.985f,
                        animationSpec = tween(220),
                    )
                }
            },
            exitTransition = {
                if (reduceMotion) ExitTransition.None else fadeOut(animationSpec = tween(150))
            },
        ) {
            composable(BottomNavDestination.HOME.route) {
                HomeScreen(
                    onNavigateToQibla = { navigateToTab(BottomNavDestination.QIBLA) },
                    onOpenTasbih = { navController.navigate(AppRoutes.TASBIH) },
                    onOpenAdhkar = { navController.navigate(AppRoutes.ADHKAR) },
                    onOpenSukoon = { navController.navigate(AppRoutes.SUKOON) },
                    onOpenNearbyMosques = { navController.navigate(AppRoutes.NEARBY_MOSQUES) },
                    onOpenTools = { navController.navigate(AppRoutes.TOOLS_HUB) },
                    onOpenQuranReader = { surahId, ayahNumber ->
                        navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
                    },
                    onOpenQuranReminders = { navController.navigate(AppRoutes.QURAN_REMINDERS) },
                    onOpenGuide = { navController.navigate(AppRoutes.HIDAYA_GUIDE) },
                    onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) },
                    onOpenFiqhPreference = { navController.navigate(AppRoutes.FIQH_PREFERENCE) },
                    onOpenSalahGuide = { navController.navigate(AppRoutes.SALAH_GUIDE) },
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                    onOpenCalendar = { navController.navigate(AppRoutes.hijriCalendar(ramadanTab = false)) },
                    onOpenZakat = { navController.navigate(AppRoutes.ZAKAT) },
                    onOpenNamesOfAllah = { navController.navigate(AppRoutes.NAMES_OF_ALLAH) },
                )
            }
            composable(BottomNavDestination.QURAN.route) {
                QuranScreen(
                    onOpenSearch = { navController.navigate(AppRoutes.quranSearch()) },
                    onVoiceSearch = { spoken -> navController.navigate(AppRoutes.quranSearch(spoken)) },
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
                RecitersScreen(
                    onOpenReciter = { reciterId ->
                        navController.navigate(AppRoutes.reciterDetail(reciterId))
                    },
                )
            }
            composable(
                route = AppRoutes.RECITER_DETAIL,
                arguments = listOf(navArgument("reciterId") { type = NavType.IntType }),
            ) {
                ReciterDetailScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                )
            }
            composable(BottomNavDestination.BOOKS.route) {
                BooksScreen(
                    onOpenCollection = { collectionId ->
                        navController.navigate(AppRoutes.hadithChapters(collectionId))
                    },
                    onOpenHadith = { collectionId, chapterNumber, hadithNumber ->
                        navController.navigate(
                            AppRoutes.hadithReader(collectionId, chapterNumber, hadithNumber),
                        )
                    },
                    onOpenSearch = { navController.navigate(AppRoutes.HADITH_SEARCH) },
                    onOpenHisnulMuslim = { navController.navigate(AppRoutes.HISNUL_MUSLIM) },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                )
            }
            composable(AppRoutes.HADITH_SEARCH) {
                HadithSearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpenHadith = { collectionId, chapterNumber, hadithNumber ->
                        navController.navigate(
                            AppRoutes.hadithReader(collectionId, chapterNumber, hadithNumber),
                        )
                    },
                )
            }
            composable(
                route = AppRoutes.HADITH_CHAPTERS,
                arguments = listOf(navArgument("collectionId") { type = NavType.StringType }),
            ) {
                HadithChaptersScreen(
                    onBack = { navController.popBackStack() },
                    onOpenChapter = { collectionId, chapterNumber, targetHadith ->
                        navController.navigate(
                            AppRoutes.hadithReader(collectionId, chapterNumber, targetHadith),
                        )
                    },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                )
            }
            composable(
                route = AppRoutes.HADITH_READER,
                arguments = listOf(
                    navArgument("collectionId") { type = NavType.StringType },
                    navArgument("chapterNumber") { type = NavType.IntType },
                    navArgument("targetHadith") {
                        type = NavType.StringType
                        defaultValue = "0"
                    },
                ),
            ) {
                HadithChapterReaderScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(BottomNavDestination.QIBLA.route) {
                QiblaScreen()
            }
            composable(AppRoutes.HIDAYA_GUIDE) {
                HidayaGuideScreen(
                    onBack = { navController.popBackStack() },
                    onOpenQuran = {
                        navController.navigate(BottomNavDestination.QURAN.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenQuranSurah = { surahId, ayahNumber ->
                        navController.navigate(AppRoutes.quranReaderSurah(surahId, ayahNumber))
                    },
                    onOpenHadithBooks = {
                        navController.navigate(BottomNavDestination.BOOKS.route) {
                            launchSingleTop = true
                        }
                    },
                    onOpenHadithCollection = { collectionId ->
                        navController.navigate(AppRoutes.hadithChapters(collectionId))
                    },
                    onOpenHadithReader = { collectionId, chapterNumber, hadithNumber ->
                        navController.navigate(
                            AppRoutes.hadithReader(collectionId, chapterNumber, hadithNumber),
                        )
                    },
                )
            }
            composable(AppRoutes.SETTINGS) {
                SettingsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenDownloads = { navController.navigate(AppRoutes.QURAN_DOWNLOADS) },
                    onOpenTools = { navController.navigate(AppRoutes.TOOLS_HUB) },
                    onOpenPrivacyPolicy = { navController.navigate(AppRoutes.PRIVACY_POLICY) },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                    onOpenQuranReminders = { navController.navigate(AppRoutes.QURAN_REMINDERS) },
                )
            }
            composable(AppRoutes.FIQH_PREFERENCE) {
                FiqhPreferenceScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.SALAH_GUIDE) {
                SalahGuideScreen(
                    onBack = { navController.popBackStack() },
                    onOpenFiqhPreference = { navController.navigate(AppRoutes.FIQH_PREFERENCE) },
                )
            }
            composable(AppRoutes.QURAN_REMINDERS) {
                QuranRemindersScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.PRO_UPGRADE) {
                ProScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.PRIVACY_POLICY) {
                PrivacyPolicyScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.TASBIH) {
                TasbihScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.TOOLS_HUB) {
                ToolsHubScreen(
                    onBack = { navController.popBackStack() },
                    onOpenAdhkar = { navController.navigate(AppRoutes.ADHKAR) },
                    onOpenHisnulMuslim = { navController.navigate(AppRoutes.HISNUL_MUSLIM) },
                    onOpenSukoon = { navController.navigate(AppRoutes.SUKOON) },
                    onOpenSunniSchools = { navController.navigate(AppRoutes.SUNNI_SCHOOLS) },
                    onOpenNearbyMosques = { navController.navigate(AppRoutes.NEARBY_MOSQUES) },
                    onOpenNamesOfAllah = { navController.navigate(AppRoutes.NAMES_OF_ALLAH) },
                    onOpenTasbih = { navController.navigate(AppRoutes.TASBIH) },
                    onOpenCalendar = { initialRamadan ->
                        navController.navigate(AppRoutes.hijriCalendar(ramadanTab = initialRamadan))
                    },
                    onOpenZakat = { navController.navigate(AppRoutes.ZAKAT) },
                )
            }
            composable(AppRoutes.ADHKAR) {
                AdhkarScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.HISNUL_MUSLIM) {
                HisnulMuslimScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.SUKOON) {
                SukoonScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.SUNNI_SCHOOLS) {
                SunniSchoolsScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.NEARBY_MOSQUES) {
                NearbyMosquesScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.NAMES_OF_ALLAH) {
                NamesOfAllahScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.ZAKAT) {
                ZakatScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(
                route = AppRoutes.HIJRI_CALENDAR,
                arguments = listOf(
                    navArgument("tab") {
                        type = NavType.StringType
                        defaultValue = "hijri"
                    },
                ),
            ) {
                HijriCalendarScreen(
                    onBack = { navController.popBackStack() },
                )
            }
            composable(AppRoutes.QURAN_DOWNLOADS) {
                OfflineDownloadsScreen(
                    onBack = { navController.popBackStack() },
                    onOpenProUpgrade = { navController.navigate(AppRoutes.PRO_UPGRADE) },
                )
            }
            composable(
                route = AppRoutes.QURAN_SEARCH,
                arguments = listOf(
                    navArgument("query") {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
            ) {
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

    if (showFullPlayer && playbackState.hasActiveTrack) {
        FullAudioPlayerSheet(
            playbackState = playbackState,
            lyricsState = lyricsState,
            onDismiss = { showFullPlayer = false },
            onClosePlayback = {
                audioPlayerViewModel.closePlayer()
                showFullPlayer = false
            },
            onTogglePlayPause = audioPlayerViewModel::togglePlayPause,
            onSeekTo = audioPlayerViewModel::seekTo,
            onSkipPrevious = audioPlayerViewModel::skipPrevious,
            onSkipNext = audioPlayerViewModel::skipNext,
            onCycleSpeed = audioPlayerViewModel::cycleSpeed,
            onCycleRepeat = audioPlayerViewModel::cycleRepeat,
            onSelectSleepTimer = audioPlayerViewModel::setSleepTimerMinutes,
        )
    }
}
