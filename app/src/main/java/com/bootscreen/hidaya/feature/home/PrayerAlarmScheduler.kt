package com.bootscreen.hidaya.feature.home

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.PrayerType
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Schedules on-device prayer time reminder alarms with exact-alarm fallback.
 */
@Singleton
class PrayerAlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Schedules alarms for enabled remaining fard prayers in [schedule] and cancels disabled ones. */
    fun scheduleDailyAlarms(
        schedule: DailyPrayerSchedule,
        alertMode: AdhanAlertMode = AdhanAlertMode.SOUND,
        enabledPrayers: Set<PrayerType> = PrayerType.entries.filter { it.isFard }.toSet(),
    ) {
        val now = System.currentTimeMillis()
        schedule.entries
            .filter { it.type.isFard }
            .forEach { entry ->
                if (entry.type in enabledPrayers && entry.timeEpochMillis > now) {
                    scheduleAlarm(entry.type, entry.timeEpochMillis, alertMode)
                } else {
                    alarmManager.cancel(createPendingIntent(entry.type, alertMode))
                }
            }
    }

    /** Cancels all pending prayer reminder alarms. */
    fun cancelAll() {
        PrayerType.entries
            .filter { it.isFard }
            .forEach { prayer ->
                val intent = createPendingIntent(prayer, AdhanAlertMode.SOUND)
                alarmManager.cancel(intent)
            }
    }

    private fun scheduleAlarm(
        prayer: PrayerType,
        triggerAtMillis: Long,
        alertMode: AdhanAlertMode,
    ) {
        val pendingIntent = createPendingIntent(prayer, alertMode)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }

        if (canExact) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent,
            )
        }
    }

    private fun createPendingIntent(
        prayer: PrayerType,
        alertMode: AdhanAlertMode,
    ): PendingIntent {
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            putExtra(PrayerReminderReceiver.EXTRA_PRAYER_NAME, prayer.displayName)
            putExtra(PrayerReminderReceiver.EXTRA_PRAYER_ORDINAL, prayer.ordinal)
            putExtra(PrayerReminderReceiver.EXTRA_ALERT_MODE, alertMode.name)
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_BASE + prayer.ordinal,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private companion object {
        const val REQUEST_CODE_BASE = 2100
    }
}
