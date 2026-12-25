package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.HijriCalendarDay
import com.bootscreen.hidaya.domain.model.HijriMonthGrid
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.IslamicEvent
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.RamadanDayEntry
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * Pure Kotlin/JVM Hijri calendar, notable Islamic events, and Ramadan Sehri/Iftar timetable builder
 * backed by `java.time.chrono.HijrahDate` (Umm al-Qura) and [PrayerTimeProvider].
 */
object IslamicCalendarProvider {

    val ISLAMIC_EVENTS: List<IslamicEvent> = listOf(
        IslamicEvent(1, 1, "Islamic New Year", "1 Muharram — Start of the Hijri year."),
        IslamicEvent(1, 10, "Day of Ashura", "10 Muharram — Recommended day of fasting."),
        IslamicEvent(3, 12, "Rabi al-Awwal 12", "Remembering the birth and seerah of the Prophet."),
        IslamicEvent(7, 27, "Isra and Mi'raj", "27 Rajab — Night Journey and Ascension commemoration."),
        IslamicEvent(8, 15, "Mid-Sha'ban", "15 Sha'ban — Preparation ahead of Ramadan."),
        IslamicEvent(9, 1, "First of Ramadan", "1 Ramadan — Beginning of the blessed month of fasting."),
        IslamicEvent(9, 27, "27th Night of Ramadan", "Odd nights of the last ten days — seek Laylat al-Qadr."),
        IslamicEvent(10, 1, "Eid al-Fitr", "1 Shawwal — Festival of breaking the fast."),
        IslamicEvent(12, 9, "Day of Arafah", "9 Dhu al-Hijjah — Standing at Arafah & fasting for non-pilgrims."),
        IslamicEvent(12, 10, "Eid al-Adha", "10 Dhu al-Hijjah — Festival of sacrifice."),
        IslamicEvent(12, 11, "Days of Tashriq", "11-13 Dhu al-Hijjah — Days of dhikr following Eid al-Adha."),
    )

    fun monthName(hijriMonth: Int): String =
        PrayerTimeProvider.HIJRI_MONTHS[(hijriMonth - 1).coerceIn(0, PrayerTimeProvider.HIJRI_MONTHS.lastIndex)]

    fun currentHijriYearMonth(
        today: LocalDate = LocalDate.now(),
        adjustmentDays: Int = 0,
    ): Pair<Int, Int> {
        val hijri = HijrahDate.from(today.plusDays(adjustmentDays.coerceIn(-2, 2).toLong()))
        return hijri.get(ChronoField.YEAR) to hijri.get(ChronoField.MONTH_OF_YEAR)
    }

    fun stepHijriMonth(hijriYear: Int, hijriMonth: Int, deltaMonths: Int): Pair<Int, Int> {
        var year = hijriYear
        var month = hijriMonth + deltaMonths
        while (month > 12) {
            month -= 12
            year += 1
        }
        while (month < 1) {
            month += 12
            year -= 1
        }
        return year to month
    }

    fun buildHijriMonth(
        hijriYear: Int,
        hijriMonth: Int,
        today: LocalDate = LocalDate.now(),
        adjustmentDays: Int = 0,
    ): HijriMonthGrid {
        val shift = adjustmentDays.coerceIn(-2, 2).toLong()
        val firstHijri = HijrahDate.of(hijriYear, hijriMonth, 1)
        val firstGregorian = LocalDate.from(firstHijri).minusDays(shift)
        val firstDayOffset = firstGregorian.dayOfWeek.value % 7 // Sunday = 0 .. Saturday = 6
        val length = firstHijri.lengthOfMonth()

        val days = (1..length).map { day ->
            val hijriDate = HijrahDate.of(hijriYear, hijriMonth, day)
            val gregorian = LocalDate.from(hijriDate).minusDays(shift)
            HijriCalendarDay(
                hijriYear = hijriYear,
                hijriMonth = hijriMonth,
                hijriDay = day,
                gregorianDate = gregorian,
                isToday = gregorian == today,
                events = ISLAMIC_EVENTS.filter { it.month == hijriMonth && it.day == day },
            )
        }

        return HijriMonthGrid(
            hijriYear = hijriYear,
            hijriMonth = hijriMonth,
            monthName = monthName(hijriMonth),
            firstDayOfWeekOffset = firstDayOffset,
            days = days,
            eventsInMonth = ISLAMIC_EVENTS.filter { it.month == hijriMonth },
        )
    }

    /**
     * Returns the current Hijri year if Ramadan has not finished yet (month <= 9),
     * or next Hijri year once Shawwal..Dhu al-Hijjah begins.
     */
    fun targetRamadanHijriYear(today: LocalDate = LocalDate.now()): Int {
        val (year, month) = currentHijriYearMonth(today)
        return if (month <= 9) year else year + 1
    }

    fun buildRamadanTimetable(
        hijriYear: Int,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId = ZoneId.systemDefault(),
        method: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatitudeRule: HighLatitudePreference = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
        adjustments: PrayerManualAdjustments = PrayerManualAdjustments(),
        today: LocalDate = LocalDate.now(),
    ): List<RamadanDayEntry> {
        val firstOfRamadan = HijrahDate.of(hijriYear, 9, 1)
        val length = firstOfRamadan.lengthOfMonth()
        return (1..length).map { day ->
            val gregorian = LocalDate.from(HijrahDate.of(hijriYear, 9, day))
            val schedule = PrayerTimeProvider.computeScheduleForDate(
                date = gregorian,
                latitude = latitude,
                longitude = longitude,
                zoneId = zoneId,
                method = method,
                madhab = madhab,
                highLatitudeRule = highLatitudeRule,
                adjustments = adjustments,
            )
            val fajr = schedule.entries.first { it.type == PrayerType.FAJR }.timeEpochMillis
            val maghrib = schedule.entries.first { it.type == PrayerType.MAGHRIB }.timeEpochMillis
            RamadanDayEntry(
                ramadanDay = day,
                hijriYear = hijriYear,
                gregorianDate = gregorian,
                sehriEpochMillis = fajr,
                iftarEpochMillis = maghrib,
                isToday = gregorian == today,
            )
        }
    }
}
