package com.bootscreen.hidaya.data.tools

import com.bootscreen.hidaya.domain.model.NearbyMosque
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * Pure Kotlin distance, bearing, and OpenStreetMap JSON parsers for nearby mosque lookup.
 */
object MosqueLocatorMath {
    private const val EARTH_RADIUS_KM = 6371.0

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2.0).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2.0).pow(2)
        val c = 2.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    fun initialBearingDegrees(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val phi1 = Math.toRadians(lat1)
        val phi2 = Math.toRadians(lat2)
        val dLambda = Math.toRadians(lon2 - lon1)
        val y = sin(dLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(dLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun compassLabel(bearingDegrees: Double): String {
        val directions = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val idx = ((bearingDegrees + 22.5) / 45.0).toInt() and 7
        return directions[idx]
    }

    fun formatDistance(distanceKm: Double): String = if (distanceKm < 1.0) {
        "${(distanceKm * 1000.0).roundToInt().coerceAtLeast(10)} m"
    } else {
        String.format(Locale.US, "%.1f km", distanceKm)
    }

    fun parsePhotonFeatures(
        jsonText: String,
        originLat: Double,
        originLon: Double,
    ): List<NearbyMosque> {
        val root = runCatching { Json.parseToJsonElement(jsonText).jsonObject }.getOrNull() ?: return emptyList()
        val features = root["features"]?.jsonArray ?: return emptyList()
        return features.mapNotNull { featureElem ->
            val feature = runCatching { featureElem.jsonObject }.getOrNull() ?: return@mapNotNull null
            val props = feature["properties"]?.jsonObject ?: return@mapNotNull null
            val coords = feature["geometry"]?.jsonObject?.get("coordinates")?.jsonArray ?: return@mapNotNull null
            if (coords.size < 2) return@mapNotNull null
            val lon = coords[0].jsonPrimitive.doubleOrNull ?: return@mapNotNull null
            val lat = coords[1].jsonPrimitive.doubleOrNull ?: return@mapNotNull null

            val osmValue = props["osm_value"]?.jsonPrimitive?.contentOrNull.orEmpty().lowercase(Locale.US)
            val name = props["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Mosque"
            val looksReligious = osmValue in setOf("place_of_worship", "mosque", "") ||
                name.contains("mosque", ignoreCase = true) ||
                name.contains("masjid", ignoreCase = true) ||
                name.contains("jami", ignoreCase = true)
            if (!looksReligious) return@mapNotNull null

            val addressParts = listOfNotNull(
                props["street"]?.jsonPrimitive?.contentOrNull,
                props["district"]?.jsonPrimitive?.contentOrNull,
                props["city"]?.jsonPrimitive?.contentOrNull,
                props["country"]?.jsonPrimitive?.contentOrNull,
            ).filter { it.isNotBlank() }.distinct()

            NearbyMosque(
                name = name,
                address = addressParts.joinToString(", ").ifBlank {
                    String.format(Locale.US, "%.4f, %.4f", lat, lon)
                },
                latitude = lat,
                longitude = lon,
                distanceKm = haversineKm(originLat, originLon, lat, lon),
                bearingDegrees = initialBearingDegrees(originLat, originLon, lat, lon),
            )
        }
    }

    fun parseNominatimArray(
        jsonText: String,
        originLat: Double,
        originLon: Double,
    ): List<NearbyMosque> {
        val array = runCatching { Json.parseToJsonElement(jsonText).jsonArray }.getOrNull() ?: return emptyList()
        return array.mapNotNull { elem ->
            val obj = runCatching { elem.jsonObject }.getOrNull() ?: return@mapNotNull null
            val lat = obj["lat"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            val lon = obj["lon"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull() ?: return@mapNotNull null
            val display = obj["display_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                ?: display.substringBefore(",").ifBlank { "Mosque" }

            NearbyMosque(
                name = name,
                address = display.substringAfter(", ", display).take(90),
                latitude = lat,
                longitude = lon,
                distanceKm = haversineKm(originLat, originLon, lat, lon),
                bearingDegrees = initialBearingDegrees(originLat, originLon, lat, lon),
            )
        }
    }
}

/**
 * Discovers the nearest mosques around user coordinates using OpenStreetMap Photon and Nominatim APIs.
 */
@Singleton
class MosqueFinderRepository @Inject constructor() {

    suspend fun findNearestMosques(
        latitude: Double,
        longitude: Double,
        maxRadiusKm: Double = 25.0,
    ): Result<List<NearbyMosque>> = withContext(Dispatchers.IO) {
        runCatching {
            val combined = coroutineScope {
                val photonMosque = async { queryPhoton("mosque", latitude, longitude) }
                val photonMasjid = async { queryPhoton("masjid", latitude, longitude) }
                photonMosque.await() + photonMasjid.await()
            }.ifEmpty {
                queryNominatim(latitude, longitude)
            }

            combined
                .filter { it.distanceKm <= maxRadiusKm }
                .distinctBy {
                    "${(it.latitude * 2_000).roundToInt()}_${(it.longitude * 2_000).roundToInt()}_${it.name.lowercase(Locale.US)}"
                }
                .sortedBy { it.distanceKm }
                .take(30)
        }
    }

    private fun queryPhoton(query: String, lat: Double, lon: Double): List<NearbyMosque> {
        val q = URLEncoder.encode(query, "UTF-8")
        val url = "https://photon.komoot.io/api/?q=$q&osm_tag=amenity:place_of_worship&lat=$lat&lon=$lon&limit=20"
        return runCatching {
            val json = fetchString(url)
            MosqueLocatorMath.parsePhotonFeatures(json, lat, lon)
        }.getOrDefault(emptyList())
    }

    private fun queryNominatim(lat: Double, lon: Double): List<NearbyMosque> {
        val delta = 0.14
        val left = lon - delta
        val right = lon + delta
        val top = lat + delta
        val bottom = lat - delta
        val url = "https://nominatim.openstreetmap.org/search?format=jsonv2&q=mosque&lat=$lat&lon=$lon&bounded=1&viewbox=$left,$top,$right,$bottom&limit=20"
        val json = fetchString(url)
        return MosqueLocatorMath.parseNominatimArray(json, lat, lon)
    }

    private fun fetchString(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 9_000
            readTimeout = 9_000
            setRequestProperty("User-Agent", "HidayaApp/1.0 (https://github.com/rahilanw4r/islamic)")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code while querying nearby mosques")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
