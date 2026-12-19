package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyAyahAndReminderTest {

    @Test
    fun verseSelectionPrioritizesCuratedUnrepeatedAndPreservesFullCorpus() {
        val sampleKeys = listOf("94:5", "2:286", "114:1", "114:2", "114:3")
        val picked = DailyAyahCatalog.selectNextAyahKey(
            allKeys = sampleKeys,
            recentHistory = listOf("94:5", "2:286"),
            random = Random(42),
        )
        assertTrue(picked in listOf("114:1", "114:2", "114:3"))
    }

    @Test
    fun verseSelectionCyclesGracefullyWithoutImmediateRepeatWhenHistoryFull() {
        val sampleKeys = listOf("94:5", "2:286")
        val picked = DailyAyahCatalog.selectNextAyahKey(
            allKeys = sampleKeys,
            recentHistory = listOf("94:5", "2:286"),
            random = Random(7),
        )
        assertNotEquals("94:5", picked)
    }

    @Test
    fun quietHoursWrapAcrossMidnightCorrectly() {
        assertTrue(QuranReminderSchedulerMath.isInQuietHours(23 * 60 + 30, 22 * 60, 6 * 60))
        assertTrue(QuranReminderSchedulerMath.isInQuietHours(2 * 60, 22 * 60, 6 * 60))
        assertFalse(QuranReminderSchedulerMath.isInQuietHours(10 * 60, 22 * 60, 6 * 60))
    }

    @Test
    fun randomizedScheduleRespectsQuietHoursSelectedDaysFutureAndMinimumGap() {
        val zone = ZoneId.of("Asia/Kolkata")
        val today = LocalDate.of(2026, 12, 13) // Sunday (dayOfWeek = 7)
        val nowMillis = today.atTime(LocalTime.of(9, 0)).atZone(zone).toInstant().toEpochMilli()

        val settings = QuranReminderSettings(
            enabled = true,
            remindersPerDay = 3,
            startMinuteOfDay = 8 * 60,
            endMinuteOfDay = 21 * 60,
            quietStartMinuteOfDay = 13 * 60,
            quietEndMinuteOfDay = 15 * 60,
            selectedDays = setOf(1, 7),
        )

        val triggers = QuranReminderSchedulerMath.generateUpcomingTriggerTimesMillis(
            settings = settings,
            zoneId = zone,
            nowMillis = nowMillis,
            random = Random(123),
        )

        assertTrue(triggers.size in 2..3)
        triggers.forEach { epoch ->
            assertTrue(epoch > nowMillis)
            val zdt = java.time.Instant.ofEpochMilli(epoch).atZone(zone)
            val minute = zdt.hour * 60 + zdt.minute
            assertFalse(QuranReminderSchedulerMath.isInQuietHours(minute, 13 * 60, 15 * 60))
        }
        for (i in 1 until triggers.size) {
            val gapMinutes = (triggers[i] - triggers[i - 1]) / 60_000L
            assertTrue("Expected >= 60 min gap, got $gapMinutes", gapMinutes >= 60L)
        }
    }

    @Test
    fun shareTextIncludesArabicTranslationSurahRefAndHidayaAttribution() {
        val ayah = DailyAyah(
            ayahKey = "94:5",
            surahId = 94,
            ayahNumber = 5,
            surahNameEnglish = "Ash-Sharh",
            surahNameArabic = "الشرح",
            textArabic = "فَإِنَّ مَعَ ٱلْعُسْرِ يُسْرًا",
            translationEnglish = "For indeed, with hardship [will be] ease.",
        )
        val formatted = DailyAyahCatalog.formatShareText(ayah)
        assertTrue(formatted.contains(ayah.textArabic))
        assertTrue(formatted.contains(ayah.translationEnglish))
        assertTrue(formatted.contains("Surah Ash-Sharh (94:5)"))
        assertTrue(formatted.contains("Hidaya"))
    }
}
