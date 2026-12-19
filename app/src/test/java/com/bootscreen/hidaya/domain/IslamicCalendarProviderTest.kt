package com.bootscreen.hidaya.domain

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IslamicCalendarProviderTest {

    @Test
    fun buildHijriMonth1446RamadanHas30Or29DaysAndFirstRamadanEvent() {
        val grid = IslamicCalendarProvider.buildHijriMonth(
            hijriYear = 1446,
            hijriMonth = 9,
            today = LocalDate.of(2025, 3, 5),
        )
        assertEquals("Ramadan", grid.monthName)
        assertTrue(grid.days.size in 29..30)
        assertTrue(grid.days.first().events.any { it.title == "First of Ramadan" })
        assertTrue(grid.firstDayOfWeekOffset in 0..6)
    }

    @Test
    fun stepHijriMonthWrapsAcrossYearBoundary() {
        assertEquals(1447 to 1, IslamicCalendarProvider.stepHijriMonth(1446, 12, 1))
        assertEquals(1445 to 12, IslamicCalendarProvider.stepHijriMonth(1446, 1, -1))
    }

    @Test
    fun buildRamadanTimetableProducesValidSehriBeforeIftarForEveryDay() {
        val entries = IslamicCalendarProvider.buildRamadanTimetable(
            hijriYear = 1446,
            latitude = 21.4225,
            longitude = 39.8262,
            zoneId = ZoneOffset.ofHours(3),
            today = LocalDate.of(2025, 3, 1),
        )
        assertTrue(entries.size in 29..30)
        assertTrue(entries.first().isToday)
        entries.forEach { day ->
            assertTrue("Sehri must precede Iftar on day ${day.ramadanDay}", day.sehriEpochMillis < day.iftarEpochMillis)
        }
    }
}
