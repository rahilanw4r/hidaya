package com.bootscreen.hidaya.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.data.dailyayah.DailyAyahRepository
import com.bootscreen.hidaya.data.dailyayah.QuranReminderWorker
import com.bootscreen.hidaya.domain.model.DailyAyah
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Android Home-Screen AppWidget displaying the verified Daily Ayah (Arabic + short translation +
 * Surah/Ayah reference) with a low-battery manual Refresh button and deep-link to the reader.
 */
class DailyAyahWidgetProvider : AppWidgetProvider() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface DailyAyahWidgetEntryPoint {
        fun dailyAyahRepository(): DailyAyahRepository
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgetsFromCache(context, appWidgetManager, appWidgetIds)
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    DailyAyahWidgetEntryPoint::class.java,
                ).dailyAyahRepository()
                val ayah = repo.getOrCreateTodayAyah(forceNext = false)
                if (ayah != null) {
                    syncAyahAndUpdate(context, ayah)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_DAILY_AYAH) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        DailyAyahWidgetEntryPoint::class.java,
                    ).dailyAyahRepository()
                    val ayah = repo.getOrCreateTodayAyah(forceNext = true)
                    if (ayah != null) {
                        syncAyahAndUpdate(context, ayah)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_DAILY_AYAH = "com.bootscreen.hidaya.ACTION_REFRESH_DAILY_AYAH"
        private const val PREFS_NAME = "hidaya_daily_ayah_widget_prefs"
        private const val KEY_SURAH_ID = "surah_id"
        private const val KEY_AYAH_NUMBER = "ayah_number"
        private const val KEY_SURAH_NAME = "surah_name"
        private const val KEY_ARABIC = "text_arabic"
        private const val KEY_TRANSLATION = "text_translation"

        fun syncAyahAndUpdate(context: Context, ayah: DailyAyah) {
            val shortTranslation = (ayah.localizedTranslation?.takeIf { it.isNotBlank() }
                ?: ayah.translationEnglish).let { raw ->
                if (raw.length > 150) raw.take(147).trimEnd() + "…" else raw
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_SURAH_ID, ayah.surahId)
                .putInt(KEY_AYAH_NUMBER, ayah.ayahNumber)
                .putString(KEY_SURAH_NAME, ayah.surahNameEnglish)
                .putString(KEY_ARABIC, ayah.textArabic)
                .putString(KEY_TRANSLATION, shortTranslation)
                .apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, DailyAyahWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                updateWidgetsFromCache(context, manager, ids)
            }
        }

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, DailyAyahWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                updateWidgetsFromCache(context, manager, ids)
            }
        }

        private fun updateWidgetsFromCache(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val surahId = prefs.getInt(KEY_SURAH_ID, 94)
            val ayahNumber = prefs.getInt(KEY_AYAH_NUMBER, 5)
            val surahName = prefs.getString(KEY_SURAH_NAME, null) ?: "Ash-Sharh"
            val arabic = prefs.getString(KEY_ARABIC, null) ?: "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا"
            val translation = prefs.getString(KEY_TRANSLATION, null)
                ?: "For indeed, with hardship [will be] ease."

            val views = RemoteViews(context.packageName, R.layout.widget_daily_ayah).apply {
                setTextViewText(
                    R.id.widget_ayah_header,
                    locContext.getString(R.string.daily_ayah_widget_title),
                )
                setTextViewText(
                    R.id.widget_ayah_refresh_btn,
                    locContext.getString(R.string.widget_refresh),
                )
                setTextViewText(R.id.widget_ayah_reference, "$surahName • $surahId:$ayahNumber")
                setTextViewText(R.id.widget_ayah_arabic, arabic)
                setTextViewText(R.id.widget_ayah_translation, translation)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(QuranReminderWorker.EXTRA_OPEN_SURAH_ID, surahId)
                putExtra(QuranReminderWorker.EXTRA_OPEN_AYAH_NUMBER, ayahNumber)
            }
            val openPending = PendingIntent.getActivity(
                context,
                4401,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_ayah_root, openPending)

            val refreshIntent = Intent(context, DailyAyahWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_DAILY_AYAH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                4402,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_ayah_refresh_btn, refreshPending)

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
