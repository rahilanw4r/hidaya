package com.rahil.islamic.feature.qibla

import com.rahil.islamic.domain.model.CompassAccuracy
import com.rahil.islamic.domain.model.CompassReading
import com.rahil.islamic.domain.model.DistanceUnit
import com.rahil.islamic.domain.model.UserLocation
import com.rahil.islamic.domain.repository.CompassRepository
import com.rahil.islamic.domain.repository.LocationRepository
import com.rahil.islamic.domain.repository.QiblaPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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

        val viewModel = QiblaViewModel(locationRepo, compassRepo, prefsRepo)
        advanceUntilIdle()

        locationRepo.permissionGranted = true
        viewModel.onPermissionResult(granted = true)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(LocationPermissionStatus.GRANTED, state.permissionStatus)
        assertNotNull(state.qiblaInfo)
        assertEquals(280.07, state.qiblaInfo!!.bearingDegrees, 0.25)
        assertTrue(state.isAligned)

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
        )

        advanceUntilIdle()
        assertEquals(DistanceUnit.KM, viewModel.uiState.value.distanceUnit)

        viewModel.toggleDistanceUnit()
        advanceUntilIdle()
        assertEquals(DistanceUnit.MILES, viewModel.uiState.value.distanceUnit)
    }

    private class FakeLocationRepository(
        var permissionGranted: Boolean,
        private val locationResult: Result<UserLocation> = Result.success(
            UserLocation(latitude = 51.5074, longitude = -0.1278, cityName = "London, UK"),
        ),
    ) : LocationRepository {
        override fun hasLocationPermission(): Boolean = permissionGranted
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
}
