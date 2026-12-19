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
import com.bootscreen.hidaya.core.navigation.AppRoutes
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.domain.model.AsmaUlHusnaEntry
import java.time.LocalDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray

/**
 * Home-Screen AppWidget reflecting on one of the 99 Names of Allah (Asma-ul-Husna)
 * loaded from the bundled verified dataset, with manual cycle button and deep link.
 */
class AsmaUlHusnaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_NAME) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val entries = loadNames(context)
                    if (entries.isNotEmpty()) {
                        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        val todayDay = LocalDate.now().toEpochDay().toInt()
                        val defaultIndex = Math.floorMod(todayDay, entries.size)
                        val currentIndex = prefs.getInt(KEY_INDEX, defaultIndex)
                        val nextIndex = (currentIndex + 1) % entries.size
                        prefs.edit()
                            .putInt(KEY_INDEX, nextIndex)
                            .putLong(KEY_LAST_DAY, LocalDate.now().toEpochDay())
                            .apply()
                    }
                    refreshWidgets(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        private const val ACTION_NEXT_NAME = "com.bootscreen.hidaya.ACTION_NEXT_ASMA_NAME"
        private const val PREFS_NAME = "hidaya_names_widget_prefs"
        private const val KEY_INDEX = "current_index"
        private const val KEY_LAST_DAY = "last_day"

        @Volatile
        private var cachedEntries: List<AsmaUlHusnaEntry>? = null

        private fun loadNames(context: Context): List<AsmaUlHusnaEntry> {
            cachedEntries?.let { return it }
            return runCatching {
                val raw = context.assets.open("tools/asma_ul_husna.json")
                    .bufferedReader()
                    .use { it.readText() }
                val arr = JSONArray(raw)
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    AsmaUlHusnaEntry(
                        number = o.getInt("number"),
                        arabic = o.getString("arabic"),
                        transliteration = o.getString("transliteration"),
                        meaning = o.getString("meaning"),
                    )
                }.also { cachedEntries = it }
            }.getOrDefault(emptyList())
        }

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, AsmaUlHusnaWidgetProvider::class.java),
            )
            if (ids.isEmpty()) return
            CoroutineScope(Dispatchers.IO).launch {
                updateWidgets(context, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val entries = loadNames(context)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val todayEpoch = LocalDate.now().toEpochDay()
            val entry = if (entries.isNotEmpty()) {
                val savedDay = prefs.getLong(KEY_LAST_DAY, -1L)
                val index = if (savedDay == todayEpoch) {
                    Math.floorMod(prefs.getInt(KEY_INDEX, 0), entries.size)
                } else {
                    val daily = Math.floorMod(todayEpoch.toInt(), entries.size)
                    prefs.edit()
                        .putLong(KEY_LAST_DAY, todayEpoch)
                        .putInt(KEY_INDEX, daily)
                        .apply()
                    daily
                }
                entries[index]
            } else {
                AsmaUlHusnaEntry(1, "الرَّحْمَنُ", "Ar-Rahman", "The Entirely Merciful")
            }

            val views = RemoteViews(context.packageName, R.layout.widget_asma_ul_husna).apply {
                setTextViewText(R.id.widget_names_header, locContext.getString(R.string.widget_names_title))
                setTextViewText(R.id.widget_names_number, "#${entry.number}")
                setTextViewText(R.id.widget_names_next_btn, locContext.getString(R.string.widget_refresh))
                setTextViewText(R.id.widget_names_arabic, entry.arabic)
                setTextViewText(R.id.widget_names_translit, entry.transliteration)
                setTextViewText(R.id.widget_names_meaning, entry.meaning)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(TasbihWidgetProvider.EXTRA_OPEN_ROUTE, AppRoutes.NAMES_OF_ALLAH)
            }
            val openPending = PendingIntent.getActivity(
                context,
                4701,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_names_root, openPending)

            val nextIntent = Intent(context, AsmaUlHusnaWidgetProvider::class.java).apply {
                action = ACTION_NEXT_NAME
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                4702,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_names_next_btn, nextPending)

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
