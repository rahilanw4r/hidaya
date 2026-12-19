package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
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
            AdhanAlertMode.SOUND -> CHANNEL_SOUND_ID
            AdhanAlertMode.VIBRATE -> CHANNEL_VIBRATE_ID
            AdhanAlertMode.SILENT -> CHANNEL_SILENT_ID
        }
        val channel = when (alertMode) {
            AdhanAlertMode.SOUND -> NotificationChannel(
                CHANNEL_SOUND_ID,
                locContext.getString(R.string.notif_channel_prayer_sound),
                NotificationManager.IMPORTANCE_HIGH,
            )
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
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        notificationManager.notify(NOTIFICATION_ID_BASE + prayerId, notification)
    }

    companion object {
        const val CHANNEL_SOUND_ID = "prayer_reminders"
        const val CHANNEL_VIBRATE_ID = "prayer_reminders_vibrate"
        const val CHANNEL_SILENT_ID = "prayer_reminders_silent"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_ORDINAL = "extra_prayer_ordinal"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        private const val NOTIFICATION_ID_BASE = 4100
    }
}
