package com.rahil.islamic.feature.home

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.rahil.islamic.data.dailyayah.QuranReminderScheduler
import com.rahil.islamic.domain.PrayerTimeProvider
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.LocationRepository
import com.rahil.islamic.feature.widget.DailyAyahWidgetProvider
import com.rahil.islamic.feature.widget.PrayerTimesWidgetProvider
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Recalculates Qur'anic reminder schedules, prayer alarms, and home-screen widgets after
 * device reboot, timezone changes, clock changes, or app updates.
 */
class BootAndTimezoneReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface BootReceiverEntryPoint {
        fun quranReminderScheduler(): QuranReminderScheduler
        fun preferencesRepository(): AppPreferencesRepository
        fun locationRepository(): LocationRepository
        fun prayerAlarmScheduler(): PrayerAlarmScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in SUPPORTED_ACTIONS) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val ep = EntryPointAccessors.fromApplication(
                    context.applicationContext,
                    BootReceiverEntryPoint::class.java,
                )
                ep.quranReminderScheduler().rescheduleFromPreferences()

                val prefs = ep.preferencesRepository().preferences.first()
                val manualCity = PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId }
                    ?: PresetCities.DEFAULT
                val gps = if (prefs.useDeviceLocation && ep.locationRepository().hasLocationPermission()) {
                    ep.locationRepository().getCurrentLocation().getOrNull()
                } else {
                    null
                }
                val lat = gps?.latitude ?: manualCity.latitude
                val lon = gps?.longitude ?: manualCity.longitude
                val zoneId = if (gps != null) ZoneId.systemDefault() else ZoneId.of(manualCity.timeZoneId)
                val label = gps?.cityName ?: manualCity.displayLabel

                val schedule = PrayerTimeProvider.computeSchedule(
                    latitude = lat,
                    longitude = lon,
                    zoneId = zoneId,
                    nowEpochMillis = System.currentTimeMillis(),
                    method = prefs.prayerMethod,
                    madhab = prefs.asrMadhab,
                    highLatitudeRule = prefs.highLatitudePreference,
                    adjustments = prefs.prayerAdjustments,
                )

                if (prefs.prayerNotificationsEnabled) {
                    ep.prayerAlarmScheduler().scheduleDailyAlarms(schedule, prefs.adhanAlertMode)
                }

                runCatching {
                    PrayerTimesWidgetProvider.syncLocationAndUpdate(
                        context = context,
                        locationLabel = label,
                        latitude = lat,
                        longitude = lon,
                        zoneId = zoneId,
                        method = prefs.prayerMethod,
                        madhab = prefs.asrMadhab,
                        use24HourClock = prefs.use24HourClock,
                    )
                }
                val widgetIntent = Intent(context, DailyAyahWidgetProvider::class.java).apply {
                    this.action = android.appwidget.AppWidgetManager.ACTION_APPWIDGET_UPDATE
                }
                context.sendBroadcast(widgetIntent)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private companion object {
        val SUPPORTED_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
        )
    }
}
