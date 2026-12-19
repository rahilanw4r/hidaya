package com.bootscreen.hidaya.feature.qibla

import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.QiblaInfo
import com.bootscreen.hidaya.domain.model.CompassAccuracy
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.UserLocation

/** Permission status for location access on the Qibla screen. */
enum class LocationPermissionStatus {
    NEEDS_EXPLANATION,
    DENIED,
    GRANTED,
}

/**
 * Immutable UI state for [QiblaScreen].
 */
data class QiblaUiState(
    val permissionStatus: LocationPermissionStatus = LocationPermissionStatus.NEEDS_EXPLANATION,
    val isLoadingLocation: Boolean = false,
    val locationServicesEnabled: Boolean = true,
    val locationFailureReason: LocationFailureReason? = null,
    val locationError: String? = null,
    val locationSource: LocationSource = LocationSource.LIVE_GPS,
    val userLocation: UserLocation? = null,
    val qiblaInfo: QiblaInfo? = null,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val deviceAzimuthDegrees: Double = 0.0,
    val compassAccuracy: CompassAccuracy = CompassAccuracy.MEDIUM,
    val hasMagnetometer: Boolean = true,
    val isAligned: Boolean = false,
    val alignmentOffsetDegrees: Double = 0.0,
)
