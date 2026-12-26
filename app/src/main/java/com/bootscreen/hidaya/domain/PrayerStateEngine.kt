package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.PrayerTimeEntry
import com.bootscreen.hidaya.domain.model.PrayerType

/** Semantic state of a prayer row relative to the current clock time. */
enum class PrayerPeriodStatus {
    COMPLETED,
    CURRENT,
    UPCOMING,
    MILESTONE,
}

/**
 * Pure Kotlin prayer-state engine providing unambiguous period status,
 * prayer end times, and default Jama'ah offsets for beginners and experienced worshippers.
 */
object PrayerStateEngine {

    /**
     * Classifies [entry] into `CURRENT`, `UPCOMING`, `COMPLETED`, or `MILESTONE` (for Sunrise).
     */
    fun statusFor(
        entry: PrayerTimeEntry,
        nowEpochMillis: Long,
    ): PrayerPeriodStatus {
        if (!entry.type.isFard) return PrayerPeriodStatus.MILESTONE
        return when {
            entry.isCurrent -> PrayerPeriodStatus.CURRENT
            entry.isNext -> PrayerPeriodStatus.UPCOMING
            entry.timeEpochMillis < nowEpochMillis -> PrayerPeriodStatus.COMPLETED
            else -> PrayerPeriodStatus.UPCOMING
        }
    }

    /**
     * Computes when the window for [prayer] ends based on [schedule].
     * - Fajr ends at Sunrise.
     * - Dhuhr ends at Asr.
     * - Asr ends at Maghrib (sunset).
     * - Maghrib ends at Isha.
     * - Isha ends at the following Fajr (using `nextPrayerTimeEpochMillis` when Fajr is next, else +10h fallback).
     */
    fun endTimeEpochMillis(
        prayer: PrayerType,
        schedule: DailyPrayerSchedule,
    ): Long? {
        val byType = schedule.entries.associateBy { it.type }
        return when (prayer) {
            PrayerType.FAJR -> byType[PrayerType.SUNRISE]?.timeEpochMillis
            PrayerType.SUNRISE -> byType[PrayerType.DHUHR]?.timeEpochMillis
            PrayerType.DHUHR -> byType[PrayerType.ASR]?.timeEpochMillis
            PrayerType.ASR -> byType[PrayerType.MAGHRIB]?.timeEpochMillis
            PrayerType.MAGHRIB -> byType[PrayerType.ISHA]?.timeEpochMillis
            PrayerType.ISHA -> if (schedule.nextPrayer == PrayerType.FAJR &&
                schedule.nextPrayerTimeEpochMillis > (byType[PrayerType.ISHA]?.timeEpochMillis ?: 0L)
            ) {
                schedule.nextPrayerTimeEpochMillis
            } else {
                byType[PrayerType.FAJR]?.timeEpochMillis?.plus(86_400_000L)
            }
        }
    }

    /** Default mosque Jama'ah offset in minutes after the prayer start time, or null for solar milestones. */
    fun defaultJamahOffsetMinutes(prayer: PrayerType): Long? = when (prayer) {
        PrayerType.FAJR -> 20L
        PrayerType.DHUHR -> 15L
        PrayerType.ASR -> 15L
        PrayerType.MAGHRIB -> 5L
        PrayerType.ISHA -> 15L
        PrayerType.SUNRISE -> null
    }

    /** Computes the estimated Jama'ah time for [prayer], or null if not a congregational prayer. */
    fun jamahTimeEpochMillis(
        prayer: PrayerType,
        startEpochMillis: Long,
    ): Long? = defaultJamahOffsetMinutes(prayer)?.let { offset ->
        startEpochMillis + offset * 60_000L
    }

    /** Short plain-language description of what each prayer period means. */
    fun guidanceNote(prayer: PrayerType): String = when (prayer) {
        PrayerType.FAJR -> "Dawn prayer before sunrise. Its window ends as soon as the sun rises."
        PrayerType.SUNRISE -> "Solar milestone marking the end of Fajr time (no obligatory prayer at sunrise)."
        PrayerType.DHUHR -> "Midday prayer after the sun passes its zenith. Ends when Asr begins."
        PrayerType.ASR -> "Afternoon prayer. Pray before the sun begins to turn pale/set."
        PrayerType.MAGHRIB -> "Evening prayer immediately after sunset. Ends when Isha begins."
        PrayerType.ISHA -> "Night prayer after twilight disappears. Best prayed before midnight."
    }
}
