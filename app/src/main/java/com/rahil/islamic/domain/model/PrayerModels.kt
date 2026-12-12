package com.rahil.islamic.domain.model

/**
 * Daily prayer slots displayed on the Home schedule.
 */
enum class PrayerType(val displayName: String, val isFard: Boolean) {
    FAJR("Fajr", true),
    SUNRISE("Sunrise", false),
    DHUHR("Dhuhr", true),
    ASR("Asr", true),
    MAGHRIB("Maghrib", true),
    ISHA("Isha", true),
}

/**
 * Supported Adhan calculation methods.
 */
enum class PrayerCalculationMethod(val label: String) {
    MUSLIM_WORLD_LEAGUE("Muslim World League"),
    KARACHI("University of Islamic Sciences, Karachi"),
    UMM_AL_QURA("Umm al-Qura University, Makkah"),
    NORTH_AMERICA("ISNA (North America)"),
    EGYPTIAN("Egyptian General Authority"),
    DUBAI("Dubai"),
    MOON_SIGHTING_COMMITTEE("Moonsighting Committee"),
    SINGAPORE("MUIS (Singapore)"),
    TURKEY("Diyanet (Turkey)"),
    KUWAIT("Kuwait"),
    QATAR("Qatar"),
}

/**
 * Juristic school used to compute Asr shadow length.
 */
enum class AsrMadhab(val label: String) {
    SHAFI("Standard (Shafi'i, Maliki, Hanbali)"),
    HANAFI("Hanafi"),
}

/**
 * High-latitude adjustment rule for Fajr and Isha.
 */
enum class HighLatitudePreference(val label: String) {
    MIDDLE_OF_THE_NIGHT("Middle of the night"),
    SEVENTH_OF_THE_NIGHT("One-seventh of the night"),
    TWILIGHT_ANGLE("Twilight angle"),
}

/**
 * App appearance mode preference.
 */
enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System"),
}

/**
 * Supported UI localisation options.
 */
enum class AppLanguage(val label: String, val languageTag: String?) {
    SYSTEM("System", null),
    ENGLISH("English", "en"),
    ARABIC("العربية", "ar"),
    URDU("اردو", "ur"),
    TURKISH("Türkçe", "tr"),
    INDONESIAN("Bahasa Indonesia", "id"),
    PERSIAN("فارسی", "fa"),
}

/**
 * Streaming and offline audio quality preference.
 */
enum class AudioQuality(val label: String) {
    STANDARD("Standard (64 kbps)"),
    HIGH("High (128 kbps)"),
}

/**
 * Notification sound and vibration mode for prayer alerts.
 */
enum class AdhanAlertMode(val label: String) {
    SOUND("Sound"),
    VIBRATE("Vibrate"),
    SILENT("Silent"),
}

/**
 * Per-prayer manual minute offsets in `[-30, +30]` minutes.
 */
data class PrayerManualAdjustments(
    val fajrMinutes: Int = 0,
    val sunriseMinutes: Int = 0,
    val dhuhrMinutes: Int = 0,
    val asrMinutes: Int = 0,
    val maghribMinutes: Int = 0,
    val ishaMinutes: Int = 0,
) {
    val hasAnyOffset: Boolean
        get() = fajrMinutes != 0 || sunriseMinutes != 0 || dhuhrMinutes != 0 ||
            asrMinutes != 0 || maghribMinutes != 0 || ishaMinutes != 0
}

/**
 * Single prayer or solar event entry for the daily timetable.
 */
data class PrayerTimeEntry(
    val type: PrayerType,
    val timeEpochMillis: Long,
    val isCurrent: Boolean,
    val isNext: Boolean,
)

/**
 * Complete prayer schedule for a day, including tomorrow's Fajr fallback after Isha.
 */
data class DailyPrayerSchedule(
    val entries: List<PrayerTimeEntry>,
    val currentPrayer: PrayerType?,
    val nextPrayer: PrayerType,
    val nextPrayerTimeEpochMillis: Long,
    val gregorianDateLabel: String,
    val hijriDateLabel: String,
)

/**
 * Built-in city preset for instant offline calculations or manual city mode.
 */
data class PresetCity(
    val id: String,
    val name: String,
    val country: String,
    val latitude: Double,
    val longitude: Double,
    val timeZoneId: String,
) {
    val displayLabel: String get() = "$name, $country"
}

/** Curated world cities for manual location selection without requiring GPS. */
object PresetCities {
    val ALL: List<PresetCity> = listOf(
        PresetCity("makkah", "Makkah", "Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
        PresetCity("madinah", "Madinah", "Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh"),
        PresetCity("mumbai", "Mumbai", "India", 19.0760, 72.8777, "Asia/Kolkata"),
        PresetCity("delhi", "New Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata"),
        PresetCity("london", "London", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
        PresetCity("new_york", "New York", "United States", 40.7128, -74.0060, "America/New_York"),
        PresetCity("dubai", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai"),
        PresetCity("istanbul", "Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
        PresetCity("cairo", "Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        PresetCity("jakarta", "Jakarta", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
        PresetCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        PresetCity("toronto", "Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
    )

    val DEFAULT: PresetCity = ALL.first()
}
