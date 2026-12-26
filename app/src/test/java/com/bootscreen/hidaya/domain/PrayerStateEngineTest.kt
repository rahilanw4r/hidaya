package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.PrayerType
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerStateEngineTest {

    private val zone: ZoneId = ZoneId.of("Asia/Kolkata")
    private val baseDate: LocalDate = LocalDate.of(2026, 12, 26)

    @Test
    fun `status transitions are mutually consistent across all five daily prayers`() {
        val sampleDay = PrayerTimeProvider.computeScheduleForDate(
            date = baseDate,
            latitude = 25.4358,
            longitude = 81.8463,
            zoneId = zone,
        )
        val dhuhr = sampleDay.entries.first { it.type == PrayerType.DHUHR }
        val asr = sampleDay.entries.first { it.type == PrayerType.ASR }
        val duringDhuhr = dhuhr.timeEpochMillis + 15 * 60_000L

        val dhuhrSchedule = PrayerTimeProvider.computeSchedule(
            latitude = 25.4358,
            longitude = 81.8463,
            zoneId = zone,
            nowEpochMillis = duringDhuhr,
        )

        val statuses = dhuhrSchedule.entries.associate {
            it.type to PrayerStateEngine.statusFor(it, duringDhuhr)
        }
        assertEquals(PrayerPeriodStatus.COMPLETED, statuses[PrayerType.FAJR])
        assertEquals(PrayerPeriodStatus.MILESTONE, statuses[PrayerType.SUNRISE])
        assertEquals(PrayerPeriodStatus.CURRENT, statuses[PrayerType.DHUHR])
        assertEquals(PrayerPeriodStatus.UPCOMING, statuses[PrayerType.ASR])

        val duringAsr = asr.timeEpochMillis + 10 * 60_000L
        val asrSchedule = PrayerTimeProvider.computeSchedule(
            latitude = 25.4358,
            longitude = 81.8463,
            zoneId = zone,
            nowEpochMillis = duringAsr,
        )
        val asrStatuses = asrSchedule.entries.associate {
            it.type to PrayerStateEngine.statusFor(it, duringAsr)
        }
        assertEquals(PrayerPeriodStatus.COMPLETED, asrStatuses[PrayerType.DHUHR])
        assertEquals(PrayerPeriodStatus.CURRENT, asrStatuses[PrayerType.ASR])
        assertEquals(PrayerPeriodStatus.UPCOMING, asrStatuses[PrayerType.MAGHRIB])
    }

    @Test
    fun `end times and default jamah offsets are valid`() {
        val schedule = PrayerTimeProvider.computeScheduleForDate(
            date = baseDate,
            latitude = 25.4358,
            longitude = 81.8463,
            zoneId = zone,
        )
        val fajr = schedule.entries.first { it.type == PrayerType.FAJR }
        val sunrise = schedule.entries.first { it.type == PrayerType.SUNRISE }
        val fajrEnd = PrayerStateEngine.endTimeEpochMillis(PrayerType.FAJR, schedule)
        assertEquals(sunrise.timeEpochMillis, fajrEnd)

        val ishaEnd = PrayerStateEngine.endTimeEpochMillis(PrayerType.ISHA, schedule)
        assertNotNull(ishaEnd)
        assertTrue(ishaEnd!! > schedule.entries.first { it.type == PrayerType.ISHA }.timeEpochMillis)

        assertNull(PrayerStateEngine.jamahTimeEpochMillis(PrayerType.SUNRISE, sunrise.timeEpochMillis))
        assertEquals(
            fajr.timeEpochMillis + 20 * 60_000L,
            PrayerStateEngine.jamahTimeEpochMillis(PrayerType.FAJR, fajr.timeEpochMillis),
        )
    }
}
