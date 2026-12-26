package com.bootscreen.hidaya.feature.home

import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.DailyPrayerSchedule
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.ReadingProgress
import com.bootscreen.hidaya.domain.model.ThemeMode
import java.time.ZoneId

/**
 * Immutable UI state for [HomeScreen].
 */
data class HomeUiState(
    val locationLabel: String = PresetCities.DEFAULT.displayLabel,
    val locationSource: LocationSource = LocationSource.PRESET_CITY,
    val isUsingDeviceLocation: Boolean = false,
    val isGpsPreferenceEnabled: Boolean = true,
    val hasLocationPermission: Boolean = false,
    val locationServicesEnabled: Boolean = true,
    val locationErrorReason: LocationFailureReason? = null,
    val shouldPromptLocationOnLaunch: Boolean = false,
    val isResolvingLocation: Boolean = false,
    val manualCityId: String = PresetCities.DEFAULT.id,
    val useCustomCoordinates: Boolean = false,
    val customLatitude: Double? = null,
    val customLongitude: Double? = null,
    val customLocationLabel: String? = null,
    val lastGpsLabel: String? = null,
    val latitude: Double = PresetCities.DEFAULT.latitude,
    val longitude: Double = PresetCities.DEFAULT.longitude,
    val zoneId: ZoneId = ZoneId.of(PresetCities.DEFAULT.timeZoneId),
    val calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val notificationsEnabled: Boolean = false,
    val enabledPrayerReminders: Set<com.bootscreen.hidaya.domain.model.PrayerType> =
        com.bootscreen.hidaya.domain.model.PrayerType.entries.filter { it.isFard }.toSet(),
    val use24HourClock: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val fiqhPreference: FiqhPreference = FiqhPreference.NOT_SURE,
    val jummahTimeLabel: String = "1:30 PM",
    val schedule: DailyPrayerSchedule? = null,
    val countdownText: String = "00:00:00",
    val readingProgress: ReadingProgress? = null,
    val dailyAyah: DailyAyah? = null,
    val isDailyAyahPlaying: Boolean = false,
)
