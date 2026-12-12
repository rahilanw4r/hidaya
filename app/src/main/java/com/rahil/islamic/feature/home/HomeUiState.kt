package com.rahil.islamic.feature.home

import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.DailyAyah
import com.rahil.islamic.domain.model.DailyPrayerSchedule
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ReadingProgress
import java.time.ZoneId

/**
 * Immutable UI state for [HomeScreen].
 */
data class HomeUiState(
    val locationLabel: String = PresetCities.DEFAULT.displayLabel,
    val isUsingDeviceLocation: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val shouldPromptLocationOnLaunch: Boolean = false,
    val isResolvingLocation: Boolean = false,
    val latitude: Double = PresetCities.DEFAULT.latitude,
    val longitude: Double = PresetCities.DEFAULT.longitude,
    val zoneId: ZoneId = ZoneId.of(PresetCities.DEFAULT.timeZoneId),
    val calculationMethod: PrayerCalculationMethod = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
    val asrMadhab: AsrMadhab = AsrMadhab.SHAFI,
    val notificationsEnabled: Boolean = false,
    val use24HourClock: Boolean = false,
    val schedule: DailyPrayerSchedule? = null,
    val countdownText: String = "00:00:00",
    val readingProgress: ReadingProgress? = null,
    val dailyAyah: DailyAyah? = null,
    val isDailyAyahPlaying: Boolean = false,
)
