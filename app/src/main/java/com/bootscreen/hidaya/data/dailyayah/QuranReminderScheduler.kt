package com.bootscreen.hidaya.data.dailyayah

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.bootscreen.hidaya.domain.QuranReminderSchedulerMath
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Enqueues randomized background [QuranReminderWorker] requests within the user's configured
 * time window and quiet hours using WorkManager (battery-friendly, non-exact delivery).
 */
@Singleton
class QuranReminderScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferences: DailyAyahPreferences,
) {
    private val workManager = WorkManager.getInstance(context)

    /** Recalculates and enqueues all upcoming reminder slots from persisted settings. */
    suspend fun rescheduleFromPreferences() {
        val settings = preferences.getSettings()
        val snap = preferences.getSnapshot()
        scheduleForSettings(
            settings = settings,
            lastDeliveredEpochMillis = snap.lastDeliveredEpochMillis,
        )
    }

    /** Schedules randomized WorkManager reminders for [settings], cancelling all existing slots first. */
    fun scheduleForSettings(
        settings: QuranReminderSettings,
        lastDeliveredEpochMillis: Long = 0L,
        nowMillis: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
    ) {
        cancelAll()
        if (!settings.enabled) return

        val triggers = QuranReminderSchedulerMath.generateUpcomingTriggerTimesMillis(
            settings = settings,
            zoneId = zoneId,
            nowMillis = nowMillis,
            lastDeliveredEpochMillis = lastDeliveredEpochMillis,
        )

        triggers.forEachIndexed { index, triggerMillis ->
            val delayMs = (triggerMillis - nowMillis).coerceAtLeast(15_000L)
            val request = OneTimeWorkRequestBuilder<QuranReminderWorker>()
                .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
                .setInputData(workDataOf(QuranReminderWorker.KEY_SLOT_INDEX to index))
                .addTag(WORK_TAG)
                .build()

            workManager.enqueueUniqueWork(
                slotWorkName(index),
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }

    fun cancelAll() {
        workManager.cancelAllWorkByTag(WORK_TAG)
        for (i in 0 until QuranReminderSettings.MAX_REMINDERS_PER_DAY) {
            workManager.cancelUniqueWork(slotWorkName(i))
        }
    }

    private fun slotWorkName(slotIndex: Int): String = "quran_reminder_slot_$slotIndex"

    private companion object {
        const val WORK_TAG = "quranic_daily_reminders"
    }
}
