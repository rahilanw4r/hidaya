package com.bootscreen.hidaya.feature.tools

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.domain.IslamicCalendarProvider
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.model.HijriCalendarDay
import com.bootscreen.hidaya.domain.model.HijriMonthGrid
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.RamadanDayEntry
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class CalendarToolTab(val label: String) {
    HIJRI("Hijri Calendar"),
    RAMADAN("Ramadan Timetable"),
}

data class HijriCalendarUiState(
    val activeTab: CalendarToolTab = CalendarToolTab.HIJRI,
    val grid: HijriMonthGrid = IslamicCalendarProvider.currentHijriYearMonth().let { (y, m) ->
        IslamicCalendarProvider.buildHijriMonth(y, m)
    },
    val selectedDay: HijriCalendarDay? = null,
    val ramadanYear: Int = IslamicCalendarProvider.targetRamadanHijriYear(),
    val ramadanEntries: List<RamadanDayEntry> = emptyList(),
    val locationLabel: String = PresetCities.DEFAULT.displayLabel,
    val methodLabel: String = "",
    val zoneId: ZoneId = ZoneId.systemDefault(),
    val use24HourClock: Boolean = false,
    val hijriAdjustmentDays: Int = 0,
) {
    val displayedDay: HijriCalendarDay?
        get() = selectedDay ?: grid.days.firstOrNull { it.isToday } ?: grid.days.firstOrNull()
}

@HiltViewModel
class HijriCalendarViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val preferencesRepository: AppPreferencesRepository,
    private val locationRepository: LocationRepository,
) : ViewModel() {

    private val initialRamadan = savedStateHandle.get<String>("tab") == "ramadan"
    private val selectedRamadanYear = MutableStateFlow(IslamicCalendarProvider.targetRamadanHijriYear())

    private val _uiState = MutableStateFlow(
        HijriCalendarUiState(
            activeTab = if (initialRamadan) CalendarToolTab.RAMADAN else CalendarToolTab.HIJRI,
        ),
    )
    val uiState: StateFlow<HijriCalendarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(preferencesRepository.preferences, selectedRamadanYear) { prefs, targetYear ->
                prefs to targetYear
            }.collect { (prefs, targetYear) ->
                val liveGps = if (prefs.useDeviceLocation &&
                    locationRepository.hasLocationPermission() &&
                    locationRepository.isLocationServicesEnabled()
                ) {
                    locationRepository.getCurrentLocation().getOrNull()?.also { gps ->
                        preferencesRepository.saveLastGpsLocation(
                            latitude = gps.latitude,
                            longitude = gps.longitude,
                            altitudeMeters = gps.altitudeMeters,
                            cityName = gps.cityName,
                        )
                    }
                } else {
                    null
                }
                val resolved = LocationResolver.resolve(prefs = prefs, liveGps = liveGps)
                val lat = resolved.latitude
                val lon = resolved.longitude
                val cityLabel = resolved.label
                val zoneId = resolved.zoneId

                val entries = IslamicCalendarProvider.buildRamadanTimetable(
                    hijriYear = targetYear,
                    latitude = lat,
                    longitude = lon,
                    zoneId = zoneId,
                    method = prefs.prayerMethod,
                    madhab = prefs.asrMadhab,
                    highLatitudeRule = prefs.highLatitudePreference,
                    adjustments = prefs.prayerAdjustments,
                )
                _uiState.update { state ->
                    val adj = prefs.hijriAdjustmentDays
                    val localToday = LocalDate.now(zoneId)
                    val shouldRecenter = adj != state.hijriAdjustmentDays || zoneId != state.zoneId
                    val (targetHijriYear, targetHijriMonth) = if (shouldRecenter) {
                        IslamicCalendarProvider.currentHijriYearMonth(
                            today = localToday,
                            adjustmentDays = adj,
                        )
                    } else {
                        state.grid.hijriYear to state.grid.hijriMonth
                    }
                    val nextGrid = if (shouldRecenter) {
                        runCatching {
                            IslamicCalendarProvider.buildHijriMonth(
                                hijriYear = targetHijriYear,
                                hijriMonth = targetHijriMonth,
                                today = localToday,
                                adjustmentDays = adj,
                            )
                        }.getOrDefault(state.grid)
                    } else {
                        state.grid
                    }
                    state.copy(
                        grid = nextGrid,
                        ramadanYear = targetYear,
                        ramadanEntries = entries,
                        locationLabel = cityLabel,
                        methodLabel = prefs.prayerMethod.label,
                        zoneId = zoneId,
                        use24HourClock = prefs.use24HourClock,
                        hijriAdjustmentDays = adj,
                    )
                }
            }
        }
    }

    fun selectTab(tab: CalendarToolTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun stepMonth(delta: Int) {
        _uiState.update { state ->
            val (nextYear, nextMonth) = IslamicCalendarProvider.stepHijriMonth(
                state.grid.hijriYear,
                state.grid.hijriMonth,
                delta,
            )
            if (nextYear !in 1350..1550) return@update state
            val nextGrid = runCatching {
                IslamicCalendarProvider.buildHijriMonth(
                    hijriYear = nextYear,
                    hijriMonth = nextMonth,
                    adjustmentDays = state.hijriAdjustmentDays,
                )
            }.getOrNull() ?: return@update state
            state.copy(
                grid = nextGrid,
                selectedDay = null,
            )
        }
    }

    fun jumpToToday() {
        _uiState.update { state ->
            val (y, m) = IslamicCalendarProvider.currentHijriYearMonth(
                today = LocalDate.now(),
                adjustmentDays = state.hijriAdjustmentDays,
            )
            state.copy(
                grid = IslamicCalendarProvider.buildHijriMonth(
                    hijriYear = y,
                    hijriMonth = m,
                    adjustmentDays = state.hijriAdjustmentDays,
                ),
                selectedDay = null,
            )
        }
    }

    fun setHijriAdjustmentDays(days: Int) {
        val clamped = days.coerceIn(-2, 2)
        viewModelScope.launch {
            preferencesRepository.setHijriAdjustmentDays(clamped)
        }
    }

    fun selectDay(day: HijriCalendarDay) {
        _uiState.update { it.copy(selectedDay = day) }
    }

    fun stepRamadanYear(deltaYears: Int) {
        selectedRamadanYear.value = (selectedRamadanYear.value + deltaYears).coerceIn(1400, 1550)
    }
}
