package com.rahil.islamic

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.core.navigation.IslamicAppShell
import com.rahil.islamic.core.theme.IslamicTheme
import com.rahil.islamic.domain.model.AppLanguage
import com.rahil.islamic.domain.model.ThemeMode
import com.rahil.islamic.domain.repository.AppPreferences
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import java.util.Locale
import javax.inject.Inject

/** Single-activity host for the Jetpack Compose UI. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var appPreferencesRepository: AppPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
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
            }

            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current
            val localizedContext = remember(prefs.appLanguage, baseConfig) {
                val tag = prefs.appLanguage.languageTag
                if (tag == null) {
                    baseContext
                } else {
                    val locale = Locale.forLanguageTag(tag)
                    val config = Configuration(baseConfig).apply {
                        setLocale(locale)
                        setLayoutDirection(locale)
                    }
                    baseContext.createConfigurationContext(config)
                }
            }
            val layoutDirection = if (
                prefs.appLanguage == AppLanguage.ARABIC || prefs.appLanguage == AppLanguage.URDU
            ) {
                LayoutDirection.Rtl
            } else {
                LocalLayoutDirection.current
            }

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalLayoutDirection provides layoutDirection,
            ) {
                IslamicTheme(darkTheme = useDarkTheme) {
                    IslamicAppShell()
                }
            }
        }
    }
}
