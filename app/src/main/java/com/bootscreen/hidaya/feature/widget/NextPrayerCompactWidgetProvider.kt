package com.bootscreen.hidaya.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.domain.model.PrayerType
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Widget 2 — Next Prayer (2×2 compact square): emerald card with circular medallion,
 * short city name, bold prayer name & time, countdown chip, and short Hijri date.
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
            val locContext = LocalizationHelper.localizedContextFromPrefs(context)
            val (label, zoneId, use24h) = readWidgetScheduleParams(context)
            val (schedule, _) = computeWidgetTodayAndTomorrow(context)
            val activeLocale = LocalizationHelper.resolveLocale(LocalizationHelper.getCachedLanguage(context))
            val formatter = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", activeLocale).withZone(zoneId)

            val iconRes = when (schedule.nextPrayer) {
                PrayerType.FAJR, PrayerType.SUNRISE -> R.drawable.ic_widget_dawn
                PrayerType.MAGHRIB -> R.drawable.ic_widget_sunset
                PrayerType.ISHA -> R.drawable.ic_widget_moon
                else -> R.drawable.ic_widget_dawn
            }

            val views = RemoteViews(context.packageName, R.layout.widget_next_prayer_compact).apply {
                setImageViewResource(R.id.widget_compact_icon, iconRes)
                setTextViewText(R.id.widget_compact_location, shortCityName(label))
                setTextViewText(R.id.widget_compact_prayer_name, locContext.getString(schedule.nextPrayer.labelRes()))
                setTextViewText(
                    R.id.widget_compact_prayer_time,
                    formatter.format(Instant.ofEpochMilli(schedule.nextPrayerTimeEpochMillis)),
                )
                setTextViewText(
                    R.id.widget_compact_countdown,
                    formatCountdownShort(schedule.nextPrayerTimeEpochMillis),
                )
                setTextViewText(R.id.widget_compact_hijri, shortHijriDate(schedule.hijriDateLabel))
                setOnClickPendingIntent(R.id.widget_compact_root, openAppPendingIntent(context, 4501))
            }

            appWidgetIds.forEach { appWidgetId ->
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
