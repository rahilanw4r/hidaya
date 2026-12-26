package com.bootscreen.hidaya.domain.model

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
enum class AppLanguage(
    val label: String,
    val languageTag: String?,
    val isRtl: Boolean = false,
) {
    SYSTEM("System", null, false),
    ENGLISH("English", "en", false),
    ARABIC("العربية", "ar", true),
    BANGLA("বাংলা", "bn", false),
    URDU("اردو", "ur", true),
    TURKISH("Türkçe", "tr", false),
    INDONESIAN("Bahasa Indonesia", "id", false),
    PERSIAN("فارسی", "fa", true),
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
    SOUND("Adhan"),
    ALARM("Alarm"),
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
    val sunsetEpochMillis: Long = 0L,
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
        // Sacred cities & Middle East
        PresetCity("makkah", "Makkah", "Saudi Arabia", 21.4225, 39.8262, "Asia/Riyadh"),
        PresetCity("madinah", "Madinah", "Saudi Arabia", 24.4672, 39.6111, "Asia/Riyadh"),
        PresetCity("riyadh", "Riyadh", "Saudi Arabia", 24.7136, 46.6753, "Asia/Riyadh"),
        PresetCity("jeddah", "Jeddah", "Saudi Arabia", 21.4858, 39.1925, "Asia/Riyadh"),
        PresetCity("dubai", "Dubai", "UAE", 25.2048, 55.2708, "Asia/Dubai"),
        PresetCity("abu_dhabi", "Abu Dhabi", "UAE", 24.4539, 54.3773, "Asia/Dubai"),
        PresetCity("doha", "Doha", "Qatar", 25.2854, 51.5310, "Asia/Qatar"),
        PresetCity("kuwait_city", "Kuwait City", "Kuwait", 29.3759, 47.9774, "Asia/Kuwait"),
        PresetCity("muscat", "Muscat", "Oman", 23.5880, 58.3829, "Asia/Muscat"),
        PresetCity("manama", "Manama", "Bahrain", 26.2285, 50.5860, "Asia/Bahrain"),
        PresetCity("amman", "Amman", "Jordan", 31.9454, 35.9284, "Asia/Amman"),
        PresetCity("jerusalem", "Al-Quds (Jerusalem)", "Palestine", 31.7683, 35.2137, "Asia/Jerusalem"),
        PresetCity("baghdad", "Baghdad", "Iraq", 33.3152, 44.3661, "Asia/Baghdad"),
        PresetCity("beirut", "Beirut", "Lebanon", 33.8938, 35.5018, "Asia/Beirut"),
        // Bangladesh & South Asia
        PresetCity("dhaka", "Dhaka", "Bangladesh", 23.8103, 90.4125, "Asia/Dhaka"),
        PresetCity("chattogram", "Chattogram", "Bangladesh", 22.3569, 91.7832, "Asia/Dhaka"),
        PresetCity("sylhet", "Sylhet", "Bangladesh", 24.8949, 91.8687, "Asia/Dhaka"),
        PresetCity("rajshahi", "Rajshahi", "Bangladesh", 24.3745, 88.6042, "Asia/Dhaka"),
        PresetCity("khulna", "Khulna", "Bangladesh", 22.8456, 89.5403, "Asia/Dhaka"),
        PresetCity("mumbai", "Mumbai", "India", 19.0760, 72.8777, "Asia/Kolkata"),
        PresetCity("delhi", "New Delhi", "India", 28.6139, 77.2090, "Asia/Kolkata"),
        PresetCity("hyderabad", "Hyderabad", "India", 17.3850, 78.4867, "Asia/Kolkata"),
        PresetCity("lucknow", "Lucknow", "India", 26.8467, 80.9462, "Asia/Kolkata"),
        PresetCity("kolkata", "Kolkata", "India", 22.5726, 88.3639, "Asia/Kolkata"),
        PresetCity("bengaluru", "Bengaluru", "India", 12.9716, 77.5946, "Asia/Kolkata"),
        PresetCity("chennai", "Chennai", "India", 13.0827, 80.2707, "Asia/Kolkata"),
        PresetCity("srinagar", "Srinagar", "India", 34.0837, 74.7973, "Asia/Kolkata"),
        PresetCity("karachi", "Karachi", "Pakistan", 24.8607, 67.0011, "Asia/Karachi"),
        PresetCity("lahore", "Lahore", "Pakistan", 31.5204, 74.3587, "Asia/Karachi"),
        PresetCity("islamabad", "Islamabad", "Pakistan", 33.6844, 73.0479, "Asia/Karachi"),
        PresetCity("peshawar", "Peshawar", "Pakistan", 34.0151, 71.5249, "Asia/Karachi"),
        // Southeast Asia
        PresetCity("jakarta", "Jakarta", "Indonesia", -6.2088, 106.8456, "Asia/Jakarta"),
        PresetCity("surabaya", "Surabaya", "Indonesia", -7.2575, 112.7521, "Asia/Jakarta"),
        PresetCity("bandung", "Bandung", "Indonesia", -6.9175, 107.6191, "Asia/Jakarta"),
        PresetCity("medan", "Medan", "Indonesia", 3.5952, 98.6722, "Asia/Jakarta"),
        PresetCity("kuala_lumpur", "Kuala Lumpur", "Malaysia", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
        PresetCity("singapore", "Singapore", "Singapore", 1.3521, 103.8198, "Asia/Singapore"),
        PresetCity("brunei", "Bandar Seri Begawan", "Brunei", 4.9031, 114.9398, "Asia/Brunei"),
        // Turkey, Iran & Central Asia
        PresetCity("istanbul", "Istanbul", "Turkey", 41.0082, 28.9784, "Europe/Istanbul"),
        PresetCity("ankara", "Ankara", "Turkey", 39.9334, 32.8597, "Europe/Istanbul"),
        PresetCity("izmir", "Izmir", "Turkey", 38.4237, 27.1428, "Europe/Istanbul"),
        PresetCity("tehran", "Tehran", "Iran", 35.6892, 51.3890, "Asia/Tehran"),
        PresetCity("mashhad", "Mashhad", "Iran", 36.2605, 59.6168, "Asia/Tehran"),
        PresetCity("tashkent", "Tashkent", "Uzbekistan", 41.2995, 69.2401, "Asia/Tashkent"),
        PresetCity("baku", "Baku", "Azerbaijan", 40.4093, 49.8671, "Asia/Baku"),
        // North & Sub-Saharan Africa
        PresetCity("cairo", "Cairo", "Egypt", 30.0444, 31.2357, "Africa/Cairo"),
        PresetCity("alexandria", "Alexandria", "Egypt", 31.2001, 29.9187, "Africa/Cairo"),
        PresetCity("casablanca", "Casablanca", "Morocco", 33.5731, -7.5898, "Africa/Casablanca"),
        PresetCity("rabat", "Rabat", "Morocco", 34.0209, -6.8416, "Africa/Casablanca"),
        PresetCity("algiers", "Algiers", "Algeria", 36.7538, 3.0588, "Africa/Algiers"),
        PresetCity("tunis", "Tunis", "Tunisia", 36.8065, 10.1815, "Africa/Tunis"),
        PresetCity("khartoum", "Khartoum", "Sudan", 15.5007, 32.5599, "Africa/Khartoum"),
        PresetCity("lagos", "Lagos", "Nigeria", 6.5244, 3.3792, "Africa/Lagos"),
        PresetCity("kano", "Kano", "Nigeria", 12.0022, 8.5920, "Africa/Lagos"),
        PresetCity("nairobi", "Nairobi", "Kenya", -1.2921, 36.8219, "Africa/Nairobi"),
        PresetCity("johannesburg", "Johannesburg", "South Africa", -26.2041, 28.0473, "Africa/Johannesburg"),
        // Europe
        PresetCity("london", "London", "United Kingdom", 51.5074, -0.1278, "Europe/London"),
        PresetCity("birmingham", "Birmingham", "United Kingdom", 52.4862, -1.8904, "Europe/London"),
        PresetCity("manchester", "Manchester", "United Kingdom", 53.4808, -2.2426, "Europe/London"),
        PresetCity("paris", "Paris", "France", 48.8566, 2.3522, "Europe/Paris"),
        PresetCity("berlin", "Berlin", "Germany", 52.5200, 13.4050, "Europe/Berlin"),
        PresetCity("frankfurt", "Frankfurt", "Germany", 50.1109, 8.6821, "Europe/Berlin"),
        PresetCity("amsterdam", "Amsterdam", "Netherlands", 52.3676, 4.9041, "Europe/Amsterdam"),
        PresetCity("brussels", "Brussels", "Belgium", 50.8503, 4.3517, "Europe/Brussels"),
        PresetCity("stockholm", "Stockholm", "Sweden", 59.3293, 18.0686, "Europe/Stockholm"),
        PresetCity("oslo", "Oslo", "Norway", 59.9139, 10.7522, "Europe/Oslo"),
        PresetCity("moscow", "Moscow", "Russia", 55.7558, 37.6173, "Europe/Moscow"),
        // Americas & Oceania
        PresetCity("new_york", "New York", "United States", 40.7128, -74.0060, "America/New_York"),
        PresetCity("chicago", "Chicago", "United States", 41.8781, -87.6298, "America/Chicago"),
        PresetCity("houston", "Houston", "United States", 29.7604, -95.3698, "America/Chicago"),
        PresetCity("los_angeles", "Los Angeles", "United States", 34.0522, -118.2437, "America/Los_Angeles"),
        PresetCity("dearborn", "Dearborn", "United States", 42.3223, -83.1763, "America/Detroit"),
        PresetCity("toronto", "Toronto", "Canada", 43.6532, -79.3832, "America/Toronto"),
        PresetCity("montreal", "Montreal", "Canada", 45.5017, -73.5673, "America/Toronto"),
        PresetCity("sydney", "Sydney", "Australia", -33.8688, 151.2093, "Australia/Sydney"),
        PresetCity("melbourne", "Melbourne", "Australia", -37.8136, 144.9631, "Australia/Melbourne"),
    )

    val DEFAULT: PresetCity = ALL.first()

    /** Finds a preset city by [id], falling back to [DEFAULT]. */
    fun findById(id: String): PresetCity = ALL.firstOrNull { it.id == id } ?: DEFAULT

    /** Case-insensitive search across city name, country, and timezone ID. */
    fun search(query: String): List<PresetCity> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return ALL
        return ALL.filter { city ->
            city.name.contains(trimmed, ignoreCase = true) ||
                city.country.contains(trimmed, ignoreCase = true) ||
                city.timeZoneId.contains(trimmed, ignoreCase = true)
        }
    }

    /**
     * Returns the display label of the closest preset city within [maxDistanceKm]
     * for offline reverse-geocoding fallback, or null if none is nearby.
     */
    fun nearestCityLabel(
        latitude: Double,
        longitude: Double,
        maxDistanceKm: Double = 85.0,
    ): String? {
        var bestCity: PresetCity? = null
        var bestDistance = Double.MAX_VALUE
        for (city in ALL) {
            val km = approximateDistanceKm(latitude, longitude, city.latitude, city.longitude)
            if (km < bestDistance) {
                bestDistance = km
                bestCity = city
            }
        }
        return if (bestCity != null && bestDistance <= maxDistanceKm) {
            bestCity.displayLabel
        } else {
            null
        }
    }

    private fun approximateDistanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = kotlin.math.sin(dLat / 2) * kotlin.math.sin(dLat / 2) +
            kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
            kotlin.math.sin(dLon / 2) * kotlin.math.sin(dLon / 2)
        val c = 2 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt(1 - a))
        return r * c
    }
}
