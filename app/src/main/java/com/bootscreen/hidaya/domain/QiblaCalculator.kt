package com.bootscreen.hidaya.domain

import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Result of a Qibla calculation from a geographic coordinate to the Kaaba.
 *
 * @property bearingDegrees True-north clockwise bearing in degrees `[0.0, 360.0)`.
 * @property distanceKm Great-circle distance to the Kaaba in kilometres.
 */
data class QiblaInfo(
    val bearingDegrees: Double,
    val distanceKm: Double,
)

/**
 * Pure Kotlin calculator for Qibla bearing, great-circle distance to the Kaaba,
 * circular angle smoothing, and alignment detection.
 */
object QiblaCalculator {

    /** Latitude of the Kaaba in decimal degrees. */
    const val KAABA_LAT: Double = 21.4225

    /** Longitude of the Kaaba in decimal degrees. */
    const val KAABA_LON: Double = 39.8262

    /** Mean Earth radius in kilometres used for Haversine distance. */
    const val EARTH_RADIUS_KM: Double = 6371.0

    /** Conversion factor from kilometres to statute miles. */
    const val KM_TO_MILES: Double = 0.621371

    /** Default angular tolerance in degrees for Qibla alignment haptics. */
    const val ALIGNMENT_THRESHOLD_DEGREES: Double = 3.0

    /**
     * Computes both the true-north bearing and great-circle distance from
     * ([latitude], [longitude]) to the Kaaba.
     */
    fun calculate(latitude: Double, longitude: Double): QiblaInfo {
        return QiblaInfo(
            bearingDegrees = calculateBearingDegrees(latitude, longitude),
            distanceKm = calculateDistanceKm(latitude, longitude),
        )
    }

    /**
     * Computes the initial forward azimuth (true-north bearing in `[0.0, 360.0)`)
     * from ([latitude], [longitude]) to the Kaaba.
     */
    fun calculateBearingDegrees(latitude: Double, longitude: Double): Double {
        if (latitude == KAABA_LAT && longitude == KAABA_LON) {
            return 0.0
        }
        val phi1 = Math.toRadians(latitude)
        val lambda1 = Math.toRadians(longitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val lambda2 = Math.toRadians(KAABA_LON)

        val dLon = lambda2 - lambda1
        val y = sin(dLon) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLon)
        return normalizeAngle(Math.toDegrees(atan2(y, x)))
    }

    /**
     * Computes the Haversine distance in kilometres from ([latitude], [longitude])
     * to the Kaaba.
     */
    fun calculateDistanceKm(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val lambda1 = Math.toRadians(longitude)
        val phi2 = Math.toRadians(KAABA_LAT)
        val lambda2 = Math.toRadians(KAABA_LON)

        val dLat = phi2 - phi1
        val dLon = lambda2 - lambda1
        val sinLat = sin(dLat / 2.0)
        val sinLon = sin(dLon / 2.0)
        val a = (sinLat * sinLat + cos(phi1) * cos(phi2) * sinLon * sinLon)
            .coerceIn(0.0, 1.0)
        return 2.0 * EARTH_RADIUS_KM * asin(sqrt(a))
    }

    /** Converts [distanceKm] into statute miles. */
    fun kmToMiles(distanceKm: Double): Double = distanceKm * KM_TO_MILES

    /** Normalizes any angle in degrees into `[0.0, 360.0)`. */
    fun normalizeAngle(degrees: Double): Double {
        val mod = degrees % 360.0
        return if (mod < 0.0) mod + 360.0 else mod
    }

    /**
     * Returns the signed shortest angular difference from [fromDegrees] to [toDegrees]
     * in the range `(-180.0, 180.0]`. Positive values indicate clockwise rotation.
     */
    fun shortestSignedAngleDelta(fromDegrees: Double, toDegrees: Double): Double {
        var delta = normalizeAngle(toDegrees) - normalizeAngle(fromDegrees)
        if (delta > 180.0) delta -= 360.0
        if (delta <= -180.0) delta += 360.0
        return delta
    }

    /**
     * Returns true when the device heading [deviceAzimuthDegrees] is within
     * [thresholdDegrees] of [qiblaBearingDegrees], accounting for 359 to 0 wraparound.
     */
    fun isAligned(
        qiblaBearingDegrees: Double,
        deviceAzimuthDegrees: Double,
        thresholdDegrees: Double = ALIGNMENT_THRESHOLD_DEGREES,
    ): Boolean {
        return abs(shortestSignedAngleDelta(deviceAzimuthDegrees, qiblaBearingDegrees)) <= thresholdDegrees
    }

    /**
     * Applies a wraparound-safe low-pass filter on compass angles.
     *
     * @param alpha Smoothing factor in `(0.0, 1.0]`; smaller values smooth more aggressively.
     */
    fun smoothAngleDegrees(
        previousDegrees: Double,
        targetDegrees: Double,
        alpha: Float,
    ): Double {
        val clampedAlpha = alpha.coerceIn(0f, 1f).toDouble()
        val delta = shortestSignedAngleDelta(previousDegrees, targetDegrees)
        return normalizeAngle(previousDegrees + clampedAlpha * delta)
    }

    /** Returns an 8-wind cardinal label (e.g. "N", "NW", "E") for [degrees]. */
    fun cardinalDirection(degrees: Double): String {
        val directions = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((normalizeAngle(degrees) + 22.5) / 45.0).toInt() % directions.size
        return directions[index]
    }
}
