package com.rahil.islamic.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.tasks.Task
import com.rahil.islamic.domain.model.UserLocation
import com.rahil.islamic.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Location repository backed by Google Play Services Fused Location Provider.
 */
@Singleton
class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationRepository {

    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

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

    @SuppressLint("MissingPermission")
    override suspend fun getCurrentLocation(): Result<UserLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission has not been granted."))
        }

        return runCatching {
            val fineGranted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED
            val priority = if (fineGranted) {
                Priority.PRIORITY_HIGH_ACCURACY
            } else {
                Priority.PRIORITY_BALANCED_POWER_ACCURACY
            }
            val request = CurrentLocationRequest.Builder()
                .setPriority(priority)
                .setGranularity(
                    if (fineGranted) Granularity.GRANULARITY_FINE else Granularity.GRANULARITY_PERMISSION_LEVEL,
                )
                .setDurationMillis(10_000L)
                .setMaxUpdateAgeMillis(15_000L)
                .build()

            val cancellationToken = CancellationTokenSource()
            val freshLocation = runCatching {
                fusedClient
                    .getCurrentLocation(request, cancellationToken.token)
                    .awaitResult(onCancel = { cancellationToken.cancel() })
            }.getOrNull()

            val cachedLocation = runCatching { fusedClient.lastLocation.awaitResult() }.getOrNull()
            val resolvedLocation = selectMoreAccurateLocation(freshLocation, cachedLocation)
                ?: error("Unable to determine device location. Ensure location services are enabled.")

            val cityName = resolveCityName(resolvedLocation)
            UserLocation(
                latitude = resolvedLocation.latitude,
                longitude = resolvedLocation.longitude,
                altitudeMeters = resolvedLocation.altitude,
                cityName = cityName,
            )
        }
    }

    private fun selectMoreAccurateLocation(fresh: Location?, cached: Location?): Location? {
        if (fresh == null) return cached
        if (cached == null) return fresh
        val recentAgeMs = 120_000L
        val ageDelta = fresh.time - cached.time
        return if (cached.hasAccuracy() && fresh.hasAccuracy() && cached.accuracy < fresh.accuracy && ageDelta < recentAgeMs) {
            cached
        } else {
            fresh
        }
    }

    private suspend fun resolveCityName(location: Location): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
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
