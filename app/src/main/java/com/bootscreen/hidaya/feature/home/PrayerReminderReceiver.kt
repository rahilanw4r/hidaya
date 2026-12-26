package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.PrayerType

/**
 * Broadcast receiver displaying calm prayer time notifications when scheduled alarms fire.
 */
class PrayerReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val prayerName = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Prayer"
        val prayerId = intent.getIntExtra(EXTRA_PRAYER_ORDINAL, 0)
        val alertMode = intent.getStringExtra(EXTRA_ALERT_MODE)?.let { name ->
            AdhanAlertMode.entries.firstOrNull { it.name == name }
        } ?: AdhanAlertMode.SOUND

        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val locContext = LocalizationHelper.localizedContextFromPrefs(context)
        val localizedPrayerName = PrayerType.entries.getOrNull(prayerId)?.let { prayer ->
            locContext.getString(prayer.labelRes())
        } ?: prayerName

        val channelId = when (alertMode) {
            AdhanAlertMode.SOUND -> CHANNEL_ADHAN_ID
            AdhanAlertMode.VIBRATE -> CHANNEL_VIBRATE_ID
            AdhanAlertMode.SILENT -> CHANNEL_SILENT_ID
        }
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channel = when (alertMode) {
            AdhanAlertMode.SOUND -> NotificationChannel(
                CHANNEL_ADHAN_ID,
                "Adhan prayer alarm",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Plays an alarm alert at prayer times"
                enableVibration(true)
                setSound(
                    alarmUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
            }
            AdhanAlertMode.VIBRATE -> NotificationChannel(
                CHANNEL_VIBRATE_ID,
                locContext.getString(R.string.notif_channel_prayer_vibrate),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
                enableVibration(true)
            }
            AdhanAlertMode.SILENT -> NotificationChannel(
                CHANNEL_SILENT_ID,
                locContext.getString(R.string.notif_channel_prayer_silent),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        }
        notificationManager.createNotificationChannel(channel)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            prayerId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_hidaya)
            .setContentTitle(locContext.getString(R.string.notif_prayer_title, localizedPrayerName))
            .setContentText(locContext.getString(R.string.notif_prayer_body, localizedPrayerName))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(
                if (alertMode == AdhanAlertMode.SOUND) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                },
            )
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID_BASE + prayerId, notification)
    }

    companion object {
        const val CHANNEL_ADHAN_ID = "prayer_reminders_adhan"
        const val CHANNEL_SOUND_ID = "prayer_reminders"
        const val CHANNEL_VIBRATE_ID = "prayer_reminders_vibrate"
        const val CHANNEL_SILENT_ID = "prayer_reminders_silent"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_ORDINAL = "extra_prayer_ordinal"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        private const val NOTIFICATION_ID_BASE = 4100

        /** Immediately sends a sample Adhan/prayer notification using the selected [alertMode]. */
        fun showTestNotification(context: Context, alertMode: AdhanAlertMode) {
            val testIntent = Intent(context, PrayerReminderReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, PrayerType.FAJR.displayName)
                putExtra(EXTRA_PRAYER_ORDINAL, PrayerType.FAJR.ordinal)
                putExtra(EXTRA_ALERT_MODE, alertMode.name)
            }
            PrayerReminderReceiver().onReceive(context, testIntent)
        }
    }
}
