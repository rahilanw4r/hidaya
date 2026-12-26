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
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Broadcast receiver displaying prayer/Adhan notifications when scheduled alarms fire,
 * and chaining tomorrow's prayer alarms so reminders continue indefinitely.
 */
class PrayerReminderReceiver : BroadcastReceiver() {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface ReceiverEntryPoint {
        fun preferencesRepository(): AppPreferencesRepository
        fun prayerAlarmScheduler(): PrayerAlarmScheduler
    }

    override fun onReceive(context: Context, intent: Intent) {
        val isTest = intent.getBooleanExtra(EXTRA_IS_TEST, false)
        showNotification(context, intent, isTest)

        if (!isTest) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val ep = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        ReceiverEntryPoint::class.java,
                    )
                    val prefs = ep.preferencesRepository().preferences.first()
                    if (prefs.prayerNotificationsEnabled) {
                        ep.prayerAlarmScheduler().scheduleFromPreferences(prefs)
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private fun showNotification(
        context: Context,
        intent: Intent,
        isTest: Boolean,
    ): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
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
            AdhanAlertMode.SOUND -> CHANNEL_ADHAN_AUDIO_ID
            AdhanAlertMode.ALARM -> CHANNEL_PHONE_ALARM_ID
            AdhanAlertMode.VIBRATE -> CHANNEL_VIBRATE_ID
            AdhanAlertMode.SILENT -> CHANNEL_SILENT_ID
        }
        val adhanUri = android.net.Uri.parse("android.resource://${context.packageName}/${R.raw.adhan}")
        val phoneAlarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val channel = when (alertMode) {
            AdhanAlertMode.SOUND -> NotificationChannel(
                CHANNEL_ADHAN_AUDIO_ID,
                "Adhan prayer alert",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Plays the Adhan audio at prayer times"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(
                    adhanUri,
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
            }
            AdhanAlertMode.ALARM -> NotificationChannel(
                CHANNEL_PHONE_ALARM_ID,
                "Prayer alarm tone",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Plays your device alarm tone at prayer times"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(
                    phoneAlarmUri,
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
                vibrationPattern = longArrayOf(0, 350, 150, 350)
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

        val title = if (isTest) {
            "Test Alert · $localizedPrayerName"
        } else {
            locContext.getString(R.string.notif_prayer_title, localizedPrayerName)
        }
        val body = if (isTest) {
            when (alertMode) {
                AdhanAlertMode.SOUND -> "Playing the authentic Adhan recording."
                AdhanAlertMode.ALARM -> "Playing your device alarm ringtone."
                AdhanAlertMode.VIBRATE -> "Vibrate mode is active. No audio should play."
                AdhanAlertMode.SILENT -> "Silent mode is active. No sound or vibration."
            }
        } else {
            locContext.getString(R.string.notif_prayer_body, localizedPrayerName)
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification_hidaya)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)

        when (alertMode) {
            AdhanAlertMode.SOUND -> {
                builder
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setSound(adhanUri)
            }
            AdhanAlertMode.ALARM -> {
                builder
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setSound(phoneAlarmUri)
            }
            AdhanAlertMode.VIBRATE -> {
                builder
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setSound(null)
                    .setVibrate(longArrayOf(0, 350, 150, 350))
            }
            AdhanAlertMode.SILENT -> {
                builder
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setSilent(true)
            }
        }

        val notificationId = if (isTest) TEST_NOTIFICATION_ID else NOTIFICATION_ID_BASE + prayerId
        notificationManager.notify(notificationId, builder.build())
        return true
    }

    companion object {
        const val CHANNEL_ADHAN_AUDIO_ID = "prayer_reminders_adhan_audio_v2"
        const val CHANNEL_PHONE_ALARM_ID = "prayer_reminders_phone_alarm_v3"
        const val CHANNEL_ADHAN_ID = "prayer_reminders_adhan"
        const val CHANNEL_SOUND_ID = "prayer_reminders"
        const val CHANNEL_VIBRATE_ID = "prayer_reminders_vibrate"
        const val CHANNEL_SILENT_ID = "prayer_reminders_silent"
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_ORDINAL = "extra_prayer_ordinal"
        const val EXTRA_ALERT_MODE = "extra_alert_mode"
        const val EXTRA_IS_TEST = "extra_is_test"
        private const val NOTIFICATION_ID_BASE = 4100
        private const val TEST_NOTIFICATION_ID = 4199

        private var activeTestPlayer: android.media.MediaPlayer? = null
        private var activeTestRingtone: android.media.Ringtone? = null

        /** Stops any currently playing test Adhan or Alarm preview. */
        fun stopTestPreview() {
            runCatching {
                activeTestPlayer?.stop()
                activeTestPlayer?.release()
                activeTestPlayer = null
            }
            runCatching {
                activeTestRingtone?.stop()
                activeTestRingtone = null
            }
        }

        /** Immediately sends a sample notification and plays the real bundled Adhan MP3 or phone Alarm (no overlap). */
        fun showTestNotification(
            context: Context,
            alertMode: AdhanAlertMode,
            onPlaybackComplete: (() -> Unit)? = null,
        ): Boolean {
            stopTestPreview()
            val testIntent = Intent(context, PrayerReminderReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, PrayerType.FAJR.displayName)
                putExtra(EXTRA_PRAYER_ORDINAL, PrayerType.FAJR.ordinal)
                putExtra(EXTRA_ALERT_MODE, alertMode.name)
                putExtra(EXTRA_IS_TEST, true)
            }
            val posted = PrayerReminderReceiver().showNotification(context, testIntent, isTest = true)
            if (!posted) return false

            when (alertMode) {
                AdhanAlertMode.SOUND -> {
                    runCatching {
                        val player = android.media.MediaPlayer().apply {
                            setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_ALARM)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                    .build(),
                            )
                            val afd = context.applicationContext.resources.openRawResourceFd(R.raw.adhan)
                            setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                            afd.close()
                            setOnCompletionListener {
                                stopTestPreview()
                                onPlaybackComplete?.invoke()
                            }
                            prepare()
                            start()
                        }
                        activeTestPlayer = player
                    }
                }
                AdhanAlertMode.ALARM -> {
                    val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                    if (uri != null) {
                        runCatching {
                            val ringtone = RingtoneManager.getRingtone(context.applicationContext, uri)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                                ringtone?.isLooping = false
                            }
                            ringtone?.play()
                            activeTestRingtone = ringtone
                        }
                    }
                }
                AdhanAlertMode.VIBRATE -> {
                    runCatching {
                        val pattern = longArrayOf(0, 300, 120, 300)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? android.os.VibratorManager
                            vm?.defaultVibrator?.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
                        } else {
                            @Suppress("DEPRECATION")
                            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? android.os.Vibrator
                            v?.vibrate(android.os.VibrationEffect.createWaveform(pattern, -1))
                        }
                    }
                }
                AdhanAlertMode.SILENT -> Unit
            }
            return true
        }
    }
}
