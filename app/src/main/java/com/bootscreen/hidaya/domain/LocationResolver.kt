package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.AppPreferences
import java.time.ZoneId
import java.util.Locale
import kotlin.math.abs

/** Categorized failure reasons from device location lookups. */
enum class LocationFailureReason {
    PERMISSION_DENIED,
    GPS_DISABLED,
    TIMEOUT,
    SERVICE_UNAVAILABLE,
}

/** Structured exception thrown by [com.bootscreen.hidaya.domain.repository.LocationRepository.getCurrentLocation]. */
class LocationResolveException(
    val reason: LocationFailureReason,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause)

/** Origin of the active coordinates used across Prayer Times, Qibla, Calendar, and Mosques. */
enum class LocationSource {
    LIVE_GPS,
    CACHED_GPS,
    PRESET_CITY,
    CUSTOM_COORDINATES,
}

/** Effective resolved coordinates, human-readable label, timezone, and provenance. */
data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Double? = null,
    val label: String,
    val zoneId: ZoneId,
    val source: LocationSource,
    val isUsingFallback: Boolean = false,
) {
    fun toUserLocation(): UserLocation = UserLocation(
        latitude = latitude,
        longitude = longitude,
        altitudeMeters = altitudeMeters ?: 0.0,
        cityName = label,
    )
}

/** Pure helpers for validating custom coordinates and resolving active app location uniformly. */
object LocationResolver {

    /** Validates latitude in `[-90, 90]` and longitude in `[-180, 180]`, rejecting NaN/infinite. */
    fun validateCoordinates(latitude: Double?, longitude: Double?): Boolean {
        if (latitude == null || longitude == null) return false
        if (!latitude.isFinite() || !longitude.isFinite()) return false
        return latitude in -90.0..90.0 && longitude in -180.0..180.0
    }

    /** Formats latitude/longitude cleanly with hemisphere markers (e.g. `23.81°N, 90.41°E`). */
    fun formatCoordinates(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0.0) "N" else "S"
        val lonDir = if (longitude >= 0.0) "E" else "W"
        return String.format(Locale.US, "%.2f°%s, %.2f°%s", abs(latitude), latDir, abs(longitude), lonDir)
    }

    /**
     * Resolves active location consistently across all features:
     * 1. In GPS mode: prefers live GPS fix, then persisted last-valid GPS snapshot, then manual fallback.
     * 2. In custom coordinate mode: uses saved custom lat/lon if valid.
     * 3. Otherwise: uses the selected [PresetCities] entry.
     */
    fun resolve(
        prefs: AppPreferences,
        liveGps: UserLocation? = null,
        systemZoneId: ZoneId = ZoneId.systemDefault(),
    ): ResolvedLocation {
        if (prefs.useDeviceLocation) {
            if (liveGps != null && validateCoordinates(liveGps.latitude, liveGps.longitude)) {
                val label = liveGps.cityName?.takeIf { it.isNotBlank() }
                    ?: PresetCities.nearestCityLabel(liveGps.latitude, liveGps.longitude)
                    ?: formatCoordinates(liveGps.latitude, liveGps.longitude)
                return ResolvedLocation(
                    latitude = liveGps.latitude,
                    longitude = liveGps.longitude,
                    altitudeMeters = liveGps.altitudeMeters,
                    label = label,
                    zoneId = systemZoneId,
                    source = LocationSource.LIVE_GPS,
                    isUsingFallback = false,
                )
            }

            if (validateCoordinates(prefs.lastGpsLatitude, prefs.lastGpsLongitude)) {
                val lat = prefs.lastGpsLatitude!!
                val lon = prefs.lastGpsLongitude!!
                val label = prefs.lastGpsCityName?.takeIf { it.isNotBlank() }
                    ?: PresetCities.nearestCityLabel(lat, lon)
                    ?: formatCoordinates(lat, lon)
                return ResolvedLocation(
                    latitude = lat,
                    longitude = lon,
                    altitudeMeters = prefs.lastGpsAltitudeMeters,
                    label = label,
                    zoneId = systemZoneId,
                    source = LocationSource.CACHED_GPS,
                    isUsingFallback = true,
                )
            }
        }

        if (!prefs.useDeviceLocation &&
            prefs.useCustomCoordinates &&
            validateCoordinates(prefs.customLatitude, prefs.customLongitude)
        ) {
            val lat = prefs.customLatitude!!
            val lon = prefs.customLongitude!!
            val label = prefs.customLocationLabel?.takeIf { it.isNotBlank() }
                ?: PresetCities.nearestCityLabel(lat, lon)
                ?: formatCoordinates(lat, lon)
            return ResolvedLocation(
                latitude = lat,
                longitude = lon,
                label = label,
                zoneId = systemZoneId,
                source = LocationSource.CUSTOM_COORDINATES,
                isUsingFallback = false,
            )
        }

        val manualCity = PresetCities.findById(prefs.manualCityId)
        return ResolvedLocation(
            latitude = manualCity.latitude,
            longitude = manualCity.longitude,
            label = manualCity.displayLabel,
            zoneId = ZoneId.of(manualCity.timeZoneId),
            source = LocationSource.PRESET_CITY,
            isUsingFallback = prefs.useDeviceLocation,
        )
    }

    /** Classifies any location lookup throwable into a [LocationFailureReason]. */
    fun classifyError(error: Throwable?): LocationFailureReason {
        return when (error) {
            is LocationResolveException -> error.reason
            is SecurityException -> LocationFailureReason.PERMISSION_DENIED
            else -> {
                val msg = error?.message.orEmpty().lowercase(Locale.US)
                when {
                    "permission" in msg -> LocationFailureReason.PERMISSION_DENIED
                    "disabled" in msg || "turned off" in msg -> LocationFailureReason.GPS_DISABLED
                    "timed out" in msg || "timeout" in msg -> LocationFailureReason.TIMEOUT
                    else -> LocationFailureReason.SERVICE_UNAVAILABLE
                }
            }
        }
    }
}
