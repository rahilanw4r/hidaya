package com.bootscreen.hidaya.data.dailyayah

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
import androidx.work.WorkerParameters
import com.bootscreen.hidaya.MainActivity
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.domain.QuranReminderSchedulerMath
import com.bootscreen.hidaya.domain.model.DailyAyah
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.ZonedDateTime

/**
 * WorkManager worker delivering randomized offline Qur'anic verse reminders while strictly
 * guarding quiet hours, duplicate delivery spacing, and Android notification permissions.
 */
@HiltWorker
class QuranReminderWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val preferences: DailyAyahPreferences,
    private val repository: DailyAyahRepository,
    private val scheduler: QuranReminderScheduler,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!hasNotificationPermission(applicationContext)) {
            return Result.success()
        }

        val settings = preferences.getSettings()
        if (!settings.enabled) {
            return Result.success()
        }

        val nowZoned = ZonedDateTime.now()
        val nowMillis = nowZoned.toInstant().toEpochMilli()
        val dayValue = nowZoned.dayOfWeek.value
        val minuteOfDay = nowZoned.hour * 60 + nowZoned.minute

        val inQuietHours = QuranReminderSchedulerMath.isInQuietHours(
            minuteOfDay = minuteOfDay,
            quietStartMinute = settings.quietStartMinuteOfDay,
            quietEndMinute = settings.quietEndMinuteOfDay,
        )

        val snap = preferences.getSnapshot()
        val tooSoonAfterLast = snap.lastDeliveredEpochMillis > 0L &&
            (nowMillis - snap.lastDeliveredEpochMillis) < DUPLICATE_GUARD_MS

        if (dayValue in settings.selectedDays && !inQuietHours && !tooSoonAfterLast) {
            val ayah = repository.pickNextReminderAyah(settings.translationPackId)
            if (ayah != null) {
                postVerseNotification(applicationContext, ayah, settings.remindersPerDay)
            }
        }

        scheduler.rescheduleFromPreferences()
        return Result.success()
    }

    companion object {
        const val KEY_SLOT_INDEX = "slot_index"
        const val CHANNEL_ID = "quran_verse_reminders"
        const val EXTRA_OPEN_SURAH_ID = "extra_open_surah_id"
        const val EXTRA_OPEN_AYAH_NUMBER = "extra_open_ayah_number"
        private const val NOTIFICATION_ID_BASE = 4300
        private const val DUPLICATE_GUARD_MS = 45L * 60L * 1000L

        fun hasNotificationPermission(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        }

        fun postVerseNotification(
            context: Context,
            ayah: DailyAyah,
            notificationSlotSeed: Int = ayah.surahId,
        ) {
            if (!hasNotificationPermission(context)) return
            val locContext = com.bootscreen.hidaya.core.theme.LocalizationHelper.localizedContextFromPrefs(context)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                CHANNEL_ID,
                locContext.getString(com.bootscreen.hidaya.R.string.notif_channel_quran),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = locContext.getString(com.bootscreen.hidaya.R.string.notif_channel_quran_desc)
            }
            manager.createNotificationChannel(channel)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(EXTRA_OPEN_SURAH_ID, ayah.surahId)
                putExtra(EXTRA_OPEN_AYAH_NUMBER, ayah.ayahNumber)
            }
            val contentIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID_BASE + (notificationSlotSeed.mod(100)),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            val primaryTranslation = ayah.localizedTranslation?.takeIf { it.isNotBlank() }
                ?: ayah.translationEnglish
            val sourceName = ayah.localizedTranslationSource?.takeIf { it.isNotBlank() }
                ?: "Saheeh International"

            val title = locContext.getString(
                com.bootscreen.hidaya.R.string.notif_quran_title,
                ayah.surahNameEnglish,
                ayah.surahId,
                ayah.ayahNumber,
            )
            val expandedText = buildString {
                appendLine(ayah.textArabic)
                appendLine()
                appendLine(primaryTranslation)
                append("— $sourceName")
            }

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_hidaya)
                .setContentTitle(title)
                .setContentText(primaryTranslation)
                .setStyle(NotificationCompat.BigTextStyle().bigText(expandedText))
                .setAutoCancel(true)
                .setContentIntent(contentIntent)
                .build()

            manager.notify(
                NOTIFICATION_ID_BASE + ((ayah.surahId * 31 + ayah.ayahNumber) % 500),
                notification,
            )
        }
    }
}
