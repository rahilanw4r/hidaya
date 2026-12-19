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
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Compact 2x2 Android Home-Screen AppWidget displaying Next Prayer, Hijri date, and Sunrise/Sunset.
 */
class NextPrayerCompactWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private const val PREFS_NAME = "hidaya_widget_prefs"
        private const val KEY_LOCATION_LABEL = "location_label"
        private const val KEY_LAT = "lat"
        private const val KEY_LON = "lon"
        private const val KEY_ZONE_ID = "zone_id"
        private const val KEY_METHOD = "method"
        private const val KEY_MADHAB = "madhab"
        private const val KEY_USE_24H = "use_24h"

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, NextPrayerCompactWidgetProvider::class.java),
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
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val label = prefs.getString(KEY_LOCATION_LABEL, null) ?: PresetCities.DEFAULT.displayLabel
            val lat = prefs.getString(KEY_LAT, null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.latitude
            val lon = prefs.getString(KEY_LON, null)?.toDoubleOrNull() ?: PresetCities.DEFAULT.longitude
            val zoneId = prefs.getString(KEY_ZONE_ID, null)?.let {
                runCatching { ZoneId.of(it) }.getOrNull()
            } ?: ZoneId.of(PresetCities.DEFAULT.timeZoneId)
            val method = prefs.getString(KEY_METHOD, null)?.let { name ->
                PrayerCalculationMethod.entries.firstOrNull { it.name == name }
            } ?: PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE
            val madhab = prefs.getString(KEY_MADHAB, null)?.let { name ->
                AsrMadhab.entries.firstOrNull { it.name == name }
            } ?: AsrMadhab.SHAFI
            val use24h = prefs.getBoolean(KEY_USE_24H, false)

            val schedule = PrayerTimeProvider.computeSchedule(
                latitude = lat,
                longitude = lon,
                zoneId = zoneId,
                nowEpochMillis = System.currentTimeMillis(),
                method = method,
                madhab = madhab,
                highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
            )

            val views = buildRemoteViews(context, label, schedule, zoneId, use24h)
            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun buildRemoteViews(
            context: Context,
            locationLabel: String,
            schedule: DailyPrayerSchedule,
            zoneId: ZoneId,
            use24h: Boolean,
        ): RemoteViews {
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val activeLang = LocalizationHelper.getCachedLanguage(context)
            val activeLocale = LocalizationHelper.resolveLocale(activeLang)
            val pattern = if (use24h) "HH:mm" else "h:mm a"
            val formatter = DateTimeFormatter.ofPattern(pattern, activeLocale).withZone(zoneId)

            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer_compact)
            views.setTextViewText(
                R.id.widget_compact_title,
                locContext.getString(R.string.widget_next_prayer_title),
            )
            views.setTextViewText(R.id.widget_compact_location, locationLabel)
            views.setTextViewText(
                R.id.widget_compact_prayer_name,
                locContext.getString(schedule.nextPrayer.labelRes()),
            )
            views.setTextViewText(
                R.id.widget_compact_prayer_time,
                formatter.format(Instant.ofEpochMilli(schedule.nextPrayerTimeEpochMillis)),
            )
            views.setTextViewText(R.id.widget_compact_hijri, schedule.hijriDateLabel)

            val sunriseEntry = schedule.entries.firstOrNull { it.type == PrayerType.SUNRISE }
            val sunriseText = sunriseEntry?.let {
                formatter.format(Instant.ofEpochMilli(it.timeEpochMillis))
            } ?: "--:--"
            val sunsetMillis = schedule.sunsetEpochMillis.takeIf { it > 0L }
                ?: schedule.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis
            val sunsetText = sunsetMillis?.let {
                formatter.format(Instant.ofEpochMilli(it))
            } ?: "--:--"
            views.setTextViewText(
                R.id.widget_compact_solar,
                "${locContext.getString(R.string.prayer_sunrise)} $sunriseText  •  ${locContext.getString(R.string.prayer_sunset)} $sunsetText",
            )

            val pendingIntent = PendingIntent.getActivity(
                context,
                4501,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_compact_root, pendingIntent)
            return views
        }
    }
}
