package com.rahil.islamic.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.audio.QuranAudioController
import com.rahil.islamic.data.audio.ReciterCatalog
import com.rahil.islamic.data.dailyayah.DailyAyahRepository
import com.rahil.islamic.domain.DailyAyahCatalog
import com.rahil.islamic.domain.PrayerTimeProvider
import com.rahil.islamic.domain.model.DailyAyah
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ThemeMode
import com.rahil.islamic.domain.model.UserLocation
import com.rahil.islamic.domain.repository.AppPreferences
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.LocationRepository
import com.rahil.islamic.domain.repository.QuranRepository
import com.rahil.islamic.domain.repository.RecitersRepository
import com.rahil.islamic.feature.widget.PrayerTimesWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * ViewModel driving the Home screen prayer timetable, live countdown, and city fallback.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val locationRepository: LocationRepository,
    private val preferencesRepository: AppPreferencesRepository,
    private val prayerAlarmScheduler: PrayerAlarmScheduler,
    private val quranRepository: QuranRepository,
    private val dailyAyahRepository: DailyAyahRepository,
    private val audioController: QuranAudioController,
    private val recitersRepository: RecitersRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HomeUiState(hasLocationPermission = locationRepository.hasLocationPermission()),
    )

    /** Observable UI state for [HomeScreen]. */
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var cachedGpsLocation: UserLocation? = null
    private var latestPrefs: AppPreferences = AppPreferences()
    private var lastWidgetSyncKey: String? = null

    init {
        observePreferences()
        observeReadingProgress()
        observeDailyAyah()
        observePlaybackForDailyAyah()
        startCountdownTicker()
    }

    fun refreshDailyAyah() {
        viewModelScope.launch {
            val ayah = dailyAyahRepository.getOrCreateTodayAyah(forceNext = true)
            _uiState.update { it.copy(dailyAyah = ayah) }
        }
    }

    fun toggleDailyAyahBookmark() {
        val current = _uiState.value.dailyAyah ?: return
        viewModelScope.launch {
            val updated = dailyAyahRepository.toggleBookmark(current)
            _uiState.update { it.copy(dailyAyah = updated) }
        }
    }

    fun toggleDailyAyahPlayback() {
        val ayah = _uiState.value.dailyAyah ?: return
        val playback = audioController.playbackState.value
        if (playback.reciter != null && playback.currentSurahId == ayah.surahId) {
            audioController.togglePlayPause()
            return
        }
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            val defaultReciter = ReciterCatalog.ENTRIES.first().info
            val tracks = recitersRepository.observeTracksForReciter(defaultReciter.id).first()
            if (tracks.isNotEmpty()) {
                audioController.playSurah(defaultReciter, tracks, ayah.surahId)
            }
        }
    }

    fun dailyAyahShareText(): String? =
        _uiState.value.dailyAyah?.let(DailyAyahCatalog::formatShareText)

    private fun observeDailyAyah() {
        viewModelScope.launch {
            combine(
                preferencesRepository.preferences,
                dailyAyahRepository.reminderSettings,
                quranRepository.observeBookmarks(),
                quranRepository.observeTranslationPacks(),
            ) { _, _, _, _ -> Unit }.collect {
                val ayah = dailyAyahRepository.getOrCreateTodayAyah(forceNext = false)
                _uiState.update { it.copy(dailyAyah = ayah) }
            }
        }
    }

    private fun observePlaybackForDailyAyah() {
        viewModelScope.launch {
            audioController.playbackState.collect { playback ->
                val activeSurah = _uiState.value.dailyAyah?.surahId
                val playing = activeSurah != null &&
                    playback.isPlaying &&
                    playback.currentSurahId == activeSurah
                _uiState.update { it.copy(isDailyAyahPlaying = playing) }
            }
        }
    }

    /** Marks that the automatic startup location prompt has been displayed once. */
    fun markLocationPromptedOnLaunch() {
        _uiState.update { it.copy(shouldPromptLocationOnLaunch = false) }
        viewModelScope.launch {
            preferencesRepository.setHasPromptedLocationOnLaunch(true)
        }
    }

    /** Called when location permission is granted from the Home screen banner or launch prompt. */
    fun onLocationPermissionResult(granted: Boolean) {
        val hasPerm = granted || locationRepository.hasLocationPermission()
        _uiState.update { it.copy(hasLocationPermission = hasPerm) }
        if (hasPerm) {
            viewModelScope.launch {
                preferencesRepository.setUseDeviceLocation(true)
                fetchDeviceLocation()
            }
        }
    }

    /** Selects a preset city from the Home city sheet. */
    fun selectPresetCity(cityId: String) {
        viewModelScope.launch {
            preferencesRepository.setManualCityId(cityId)
            preferencesRepository.setUseDeviceLocation(false)
        }
    }

    /** Toggles between dark and light themes directly from the Home header action. */
    fun toggleDarkTheme(currentlyDark: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(
                if (currentlyDark) ThemeMode.LIGHT else ThemeMode.DARK,
            )
        }
    }

    /** Enables GPS location mode and fetches coordinates if permission is granted. */
    fun useDeviceLocation() {
        viewModelScope.launch {
            preferencesRepository.setUseDeviceLocation(true)
            if (locationRepository.hasLocationPermission()) {
                fetchDeviceLocation()
            }
        }
    }

    /** Toggles prayer notification reminders and reschedules upcoming alarms. */
    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationsEnabled(enabled)
            val current = _uiState.value
            if (enabled) {
                current.schedule?.let {
                    prayerAlarmScheduler.scheduleDailyAlarms(it, latestPrefs.adhanAlertMode)
                }
            } else {
                prayerAlarmScheduler.cancelAll()
            }
        }
    }

    private fun observeReadingProgress() {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            quranRepository.observeReadingProgress().collect { progress ->
                _uiState.update { it.copy(readingProgress = progress) }
            }
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                val hasPerm = locationRepository.hasLocationPermission()
                val shouldFetchGps = prefs.useDeviceLocation &&
                    hasPerm &&
                    cachedGpsLocation == null
                val shouldPrompt = prefs.useDeviceLocation &&
                    !hasPerm &&
                    !prefs.hasPromptedLocationOnLaunch
                latestPrefs = prefs
                _uiState.update { it.copy(shouldPromptLocationOnLaunch = shouldPrompt) }
                recomputeSchedule()
                if (shouldFetchGps) {
                    fetchDeviceLocation()
                }
            }
        }
    }

    private suspend fun fetchDeviceLocation() {
        _uiState.update { it.copy(isResolvingLocation = true) }
        locationRepository.getCurrentLocation()
            .onSuccess { location ->
                cachedGpsLocation = location
                _uiState.update { it.copy(isResolvingLocation = false) }
                recomputeSchedule()
            }
            .onFailure {
                _uiState.update { it.copy(isResolvingLocation = false) }
            }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                recomputeSchedule()
                delay(1_000L)
            }
        }
    }

    private fun recomputeSchedule() {
        val prefs = latestPrefs
        val hasPerm = locationRepository.hasLocationPermission()
        val gps = if (prefs.useDeviceLocation && hasPerm) cachedGpsLocation else null
        val manualCity = PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId } ?: PresetCities.DEFAULT

        val lat = gps?.latitude ?: manualCity.latitude
        val lon = gps?.longitude ?: manualCity.longitude
        val zoneId = if (gps != null) ZoneId.systemDefault() else ZoneId.of(manualCity.timeZoneId)
        val label = gps?.cityName ?: manualCity.displayLabel
        val now = System.currentTimeMillis()

        val schedule = PrayerTimeProvider.computeSchedule(
            latitude = lat,
            longitude = lon,
            zoneId = zoneId,
            nowEpochMillis = now,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
        )

        val remaining = (schedule.nextPrayerTimeEpochMillis - now).coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                locationLabel = label,
                isUsingDeviceLocation = gps != null,
                hasLocationPermission = hasPerm,
                latitude = lat,
                longitude = lon,
                zoneId = zoneId,
                calculationMethod = prefs.prayerMethod,
                asrMadhab = prefs.asrMadhab,
                notificationsEnabled = prefs.prayerNotificationsEnabled,
                use24HourClock = prefs.use24HourClock,
                schedule = schedule,
                countdownText = PrayerTimeProvider.formatCountdown(remaining),
            )
        }

        if (prefs.prayerNotificationsEnabled) {
            prayerAlarmScheduler.scheduleDailyAlarms(schedule, prefs.adhanAlertMode)
        }

        val widgetKey = "$label|$lat|$lon|${zoneId.id}|${prefs.prayerMethod}|${prefs.asrMadhab}|${prefs.use24HourClock}"
        if (lastWidgetSyncKey != widgetKey) {
            lastWidgetSyncKey = widgetKey
            runCatching {
                PrayerTimesWidgetProvider.syncLocationAndUpdate(
                    context = context,
                    locationLabel = label,
                    latitude = lat,
                    longitude = lon,
                    zoneId = zoneId,
                    method = prefs.prayerMethod,
                    madhab = prefs.asrMadhab,
                    use24HourClock = prefs.use24HourClock,
                )
            }
        }
    }
}
