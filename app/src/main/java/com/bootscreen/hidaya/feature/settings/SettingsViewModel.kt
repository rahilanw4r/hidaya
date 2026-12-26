package com.bootscreen.hidaya.feature.settings

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.dailyayah.DailyAyahRepository
import com.bootscreen.hidaya.data.monetization.MonetizationManager
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.feature.widget.AsmaUlHusnaWidgetProvider
import com.bootscreen.hidaya.feature.widget.DailyAyahWidgetProvider
import com.bootscreen.hidaya.feature.widget.NextPrayerCompactWidgetProvider
import com.bootscreen.hidaya.feature.widget.PrayerTimesWidgetProvider
import com.bootscreen.hidaya.feature.widget.TasbihWidgetProvider
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.MonetizationState
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import com.bootscreen.hidaya.domain.repository.QiblaPreferencesRepository
import com.bootscreen.hidaya.feature.home.KahfReminderWorker
import com.bootscreen.hidaya.feature.home.PrayerAlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel exposing and updating all application, prayer, reading, and Qibla settings.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val preferencesRepository: AppPreferencesRepository,
    private val qiblaPreferencesRepository: QiblaPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
    private val monetizationManager: MonetizationManager,
    private val dailyAyahRepository: DailyAyahRepository,
) : ViewModel() {

    /** Observable Pro / Rewarded Pass / UMP Consent state. */
    val monetizationState: StateFlow<MonetizationState> = monetizationManager.state

    fun openPrivacyOptions(activity: Activity) {
        monetizationManager.showPrivacyOptions(activity)
    }

    /** Observable stream of persisted [AppPreferences]. */
    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    /** Observable stream of persisted Qibla [DistanceUnit]. */
    val distanceUnit: StateFlow<DistanceUnit> = qiblaPreferencesRepository.distanceUnit
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = DistanceUnit.KM,
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAppLanguage(language: AppLanguage) {
        LocalizationHelper.cacheLanguage(context, language)
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language)
            runCatching { PrayerTimesWidgetProvider.refreshWidgets(context) }
            runCatching { NextPrayerCompactWidgetProvider.refreshWidgets(context) }
            runCatching { TasbihWidgetProvider.refreshWidgets(context) }
            runCatching { AsmaUlHusnaWidgetProvider.refreshWidgets(context) }
            runCatching {
                val ayah = dailyAyahRepository.getOrCreateTodayAyah(forceNext = false)
                if (ayah != null) {
                    DailyAyahWidgetProvider.syncAyahAndUpdate(context, ayah)
                } else {
                    DailyAyahWidgetProvider.refreshWidgets(context)
                }
            }
        }
    }

    fun setAudioQuality(quality: AudioQuality) {
        viewModelScope.launch { preferencesRepository.setAudioQuality(quality) }
    }

    fun setPrayerMethod(method: PrayerCalculationMethod) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMethod(method)
            rescheduleAlarms()
        }
    }

    fun setAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch {
            preferencesRepository.setAsrMadhab(madhab)
            rescheduleAlarms()
        }
    }

    fun setHighLatitudePreference(rule: HighLatitudePreference) {
        viewModelScope.launch {
            preferencesRepository.setHighLatitudePreference(rule)
            rescheduleAlarms()
        }
    }

    fun setPrayerAdjustments(adjustments: PrayerManualAdjustments) {
        viewModelScope.launch {
            preferencesRepository.setPrayerAdjustments(adjustments)
            rescheduleAlarms()
        }
    }

    fun setAdhanAlertMode(mode: AdhanAlertMode) {
        viewModelScope.launch {
            preferencesRepository.setAdhanAlertMode(mode)
            rescheduleAlarms()
        }
    }

    fun setUse24HourClock(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUse24HourClock(enabled) }
    }

    fun setElderFriendlyMode(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setElderFriendlyMode(enabled)
            if (enabled) {
                preferencesRepository.setQuranArabicFontSizeSp(34)
            }
        }
    }

    fun setQuranArabicFontSizeSp(sizeSp: Int) {
        viewModelScope.launch { preferencesRepository.setQuranArabicFontSizeSp(sizeSp) }
    }

    fun setShowQuranTranslationByDefault(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowQuranTranslationByDefault(enabled) }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        viewModelScope.launch { qiblaPreferencesRepository.setDistanceUnit(unit) }
    }

    fun hasLocationPermission(): Boolean = locationRepository.hasLocationPermission()

    fun isLocationServicesEnabled(): Boolean = locationRepository.isLocationServicesEnabled()

    fun setUseDeviceLocation(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDeviceLocation(enabled) }
    }

    fun setManualCityId(cityId: String) {
        viewModelScope.launch {
            preferencesRepository.setManualCityId(cityId)
            preferencesRepository.setUseDeviceLocation(false)
            rescheduleAlarms()
        }
    }

    fun saveCustomCoordinates(latitude: Double, longitude: Double, label: String?) {
        if (!LocationResolver.validateCoordinates(latitude, longitude)) return
        viewModelScope.launch {
            preferencesRepository.saveCustomLocation(latitude, longitude, label)
            rescheduleAlarms()
        }
    }

    fun alarmPermissionStatus() = prayerAlarmScheduler.permissionStatus()

    fun setPrayerNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationsEnabled(enabled)
            if (enabled) {
                rescheduleAlarms()
            } else {
                prayerAlarmScheduler.cancelAll()
            }
        }
    }

    fun setPrayerReminderEnabled(prayer: PrayerType, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerReminderEnabled(prayer, enabled)
            rescheduleAlarms()
        }
    }

    private suspend fun rescheduleAlarms() {
        val latest = preferencesRepository.preferences.first()
        prayerAlarmScheduler.scheduleFromPreferences(latest)
    }

    fun setSurahKahfReminderEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setSurahKahfReminderEnabled(enabled)
            KahfReminderWorker.setEnabled(context, enabled)
        }
    }

    /** Computes total size in bytes of temporary files inside [context.cacheDir]. */
    fun measureTemporaryCacheBytes(): Long {
        fun folderSize(file: java.io.File?): Long {
            if (file == null || !file.exists()) return 0L
            if (file.isFile) return file.length()
            return file.listFiles()?.sumOf { folderSize(it) } ?: 0L
        }
        return folderSize(context.cacheDir) + folderSize(context.codeCacheDir)
    }

    /** Clears temporary app caches safely without affecting offline Quran/Hadith databases or audio downloads. */
    fun clearTemporaryCache(): Long {
        val before = measureTemporaryCacheBytes()
        fun clearChildren(dir: java.io.File?) {
            dir?.listFiles()?.forEach { child -> child.deleteRecursively() }
        }
        clearChildren(context.cacheDir)
        val after = measureTemporaryCacheBytes()
        return (before - after).coerceAtLeast(0L)
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            preferencesRepository.resetAllToDefaults()
            qiblaPreferencesRepository.setDistanceUnit(DistanceUnit.KM)
            prayerAlarmScheduler.cancelAll()
            KahfReminderWorker.setEnabled(context, false)
        }
    }
}
