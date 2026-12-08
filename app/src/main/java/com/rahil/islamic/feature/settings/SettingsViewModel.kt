package com.rahil.islamic.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.HighLatitudePreference
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.ThemeMode
import com.rahil.islamic.domain.repository.AppPreferences
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel exposing and updating application preferences on the Settings screen.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    /** Observable stream of persisted [AppPreferences]. */
    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setPrayerMethod(method: PrayerCalculationMethod) {
        viewModelScope.launch { preferencesRepository.setPrayerMethod(method) }
    }

    fun setAsrMadhab(madhab: AsrMadhab) {
        viewModelScope.launch { preferencesRepository.setAsrMadhab(madhab) }
    }

    fun setHighLatitudePreference(rule: HighLatitudePreference) {
        viewModelScope.launch { preferencesRepository.setHighLatitudePreference(rule) }
    }

    fun setUseDeviceLocation(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setUseDeviceLocation(enabled) }
    }

    fun setManualCityId(cityId: String) {
        viewModelScope.launch {
            preferencesRepository.setManualCityId(cityId)
            preferencesRepository.setUseDeviceLocation(false)
        }
    }

    fun setPrayerNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setPrayerNotificationsEnabled(enabled) }
    }
}
