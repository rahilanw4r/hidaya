package com.bootscreen.hidaya.data.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MosqueFinderParserTest {

    @Test
    fun `parses Photon GeoJSON features and excludes non-religious entries`() {
        val sample = """
            {
              "features": [
                {
                  "geometry": {"coordinates": [77.2208, 28.6508]},
                  "properties": {"name": "Jama Masjid", "osm_value": "place_of_worship", "city": "Delhi", "country": "India"}
                },
                {
                  "geometry": {"coordinates": [77.2300, 28.6020]},
                  "properties": {"name": "Masjid Nursery", "osm_value": "plant_nursery", "city": "Delhi"}
                }
              ]
            }
        """.trimIndent()

        val parsed = MosqueLocatorMath.parsePhotonFeatures(sample, originLat = 28.6139, originLon = 77.2090)
        assertEquals(2, parsed.size)
        val filtered = MosqueLocatorMath.parsePhotonFeatures(
            """
            {
              "features": [
                {
                  "geometry": {"coordinates": [77.2208, 28.6508]},
                  "properties": {"name": "Jama Masjid", "osm_value": "place_of_worship", "city": "Delhi"}
                },
                {
                  "geometry": {"coordinates": [77.2300, 28.6020]},
                  "properties": {"name": "Green Nursery", "osm_value": "plant_nursery", "city": "Delhi"}
                }
              ]
            }
            """.trimIndent(),
            originLat = 28.6139,
            originLon = 77.2090,
        )
        assertEquals(1, filtered.size)
        assertEquals("Jama Masjid", filtered.first().name)
        assertTrue(filtered.first().distanceKm in 3.0..6.0)
    }

    @Test
    fun `computes accurate haversine distance and readable formatting`() {
        val dist = MosqueLocatorMath.haversineKm(21.4225, 39.8262, 21.4225, 39.8262)
        assertEquals(0.0, dist, 0.001)
        assertEquals("500 m", MosqueLocatorMath.formatDistance(0.5))
        assertEquals("2.4 km", MosqueLocatorMath.formatDistance(2.4))
    }
}
