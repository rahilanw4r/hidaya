package com.bootscreen.hidaya

import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.LocaleList
import android.view.ContextThemeWrapper
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.HidayaSplashOverlay
import com.bootscreen.hidaya.core.navigation.IslamicAppShell
import com.bootscreen.hidaya.core.theme.IslamicTheme
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.data.dailyayah.QuranReminderWorker
import com.bootscreen.hidaya.data.monetization.MonetizationManager
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.feature.widget.TasbihWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

/** Single-activity host for the Jetpack Compose UI. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appPreferencesRepository: AppPreferencesRepository

    @Inject
    lateinit var monetizationManager: MonetizationManager

    private var pendingQuranTargetState by mutableStateOf<Pair<Int, Int>?>(null)
    private var pendingRouteState by mutableStateOf<String?>(null)

    override fun onStart() {
        super.onStart()
        monetizationManager.onActivityStarted(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parsePendingTargets(intent)
    }

    private fun parsePendingTargets(intent: Intent?) {
        val surahId = intent?.getIntExtra(QuranReminderWorker.EXTRA_OPEN_SURAH_ID, 0) ?: 0
        val ayahNum = intent?.getIntExtra(QuranReminderWorker.EXTRA_OPEN_AYAH_NUMBER, 0) ?: 0
        if (surahId in 1..114 && ayahNum > 0) {
            pendingQuranTargetState = surahId to ayahNum
            intent?.removeExtra(QuranReminderWorker.EXTRA_OPEN_SURAH_ID)
            intent?.removeExtra(QuranReminderWorker.EXTRA_OPEN_AYAH_NUMBER)
        }
        val route = intent?.getStringExtra(TasbihWidgetProvider.EXTRA_OPEN_ROUTE)
        if (!route.isNullOrBlank()) {
            pendingRouteState = route
            intent.removeExtra(TasbihWidgetProvider.EXTRA_OPEN_ROUTE)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        parsePendingTargets(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
            window.isStatusBarContrastEnforced = false
        }
        setContent {
            val prefs by appPreferencesRepository.preferences.collectAsStateWithLifecycle(
                initialValue = AppPreferences(),
            )
            val useDarkTheme = when (prefs.themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LaunchedEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    window.isNavigationBarContrastEnforced = false
                    window.isStatusBarContrastEnforced = false
                }
            }

            val activity = this@MainActivity
            val baseConfig = LocalConfiguration.current
            LaunchedEffect(prefs.appLanguage) {
                LocalizationHelper.cacheLanguage(activity, prefs.appLanguage)
            }
            val (localizedContext, localizedConfig) = remember(prefs.appLanguage, baseConfig) {
                val effectiveLocale = LocalizationHelper.resolveLocale(prefs.appLanguage)
                Locale.setDefault(effectiveLocale)
                val tag = prefs.appLanguage.languageTag
                if (tag == null) {
                    val sysConfig = Configuration(baseConfig).apply {
                        setLocale(effectiveLocale)
                        setLayoutDirection(effectiveLocale)
                        setLocales(LocaleList(effectiveLocale))
                    }
                    val wrapped = ContextThemeWrapper(activity, R.style.Theme_Hidaya).apply {
                        applyOverrideConfiguration(sysConfig)
                    }
                    wrapped to wrapped.resources.configuration
                } else {
                    val config = Configuration(baseConfig).apply {
                        setLocale(effectiveLocale)
                        setLayoutDirection(effectiveLocale)
                        setLocales(LocaleList(effectiveLocale))
                    }
                    // ContextThemeWrapper keeps Activity as its baseContext so hiltViewModel,
                    // rememberLauncherForActivityResult, OnBackPressedDispatcher, and WindowManager stay intact.
                    val wrapped = ContextThemeWrapper(activity, R.style.Theme_Hidaya).apply {
                        applyOverrideConfiguration(config)
                    }
                    wrapped to wrapped.resources.configuration
                }
            }
            val layoutDirection = remember(prefs.appLanguage, baseConfig) {
                LocalizationHelper.resolveLayoutDirection(prefs.appLanguage)
            }

            var showSplash by rememberSaveable { mutableStateOf(true) }
            val currentDensity = LocalDensity.current
            val effectiveDensity = remember(currentDensity, prefs.elderFriendlyMode) {
                if (prefs.elderFriendlyMode) {
                    Density(
                        density = currentDensity.density,
                        fontScale = maxOf(currentDensity.fontScale, 1.18f),
                    )
                } else {
                    currentDensity
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig,
                LocalLayoutDirection provides layoutDirection,
                LocalDensity provides effectiveDensity,
                LocalActivityResultRegistryOwner provides activity,
                LocalOnBackPressedDispatcherOwner provides activity,
            ) {
                IslamicTheme(darkTheme = useDarkTheme) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        IslamicAppShell(
                            pendingQuranTarget = pendingQuranTargetState,
                            onConsumedPendingQuranTarget = { pendingQuranTargetState = null },
                            pendingRoute = pendingRouteState,
                            onConsumedPendingRoute = { pendingRouteState = null },
                        )
                        HidayaSplashOverlay(
                            visible = showSplash,
                            onDismiss = { showSplash = false },
                        )
                    }
                }
            }
        }
    }
}
