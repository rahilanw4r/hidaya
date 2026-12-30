package com.bootscreen.hidaya.feature.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.audio.QuranAudioController
import com.bootscreen.hidaya.core.theme.LocalizationHelper
import com.bootscreen.hidaya.data.audio.ReciterCatalog
import com.bootscreen.hidaya.data.dailyayah.DailyAyahRepository
import com.bootscreen.hidaya.domain.DailyAyahCatalog
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import com.bootscreen.hidaya.feature.widget.DailyAyahWidgetProvider
import com.bootscreen.hidaya.feature.widget.FastingNightWidgetProvider
import com.bootscreen.hidaya.feature.widget.NextPrayerCompactWidgetProvider
import com.bootscreen.hidaya.feature.widget.PrayerTimesWidgetProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    private var lastGpsAttemptEpochMs: Long = 0L
    private var latestPrefs: AppPreferences = AppPreferences()
    private var lastWidgetSyncKey: String? = null
    private var lastComputedDate: LocalDate? = null
    private var lastComputedZoneId: ZoneId? = null

    private val dailyCardLanguageFlow = MutableStateFlow(
        context.getSharedPreferences("hidaya_daily_card_prefs", Context.MODE_PRIVATE)
            .getString("language", "English") ?: "English",
    )

    init {
        observePreferences()
        observeReadingProgress()
        observeDailyAyah()
        observePlaybackForDailyAyah()
        startCountdownTicker()
    }

    fun setDailyCardLanguage(language: String) {
        dailyCardLanguageFlow.value = language
        viewModelScope.launch {
            val ayah = withContext(Dispatchers.IO) {
                dailyAyahRepository.getOrCreateTodayAyah(forceNext = false, overrideLanguage = language)
            }
            _uiState.update { it.copy(dailyAyah = ayah) }
        }
    }

    fun refreshDailyAyah() {
        viewModelScope.launch {
            val ayah = dailyAyahRepository.getOrCreateTodayAyah(
                forceNext = true,
                overrideLanguage = dailyCardLanguageFlow.value,
            )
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
        if (playback.reciter != null &&
            playback.currentSurahId == ayah.surahId &&
            playback.errorMessage.isNullOrBlank()
        ) {
            audioController.togglePlayPause()
            return
        }
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            val defaultEntry = ReciterCatalog.ENTRIES.first()
            val defaultReciter = defaultEntry.info
            val dbTracks = recitersRepository.observeTracksForReciter(defaultReciter.id).first()
            val tracks = if (dbTracks.isNotEmpty() && dbTracks.any { it.surahId == ayah.surahId }) {
                dbTracks
            } else {
                listOf(
                    ReciterTrack(
                        trackKey = "${defaultReciter.id}_${ayah.surahId}",
                        reciterId = defaultReciter.id,
                        surahId = ayah.surahId,
                        surahNameEnglish = ayah.surahNameEnglish,
                        surahNameArabic = ayah.surahNameArabic,
                        ayahCount = 0,
                        audioUrl = defaultEntry.fallbackUrl(ayah.surahId),
                    ),
                )
            }
            audioController.playSurah(defaultReciter, tracks, ayah.surahId)
        }
    }

    fun dailyAyahShareText(): String? =
        _uiState.value.dailyAyah?.let(DailyAyahCatalog::formatShareText)

    private fun observeDailyAyah() {
        viewModelScope.launch {
            combine(
                preferencesRepository.preferences.map { it.appLanguage }.distinctUntilChanged(),
                dailyAyahRepository.reminderSettings.map { it.translationPackId }.distinctUntilChanged(),
                dailyCardLanguageFlow,
                quranRepository.observeBookmarks().map { list -> list.map { it.ayahKey } }.distinctUntilChanged(),
                quranRepository.observeTranslationPacks().map { packs ->
                    packs.filter { it.isDownloaded }.map { it.id }
                }.distinctUntilChanged(),
            ) { _, _, selectedLang, _, _ -> selectedLang }.collect { selectedLang ->
                val ayah = withContext(Dispatchers.IO) {
                    dailyAyahRepository.getOrCreateTodayAyah(forceNext = false, overrideLanguage = selectedLang)
                }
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
        _uiState.update {
            it.copy(
                hasLocationPermission = hasPerm,
                locationServicesEnabled = locationRepository.isLocationServicesEnabled(),
                locationErrorReason = if (hasPerm) null else LocationFailureReason.PERMISSION_DENIED,
            )
        }
        if (hasPerm) {
            viewModelScope.launch {
                preferencesRepository.setUseDeviceLocation(true)
                fetchDeviceLocation()
            }
        }
    }

    /** Refreshes permission, GPS status, and prayer schedule when returning from background/settings. */
    fun onResumeLifecycle() {
        val hasPerm = locationRepository.hasLocationPermission()
        val servicesEnabled = locationRepository.isLocationServicesEnabled()
        val prev = _uiState.value
        val staleGps = (System.currentTimeMillis() - lastGpsAttemptEpochMs) > GPS_STALE_INTERVAL_MS
        val becameAvailable = (!prev.hasLocationPermission && hasPerm) ||
            (!prev.locationServicesEnabled && servicesEnabled)

        _uiState.update {
            it.copy(
                hasLocationPermission = hasPerm,
                locationServicesEnabled = servicesEnabled,
                locationErrorReason = if (hasPerm && servicesEnabled && it.locationErrorReason == LocationFailureReason.GPS_DISABLED) {
                    null
                } else {
                    it.locationErrorReason
                },
            )
        }
        recomputeSchedule()
        if (latestPrefs.useDeviceLocation && hasPerm && servicesEnabled && (cachedGpsLocation == null || becameAvailable || staleGps)) {
            viewModelScope.launch { fetchDeviceLocation() }
        }
    }

    /** Manually retries device GPS fix. */
    fun refreshDeviceLocation() {
        viewModelScope.launch { fetchDeviceLocation() }
    }

    /** Selects a preset city from the Home city sheet. */
    fun selectPresetCity(cityId: String) {
        viewModelScope.launch {
            preferencesRepository.setManualCityId(cityId)
            preferencesRepository.setUseDeviceLocation(false)
            _uiState.update { it.copy(locationErrorReason = null) }
        }
    }

    /** Saves manual custom latitude/longitude coordinates and optional label. */
    fun saveCustomCoordinates(latitude: Double, longitude: Double, label: String?) {
        if (!LocationResolver.validateCoordinates(latitude, longitude)) return
        viewModelScope.launch {
            preferencesRepository.saveCustomLocation(latitude, longitude, label)
            _uiState.update { it.copy(locationErrorReason = null) }
        }
    }

    /** Updates the app theme mode (Light / Dark / System) from the Home menu. */
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesRepository.setThemeMode(mode)
        }
    }

    /** Updates the app language globally using the existing localization pipeline. */
    fun setAppLanguage(language: AppLanguage) {
        LocalizationHelper.cacheLanguage(context, language)
        viewModelScope.launch {
            preferencesRepository.setAppLanguage(language)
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
            } else {
                _uiState.update {
                    it.copy(locationErrorReason = LocationFailureReason.PERMISSION_DENIED)
                }
            }
        }
    }

    /** Updates the user's Fiqh preference and applies its default Asr shadow-length rule when applicable. */
    fun selectMadhhab(fiqh: com.bootscreen.hidaya.domain.model.FiqhPreference) {
        viewModelScope.launch {
            val suggestedAsr = fiqh.suggestedAsrMadhab
            preferencesRepository.setFiqhPreference(fiqh, markCompleted = true)
            if (suggestedAsr != null) {
                preferencesRepository.setAsrMadhab(suggestedAsr)
            }
            val updated = latestPrefs.copy(
                fiqhPreference = fiqh,
                asrMadhab = suggestedAsr ?: latestPrefs.asrMadhab,
            )
            latestPrefs = updated
            if (updated.prayerNotificationsEnabled) {
                prayerAlarmScheduler.scheduleFromPreferences(updated)
            }
        }
    }

    /** Updates the astronomical prayer calculation method and immediately reschedules alarms. */
    fun setPrayerMethod(method: com.bootscreen.hidaya.domain.model.PrayerCalculationMethod) {
        viewModelScope.launch {
            preferencesRepository.setPrayerMethod(method)
            val updated = latestPrefs.copy(prayerMethod = method)
            latestPrefs = updated
            if (updated.prayerNotificationsEnabled) {
                prayerAlarmScheduler.scheduleFromPreferences(updated)
            }
        }
    }

    /** Toggles prayer notification reminders and reschedules upcoming alarms. */
    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerNotificationsEnabled(enabled)
            val updated = latestPrefs.copy(prayerNotificationsEnabled = enabled)
            latestPrefs = updated
            if (enabled) {
                prayerAlarmScheduler.scheduleFromPreferences(updated)
            } else {
                prayerAlarmScheduler.cancelAll()
            }
        }
    }

    /** Toggles an individual prayer's alarm and immediately updates scheduled alarms. */
    fun setPrayerReminderEnabled(prayer: com.bootscreen.hidaya.domain.model.PrayerType, enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setPrayerReminderEnabled(prayer, enabled)
            val updatedSet = if (enabled) {
                latestPrefs.enabledPrayerReminders + prayer
            } else {
                latestPrefs.enabledPrayerReminders - prayer
            }
            val updated = latestPrefs.copy(enabledPrayerReminders = updatedSet)
            latestPrefs = updated
            prayerAlarmScheduler.scheduleFromPreferences(updated)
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
                val servicesEnabled = locationRepository.isLocationServicesEnabled()
                val shouldFetchGps = prefs.useDeviceLocation &&
                    hasPerm &&
                    servicesEnabled &&
                    cachedGpsLocation == null
                val shouldPrompt = prefs.useDeviceLocation &&
                    !hasPerm &&
                    !prefs.hasPromptedLocationOnLaunch
                latestPrefs = prefs
                _uiState.update {
                    it.copy(
                        shouldPromptLocationOnLaunch = shouldPrompt,
                        locationServicesEnabled = servicesEnabled,
                        locationErrorReason = when {
                            !prefs.useDeviceLocation -> null
                            prefs.useDeviceLocation && hasPerm && !servicesEnabled -> LocationFailureReason.GPS_DISABLED
                            prefs.useDeviceLocation && hasPerm && servicesEnabled && it.locationErrorReason == LocationFailureReason.GPS_DISABLED -> null
                            else -> it.locationErrorReason
                        },
                    )
                }
                recomputeSchedule()
                if (shouldFetchGps) {
                    fetchDeviceLocation()
                }
            }
        }
    }

    private suspend fun fetchDeviceLocation() {
        lastGpsAttemptEpochMs = System.currentTimeMillis()
        val servicesEnabled = locationRepository.isLocationServicesEnabled()
        if (!locationRepository.hasLocationPermission()) {
            _uiState.update {
                it.copy(
                    hasLocationPermission = false,
                    locationServicesEnabled = servicesEnabled,
                    isResolvingLocation = false,
                    locationErrorReason = LocationFailureReason.PERMISSION_DENIED,
                )
            }
            recomputeSchedule()
            return
        }
        if (!servicesEnabled) {
            _uiState.update {
                it.copy(
                    hasLocationPermission = true,
                    locationServicesEnabled = false,
                    isResolvingLocation = false,
                    locationErrorReason = LocationFailureReason.GPS_DISABLED,
                )
            }
            recomputeSchedule()
            return
        }

        _uiState.update {
            it.copy(
                hasLocationPermission = true,
                locationServicesEnabled = true,
                isResolvingLocation = true,
                locationErrorReason = null,
            )
        }
        locationRepository.getCurrentLocation()
            .onSuccess { location ->
                cachedGpsLocation = location
                preferencesRepository.saveLastGpsLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    altitudeMeters = location.altitudeMeters,
                    cityName = location.cityName,
                )
                _uiState.update {
                    it.copy(
                        isResolvingLocation = false,
                        locationErrorReason = null,
                    )
                }
                recomputeSchedule()
            }
            .onFailure { error ->
                _uiState.update {
                    it.copy(
                        isResolvingLocation = false,
                        locationServicesEnabled = locationRepository.isLocationServicesEnabled(),
                        locationErrorReason = LocationResolver.classifyError(error),
                    )
                }
                recomputeSchedule()
            }
    }

    private fun startCountdownTicker() {
        viewModelScope.launch {
            while (isActive) {
                tickCountdownOnly()
                delay(1_000L)
            }
        }
    }

    /**
     * Lightweight 1-second UI tick: only recalculates astronomical prayer times when crossing a
     * prayer boundary, midnight, or timezone change; otherwise avoids Binder IPC & Adhan objects.
     */
    private fun tickCountdownOnly() {
        val currentState = _uiState.value
        val currentSchedule = currentState.schedule
        if (currentSchedule == null) {
            recomputeSchedule()
            return
        }
        val now = System.currentTimeMillis()
        val zone = lastComputedZoneId ?: currentState.zoneId
        val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        if (now >= currentSchedule.nextPrayerTimeEpochMillis || today != lastComputedDate) {
            recomputeSchedule()
            return
        }
        val remaining = (currentSchedule.nextPrayerTimeEpochMillis - now).coerceAtLeast(0L)
        val newCountdown = PrayerTimeProvider.formatCountdown(remaining)
        if (currentState.countdownText != newCountdown) {
            _uiState.update { it.copy(countdownText = newCountdown) }
        }
    }

    private fun recomputeSchedule() {
        val prefs = latestPrefs
        val hasPerm = locationRepository.hasLocationPermission()
        val servicesEnabled = locationRepository.isLocationServicesEnabled()
        val liveGps = if (prefs.useDeviceLocation && hasPerm) cachedGpsLocation else null
        val resolved = LocationResolver.resolve(
            prefs = prefs,
            liveGps = liveGps,
        )

        val lat = resolved.latitude
        val lon = resolved.longitude
        val zoneId = resolved.zoneId
        val label = resolved.label
        val now = System.currentTimeMillis()
        lastComputedDate = java.time.Instant.ofEpochMilli(now).atZone(zoneId).toLocalDate()
        lastComputedZoneId = zoneId

        val schedule = PrayerTimeProvider.computeSchedule(
            latitude = lat,
            longitude = lon,
            zoneId = zoneId,
            nowEpochMillis = now,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
            hijriAdjustmentDays = prefs.hijriAdjustmentDays,
        )

        val remaining = (schedule.nextPrayerTimeEpochMillis - now).coerceAtLeast(0L)
        _uiState.update {
            it.copy(
                locationLabel = label,
                locationSource = resolved.source,
                isUsingDeviceLocation = resolved.source == LocationSource.LIVE_GPS ||
                    resolved.source == LocationSource.CACHED_GPS,
                isGpsPreferenceEnabled = prefs.useDeviceLocation,
                hasLocationPermission = hasPerm,
                locationServicesEnabled = servicesEnabled,
                manualCityId = prefs.manualCityId,
                useCustomCoordinates = prefs.useCustomCoordinates,
                customLatitude = prefs.customLatitude,
                customLongitude = prefs.customLongitude,
                customLocationLabel = prefs.customLocationLabel,
                lastGpsLabel = prefs.lastGpsCityName,
                latitude = lat,
                longitude = lon,
                zoneId = zoneId,
                calculationMethod = prefs.prayerMethod,
                asrMadhab = prefs.asrMadhab,
                notificationsEnabled = prefs.prayerNotificationsEnabled,
                enabledPrayerReminders = prefs.enabledPrayerReminders,
                use24HourClock = prefs.use24HourClock,
                themeMode = prefs.themeMode,
                appLanguage = prefs.appLanguage,
                fiqhPreference = prefs.fiqhPreference,
                jummahTimeLabel = prefs.jummahTimeLabel,
                schedule = schedule,
                countdownText = PrayerTimeProvider.formatCountdown(remaining),
            )
        }

        if (prefs.prayerNotificationsEnabled) {
            prayerAlarmScheduler.scheduleFromPreferences(prefs, now)
        } else {
            prayerAlarmScheduler.cancelAll()
        }

        val widgetKey = "$label|$lat|$lon|${zoneId.id}|${prefs.prayerMethod}|${prefs.asrMadhab}|${prefs.use24HourClock}"
        if (lastWidgetSyncKey != widgetKey) {
            lastWidgetSyncKey = widgetKey
            viewModelScope.launch(Dispatchers.IO) {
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
                    DailyAyahWidgetProvider.refreshWidgets(context)
                    FastingNightWidgetProvider.refreshWidgets(context)
                    NextPrayerCompactWidgetProvider.refreshWidgets(context)
                }
            }
        }
    }

    private companion object {
        const val GPS_STALE_INTERVAL_MS = 15 * 60 * 1000L
    }
}
