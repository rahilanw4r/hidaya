package com.bootscreen.hidaya.core.theme

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import androidx.compose.ui.unit.LayoutDirection
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.domain.model.AppLanguage
import java.util.Locale

/**
 * Process-wide localization helper ensuring Activity Compose trees, Workers,
 * BroadcastReceivers, Notifications, and Home Screen AppWidgets all resolve resources
 * and date/number formatting using the user's chosen [AppLanguage].
 */
object LocalizationHelper {

    private const val PREFS_NAME = "hidaya_locale_cache"
    private const val KEY_APP_LANGUAGE = "app_language_name"

    /** Captures the true OS system locale at process startup before in-app overrides. */
    val startupSystemLocale: Locale = Locale.getDefault()

    fun cacheLanguage(context: Context, language: AppLanguage) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_APP_LANGUAGE, language.name)
            .apply()
    }

    fun getCachedLanguage(context: Context): AppLanguage {
        val name = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_APP_LANGUAGE, null)
        return AppLanguage.entries.firstOrNull { it.name == name } ?: AppLanguage.SYSTEM
    }

    fun resolveLocale(
        language: AppLanguage,
        systemLocale: Locale = startupSystemLocale,
    ): Locale = language.languageTag?.let { Locale.forLanguageTag(it) } ?: systemLocale

    private val RTL_LANGUAGE_CODES = setOf("ar", "ur", "fa", "he", "iw", "ps", "sd", "ug", "yi")

    fun resolveLayoutDirection(
        language: AppLanguage,
        systemLocale: Locale = startupSystemLocale,
    ): LayoutDirection = when {
        language == AppLanguage.SYSTEM -> {
            if (systemLocale.language.lowercase(Locale.US) in RTL_LANGUAGE_CODES) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }
        }
        language.isRtl -> LayoutDirection.Rtl
        else -> LayoutDirection.Ltr
    }

    /**
     * Returns a configuration-wrapped [Context] whose `resources` and `Locale` match [language].
     * Works safely for Services, BroadcastReceivers, WorkManager workers, and AppWidgets.
     */
    fun localizedContext(
        context: Context,
        language: AppLanguage,
    ): Context {
        val locale = resolveLocale(language)
        Locale.setDefault(locale)
        val config = Configuration(context.resources.configuration).apply {
            setLocale(locale)
            setLayoutDirection(locale)
            setLocales(LocaleList(locale))
        }
        return context.createConfigurationContext(config).apply {
            setTheme(R.style.Theme_Hidaya)
        }
    }

    /** Convenience wrapper for background workers, receivers, and AppWidgets. */
    fun localizedContextFromPrefs(context: Context): Context =
        localizedContext(context, getCachedLanguage(context))
}
