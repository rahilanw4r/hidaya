package com.rahil.islamic.domain.repository

import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.HighLatitudePreference
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

/**
 * Persisted user preferences for appearance, prayer calculation, location, and reminders.
 */
data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val prayerMethod: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val highLatitudePreference: HighLatitudePreference = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
    val useDeviceLocation: Boolean = true,
    val manualCityId: String = PresetCities.DEFAULT.id,
    val prayerNotificationsEnabled: Boolean = false,
)

/**
 * Repository managing persistent application settings.
 */
interface AppPreferencesRepository {
    /** Emits current [AppPreferences] whenever any setting changes. */
    val preferences: Flow<AppPreferences>

    /** Updates the preferred theme mode. */
    suspend fun setThemeMode(mode: ThemeMode)

    /** Updates the Adhan calculation method. */
    suspend fun setPrayerMethod(method: PrayerCalculationMethod)

    /** Updates the Asr madhab. */
    suspend fun setAsrMadhab(madhab: AsrMadhab)

    /** Updates the high-latitude adjustment rule. */
    suspend fun setHighLatitudePreference(rule: HighLatitudePreference)

    /** Sets whether automatic GPS location is used instead of a manual city preset. */
    suspend fun setUseDeviceLocation(enabled: Boolean)

    /** Sets the selected manual city identifier from [PresetCities]. */
    suspend fun setManualCityId(cityId: String)

    /** Enables or disables prayer time notification reminders. */
    suspend fun setPrayerNotificationsEnabled(enabled: Boolean)
}
