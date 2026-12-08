package com.rahil.islamic.feature.qibla

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.domain.QiblaCalculator
import com.rahil.islamic.domain.model.CompassAccuracy
import com.rahil.islamic.domain.model.DistanceUnit
import com.rahil.islamic.domain.repository.CompassRepository
import com.rahil.islamic.domain.repository.LocationRepository
import com.rahil.islamic.domain.repository.QiblaPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel managing location resolution, live compass sensor readings,
 * Qibla bearing/distance computation, and unit preferences.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QiblaViewModel @Inject constructor(
    private val locationRepository: LocationRepository,
    private val compassRepository: CompassRepository,
    private val preferencesRepository: QiblaPreferencesRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        QiblaUiState(
            permissionStatus = if (locationRepository.hasLocationPermission()) {
                LocationPermissionStatus.GRANTED
            } else {
                LocationPermissionStatus.NEEDS_EXPLANATION
            },
            hasMagnetometer = compassRepository.isCompassSensorAvailable(),
        ),
    )

    /** Observable state for [QiblaScreen]. */
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        observeCompassSensor()
        if (locationRepository.hasLocationPermission()) {
            refreshLocation()
        }
    }

    /** Called after the runtime location permission dialog resolves. */
    fun onPermissionResult(granted: Boolean) {
        if (granted || locationRepository.hasLocationPermission()) {
            _uiState.update {
                it.copy(
                    permissionStatus = LocationPermissionStatus.GRANTED,
                    locationError = null,
                )
            }
            refreshLocation()
        } else {
            _uiState.update {
                it.copy(
                    permissionStatus = LocationPermissionStatus.DENIED,
                    isLoadingLocation = false,
                )
            }
        }
    }

    /** Fetches current device coordinates and recalculates Qibla bearing and distance. */
    fun refreshLocation() {
        if (!locationRepository.hasLocationPermission()) {
            _uiState.update { it.copy(permissionStatus = LocationPermissionStatus.NEEDS_EXPLANATION) }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingLocation = true, locationError = null) }
            locationRepository.getCurrentLocation()
                .onSuccess { location ->
                    val info = QiblaCalculator.calculate(
                        latitude = location.latitude,
                        longitude = location.longitude,
                    )
                    _uiState.update { current ->
                        val aligned = current.hasMagnetometer && QiblaCalculator.isAligned(
                            qiblaBearingDegrees = info.bearingDegrees,
                            deviceAzimuthDegrees = current.deviceAzimuthDegrees,
                        )
                        val offset = QiblaCalculator.shortestSignedAngleDelta(
                            fromDegrees = current.deviceAzimuthDegrees,
                            toDegrees = info.bearingDegrees,
                        )
                        current.copy(
                            permissionStatus = LocationPermissionStatus.GRANTED,
                            isLoadingLocation = false,
                            locationError = null,
                            userLocation = location,
                            qiblaInfo = info,
                            isAligned = aligned,
                            alignmentOffsetDegrees = offset,
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLoadingLocation = false,
                            locationError = error.message ?: "Could not determine your location.",
                        )
                    }
                }
        }
    }

    /** Toggles distance display between kilometres and miles. */
    fun toggleDistanceUnit() {
        val next = when (_uiState.value.distanceUnit) {
            DistanceUnit.KM -> DistanceUnit.MILES
            DistanceUnit.MILES -> DistanceUnit.KM
        }
        viewModelScope.launch {
            preferencesRepository.setDistanceUnit(next)
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            preferencesRepository.distanceUnit.collect { unit ->
                _uiState.update { it.copy(distanceUnit = unit) }
            }
        }
    }

    private fun observeCompassSensor() {
        viewModelScope.launch {
            _uiState
                .map { state ->
                    val loc = state.userLocation
                    Triple(loc?.latitude, loc?.longitude, loc?.altitudeMeters)
                }
                .distinctUntilChanged()
                .flatMapLatest { (lat, lon, alt) ->
                    compassRepository.observeCompass(
                        latitude = lat,
                        longitude = lon,
                        altitudeMeters = alt,
                    )
                }
                .collect { reading ->
                    _uiState.update { current ->
                        val bearing = current.qiblaInfo?.bearingDegrees
                        val aligned = bearing != null &&
                            reading.hasMagnetometer &&
                            reading.accuracy != CompassAccuracy.UNAVAILABLE &&
                            QiblaCalculator.isAligned(
                                qiblaBearingDegrees = bearing,
                                deviceAzimuthDegrees = reading.azimuthDegrees,
                            )
                        val offset = bearing?.let {
                            QiblaCalculator.shortestSignedAngleDelta(
                                fromDegrees = reading.azimuthDegrees,
                                toDegrees = it,
                            )
                        } ?: 0.0
                        current.copy(
                            deviceAzimuthDegrees = reading.azimuthDegrees,
                            compassAccuracy = reading.accuracy,
                            hasMagnetometer = reading.hasMagnetometer,
                            isAligned = aligned,
                            alignmentOffsetDegrees = offset,
                        )
                    }
                }
        }
    }
}
