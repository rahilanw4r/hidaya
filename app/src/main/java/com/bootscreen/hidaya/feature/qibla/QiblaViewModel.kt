package com.bootscreen.hidaya.feature.qibla

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.QiblaCalculator
import com.bootscreen.hidaya.domain.model.CompassAccuracy
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.CompassRepository
import com.bootscreen.hidaya.domain.repository.LocationRepository
import com.bootscreen.hidaya.domain.repository.QiblaPreferencesRepository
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
    private val appPreferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    private var latestPrefs: AppPreferences = AppPreferences()
    private var liveGpsLocation: UserLocation? = null

    private val _uiState = MutableStateFlow(
        QiblaUiState(
            permissionStatus = if (locationRepository.hasLocationPermission()) {
                LocationPermissionStatus.GRANTED
            } else {
                LocationPermissionStatus.NEEDS_EXPLANATION
            },
            locationServicesEnabled = locationRepository.isLocationServicesEnabled(),
            hasMagnetometer = compassRepository.isCompassSensorAvailable(),
        ),
    )

    /** Observable state for [QiblaScreen]. */
    val uiState: StateFlow<QiblaUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
        observeCompassSensor()
        observeAppPreferences()
    }

    /** Refreshes permission and GPS service state when returning from Android Settings. */
    fun onResumeLifecycle() {
        val hasPerm = locationRepository.hasLocationPermission()
        val servicesOn = locationRepository.isLocationServicesEnabled()
        val prev = _uiState.value
        val becamePermitted = prev.permissionStatus != LocationPermissionStatus.GRANTED && hasPerm
        val servicesRestored = !prev.locationServicesEnabled && servicesOn
        _uiState.update { it.copy(locationServicesEnabled = servicesOn) }
        if (latestPrefs.useDeviceLocation && hasPerm && (becamePermitted || servicesRestored || liveGpsLocation == null)) {
            refreshLocation()
        }
    }

    /** Switches Qibla to use the saved manual city / custom coordinates instead of blocking on GPS. */
    fun useManualCityFallback() {
        viewModelScope.launch {
            appPreferencesRepository.setUseDeviceLocation(false)
        }
    }

    /** Called after the runtime location permission dialog resolves. */
    fun onPermissionResult(granted: Boolean) {
        if (granted || locationRepository.hasLocationPermission()) {
            _uiState.update {
                it.copy(
                    permissionStatus = LocationPermissionStatus.GRANTED,
                    locationFailureReason = null,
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
        if (!latestPrefs.useDeviceLocation) {
            applyResolvedLocation(LocationResolver.resolve(latestPrefs))
            return
        }

        if (!locationRepository.hasLocationPermission()) {
            _uiState.update {
                it.copy(
                    permissionStatus = LocationPermissionStatus.NEEDS_EXPLANATION,
                    locationFailureReason = LocationFailureReason.PERMISSION_DENIED,
                )
            }
            return
        }

        val servicesOn = locationRepository.isLocationServicesEnabled()
        _uiState.update { it.copy(locationServicesEnabled = servicesOn) }
        if (!servicesOn) {
            applyGpsUnavailableState(
                reason = LocationFailureReason.GPS_DISABLED,
                message = "Device Location Services (GPS) are turned off.",
            )
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    permissionStatus = LocationPermissionStatus.GRANTED,
                    isLoadingLocation = true,
                    locationFailureReason = null,
                    locationError = null,
                )
            }
            locationRepository.getCurrentLocation()
                .onSuccess { location ->
                    liveGpsLocation = location
                    appPreferencesRepository.saveLastGpsLocation(
                        latitude = location.latitude,
                        longitude = location.longitude,
                        altitudeMeters = location.altitudeMeters,
                        cityName = location.cityName,
                    )
                    applyResolvedLocation(
                        LocationResolver.resolve(latestPrefs, liveGps = location),
                    )
                }
                .onFailure { error ->
                    applyGpsUnavailableState(
                        reason = LocationResolver.classifyError(error),
                        message = error.message ?: "Could not determine your location.",
                    )
                }
        }
    }

    private fun observeAppPreferences() {
        viewModelScope.launch {
            appPreferencesRepository.preferences.collect { prefs ->
                latestPrefs = prefs
                if (!prefs.useDeviceLocation) {
                    applyResolvedLocation(LocationResolver.resolve(prefs))
                } else if (locationRepository.hasLocationPermission()) {
                    if (prefs.lastGpsLatitude != null && prefs.lastGpsLongitude != null && liveGpsLocation == null) {
                        applyResolvedLocation(LocationResolver.resolve(prefs, liveGps = null))
                    }
                    if (liveGpsLocation == null) {
                        refreshLocation()
                    }
                } else if (prefs.lastGpsLatitude != null && prefs.lastGpsLongitude != null) {
                    // Preserve last known GPS coordinates even if permission was temporarily revoked,
                    // while keeping permission state intact when user hasn't switched to manual.
                    _uiState.update {
                        it.copy(permissionStatus = LocationPermissionStatus.NEEDS_EXPLANATION)
                    }
                }
            }
        }
    }

    private fun applyGpsUnavailableState(reason: LocationFailureReason, message: String) {
        val hasCachedGps = LocationResolver.validateCoordinates(
            latestPrefs.lastGpsLatitude,
            latestPrefs.lastGpsLongitude,
        )
        if (hasCachedGps) {
            val resolved = LocationResolver.resolve(latestPrefs, liveGps = null)
            applyResolvedLocation(resolved)
        }
        _uiState.update {
            it.copy(
                permissionStatus = if (reason == LocationFailureReason.PERMISSION_DENIED) {
                    LocationPermissionStatus.DENIED
                } else {
                    LocationPermissionStatus.GRANTED
                },
                isLoadingLocation = false,
                locationServicesEnabled = locationRepository.isLocationServicesEnabled(),
                locationFailureReason = reason,
                locationError = message,
            )
        }
    }

    private fun applyResolvedLocation(resolved: com.bootscreen.hidaya.domain.ResolvedLocation) {
        val location = resolved.toUserLocation()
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
                locationServicesEnabled = locationRepository.isLocationServicesEnabled(),
                locationError = null,
                locationFailureReason = null,
                locationSource = resolved.source,
                userLocation = location,
                qiblaInfo = info,
                isAligned = aligned,
                alignmentOffsetDegrees = offset,
            )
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
