package com.bootscreen.hidaya.feature.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.R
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
 * Widget 4 — Merged Daily Ayah & Dhikr (4×2) with strictly LTR header, Ayah/Dhikr toggle,
 * refresh icon button, and respect for the user's persisted Daily card reading language.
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
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_TOGGLE_MODE -> {
                val isDhikr = !prefs.getBoolean(KEY_IS_DHIKR_MODE, false)
                prefs.edit().putBoolean(KEY_IS_DHIKR_MODE, isDhikr).apply()
                refreshWidgets(context)
            }
            ACTION_REFRESH_DAILY_AYAH -> {
                if (prefs.getBoolean(KEY_IS_DHIKR_MODE, false)) {
                    val next = (prefs.getInt(KEY_DHIKR_IDX, 0) + 1) % DHIKR_ITEMS.size
                    prefs.edit().putInt(KEY_DHIKR_IDX, next).apply()
                    refreshWidgets(context)
                } else {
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
        }
    }

    companion object {
        const val ACTION_REFRESH_DAILY_AYAH = "com.bootscreen.hidaya.ACTION_REFRESH_DAILY_AYAH"
        const val ACTION_TOGGLE_MODE = "com.bootscreen.hidaya.ACTION_TOGGLE_DAILY_MODE"
        private const val PREFS_NAME = "hidaya_daily_ayah_widget_prefs"
        private const val KEY_SURAH_ID = "surah_id"
        private const val KEY_AYAH_NUMBER = "ayah_number"
        private const val KEY_SURAH_NAME = "surah_name"
        private const val KEY_ARABIC = "text_arabic"
        private const val KEY_TRANSLATION = "text_translation"
        private const val KEY_IS_DHIKR_MODE = "is_dhikr_mode"
        private const val KEY_DHIKR_IDX = "dhikr_index"

        private data class DhikrEntry(val arabic: String, val english: String, val ref: String)

        private val DHIKR_ITEMS = listOf(
            DhikrEntry("سُبْحَانَ اللَّهِ وَبِحَمْدِهِ", "Glory be to Allah and praise Him.", "Sahih al-Bukhari 6405"),
            DhikrEntry("الْحَمْدُ لِلَّهِ", "All praise is due to Allah.", "Sahih Muslim 223"),
            DhikrEntry("اللَّهُ أَكْبَرُ", "Allah is the Greatest.", "Sahih al-Bukhari 6406"),
            DhikrEntry("أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ", "I seek forgiveness from Allah the Almighty.", "Sunan Abi Dawud 1517"),
            DhikrEntry("لَا إِلَٰهَ إِلَّا اللَّهُ", "There is no god worthy of worship except Allah.", "Sahih Muslim 2691"),
        )

        fun syncAyahAndUpdate(context: Context, ayah: DailyAyah) {
            val shortTranslation = (ayah.localizedTranslation?.takeIf { it.isNotBlank() }
                ?: ayah.translationEnglish).let { raw ->
                if (raw.length > 140) raw.take(137).trimEnd() + "…" else raw
            }

            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putInt(KEY_SURAH_ID, ayah.surahId)
                .putInt(KEY_AYAH_NUMBER, ayah.ayahNumber)
                .putString(KEY_SURAH_NAME, ayah.surahNameEnglish)
                .putString(KEY_ARABIC, ayah.textArabic)
                .putString(KEY_TRANSLATION, shortTranslation)
                .apply()

            refreshWidgets(context)
        }

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyAyahWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgetsFromCache(context, manager, ids)
            }
        }

        private fun updateWidgetsFromCache(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dailyCardLang = context.getSharedPreferences("hidaya_daily_card_prefs", Context.MODE_PRIVATE)
                .getString("language", "English") ?: "English"
            val arabicOnly = dailyCardLang == "Arabic only"
            val isDhikrMode = prefs.getBoolean(KEY_IS_DHIKR_MODE, false)

            val surahId = prefs.getInt(KEY_SURAH_ID, 94)
            val ayahNumber = prefs.getInt(KEY_AYAH_NUMBER, 5)
            val surahName = prefs.getString(KEY_SURAH_NAME, null) ?: "Ash-Sharh"
            val ayahArabic = prefs.getString(KEY_ARABIC, null) ?: "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا"
            val ayahTranslation = prefs.getString(KEY_TRANSLATION, null)
                ?: "For indeed, with hardship will be ease."

            val views = RemoteViews(context.packageName, R.layout.widget_daily_ayah)
            if (isDhikrMode) {
                val item = DHIKR_ITEMS[prefs.getInt(KEY_DHIKR_IDX, 0).mod(DHIKR_ITEMS.size)]
                views.setTextViewText(R.id.widget_ayah_header, "Daily Dhikr  •  ${item.ref}")
                views.setTextViewText(R.id.widget_ayah_mode_btn, "Ayah")
                views.setTextViewText(R.id.widget_ayah_arabic, item.arabic)
                views.setTextViewText(R.id.widget_ayah_translation, item.english)
                views.setViewVisibility(R.id.widget_ayah_translation, if (arabicOnly) View.GONE else View.VISIBLE)
                views.setOnClickPendingIntent(R.id.widget_ayah_root, openAppPendingIntent(context, 4401))
            } else {
                views.setTextViewText(R.id.widget_ayah_header, "Daily Ayah  •  $surahName $surahId:$ayahNumber")
                views.setTextViewText(R.id.widget_ayah_mode_btn, "Dhikr")
                views.setTextViewText(R.id.widget_ayah_arabic, ayahArabic)
                views.setTextViewText(R.id.widget_ayah_translation, ayahTranslation)
                views.setViewVisibility(R.id.widget_ayah_translation, if (arabicOnly) View.GONE else View.VISIBLE)

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    putExtra(QuranReminderWorker.EXTRA_OPEN_SURAH_ID, surahId)
                    putExtra(QuranReminderWorker.EXTRA_OPEN_AYAH_NUMBER, ayahNumber)
                }
                views.setOnClickPendingIntent(
                    R.id.widget_ayah_root,
                    PendingIntent.getActivity(
                        context,
                        4401,
                        openIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    ),
                )
            }

            views.setOnClickPendingIntent(
                R.id.widget_ayah_mode_btn,
                PendingIntent.getBroadcast(
                    context,
                    4403,
                    Intent(context, DailyAyahWidgetProvider::class.java).apply { action = ACTION_TOGGLE_MODE },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
            views.setOnClickPendingIntent(
                R.id.widget_ayah_refresh_btn,
                PendingIntent.getBroadcast(
                    context,
                    4402,
                    Intent(context, DailyAyahWidgetProvider::class.java).apply { action = ACTION_REFRESH_DAILY_AYAH },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
