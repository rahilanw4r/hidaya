package com.bootscreen.hidaya.domain.repository

import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Persisted user preferences for appearance, language, prayer calculation, audio, and reminders.
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val audioQuality: AudioQuality = AudioQuality.HIGH,
    val prayerMethod: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val highLatitudePreference: HighLatitudePreference = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    val prayerAdjustments: PrayerManualAdjustments = PrayerManualAdjustments(),
    val adhanAlertMode: AdhanAlertMode = AdhanAlertMode.SOUND,
    val use24HourClock: Boolean = false,
    val elderFriendlyMode: Boolean = false,
    val quranArabicFontSizeSp: Int = 28,
    val showQuranTranslationByDefault: Boolean = true,
    val useDeviceLocation: Boolean = true,
    val hasPromptedLocationOnLaunch: Boolean = false,
    val manualCityId: String = PresetCities.DEFAULT.id,
    val useCustomCoordinates: Boolean = false,
    val customLatitude: Double? = null,
    val customLongitude: Double? = null,
    val customLocationLabel: String? = null,
    val lastGpsLatitude: Double? = null,
    val lastGpsLongitude: Double? = null,
    val lastGpsAltitudeMeters: Double? = null,
    val lastGpsCityName: String? = null,
    val lastGpsUpdatedEpochMillis: Long? = null,
    val prayerNotificationsEnabled: Boolean = false,
    val enabledPrayerReminders: Set<PrayerType> = PrayerType.entries.filter { it.isFard }.toSet(),
    val surahKahfReminderEnabled: Boolean = false,
    val fiqhPreference: FiqhPreference = FiqhPreference.NOT_SURE,
    val hasCompletedFiqhSetup: Boolean = false,
    val jummahTimeLabel: String = "1:30 PM",
    val hijriAdjustmentDays: Int = 0,
)

/**
 * Repository managing persistent application settings.
 */
interface AppPreferencesRepository {
    /** Emits current [AppPreferences] whenever any setting changes. */
    val preferences: Flow<AppPreferences>

    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setAppLanguage(language: AppLanguage)
    suspend fun setAudioQuality(quality: AudioQuality)
    suspend fun setPrayerMethod(method: PrayerCalculationMethod)
    suspend fun setAsrMadhab(madhab: AsrMadhab)
    suspend fun setHighLatitudePreference(rule: HighLatitudePreference)
    suspend fun setPrayerAdjustments(adjustments: PrayerManualAdjustments)
    suspend fun setAdhanAlertMode(mode: AdhanAlertMode)
    suspend fun setUse24HourClock(enabled: Boolean)
    suspend fun setElderFriendlyMode(enabled: Boolean)
    suspend fun setQuranArabicFontSizeSp(sizeSp: Int)
    suspend fun setShowQuranTranslationByDefault(enabled: Boolean)
    suspend fun setUseDeviceLocation(enabled: Boolean)
    suspend fun setHasPromptedLocationOnLaunch(prompted: Boolean)
    suspend fun setManualCityId(cityId: String)
    suspend fun saveCustomLocation(latitude: Double, longitude: Double, label: String?)
    suspend fun saveLastGpsLocation(
        latitude: Double,
        longitude: Double,
        altitudeMeters: Double?,
        cityName: String?,
        updatedAtMillis: Long = System.currentTimeMillis(),
    )
    suspend fun setPrayerNotificationsEnabled(enabled: Boolean)
    suspend fun setPrayerReminderEnabled(prayer: PrayerType, enabled: Boolean)
    suspend fun setSurahKahfReminderEnabled(enabled: Boolean)
    suspend fun setFiqhPreference(preference: FiqhPreference, markCompleted: Boolean = true)
    suspend fun setJummahTimeLabel(label: String)
    suspend fun setHijriAdjustmentDays(days: Int)
    suspend fun resetAllToDefaults()
}
