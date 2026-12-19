package com.bootscreen.hidaya.domain.model

/**
 * Geographic location resolved for Qibla and prayer calculations.
 */
data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double = 0.0,
    val cityName: String? = null,
)

/**
 * Sensor reliability states reported by the device compass.
 */
enum class CompassAccuracy {
    HIGH,
    MEDIUM,
    LOW,
    UNRELIABLE,
    UNAVAILABLE,
}

/**
 * Live device heading reading corrected for magnetic declination when coordinates are known.
 */
data class CompassReading(
    val azimuthDegrees: Double,
    val accuracy: CompassAccuracy,
    val hasMagnetometer: Boolean,
)

/**
 * Display unit for distance to the Kaaba.
 */
enum class DistanceUnit {
    KM,
    MILES,
}
