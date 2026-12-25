package com.bootscreen.hidaya.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolveException
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Multi-provider location repository backed by Fused Location Provider with fast timeouts
 * and native Android [LocationManager] fallback for broad device compatibility.
 */
@Singleton
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationRepository {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    private val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    override fun hasLocationPermission(): Boolean {
        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return coarseGranted || fineGranted
    }

    override fun isLocationServicesEnabled(): Boolean {
        val lm = locationManager ?: return true
        return LocationManagerCompat.isLocationEnabled(lm)
    }

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): Result<UserLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(
                LocationResolveException(
                    reason = LocationFailureReason.PERMISSION_DENIED,
                    message = "Location permission has not been granted.",
                ),
            )
        }

        if (!isLocationServicesEnabled()) {
            return Result.failure(
                LocationResolveException(
                    reason = LocationFailureReason.GPS_DISABLED,
                    message = "Device location services (GPS) are turned off.",
                ),
            )
        }

        return runCatching {
            val fineGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED

            var bestLocation: Location? = null

            if (fineGranted) {
                bestLocation = queryFusedCurrentLocation(
                    priority = Priority.PRIORITY_HIGH_ACCURACY,
                    granularity = Granularity.GRANULARITY_FINE,
                    timeoutMs = 5_000L,
                )
            }

            if (bestLocation == null) {
                bestLocation = queryFusedCurrentLocation(
                    priority = Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    granularity = Granularity.GRANULARITY_PERMISSION_LEVEL,
                    timeoutMs = 4_500L,
                )
            }

            val fusedCached = withTimeoutOrNull(1_800L) {
                runCatching { fusedClient.lastLocation.awaitResult() }.getOrNull()
            }
            bestLocation = selectMoreAccurateLocation(bestLocation, fusedCached)

            if (bestLocation == null) {
                bestLocation = queryPlatformCurrentLocation(fineGranted = fineGranted)
            }

            if (bestLocation == null) {
                bestLocation = queryBestPlatformLastKnown()
            }

            val resolvedLocation = bestLocation
                ?: throw LocationResolveException(
                    reason = if (!isLocationServicesEnabled()) {
                        LocationFailureReason.GPS_DISABLED
                    } else {
                        LocationFailureReason.TIMEOUT
                    },
                    message = if (!isLocationServicesEnabled()) {
                        "Location services are turned off in device settings."
                    } else {
                        "Location request timed out. Move near a window or select a city manually."
                    },
                )

            val cityName = withTimeoutOrNull(2_500L) {
                resolveCityName(resolvedLocation)
            } ?: PresetCities.nearestCityLabel(resolvedLocation.latitude, resolvedLocation.longitude)
            UserLocation(
                latitude = resolvedLocation.latitude,
                longitude = resolvedLocation.longitude,
                altitudeMeters = resolvedLocation.altitude,
                cityName = cityName,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun queryFusedCurrentLocation(
        priority: Int,
        granularity: Int,
        timeoutMs: Long,
    ): Location? = withTimeoutOrNull(timeoutMs + 1_000L) {
        val cancellationToken = CancellationTokenSource()
        val request = CurrentLocationRequest.Builder()
            .setPriority(priority)
            .setGranularity(granularity)
            .setDurationMillis(timeoutMs)
            .setMaxUpdateAgeMillis(60_000L)
            .build()
        runCatching {
            fusedClient
                .getCurrentLocation(request, cancellationToken.token)
                .awaitResult(onCancel = { cancellationToken.cancel() })
        }.getOrNull()
    }

    @SuppressLint("MissingPermission")
    private suspend fun queryPlatformCurrentLocation(fineGranted: Boolean): Location? {
        val lm = locationManager ?: return null
        val providers = buildList {
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            if (fineGranted && lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
        }
        for (provider in providers) {
            val loc = withTimeoutOrNull(3_500L) {
                suspendCancellableCoroutine { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        LocationManagerCompat.getCurrentLocation(
                            lm,
                            provider,
                            signal,
                            ContextCompat.getMainExecutor(context),
                        ) { location ->
                            if (cont.isActive) cont.resume(location)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
            if (loc != null) return loc
        }
        return null
    }

    @SuppressLint("MissingPermission")
    private fun queryBestPlatformLastKnown(): Location? {
        val lm = locationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        val maxAgeMs = 6L * 60L * 60L * 1000L
        val now = System.currentTimeMillis()
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
            if (candidate != null && (candidate.time <= 0L || (now - candidate.time) <= maxAgeMs)) {
                best = selectMoreAccurateLocation(best, candidate)
            }
        }
        return best
    }

    private fun selectMoreAccurateLocation(first: Location?, second: Location?): Location? {
        if (first == null) return second
        if (second == null) return first
        val recentAgeMs = 120_000L
        val ageDelta = first.time - second.time
        return if (second.hasAccuracy() && first.hasAccuracy() &&
            second.accuracy < first.accuracy && ageDelta < recentAgeMs
        ) {
            second
        } else if (second.time > first.time + recentAgeMs) {
            second
        } else {
            first
        }
    }

    private suspend fun resolveCityName(location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                runCatching {
                    geocoder.getFromLocation(
                        location.latitude,
                        location.longitude,
                        1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) {
                                if (cont.isActive) cont.resume(addresses.firstOrNull()?.extractLocality())
                            }

                            override fun onError(errorMessage: String?) {
                                if (cont.isActive) cont.resume(null)
                            }
                        },
                    )
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching {
                    geocoder.getFromLocation(location.latitude, location.longitude, 1)
                        ?.firstOrNull()
                        ?.extractLocality()
                }.getOrNull()
            }
        }
    }

    private fun Address.extractLocality(): String? {
        val district = subLocality?.takeIf { it.isNotBlank() && it != locality }
        val city = locality ?: subAdminArea ?: adminArea
        return listOfNotNull(district, city, countryName)
            .distinct()
            .takeIf { it.isNotEmpty() }
            ?.joinToString(", ")
    }

    private suspend fun <T> Task<T>.awaitResult(
        onCancel: (() -> Unit)? = null,
    ): T? = suspendCancellableCoroutine { cont ->
        cont.invokeOnCancellation { onCancel?.invoke() }
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { exception ->
            if (cont.isActive) cont.resumeWithException(exception)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
