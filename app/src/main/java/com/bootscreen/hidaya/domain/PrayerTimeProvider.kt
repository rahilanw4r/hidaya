package com.bootscreen.hidaya.domain

import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.Prayer
import com.batoulapps.adhan2.PrayerAdjustments
import com.batoulapps.adhan2.PrayerTimes
import com.batoulapps.adhan2.data.DateComponents
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerTimeEntry
import com.bootscreen.hidaya.domain.model.PrayerType
import java.time.Instant as JavaInstant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoField
import java.util.Locale
import kotlinx.datetime.Instant as KotlinxInstant

/**
 * Pure Kotlin/JVM prayer schedule calculator powered by `batoulapps/adhan2`.
 */
object PrayerTimeProvider {

    val HIJRI_MONTHS = arrayOf(
        "Muharram",
        "Safar",
        "Rabi al-Awwal",
        "Rabi al-Thani",
        "Jumada al-Ula",
        "Jumada al-Akhirah",
        "Rajab",
        "Sha'ban",
        "Ramadan",
        "Shawwal",
        "Dhu al-Qi'dah",
        "Dhu al-Hijjah",
    )

    private val GREGORIAN_FORMATTER = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH)

    /**
     * Computes prayer times for a specific [date] at ([latitude], [longitude]),
     * useful for multi-day timetables such as the Ramadan Sehri/Iftar schedule.
     */
    fun computeScheduleForDate(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId = ZoneId.systemDefault(),
        method: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatitudeRule: HighLatitudePreference = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
        adjustments: PrayerManualAdjustments = PrayerManualAdjustments(),
    ): DailyPrayerSchedule {
        val noonMillis = date.atTime(12, 0).atZone(zoneId).toInstant().toEpochMilli()
        return computeSchedule(
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneId,
            nowEpochMillis = noonMillis,
            method = method,
            madhab = madhab,
            highLatitudeRule = highLatitudeRule,
            adjustments = adjustments,
        )
    }

    /**
     * Computes today's prayer schedule for ([latitude], [longitude]) at [nowEpochMillis],
     * falling back to tomorrow's Fajr as the next prayer after Isha.
     */
    fun computeSchedule(
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId = ZoneId.systemDefault(),
        nowEpochMillis: Long = System.currentTimeMillis(),
        method: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
        madhab: AsrMadhab = AsrMadhab.SHAFI,
        highLatitudeRule: HighLatitudePreference = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
        adjustments: PrayerManualAdjustments = PrayerManualAdjustments(),
        hijriAdjustmentDays: Int = 0,
    ): DailyPrayerSchedule {
        val coordinates = Coordinates(latitude, longitude)
        val params = buildParameters(method, madhab, highLatitudeRule, adjustments)
        val today = JavaInstant.ofEpochMilli(nowEpochMillis).atZone(zoneId).toLocalDate()
        val todayPrayers = PrayerTimes(coordinates, today.toDateComponents(), params)
        val nowInstant = KotlinxInstant.fromEpochMilliseconds(nowEpochMillis)

        val currentPrayer = todayPrayers.currentPrayer(nowInstant).toPrayerTypeOrNull()
        val nextToday = todayPrayers.nextPrayer(nowInstant).toPrayerTypeOrNull()

        val (nextPrayer, nextTimeMillis) = if (nextToday != null) {
            val instant = requireNotNull(todayPrayers.timeForPrayer(nextToday.toAdhanPrayer()))
            nextToday to instant.toEpochMilliseconds()
        } else {
            val tomorrow = today.plusDays(1)
            val tomorrowPrayers = PrayerTimes(coordinates, tomorrow.toDateComponents(), params)
            PrayerType.FAJR to tomorrowPrayers.fajr.toEpochMilliseconds()
        }

        val entries = listOf(
            PrayerType.FAJR to todayPrayers.fajr.toEpochMilliseconds(),
            PrayerType.SUNRISE to todayPrayers.sunrise.toEpochMilliseconds(),
            PrayerType.DHUHR to todayPrayers.dhuhr.toEpochMilliseconds(),
            PrayerType.ASR to todayPrayers.asr.toEpochMilliseconds(),
            PrayerType.MAGHRIB to todayPrayers.maghrib.toEpochMilliseconds(),
            PrayerType.ISHA to todayPrayers.isha.toEpochMilliseconds(),
        ).map { (type, timeMillis) ->
            PrayerTimeEntry(
                type = type,
                timeEpochMillis = timeMillis,
                isCurrent = type == currentPrayer,
                isNext = nextToday != null && type == nextPrayer,
            )
        }

        val totalMaghribOffsetMinutes =
            params.prayerAdjustments.maghrib + params.methodAdjustments.maghrib
        val sunsetEpochMillis =
            todayPrayers.maghrib.toEpochMilliseconds() - (totalMaghribOffsetMinutes * 60_000L)

        return DailyPrayerSchedule(
            entries = entries,
            sunsetEpochMillis = sunsetEpochMillis,
            currentPrayer = currentPrayer,
            nextPrayer = nextPrayer,
            nextPrayerTimeEpochMillis = nextTimeMillis,
            gregorianDateLabel = formatGregorianDate(today),
            hijriDateLabel = formatHijriDate(today, hijriAdjustmentDays),
        )
    }

    /** Formats a duration in milliseconds as `HH:MM:SS` or `MM:SS` for countdown display. */
    fun formatCountdown(remainingMillis: Long): String {
        val totalSeconds = (remainingMillis / 1000L).coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }

    /** Formats a [LocalDate] into the Islamic Hijri calendar string (Umm al-Qura) with optional moon-sighting offset. */
    fun formatHijriDate(date: LocalDate, adjustmentDays: Int = 0): String {
        val hijri = HijrahDate.from(date.plusDays(adjustmentDays.coerceIn(-2, 2).toLong()))
        val day = hijri.get(ChronoField.DAY_OF_MONTH)
        val monthIndex = (hijri.get(ChronoField.MONTH_OF_YEAR) - 1).coerceIn(0, HIJRI_MONTHS.lastIndex)
        val year = hijri.get(ChronoField.YEAR)
        return "$day ${HIJRI_MONTHS[monthIndex]} $year AH"
    }

    /** Formats a [LocalDate] into a readable Gregorian date label. */
    fun formatGregorianDate(date: LocalDate): String = GREGORIAN_FORMATTER.format(date)

    private fun buildParameters(
        method: PrayerCalculationMethod,
        madhab: AsrMadhab,
        highLatitudeRule: HighLatitudePreference,
        adjustments: PrayerManualAdjustments,
    ): CalculationParameters {
        val base = method.toAdhanMethod().parameters
        return base.copy(
            madhab = madhab.toAdhanMadhab(),
            highLatitudeRule = highLatitudeRule.toAdhanRule(),
            prayerAdjustments = PrayerAdjustments(
                fajr = adjustments.fajrMinutes,
                sunrise = adjustments.sunriseMinutes,
                dhuhr = adjustments.dhuhrMinutes,
                asr = adjustments.asrMinutes,
                maghrib = adjustments.maghribMinutes,
                isha = adjustments.ishaMinutes,
            ),
        )
    }

    private fun LocalDate.toDateComponents(): DateComponents =
        DateComponents(year = year, month = monthValue, day = dayOfMonth)

    private fun PrayerCalculationMethod.toAdhanMethod(): CalculationMethod = when (this) {
        PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE -> CalculationMethod.MUSLIM_WORLD_LEAGUE
        PrayerCalculationMethod.KARACHI -> CalculationMethod.KARACHI
        PrayerCalculationMethod.UMM_AL_QURA -> CalculationMethod.UMM_AL_QURA
        PrayerCalculationMethod.NORTH_AMERICA -> CalculationMethod.NORTH_AMERICA
        PrayerCalculationMethod.EGYPTIAN -> CalculationMethod.EGYPTIAN
        PrayerCalculationMethod.DUBAI -> CalculationMethod.DUBAI
        PrayerCalculationMethod.MOON_SIGHTING_COMMITTEE -> CalculationMethod.MOON_SIGHTING_COMMITTEE
        PrayerCalculationMethod.SINGAPORE -> CalculationMethod.SINGAPORE
        PrayerCalculationMethod.TURKEY -> CalculationMethod.TURKEY
        PrayerCalculationMethod.KUWAIT -> CalculationMethod.KUWAIT
        PrayerCalculationMethod.QATAR -> CalculationMethod.QATAR
    }

    private fun AsrMadhab.toAdhanMadhab(): Madhab = when (this) {
        AsrMadhab.SHAFI -> Madhab.SHAFI
        AsrMadhab.HANAFI -> Madhab.HANAFI
    }

    private fun HighLatitudePreference.toAdhanRule(): HighLatitudeRule = when (this) {
        HighLatitudePreference.MIDDLE_OF_THE_NIGHT -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
        HighLatitudePreference.SEVENTH_OF_THE_NIGHT -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
        HighLatitudePreference.TWILIGHT_ANGLE -> HighLatitudeRule.TWILIGHT_ANGLE
    }

    private fun Prayer.toPrayerTypeOrNull(): PrayerType? = when (this) {
        Prayer.FAJR -> PrayerType.FAJR
        Prayer.SUNRISE -> PrayerType.SUNRISE
        Prayer.DHUHR -> PrayerType.DHUHR
        Prayer.ASR -> PrayerType.ASR
        Prayer.MAGHRIB -> PrayerType.MAGHRIB
        Prayer.ISHA -> PrayerType.ISHA
        Prayer.NONE -> null
    }

    private fun PrayerType.toAdhanPrayer(): Prayer = when (this) {
        PrayerType.FAJR -> Prayer.FAJR
        PrayerType.SUNRISE -> Prayer.SUNRISE
        PrayerType.DHUHR -> Prayer.DHUHR
        PrayerType.ASR -> Prayer.ASR
        PrayerType.MAGHRIB -> Prayer.MAGHRIB
        PrayerType.ISHA -> Prayer.ISHA
    }
}
