package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.UserLocation
import com.bootscreen.hidaya.domain.repository.AppPreferences
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationAndPrayerRepairTest {

    @Test
    fun `preset city catalog includes major global regions including Bangladesh and searches cleanly`() {
        assertTrue(PresetCities.ALL.size >= 60)
        val dhakaMatches = PresetCities.search("dhaka")
        assertTrue(dhakaMatches.any { it.id == "dhaka" && it.timeZoneId == "Asia/Dhaka" })

        val bangladeshCities = PresetCities.search("Bangladesh")
        assertTrue(bangladeshCities.size >= 4)

        assertEquals(PresetCities.DEFAULT, PresetCities.findById("nonexistent_city_xyz"))
    }

    @Test
    fun `offline nearest city helper returns nearby city and rejects distant ocean coords`() {
        val nearDhaka = PresetCities.nearestCityLabel(latitude = 23.85, longitude = 90.40)
        assertEquals("Dhaka, Bangladesh", nearDhaka)

        val midPacific = PresetCities.nearestCityLabel(latitude = 0.0, longitude = -150.0)
        assertNull(midPacific)
    }

    @Test
    fun `coordinate validator enforces bounds and rejects non-finite numbers`() {
        assertTrue(LocationResolver.validateCoordinates(23.8103, 90.4125))
        assertTrue(LocationResolver.validateCoordinates(-90.0, 180.0))
        assertFalse(LocationResolver.validateCoordinates(90.1, 0.0))
        assertFalse(LocationResolver.validateCoordinates(0.0, -180.5))
        assertFalse(LocationResolver.validateCoordinates(Double.NaN, 10.0))
        assertFalse(LocationResolver.validateCoordinates(10.0, Double.POSITIVE_INFINITY))
        assertFalse(LocationResolver.validateCoordinates(null, 10.0))
    }

    @Test
    fun `location resolver prioritizes live GPS then cached GPS before preset fallback`() {
        val prefs = AppPreferences(
            useDeviceLocation = true,
            manualCityId = "makkah",
            lastGpsLatitude = 23.8103,
            lastGpsLongitude = 90.4125,
            lastGpsCityName = "Dhaka, Bangladesh",
        )
        val systemZone = ZoneId.of("Asia/Dhaka")

        val live = LocationResolver.resolve(
            prefs = prefs,
            liveGps = UserLocation(latitude = 51.5074, longitude = -0.1278, cityName = "London, UK"),
            systemZoneId = systemZone,
        )
        assertEquals(LocationSource.LIVE_GPS, live.source)
        assertEquals("London, UK", live.label)
        assertFalse(live.isUsingFallback)

        val cached = LocationResolver.resolve(
            prefs = prefs,
            liveGps = null,
            systemZoneId = systemZone,
        )
        assertEquals(LocationSource.CACHED_GPS, cached.source)
        assertEquals("Dhaka, Bangladesh", cached.label)
        assertTrue(cached.isUsingFallback)
        assertEquals(23.8103, cached.latitude, 0.0001)
    }

    @Test
    fun `location resolver supports custom manual coordinates with user label`() {
        val prefs = AppPreferences(
            useDeviceLocation = false,
            useCustomCoordinates = true,
            customLatitude = 22.3569,
            customLongitude = 91.7832,
            customLocationLabel = "Agrabad, Chattogram",
        )
        val resolved = LocationResolver.resolve(
            prefs = prefs,
            systemZoneId = ZoneId.of("Asia/Dhaka"),
        )
        assertEquals(LocationSource.CUSTOM_COORDINATES, resolved.source)
        assertEquals("Agrabad, Chattogram", resolved.label)
        assertEquals(22.3569, resolved.latitude, 0.0001)
    }

    @Test
    fun `prayer schedule ordering asr madhabs and manual offsets are accurate across timezones`() {
        val dhaka = PresetCities.findById("dhaka")
        val zone = ZoneId.of(dhaka.timeZoneId)
        val sampleDate = ZonedDateTime.of(2026, 6, 15, 10, 0, 0, 0, zone)

        val shafi = PrayerTimeProvider.computeScheduleForDate(
            latitude = dhaka.latitude,
            longitude = dhaka.longitude,
            zoneId = zone,
            date = sampleDate.toLocalDate(),
            method = PrayerCalculationMethod.KARACHI,
            madhab = AsrMadhab.SHAFI,
            highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
            adjustments = PrayerManualAdjustments(),
        )
        val times = shafi.entries.associate { it.type to it.timeEpochMillis }
        assertTrue(times[PrayerType.FAJR]!! < times[PrayerType.SUNRISE]!!)
        assertTrue(times[PrayerType.SUNRISE]!! < times[PrayerType.DHUHR]!!)
        assertTrue(times[PrayerType.DHUHR]!! < times[PrayerType.ASR]!!)
        assertTrue(times[PrayerType.ASR]!! < times[PrayerType.MAGHRIB]!!)
        assertTrue(times[PrayerType.MAGHRIB]!! < times[PrayerType.ISHA]!!)

        val hanafi = PrayerTimeProvider.computeScheduleForDate(
            latitude = dhaka.latitude,
            longitude = dhaka.longitude,
            zoneId = zone,
            date = sampleDate.toLocalDate(),
            method = PrayerCalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            highLatitudeRule = HighLatitudePreference.MIDDLE_OF_THE_NIGHT,
            adjustments = PrayerManualAdjustments(fajrMinutes = 5, maghribMinutes = -3),
        ).entries.associate { it.type to it.timeEpochMillis }

        assertTrue(hanafi[PrayerType.ASR]!! > times[PrayerType.ASR]!!)
        assertEquals(5 * 60_000L, hanafi[PrayerType.FAJR]!! - times[PrayerType.FAJR]!!)
        assertEquals(-3 * 60_000L, hanafi[PrayerType.MAGHRIB]!! - times[PrayerType.MAGHRIB]!!)

        val oslo = PresetCities.findById("oslo")
        val osloSummer = PrayerTimeProvider.computeScheduleForDate(
            latitude = oslo.latitude,
            longitude = oslo.longitude,
            zoneId = ZoneId.of(oslo.timeZoneId),
            date = ZonedDateTime.of(2026, 6, 21, 12, 0, 0, 0, ZoneId.of(oslo.timeZoneId)).toLocalDate(),
            method = PrayerCalculationMethod.MUSLIM_WORLD_LEAGUE,
            madhab = AsrMadhab.SHAFI,
            highLatitudeRule = HighLatitudePreference.SEVENTH_OF_THE_NIGHT,
            adjustments = PrayerManualAdjustments(),
        )
        assertEquals(6, osloSummer.entries.size)
        assertNotNull(osloSummer.entries.firstOrNull { it.type == PrayerType.FAJR })
    }
}
