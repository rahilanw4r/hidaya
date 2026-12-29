package com.bootscreen.hidaya.feature.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.navigation.AppRoutes
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.domain.NightPrayerCalculator
import com.bootscreen.hidaya.domain.model.PrayerType
import java.time.Instant
import java.time.format.DateTimeFormatter

/**
 * Widget 6 — Combined Fasting & Night schedule (4×2 resizable):
 * Suhoor (Fajr), Iftar (Maghrib), and Tahajjud (last third of the night).
 */
class FastingNightWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateAll(context, manager, ids)
    }

    companion object {
        fun refreshWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FastingNightWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateAll(context, manager, ids)
        }

        private fun updateAll(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val (label, zoneId, use24h) = readWidgetScheduleParams(context)
            val (todaySched, tomorrowSched) = computeWidgetTodayAndTomorrow(context)
            val locale = LocalizationHelper.resolveLocale(LocalizationHelper.getCachedLanguage(context))
            val fmt = DateTimeFormatter.ofPattern(if (use24h) "HH:mm" else "h:mm a", locale).withZone(zoneId)

            val fajr = todaySched.entries.firstOrNull { it.type == PrayerType.FAJR }?.timeEpochMillis ?: 0L
            val maghrib = todaySched.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis ?: 0L
            val isha = todaySched.entries.firstOrNull { it.type == PrayerType.ISHA }?.timeEpochMillis ?: 0L
            val nextFajr = tomorrowSched.entries.firstOrNull { it.type == PrayerType.FAJR }?.timeEpochMillis ?: 0L
            val window = NightPrayerCalculator.computeWindow(maghrib, isha, nextFajr)

            val views = RemoteViews(context.packageName, R.layout.widget_fasting_night).apply {
                setTextViewText(
                    R.id.widget_fasting_meta,
                    "${shortCityName(label)}  •  ${shortHijriDate(todaySched.hijriDateLabel)}",
                )
                setTextViewText(R.id.widget_suhoor_time, fmt.format(Instant.ofEpochMilli(fajr)))
                setTextViewText(R.id.widget_iftar_time, fmt.format(Instant.ofEpochMilli(maghrib)))
                setTextViewText(
                    R.id.widget_tahajjud_time,
                    NightPrayerCalculator.formatTime(window.lastThirdStartEpochMillis, zoneId, use24h),
                )
                setOnClickPendingIntent(
                    R.id.widget_fasting_root,
                    openAppPendingIntent(context, 5301, AppRoutes.hijriCalendar(ramadanTab = true)),
                )
            }
            ids.forEach { manager.updateAppWidget(it, views) }
        }
    }
}
