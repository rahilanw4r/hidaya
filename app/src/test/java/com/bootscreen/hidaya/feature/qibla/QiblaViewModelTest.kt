package com.bootscreen.hidaya.feature.qibla

import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolveException
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.CompassAccuracy
import com.bootscreen.hidaya.domain.model.CompassReading
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.CompassRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import com.bootscreen.hidaya.domain.repository.QiblaPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class QiblaViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `when permission missing starts in explanation state`() = runTest(testDispatcher) {
        val viewModel = QiblaViewModel(
            locationRepository = FakeLocationRepository(permissionGranted = false),
            compassRepository = FakeCompassRepository(),
            preferencesRepository = FakePreferencesRepository(),
            appPreferencesRepository = FakeAppPreferencesRepository(),
        )

        advanceUntilIdle()
        assertEquals(LocationPermissionStatus.NEEDS_EXPLANATION, viewModel.uiState.value.permissionStatus)
    }

    @Test
    fun `granting permission resolves location, bearing, and alignment`() = runTest(testDispatcher) {
        val locationRepo = FakeLocationRepository(
            permissionGranted = false,
            locationResult = Result.success(
                UserLocation(latitude = 19.0760, longitude = 72.8777, cityName = "Mumbai, India"),
            ),
        )
        val compassRepo = FakeCompassRepository(
            initialReading = CompassReading(
                azimuthDegrees = 280.0,
                accuracy = CompassAccuracy.HIGH,
                hasMagnetometer = true,
            ),
        )
        val prefsRepo = FakePreferencesRepository()
        val appPrefsRepo = FakeAppPreferencesRepository()

        val viewModel = QiblaViewModel(locationRepo, compassRepo, prefsRepo, appPrefsRepo)
        advanceUntilIdle()

        locationRepo.permissionGranted = true
        viewModel.onPermissionResult(granted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(LocationPermissionStatus.GRANTED, state.permissionStatus)
        assertNotNull(state.qiblaInfo)
        assertEquals(280.07, state.qiblaInfo!!.bearingDegrees, 0.25)
        assertTrue(state.isAligned)
        assertEquals(19.0760, appPrefsRepo.state.value.lastGpsLatitude ?: 0.0, 0.001)

        compassRepo.emit(
            CompassReading(
                azimuthDegrees = 200.0,
                accuracy = CompassAccuracy.HIGH,
                hasMagnetometer = true,
            ),
        )
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isAligned)
    }

    @Test
    fun `toggleDistanceUnit switches between km and miles`() = runTest(testDispatcher) {
        val viewModel = QiblaViewModel(
            locationRepository = FakeLocationRepository(permissionGranted = true),
            compassRepository = FakeCompassRepository(),
            preferencesRepository = FakePreferencesRepository(),
            appPreferencesRepository = FakeAppPreferencesRepository(),
        )

        advanceUntilIdle()
        assertEquals(DistanceUnit.KM, viewModel.uiState.value.distanceUnit)

        viewModel.toggleDistanceUnit()
        advanceUntilIdle()
        assertEquals(DistanceUnit.MILES, viewModel.uiState.value.distanceUnit)
    }

    @Test
    fun `manual city preference works even without GPS permission`() = runTest(testDispatcher) {
        val appPrefsRepo = FakeAppPreferencesRepository(
            initial = AppPreferences(
                useDeviceLocation = false,
                manualCityId = "dhaka",
            ),
        )
        val viewModel = QiblaViewModel(
            locationRepository = FakeLocationRepository(permissionGranted = false),
            compassRepository = FakeCompassRepository(),
            preferencesRepository = FakePreferencesRepository(),
            appPreferencesRepository = appPrefsRepo,
        )

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(LocationPermissionStatus.GRANTED, state.permissionStatus)
        assertEquals(LocationSource.PRESET_CITY, state.locationSource)
        assertEquals("Dhaka, Bangladesh", state.userLocation?.cityName)
        assertNotNull(state.qiblaInfo)
        assertEquals(277.5, state.qiblaInfo!!.bearingDegrees, 0.5)
    }

    @Test
    fun `when GPS is disabled Qibla keeps last saved GPS coordinates instead of failing empty`() = runTest(testDispatcher) {
        val appPrefsRepo = FakeAppPreferencesRepository(
            initial = AppPreferences(
                useDeviceLocation = true,
                lastGpsLatitude = 23.8103,
                lastGpsLongitude = 90.4125,
                lastGpsCityName = "Dhaka, Bangladesh",
            ),
        )
        val viewModel = QiblaViewModel(
            locationRepository = FakeLocationRepository(
                permissionGranted = true,
                servicesEnabled = false,
                locationResult = Result.failure(
                    LocationResolveException(
                        reason = LocationFailureReason.GPS_DISABLED,
                        message = "GPS off",
                    ),
                ),
            ),
            compassRepository = FakeCompassRepository(),
            preferencesRepository = FakePreferencesRepository(),
            appPreferencesRepository = appPrefsRepo,
        )

        advanceUntilIdle()
        val state = viewModel.uiState.value
        assertNotNull(state.qiblaInfo)
        assertEquals(LocationSource.CACHED_GPS, state.locationSource)
        assertEquals(LocationFailureReason.GPS_DISABLED, state.locationFailureReason)
        assertEquals("Dhaka, Bangladesh", state.userLocation?.cityName)
    }

    private class FakeLocationRepository(
        var permissionGranted: Boolean,
        var servicesEnabled: Boolean = true,
        private val locationResult: Result<UserLocation> = Result.success(
            UserLocation(latitude = 51.5074, longitude = -0.1278, cityName = "London, UK"),
        ),
    ) : LocationRepository {
        override fun hasLocationPermission(): Boolean = permissionGranted
        override fun isLocationServicesEnabled(): Boolean = servicesEnabled
        override suspend fun getCurrentLocation(): Result<UserLocation> = locationResult
    }

    private class FakeCompassRepository(
        initialReading: CompassReading = CompassReading(
            azimuthDegrees = 0.0,
            accuracy = CompassAccuracy.HIGH,
            hasMagnetometer = true,
        ),
    ) : CompassRepository {
        private val readings = MutableStateFlow(initialReading)
        override fun isCompassSensorAvailable(): Boolean = true
        override fun observeCompass(
            latitude: Double?,
            longitude: Double?,
            altitudeMeters: Double?,
        ): Flow<CompassReading> = readings

        fun emit(reading: CompassReading) {
            readings.value = reading
        }
    }

    private class FakePreferencesRepository : QiblaPreferencesRepository {
        private val unit = MutableStateFlow(DistanceUnit.KM)
        override val distanceUnit: Flow<DistanceUnit> = unit
        override suspend fun setDistanceUnit(unit: DistanceUnit) {
            this.unit.value = unit
        }
    }

    private class FakeAppPreferencesRepository(
        initial: AppPreferences = AppPreferences(),
    ) : AppPreferencesRepository {
        val state = MutableStateFlow(initial)
        override val preferences: Flow<AppPreferences> = state

        override suspend fun setThemeMode(mode: ThemeMode) = state.update { it.copy(themeMode = mode) }
        override suspend fun setAppLanguage(language: AppLanguage) = state.update { it.copy(appLanguage = language) }
        override suspend fun setAudioQuality(quality: AudioQuality) = state.update { it.copy(audioQuality = quality) }
        override suspend fun setPrayerMethod(method: PrayerCalculationMethod) = state.update { it.copy(prayerMethod = method) }
        override suspend fun setAsrMadhab(madhab: AsrMadhab) = state.update { it.copy(asrMadhab = madhab) }
        override suspend fun setFiqhPreference(
            preference: com.bootscreen.hidaya.domain.model.FiqhPreference,
            markCompleted: Boolean,
        ) = state.update {
            it.copy(fiqhPreference = preference, hasCompletedFiqhSetup = markCompleted || it.hasCompletedFiqhSetup)
        }
        override suspend fun setJummahTimeLabel(label: String) =
            state.update { it.copy(jummahTimeLabel = label) }
        override suspend fun setHijriAdjustmentDays(days: Int) =
            state.update { it.copy(hijriAdjustmentDays = days) }
        override suspend fun setPrayerReminderEnabled(
            prayer: com.bootscreen.hidaya.domain.model.PrayerType,
            enabled: Boolean,
        ) = state.update { prefs ->
            val updated = if (enabled) {
                prefs.enabledPrayerReminders + prayer
            } else {
                prefs.enabledPrayerReminders - prayer
            }
            prefs.copy(enabledPrayerReminders = updated)
        }
        override suspend fun setHighLatitudePreference(rule: HighLatitudePreference) =
            state.update { it.copy(highLatitudePreference = rule) }
        override suspend fun setPrayerAdjustments(adjustments: PrayerManualAdjustments) =
            state.update { it.copy(prayerAdjustments = adjustments) }
        override suspend fun setAdhanAlertMode(mode: AdhanAlertMode) =
            state.update { it.copy(adhanAlertMode = mode) }
        override suspend fun setUse24HourClock(enabled: Boolean) =
            state.update { it.copy(use24HourClock = enabled) }
        override suspend fun setElderFriendlyMode(enabled: Boolean) =
            state.update { it.copy(elderFriendlyMode = enabled) }
        override suspend fun setQuranArabicFontSizeSp(sizeSp: Int) =
            state.update { it.copy(quranArabicFontSizeSp = sizeSp) }
        override suspend fun setShowQuranTranslationByDefault(enabled: Boolean) =
            state.update { it.copy(showQuranTranslationByDefault = enabled) }
        override suspend fun setUseDeviceLocation(enabled: Boolean) =
            state.update { it.copy(useDeviceLocation = enabled) }
        override suspend fun setHasPromptedLocationOnLaunch(prompted: Boolean) =
            state.update { it.copy(hasPromptedLocationOnLaunch = prompted) }
        override suspend fun setManualCityId(cityId: String) =
            state.update { it.copy(manualCityId = cityId, useCustomCoordinates = false) }
        override suspend fun saveCustomLocation(latitude: Double, longitude: Double, label: String?) =
            state.update {
                it.copy(
                    useDeviceLocation = false,
                    useCustomCoordinates = true,
                    customLatitude = latitude,
                    customLongitude = longitude,
                    customLocationLabel = label,
                )
            }
        override suspend fun saveLastGpsLocation(
            latitude: Double,
            longitude: Double,
            altitudeMeters: Double?,
            cityName: String?,
            updatedAtMillis: Long,
        ) = state.update {
            it.copy(
                lastGpsLatitude = latitude,
                lastGpsLongitude = longitude,
                lastGpsAltitudeMeters = altitudeMeters,
                lastGpsCityName = cityName,
                lastGpsUpdatedEpochMillis = updatedAtMillis,
            )
        }
        override suspend fun setPrayerNotificationsEnabled(enabled: Boolean) =
            state.update { it.copy(prayerNotificationsEnabled = enabled) }
        override suspend fun setSurahKahfReminderEnabled(enabled: Boolean) =
            state.update { it.copy(surahKahfReminderEnabled = enabled) }
        override suspend fun resetAllToDefaults() {
            state.value = AppPreferences()
        }
    }
}
