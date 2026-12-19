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

/**
 * Interactive Digital Tasbih Home-Screen AppWidget allowing instant +1 taps, phrase cycling,
 * and reset directly from the home screen without opening the app.
 */
class TasbihWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        when (intent.action) {
            ACTION_INCREMENT -> {
                val count = prefs.getInt(KEY_COUNT, 0) + 1
                prefs.edit().putInt(KEY_COUNT, count).apply()
                refreshWidgets(context)
            }

            ACTION_RESET -> {
                prefs.edit().putInt(KEY_COUNT, 0).apply()
                refreshWidgets(context)
            }

            ACTION_NEXT_DHIKR -> {
                val nextIndex = (prefs.getInt(KEY_PHRASE_INDEX, 0) + 1) % PHRASES.size
                prefs.edit()
                    .putInt(KEY_PHRASE_INDEX, nextIndex)
                    .putInt(KEY_COUNT, 0)
                    .apply()
                refreshWidgets(context)
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_ROUTE = "extra_open_route"
        private const val ACTION_INCREMENT = "com.bootscreen.hidaya.ACTION_TASBIH_INCREMENT"
        private const val ACTION_RESET = "com.bootscreen.hidaya.ACTION_TASBIH_RESET"
        private const val ACTION_NEXT_DHIKR = "com.bootscreen.hidaya.ACTION_TASBIH_NEXT"

        private const val PREFS_NAME = "hidaya_tasbih_widget_prefs"
        private const val KEY_COUNT = "count"
        private const val KEY_PHRASE_INDEX = "phrase_index"
        private const val TARGET_COUNT = 33

        private data class DhikrWidgetPhrase(
            val arabic: String,
            val label: String,
        )

        private val PHRASES = listOf(
            DhikrWidgetPhrase("سُبْحَانَ اللَّهِ", "SubhanAllah"),
            DhikrWidgetPhrase("الْحَمْدُ لِلَّهِ", "Alhamdulillah"),
            DhikrWidgetPhrase("اللَّهُ أَكْبَرُ", "Allahu Akbar"),
            DhikrWidgetPhrase("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah"),
            DhikrWidgetPhrase("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illAllah"),
        )

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, TasbihWidgetProvider::class.java),
            )
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val count = prefs.getInt(KEY_COUNT, 0)
            val idx = prefs.getInt(KEY_PHRASE_INDEX, 0).mod(PHRASES.size)
            val phrase = PHRASES[idx]

            val views = RemoteViews(context.packageName, R.layout.widget_tasbih).apply {
                setTextViewText(R.id.widget_tasbih_header, locContext.getString(R.string.widget_tasbih_title))
                setTextViewText(R.id.widget_tasbih_next_btn, locContext.getString(R.string.widget_refresh))
                setTextViewText(R.id.widget_tasbih_arabic, phrase.arabic)
                setTextViewText(R.id.widget_tasbih_label, phrase.label)
                setTextViewText(R.id.widget_tasbih_count, "$count / $TARGET_COUNT")
                setTextViewText(R.id.widget_tasbih_reset_btn, locContext.getString(R.string.widget_tasbih_reset))
                setTextViewText(R.id.widget_tasbih_tap_btn, locContext.getString(R.string.widget_tasbih_tap))
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_ROUTE, AppRoutes.TASBIH)
            }
            val openPending = PendingIntent.getActivity(
                context,
                4601,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_tasbih_header_row, openPending)
            views.setOnClickPendingIntent(R.id.widget_tasbih_count, openPending)

            views.setOnClickPendingIntent(
                R.id.widget_tasbih_tap_btn,
                actionPending(context, ACTION_INCREMENT, 4602),
            )
            views.setOnClickPendingIntent(
                R.id.widget_tasbih_reset_btn,
                actionPending(context, ACTION_RESET, 4603),
            )
            views.setOnClickPendingIntent(
                R.id.widget_tasbih_next_btn,
                actionPending(context, ACTION_NEXT_DHIKR, 4604),
            )

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun actionPending(context: Context, action: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, TasbihWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
