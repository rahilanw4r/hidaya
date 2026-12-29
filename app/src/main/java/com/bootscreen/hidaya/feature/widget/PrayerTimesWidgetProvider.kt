package com.bootscreen.hidaya.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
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
 * Widget 1 — Prayer Times (4×2 resizable): emerald hero next-prayer header with contextual
 * Jummah • Al-Kahf badge + 5 equal-width daily prayer columns with active highlight pill.
 */
class PrayerTimesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        private const val KEY_LOCATION_LABEL = "location_label"
        private const val KEY_LAT = "lat"
        private const val KEY_LON = "lon"
        private const val KEY_ZONE_ID = "zone_id"
        private const val KEY_METHOD = "method"
        private const val KEY_MADHAB = "madhab"
        private const val KEY_USE_24H = "use_24h"

        fun syncLocationAndUpdate(
            context: Context,
            locationLabel: String,
            latitude: Double,
            longitude: Double,
            zoneId: ZoneId,
            method: PrayerCalculationMethod,
            madhab: AsrMadhab,
            use24HourClock: Boolean,
        ) {
            context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_LOCATION_LABEL, locationLabel)
                .putString(KEY_LAT, latitude.toString())
                .putString(KEY_LON, longitude.toString())
                .putString(KEY_ZONE_ID, zoneId.id)
                .putString(KEY_METHOD, method.name)
                .putString(KEY_MADHAB, madhab.name)
                .putBoolean(KEY_USE_24H, use24HourClock)
                .apply()

            refreshWidgets(context)
        }

        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PrayerTimesWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, manager, ids)
            }
            NextPrayerCompactWidgetProvider.refreshWidgets(context)
            FastingNightWidgetProvider.refreshWidgets(context)
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray,
        ) {
            val prefs = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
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
            val activeLocale = LocalizationHelper.resolveLocale(LocalizationHelper.getCachedLanguage(context))
            val fullFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", activeLocale).withZone(zoneId)
            val compactFmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm", activeLocale).withZone(zoneId)
            val views = RemoteViews(context.packageName, R.layout.widget_prayer_times)

            val city = shortCityName(locationLabel)
            val hijri = shortHijriDate(schedule.hijriDateLabel)
            views.setTextViewText(R.id.widget_location_hijri, "$city  •  $hijri")
            views.setViewVisibility(
                R.id.widget_jummah_badge,
                if (isJummahWindow(schedule, zoneId)) View.VISIBLE else View.GONE,
            )

            val nextPrayerName = locContext.getString(schedule.nextPrayer.labelRes())
            views.setTextViewText(R.id.widget_next_prayer_label, nextPrayerName)
            views.setTextViewText(
                R.id.widget_next_prayer_time,
                fullFmt.format(Instant.ofEpochMilli(schedule.nextPrayerTimeEpochMillis)),
            )
            views.setTextViewText(
                R.id.widget_countdown_pill,
                formatCountdownShort(schedule.nextPrayerTimeEpochMillis),
            )

            val timesByType = schedule.entries.associateBy { it.type }
            fun fullTime(type: PrayerType): String = timesByType[type]?.let {
                fullFmt.format(Instant.ofEpochMilli(it.timeEpochMillis))
            } ?: "--:--"
            fun compactTime(type: PrayerType): String = timesByType[type]?.let {
                compactFmt.format(Instant.ofEpochMilli(it.timeEpochMillis))
            } ?: "--:--"

            val sunriseText = fullTime(PrayerType.SUNRISE)
            val sunsetText = if (schedule.sunsetEpochMillis > 0L) {
                fullFmt.format(Instant.ofEpochMilli(schedule.sunsetEpochMillis))
            } else {
                fullTime(PrayerType.MAGHRIB)
            }
            views.setTextViewText(R.id.widget_solar_line, "Rise $sunriseText  •  Set $sunsetText")

            val activeTextColor = ContextCompat.getColor(context, R.color.widget_pill_active_text)
            val mutedColor = ContextCompat.getColor(context, R.color.widget_text_muted)
            val primaryColor = ContextCompat.getColor(context, R.color.widget_text_primary)

            val cols = listOf(
                Triple(PrayerType.FAJR, R.id.widget_col_fajr, R.id.widget_fajr_label to R.id.widget_fajr_time),
                Triple(PrayerType.DHUHR, R.id.widget_col_dhuhr, R.id.widget_dhuhr_label to R.id.widget_dhuhr_time),
                Triple(PrayerType.ASR, R.id.widget_col_asr, R.id.widget_asr_label to R.id.widget_asr_time),
                Triple(PrayerType.MAGHRIB, R.id.widget_col_maghrib, R.id.widget_maghrib_label to R.id.widget_maghrib_time),
                Triple(PrayerType.ISHA, R.id.widget_col_isha, R.id.widget_isha_label to R.id.widget_isha_time),
            )
            cols.forEach { (type, colId, textIds) ->
                val (labelId, timeId) = textIds
                val isNext = schedule.nextPrayer == type
                views.setTextViewText(labelId, locContext.getString(type.labelRes()))
                views.setTextViewText(timeId, compactTime(type))
                if (isNext) {
                    views.setInt(colId, "setBackgroundResource", R.drawable.widget_pill_active)
                    views.setTextColor(labelId, activeTextColor)
                    views.setTextColor(timeId, activeTextColor)
                } else {
                    views.setInt(colId, "setBackgroundResource", 0)
                    views.setTextColor(labelId, mutedColor)
                    views.setTextColor(timeId, primaryColor)
                }
            }

            views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context, 4201))
            return views
        }
    }
}
