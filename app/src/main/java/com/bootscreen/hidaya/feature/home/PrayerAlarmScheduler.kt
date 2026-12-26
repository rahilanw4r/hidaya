package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.repository.AppPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/** Snapshot of Android notification and alarm permissions relevant to prayer alerts. */
data class PrayerAlarmPermissionStatus(
    val notificationsGranted: Boolean,
    val exactAlarmsAllowed: Boolean,
    val ignoringBatteryOptimizations: Boolean,
)

/**
 * Schedules on-device prayer time reminder alarms with exact-alarm permission checks,
 * safe fallback, next-day chaining, and cancellation for disabled prayers.
 */
@Singleton
class PrayerAlarmScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    /** Checks current notification, exact-alarm, and battery-optimization permissions. */
    fun permissionStatus(): PrayerAlarmPermissionStatus {
        val postGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
        val appNotificationsEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val exactAllowed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && powerManager != null) {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
        return PrayerAlarmPermissionStatus(
            notificationsGranted = postGranted && appNotificationsEnabled,
            exactAlarmsAllowed = exactAllowed,
            ignoringBatteryOptimizations = ignoringBattery,
        )
    }

    /** Recomputes today's and tomorrow's schedule from [prefs] and schedules the next occurrence of each enabled prayer. */
    fun scheduleFromPreferences(
        prefs: AppPreferences,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ) {
        if (!prefs.prayerNotificationsEnabled) {
            cancelAll()
            return
        }
        val resolved = LocationResolver.resolve(prefs = prefs, liveGps = null)
        val today = Instant.ofEpochMilli(nowEpochMillis).atZone(resolved.zoneId).toLocalDate()
        val todaySchedule = PrayerTimeProvider.computeSchedule(
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            zoneId = resolved.zoneId,
            nowEpochMillis = nowEpochMillis,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
            hijriAdjustmentDays = prefs.hijriAdjustmentDays,
        )
        val tomorrowSchedule = PrayerTimeProvider.computeScheduleForDate(
            date = today.plusDays(1),
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            zoneId = resolved.zoneId,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
        )
        scheduleDailyAlarms(
            schedule = todaySchedule,
            alertMode = prefs.adhanAlertMode,
            enabledPrayers = prefs.enabledPrayerReminders,
            tomorrowSchedule = tomorrowSchedule,
        )
    }

    /**
     * Schedules alarms for each enabled fard prayer using today's remaining time,
     * or tomorrow's time when today's prayer has already passed.
     * Cancels any prayer that is disabled.
     */
    fun scheduleDailyAlarms(
        schedule: DailyPrayerSchedule,
        alertMode: AdhanAlertMode = AdhanAlertMode.SOUND,
        enabledPrayers: Set<PrayerType> = PrayerType.entries.filter { it.isFard }.toSet(),
        tomorrowSchedule: DailyPrayerSchedule? = null,
    ) {
        val now = System.currentTimeMillis()
        PrayerType.entries
            .filter { it.isFard }
            .forEach { prayer ->
                val todayMillis = schedule.entries.firstOrNull { it.type == prayer }?.timeEpochMillis
                val tomorrowMillis = tomorrowSchedule?.entries?.firstOrNull { it.type == prayer }?.timeEpochMillis
                val triggerAt = when {
                    todayMillis != null && todayMillis > now -> todayMillis
                    tomorrowMillis != null && tomorrowMillis > now -> tomorrowMillis
                    else -> null
                }
                if (prayer in enabledPrayers && triggerAt != null) {
                    scheduleAlarm(prayer, triggerAt, alertMode)
                } else {
                    alarmManager.cancel(createPendingIntent(prayer, alertMode))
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
                intent.cancel()
            }
    }

    private fun scheduleAlarm(
        prayer: PrayerType,
        triggerAtMillis: Long,
        alertMode: AdhanAlertMode,
    ) {
        val pendingIntent = createPendingIntent(prayer, alertMode)
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching { alarmManager.canScheduleExactAlarms() }.getOrDefault(false)
        } else {
            true
        }

        if (canExact) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent,
                )
                return
            } catch (_: SecurityException) {
                // Fall through to inexact idle-safe alarm below.
            }
        }
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent,
        )
    }

    private fun createPendingIntent(
        prayer: PrayerType,
        alertMode: AdhanAlertMode,
    ): PendingIntent {
        val intent = Intent(context, PrayerReminderReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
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

    companion object {
        const val ACTION_PRAYER_ALARM = "com.bootscreen.hidaya.ACTION_PRAYER_ALARM"
        private const val REQUEST_CODE_BASE = 2100

        /** Opens system notification settings for Hidaya. */
        fun openNotificationSettings(context: Context) {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }

        /** Opens Android's Alarms & reminders permission screen (API 31+) or app details fallback. */
        fun openExactAlarmSettings(context: Context) {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
