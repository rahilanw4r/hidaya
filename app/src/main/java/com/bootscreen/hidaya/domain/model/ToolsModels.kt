package com.bootscreen.hidaya.domain.model

import java.time.LocalDate

/** One of the 99 Names of Allah (Asma-ul-Husna). */
data class AsmaUlHusnaEntry(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val meaning: String,
)

/** A collection of authentic Adhkar or Duas (e.g., Morning Adhkar, Daily Duas). */
data class AdhkarCategory(
    val id: String,
    val title: String,
    val items: List<AdhkarItem>,
)

/** A single authentic dhikr or dua with verified Arabic, transliteration, translation, and source. */
data class AdhkarItem(
    val id: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val notes: String,
    val repeatCount: Int,
    val benefit: String,
    val source: String,
)

/** Classical Nisab threshold standard used for Zakat calculation. */
enum class NisabStandard(val label: String, val grams: Double) {
    GOLD_87_48G("Gold (87.48 g)", 87.48),
    SILVER_612_36G("Silver (612.36 g)", 612.36),
}

/** Input financial figures for an annual Zakat calculation. */
data class ZakatInput(
    val cashAndBank: Double = 0.0,
    val goldGrams: Double = 0.0,
    val silverGrams: Double = 0.0,
    val investmentsAndShares: Double = 0.0,
    val businessInventory: Double = 0.0,
    val receivables: Double = 0.0,
    val shortTermLiabilities: Double = 0.0,
    val goldPricePerGram: Double = 85.0,
    val silverPricePerGram: Double = 1.05,
    val nisabStandard: NisabStandard = NisabStandard.SILVER_612_36G,
)

/** Computed breakdown of Zakat eligibility and amount due (2.5%). */
data class ZakatBreakdown(
    val goldValue: Double,
    val silverValue: Double,
    val totalAssets: Double,
    val liabilities: Double,
    val netZakatableWealth: Double,
    val nisabThreshold: Double,
    val isEligible: Boolean,
    val zakatDue: Double,
)

/** A notable date in the Islamic Hijri calendar. */
data class IslamicEvent(
    val month: Int,
    val day: Int,
    val title: String,
    val description: String,
)

/** A single day cell in a Hijri calendar month grid. */
data class HijriCalendarDay(
    val hijriYear: Int,
    val hijriMonth: Int,
    val hijriDay: Int,
    val gregorianDate: LocalDate,
    val isToday: Boolean,
    val events: List<IslamicEvent>,
)

/** A complete Hijri month grid paired with notable Islamic events in that month. */
data class HijriMonthGrid(
    val hijriYear: Int,
    val hijriMonth: Int,
    val monthName: String,
    val firstDayOfWeekOffset: Int,
    val days: List<HijriCalendarDay>,
    val eventsInMonth: List<IslamicEvent>,
)

/** A single day in a 29/30-day Ramadan Sehri & Iftar timetable. */
data class RamadanDayEntry(
    val ramadanDay: Int,
    val hijriYear: Int,
    val gregorianDate: LocalDate,
    val sehriEpochMillis: Long,
    val iftarEpochMillis: Long,
    val isToday: Boolean,
)

/** Chapter of Hisnul Muslim (Fortress of the Muslim). */
data class HisnulChapter(
    val id: Int,
    val titleArabic: String,
    val titleEnglish: String,
    val items: List<HisnulItem>,
)

/** A single verified supplication entry inside Hisnul Muslim. */
data class HisnulItem(
    val id: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val repeatCount: Int,
    val source: String,
)

/** Verified Quran and Sunnah supplications curated for emotional states (Sukoon). */
data class SukoonEmotionGroup(
    val emotionId: String,
    val emotion: String,
    val subtitle: String,
    val duas: List<SukoonDua>,
)

/** A single authentic Sukoon dua entry with spiritual reflection. */
data class SukoonDua(
    val id: String,
    val title: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val source: String,
    val reflection: String,
)

/** A nearby mosque discovered via OpenStreetMap data. */
data class NearbyMosque(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val distanceKm: Double,
    val bearingDegrees: Double,
)
