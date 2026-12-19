package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimeProviderTest {

    @Test
    fun `schedule returns all six daily times in chronological order`() {
        val zone = ZoneId.of("Asia/Kolkata")
        val earlyAfternoon = ZonedDateTime.of(2026, 12, 8, 13, 30, 0, 0, zone).toInstant().toEpochMilli()

        val schedule = PrayerTimeProvider.computeSchedule(
            latitude = 19.0760,
            longitude = 72.8777,
            zoneId = zone,
            nowEpochMillis = earlyAfternoon,
            method = PrayerCalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
        )

        assertEquals(6, schedule.entries.size)
        val times = schedule.entries.map { it.timeEpochMillis }
        assertTrue(times.zipWithNext().all { (a, b) -> a < b })
        val asrTime = schedule.entries.first { it.type == PrayerType.ASR }.timeEpochMillis
        val maghribTime = schedule.entries.first { it.type == PrayerType.MAGHRIB }.timeEpochMillis
        assertTrue(schedule.sunsetEpochMillis in (asrTime + 1)..maghribTime)
        assertEquals(PrayerType.DHUHR, schedule.currentPrayer)
        assertEquals(PrayerType.ASR, schedule.nextPrayer)
    }

    @Test
    fun `hanafi asr is later than shafi asr`() {
        val zone = ZoneId.of("Asia/Kolkata")
        val morning = ZonedDateTime.of(2026, 12, 8, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        val shafi = PrayerTimeProvider.computeSchedule(
            latitude = 19.0760,
            longitude = 72.8777,
            zoneId = zone,
            nowEpochMillis = morning,
            madhab = AsrMadhab.SHAFI,
        )
        val hanafi = PrayerTimeProvider.computeSchedule(
            latitude = 19.0760,
            longitude = 72.8777,
            zoneId = zone,
            nowEpochMillis = morning,
            madhab = AsrMadhab.HANAFI,
        )

        val shafiAsr = shafi.entries.first { it.type == PrayerType.ASR }.timeEpochMillis
        val hanafiAsr = hanafi.entries.first { it.type == PrayerType.ASR }.timeEpochMillis
        assertTrue(hanafiAsr > shafiAsr)
    }

    @Test
    fun `after isha next prayer wraps to tomorrow fajr`() {
        val zone = ZoneId.of("Asia/Riyadh")
        val lateNight = ZonedDateTime.of(2026, 12, 8, 23, 30, 0, 0, zone).toInstant().toEpochMilli()

        val schedule = PrayerTimeProvider.computeSchedule(
            latitude = 21.4225,
            longitude = 39.8262,
            zoneId = zone,
            nowEpochMillis = lateNight,
            method = PrayerCalculationMethod.UMM_AL_QURA,
        )

        assertEquals(PrayerType.ISHA, schedule.currentPrayer)
        assertEquals(PrayerType.FAJR, schedule.nextPrayer)
        assertTrue(schedule.nextPrayerTimeEpochMillis > lateNight)
    }

    @Test
    fun `countdown and hijri date formatting are deterministic`() {
        assertEquals("01:05:09", PrayerTimeProvider.formatCountdown(3_909_000L))
        val hijri = PrayerTimeProvider.formatHijriDate(LocalDate.of(2026, 12, 8))
        assertTrue(hijri.endsWith("AH"))
    }

    @Test
    fun `manual prayer adjustments shift computed times by exact minutes`() {
        val zone = ZoneId.of("Asia/Kolkata")
        val morning = ZonedDateTime.of(2026, 12, 8, 9, 0, 0, 0, zone).toInstant().toEpochMilli()

        val base = PrayerTimeProvider.computeSchedule(
            latitude = 19.0760,
            longitude = 72.8777,
            zoneId = zone,
            nowEpochMillis = morning,
        )
        val shifted = PrayerTimeProvider.computeSchedule(
            latitude = 19.0760,
            longitude = 72.8777,
            zoneId = zone,
            nowEpochMillis = morning,
            adjustments = PrayerManualAdjustments(fajrMinutes = 5, maghribMinutes = -3),
        )

        val baseFajr = base.entries.first { it.type == PrayerType.FAJR }.timeEpochMillis
        val shiftedFajr = shifted.entries.first { it.type == PrayerType.FAJR }.timeEpochMillis
        val baseMaghrib = base.entries.first { it.type == PrayerType.MAGHRIB }.timeEpochMillis
        val shiftedMaghrib = shifted.entries.first { it.type == PrayerType.MAGHRIB }.timeEpochMillis

        assertEquals(5 * 60_000L, shiftedFajr - baseFajr)
        assertEquals(-3 * 60_000L, shiftedMaghrib - baseMaghrib)
    }
}
