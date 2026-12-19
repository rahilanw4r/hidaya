package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random

/**
 * Pure Kotlin scheduler generating randomized, non-overlapping notification timestamps
 * inside the user's preferred hours while respecting quiet hours, selected days, and minimum gaps.
 */
object QuranReminderSchedulerMath {

    const val MIN_GAP_MINUTES = 60
    private const val MIN_FUTURE_LEAD_MS = 60_000L

    /** Returns true when [minuteOfDay] (`0..1439`) lies inside `[quietStart, quietEnd)`. */
    fun isInQuietHours(
        minuteOfDay: Int,
        quietStartMinute: Int,
        quietEndMinute: Int,
    ): Boolean {
        val m = minuteOfDay.mod(1440)
        val qs = quietStartMinute.mod(1440)
        val qe = quietEndMinute.mod(1440)
        if (qs == qe) return false
        return if (qs < qe) {
            m in qs until qe
        } else {
            m >= qs || m < qe
        }
    }

    /** Computes sorted active minutes of day inside `[start, end]` excluding quiet hours. */
    fun computeActiveMinutesForDay(settings: QuranReminderSettings): List<Int> {
        val start = settings.startMinuteOfDay.coerceIn(0, 1438)
        val end = settings.endMinuteOfDay.coerceIn(start + 1, 1439)
        return (start..end).filterNot { minute ->
            isInQuietHours(
                minuteOfDay = minute,
                quietStartMinute = settings.quietStartMinuteOfDay,
                quietEndMinute = settings.quietEndMinuteOfDay,
            )
        }
    }

    /**
     * Generates up to `remindersPerDay` randomized trigger timestamps (`epochMillis > nowMillis`)
     * for the next eligible day(s), maintaining at least [MIN_GAP_MINUTES] between alerts.
     */
    fun generateUpcomingTriggerTimesMillis(
        settings: QuranReminderSettings,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowMillis: Long = System.currentTimeMillis(),
        lastDeliveredEpochMillis: Long = 0L,
        random: Random = Random.Default,
    ): List<Long> {
        if (!settings.enabled || settings.selectedDays.isEmpty()) return emptyList()
        val dailyMinutes = computeActiveMinutesForDay(settings)
        if (dailyMinutes.isEmpty()) return emptyList()

        val countPerDay = settings.remindersPerDay.coerceIn(
            QuranReminderSettings.MIN_REMINDERS_PER_DAY,
            QuranReminderSettings.MAX_REMINDERS_PER_DAY,
        )
        val nowZoned = Instant.ofEpochMilli(nowMillis).atZone(zoneId)
        val today = nowZoned.toLocalDate()
        val earliestAllowedMillis = maxOf(
            nowMillis + MIN_FUTURE_LEAD_MS,
            if (lastDeliveredEpochMillis > 0L) lastDeliveredEpochMillis + (MIN_GAP_MINUTES * 60_000L) else 0L,
        )

        val triggers = mutableListOf<Long>()
        for (dayOffset in 0..7) {
            val date = today.plusDays(dayOffset.toLong())
            if (date.dayOfWeek.value !in settings.selectedDays) continue

            val pickedForDay = pickRandomizedSlotsForDate(
                date = date,
                candidateMinutes = dailyMinutes,
                targetCount = countPerDay,
                zoneId = zoneId,
                earliestAllowedMillis = earliestAllowedMillis,
                random = random,
            )
            triggers.addAll(pickedForDay)
            if (triggers.isNotEmpty()) break
        }
        return triggers.sorted()
    }

    private fun pickRandomizedSlotsForDate(
        date: LocalDate,
        candidateMinutes: List<Int>,
        targetCount: Int,
        zoneId: ZoneId,
        earliestAllowedMillis: Long,
        random: Random,
    ): List<Long> {
        val futureCandidates = candidateMinutes.mapNotNull { minute ->
            val epoch = date.atTime(LocalTime.of(minute / 60, minute % 60))
                .atZone(zoneId)
                .toInstant()
                .toEpochMilli()
            if (epoch >= earliestAllowedMillis) minute to epoch else null
        }
        if (futureCandidates.isEmpty()) return emptyList()

        val bucketSize = (futureCandidates.size.toDouble() / targetCount.toDouble()).coerceAtLeast(1.0)
        val chosen = mutableListOf<Pair<Int, Long>>()

        for (slot in 0 until targetCount) {
            val rawStart = (slot * bucketSize).toInt().coerceIn(0, futureCandidates.lastIndex)
            val rawEnd = (((slot + 1) * bucketSize).toInt() - 1).coerceIn(rawStart, futureCandidates.lastIndex)
            val slice = futureCandidates.subList(rawStart, rawEnd + 1)
                .filter { (min, _) ->
                    chosen.all { (prevMin, _) -> kotlin.math.abs(min - prevMin) >= MIN_GAP_MINUTES }
                }
            if (slice.isNotEmpty()) {
                chosen.add(slice[random.nextInt(slice.size)])
            }
        }
        return chosen.map { it.second }.sorted()
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val m = minuteOfDay.mod(1440)
        val hour24 = m / 60
        val min = m % 60
        val amPm = if (hour24 < 12) "AM" else "PM"
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        return String.format(java.util.Locale.US, "%d:%02d %s", hour12, min, amPm)
    }
}
