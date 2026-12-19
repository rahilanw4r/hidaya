package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.R
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import java.util.concurrent.TimeUnit

/**
 * Weekly WorkManager reminder prompting the user to recite Surah Al-Kahf on Fridays.
 */
@HiltWorker
class KahfReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return Result.success()
        }

        val locContext = com.bootscreen.hidaya.core.theme.LocalizationHelper.localizedContextFromPrefs(applicationContext)
        val manager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            locContext.getString(R.string.notif_channel_kahf),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = locContext.getString(R.string.notif_channel_kahf_desc)
        }
        manager.createNotificationChannel(channel)

        val intent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_hidaya)
            .setContentTitle(locContext.getString(R.string.notif_kahf_title))
            .setContentText(locContext.getString(R.string.notif_kahf_body))
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "weekly_kahf_reminder"
        private const val CHANNEL_ID = "surah_kahf_reminders"
        private const val NOTIFICATION_ID = 4201

        /** Schedules or cancels the weekly Friday 9:00 AM Surah Al-Kahf reminder. */
        fun setEnabled(context: Context, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (!enabled) {
                workManager.cancelUniqueWork(WORK_NAME)
                return
            }

            val now = ZonedDateTime.now()
            val fridayNineAm = now
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.FRIDAY))
                .with(LocalTime.of(9, 0))
            val nextTrigger = if (fridayNineAm.isAfter(now)) {
                fridayNineAm
            } else {
                fridayNineAm.plusWeeks(1)
            }
            val delayMinutes = Duration.between(now, nextTrigger).toMinutes().coerceAtLeast(1L)

            val request = PeriodicWorkRequestBuilder<KahfReminderWorker>(7, TimeUnit.DAYS)
                .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
                .build()

            workManager.enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request,
            )
        }
    }
}
