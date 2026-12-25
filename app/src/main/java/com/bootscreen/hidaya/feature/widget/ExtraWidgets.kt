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
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.domain.NightPrayerCalculator
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val WIDGET_PREFS = "hidaya_widget_prefs"

internal fun openAppPendingIntent(context: Context, requestCode: Int, route: String? = null): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        if (!route.isNullOrBlank()) {
            putExtra(TasbihWidgetProvider.EXTRA_OPEN_ROUTE, route)
        }
    }
    return PendingIntent.getActivity(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

internal fun readWidgetScheduleParams(context: Context): Triple<String, ZoneId, Boolean> {
    val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
    val label = prefs.getString("location_label", null) ?: PresetCities.DEFAULT.displayLabel
    val zoneId = prefs.getString("zone_id", null)?.let {
        runCatching { ZoneId.of(it) }.getOrNull()
    } ?: ZoneId.of(PresetCities.DEFAULT.timeZoneId)
    val use24h = prefs.getBoolean("use_24h", false)
    return Triple(label, zoneId, use24h)
}

internal fun computeWidgetTodayAndTomorrow(context: Context) = run {
    val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
    val lat = prefs.getString("lat", null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.latitude
    val lon = prefs.getString("lon", null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.longitude
    val zoneId = prefs.getString("zone_id", null)?.let {
        runCatching { ZoneId.of(it) }.getOrNull()
    } ?: ZoneId.of(PresetCities.DEFAULT.timeZoneId)
    val method = prefs.getString("method", null)?.let { name ->
        PrayerCalculationMethod.entries.firstOrNull { it.name == name }
    } ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
    val madhab = prefs.getString("madhab", null)?.let { name ->
        AsrMadhab.entries.firstOrNull { it.name == name }
    } ?: AsrMadhab.SHAFI
    val today = LocalDate.now(zoneId)
    val todaySchedule = PrayerTimeProvider.computeSchedule(
        latitude = lat,
        longitude = lon,
        zoneId = zoneId,
        nowEpochMillis = System.currentTimeMillis(),
        method = method,
        madhab = madhab,
        highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    )
    val tomorrowSchedule = PrayerTimeProvider.computeScheduleForDate(
        date = today.plusDays(1),
        latitude = lat,
        longitude = lon,
        zoneId = zoneId,
        method = method,
        madhab = madhab,
        highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    )
    todaySchedule to tomorrowSchedule
}

/**
 * Widget 5 — Daily Dhikr rotation widget with interactive tap-to-next counter.
 */
class DailyDhikrWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_NEXT_DHIKR) {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val next = (prefs.getInt(KEY_DHIKR_IDX, 0) + 1) % DHIKR_ITEMS.size
            prefs.edit().putInt(KEY_DHIKR_IDX, next).apply()
            refreshWidgets(context)
        }
    }

    companion object {
        const val ACTION_NEXT_DHIKR = "com.bootscreen.hidaya.ACTION_NEXT_DHIKR"
        private const val KEY_DHIKR_IDX = "daily_dhikr_index"
        private val DHIKR_ITEMS = listOf(
            "سُبْحَانَ اللَّهِ" to "Glory be to Allah",
            "الْحَمْدُ لِلَّهِ" to "All praise is due to Allah",
            "اللَّهُ أَكْبَرُ" to "Allah is the Greatest",
            "أَسْتَغْفِرُ اللَّهَ" to "I seek forgiveness from Allah",
            "لَا إِلَٰهَ إِلَّا اللَّهُ" to "There is no god worthy of worship except Allah",
            "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ" to "Glory be to Allah and praise Him",
        )

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DailyDhikrWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
            val idx = prefs.getInt(KEY_DHIKR_IDX, 0).coerceIn(DHIKR_ITEMS.indices)
            val (arabic, translation) = DHIKR_ITEMS[idx]
            val views = RemoteViews(context.packageName, R.layout.widget_simple_card).apply {
                setTextViewText(R.id.widget_simple_title, "Daily Dhikr")
                setTextViewText(R.id.widget_simple_primary, arabic)
                setTextViewText(R.id.widget_simple_secondary, translation)
                setTextViewText(R.id.widget_simple_meta, "${idx + 1} / ${DHIKR_ITEMS.size}  •  Tap to cycle")
                val nextIntent = Intent(context, DailyDhikrWidgetProvider::class.java).apply {
                    action = ACTION_NEXT_DHIKR
                }
                val pi = PendingIntent.getBroadcast(
                    context,
                    5101,
                    nextIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                setOnClickPendingIntent(R.id.widget_simple_root, pi)
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}

/**
 * Widget 7 — Friday / Jummah reminder widget with congregation guidance.
 */
class JummahWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    companion object {
        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, JummahWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val isFriday = LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY
            val views = RemoteViews(context.packageName, R.layout.widget_simple_card).apply {
                setTextViewText(R.id.widget_simple_title, if (isFriday) "Jummah Mubarak" else "Friday Reminder")
                setTextViewText(R.id.widget_simple_primary, if (isFriday) "Today is Jummah" else "Upcoming Friday")
                setTextViewText(
                    R.id.widget_simple_secondary,
                    "Recite Surah Al-Kahf, send Salawat & prepare early",
                )
                setTextViewText(R.id.widget_simple_meta, "Tap to open Salah & Jummah Guide")
                setOnClickPendingIntent(
                    R.id.widget_simple_root,
                    openAppPendingIntent(context, 5201, AppRoutes.SALAH_GUIDE),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}

/**
 * Widget 8 — Ramadan / Fasting Suhoor & Iftar timing widget.
 */
class RamadanWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    companion object {
        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RamadanWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val (label, zoneId, use24h) = readWidgetScheduleParams(context)
            val (todaySched, _) = computeWidgetTodayAndTomorrow(context)
            val pattern = if (use24h) "HH:mm" else "h:mm a"
            val fmt = DateTimeFormatter.ofPattern(pattern, LocalizationHelper.resolveLocale(LocalizationHelper.getCachedLanguage(context)))
                .withZone(zoneId)
            val fajr = todaySched.entries.firstOrNull { it.type == PrayerType.FAJR }?.timeEpochMillis ?: 0L
            val maghrib = todaySched.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis ?: 0L

            val views = RemoteViews(context.packageName, R.layout.widget_simple_card).apply {
                setTextViewText(R.id.widget_simple_title, "Fasting Times")
                setTextViewText(R.id.widget_simple_primary, "Suhoor ${fmt.format(Instant.ofEpochMilli(fajr))}")
                setTextViewText(R.id.widget_simple_secondary, "Iftar ${fmt.format(Instant.ofEpochMilli(maghrib))}")
                setTextViewText(R.id.widget_simple_meta, "$label  •  ${todaySched.hijriDateLabel}")
                setOnClickPendingIntent(
                    R.id.widget_simple_root,
                    openAppPendingIntent(context, 5301, AppRoutes.hijriCalendar(ramadanTab = true)),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}

/**
 * Widget 9 — Tahajjud / Night Prayer window widget (last third of the night).
 */
class NightPrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    companion object {
        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NightPrayerWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val (label, zoneId, use24h) = readWidgetScheduleParams(context)
            val (todaySched, tomorrowSched) = computeWidgetTodayAndTomorrow(context)
            val maghrib = todaySched.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis ?: 0L
            val isha = todaySched.entries.firstOrNull { it.type == PrayerType.ISHA }?.timeEpochMillis ?: 0L
            val nextFajr = tomorrowSched.entries.firstOrNull { it.type == PrayerType.FAJR }?.timeEpochMillis ?: 0L
            val window = NightPrayerCalculator.computeWindow(maghrib, isha, nextFajr)

            val views = RemoteViews(context.packageName, R.layout.widget_simple_card).apply {
                setTextViewText(R.id.widget_simple_title, "Tahajjud Window")
                setTextViewText(
                    R.id.widget_simple_primary,
                    "Last ⅓: ${NightPrayerCalculator.formatTime(window.lastThirdStartEpochMillis, zoneId, use24h)}",
                )
                setTextViewText(
                    R.id.widget_simple_secondary,
                    "Next Fajr: ${NightPrayerCalculator.formatTime(window.nextFajrEpochMillis, zoneId, use24h)}",
                )
                setTextViewText(R.id.widget_simple_meta, label)
                setOnClickPendingIntent(
                    R.id.widget_simple_root,
                    openAppPendingIntent(context, 5401, AppRoutes.SALAH_GUIDE),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}

/**
 * Widget 10 — Minimal single-prayer widget for ultra-clean home screens.
 */
class MinimalPrayerWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    companion object {
        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MinimalPrayerWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val (label, zoneId, use24h) = readWidgetScheduleParams(context)
            val (todaySched, _) = computeWidgetTodayAndTomorrow(context)
            val pattern = if (use24h) "HH:mm" else "h:mm a"
            val fmt = DateTimeFormatter.ofPattern(pattern, LocalizationHelper.resolveLocale(LocalizationHelper.getCachedLanguage(context)))
                .withZone(zoneId)

            val views = RemoteViews(context.packageName, R.layout.widget_simple_card).apply {
                setTextViewText(R.id.widget_simple_title, "Next Salah")
                setTextViewText(
                    R.id.widget_simple_primary,
                    locContext.getString(todaySched.nextPrayer.labelRes()),
                )
                setTextViewText(
                    R.id.widget_simple_secondary,
                    fmt.format(Instant.ofEpochMilli(todaySched.nextPrayerTimeEpochMillis)),
                )
                setTextViewText(R.id.widget_simple_meta, label)
                setOnClickPendingIntent(R.id.widget_simple_root, openAppPendingIntent(context, 5501))
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}
