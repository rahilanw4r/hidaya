package com.bootscreen.hidaya.domain

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Calculated windows for Tahajjud / Qiyam-ul-Layl between tonight's Maghrib/Isha and next Fajr. */
data class NightPrayerWindow(
    val maghribEpochMillis: Long,
    val ishaEpochMillis: Long,
    val nextFajrEpochMillis: Long,
    val lastThirdStartEpochMillis: Long,
    val midpointEpochMillis: Long,
    val totalNightMinutes: Long,
    val remainingToFajrMillis: Long,
    val isCurrentlyLastThird: Boolean,
    val isCurrentlyNight: Boolean,
)

/** Pure Kotlin calculator for Tahajjud and last-third-of-the-night windows. */
object NightPrayerCalculator {

    /**
     * Computes the Islamic night window from [maghribEpochMillis] to [nextFajrEpochMillis].
     *
     * By established prophetic timing, the Islamic night spans Maghrib → Fajr, and the
     * **last third of the night** begins two-thirds of the way from Maghrib to next Fajr.
     */
    fun computeWindow(
        maghribEpochMillis: Long,
        ishaEpochMillis: Long,
        nextFajrEpochMillis: Long,
        nowEpochMillis: Long = System.currentTimeMillis(),
    ): NightPrayerWindow {
        val safeFajr = if (nextFajrEpochMillis > maghribEpochMillis) {
            nextFajrEpochMillis
        } else {
            maghribEpochMillis + 10L * 60L * 60L * 1000L
        }
        val duration = (safeFajr - maghribEpochMillis).coerceAtLeast(1L)
        val midpoint = maghribEpochMillis + duration / 2L
        val lastThirdStart = maghribEpochMillis + (duration * 2L) / 3L
        val isNight = nowEpochMillis in maghribEpochMillis until safeFajr
        val isLastThird = nowEpochMillis in lastThirdStart until safeFajr
        val remaining = (safeFajr - nowEpochMillis).coerceAtLeast(0L)

        return NightPrayerWindow(
            maghribEpochMillis = maghribEpochMillis,
            ishaEpochMillis = ishaEpochMillis,
            nextFajrEpochMillis = safeFajr,
            lastThirdStartEpochMillis = lastThirdStart,
            midpointEpochMillis = midpoint,
            totalNightMinutes = duration / 60_000L,
            remainingToFajrMillis = remaining,
            isCurrentlyLastThird = isLastThird,
            isCurrentlyNight = isNight,
        )
    }

    fun formatTime(
        epochMillis: Long,
        zoneId: ZoneId,
        use24HourClock: Boolean,
    ): String {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        return DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
            .withZone(zoneId)
            .format(Instant.ofEpochMilli(epochMillis))
    }

    fun formatDuration(millis: Long): String {
        val totalMinutes = (millis / 60_000L).coerceAtLeast(0L)
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0) "${hours}h ${minutes}m" else "${minutes}m"
    }
}
