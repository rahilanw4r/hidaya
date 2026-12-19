package com.bootscreen.hidaya.domain.model

/**
 * Verified Qur'an verse rendered on Home Screen's Daily Ayah card, widget, and reminders.
 */
data class DailyAyah(
    val ayahKey: String,
    val surahId: Int,
    val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val textArabic: String,
    val translationEnglish: String,
    val localizedTranslation: String? = null,
    val localizedTranslationSource: String? = null,
    val transliteration: String? = null,
    val themeLabel: String? = null,
    val isBookmarked: Boolean = false,
)

/**
 * User-configurable settings for randomized daily Qur'anic verse reminders.
 */
data class QuranReminderSettings(
    val enabled: Boolean = false,
    val remindersPerDay: Int = 2,
    val startMinuteOfDay: Int = 8 * 60,
    val endMinuteOfDay: Int = 21 * 60,
    val quietStartMinuteOfDay: Int = 22 * 60,
    val quietEndMinuteOfDay: Int = 6 * 60,
    val selectedDays: Set<Int> = setOf(1, 2, 3, 4, 5, 6, 7),
    val translationPackId: String = PACK_ACTIVE,
    val showDailyAyahTransliteration: Boolean = false,
) {
    companion object {
        const val PACK_ACTIVE = "active"
        const val MIN_REMINDERS_PER_DAY = 1
        const val MAX_REMINDERS_PER_DAY = 5
    }
}
