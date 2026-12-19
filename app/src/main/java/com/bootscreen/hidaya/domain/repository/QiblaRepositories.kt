package com.bootscreen.hidaya.domain.repository

import com.bootscreen.hidaya.domain.model.CompassReading
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.UserLocation
import kotlinx.coroutines.flow.Flow

/**
 * Provides device location and permission status for Qibla and prayer times.
 */
interface LocationRepository {
    /** Returns true if coarse or fine location permission is currently granted. */
    fun hasLocationPermission(): Boolean

    /** Returns true if device-wide Location Services (GPS/network location) are turned on. */
    fun isLocationServicesEnabled(): Boolean = true

    /** Resolves the user's current approximate or fine location and optional city label. */
    suspend fun getCurrentLocation(): Result<UserLocation>
}

/**
 * Streams live true-north device azimuth readings from device orientation sensors.
 */
interface CompassRepository {
    /** Returns true when a rotation vector or magnetometer sensor is available. */
    fun isCompassSensorAvailable(): Boolean

    /**
     * Emits smoothed device azimuth updates in `[0.0, 360.0)`.
     * When [latitude] and [longitude] are supplied, applies magnetic declination correction.
     */
    fun observeCompass(
        latitude: Double?,
        longitude: Double?,
        altitudeMeters: Double?,
    ): Flow<CompassReading>
}

/**
 * Persists user display preferences for the Qibla screen.
 */
interface QiblaPreferencesRepository {
    /** Stream of the selected distance display unit. */
    val distanceUnit: Flow<DistanceUnit>

    /** Persists the selected [unit]. */
    suspend fun setDistanceUnit(unit: DistanceUnit)
}
