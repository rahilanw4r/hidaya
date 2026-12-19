package com.bootscreen.hidaya.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QiblaCalculatorTest {

    @Test
    fun `mumbai bearing and distance match spherical geometry`() {
        val info = QiblaCalculator.calculate(latitude = 19.0760, longitude = 72.8777)

        assertEquals(280.07, info.bearingDegrees, 0.25)
        assertEquals(3451.66, info.distanceKm, 2.0)
    }

    @Test
    fun `london bearing and distance point south east`() {
        val info = QiblaCalculator.calculate(latitude = 51.5074, longitude = -0.1278)

        assertEquals(118.99, info.bearingDegrees, 0.25)
        assertEquals(4793.78, info.distanceKm, 2.0)
    }

    @Test
    fun `new york bearing and distance point north east`() {
        val info = QiblaCalculator.calculate(latitude = 40.7128, longitude = -74.0060)

        assertEquals(58.48, info.bearingDegrees, 0.25)
        assertEquals(10306.31, info.distanceKm, 2.0)
    }

    @Test
    fun `jakarta bearing and distance point west north west`() {
        val info = QiblaCalculator.calculate(latitude = -6.2088, longitude = 106.8456)

        assertEquals(295.15, info.bearingDegrees, 0.25)
        assertEquals(7920.13, info.distanceKm, 2.0)
    }

    @Test
    fun `kaaba location returns zero distance`() {
        val info = QiblaCalculator.calculate(
            latitude = QiblaCalculator.KAABA_LAT,
            longitude = QiblaCalculator.KAABA_LON,
        )

        assertEquals(0.0, info.distanceKm, 0.001)
        assertEquals(0.0, info.bearingDegrees, 0.001)
    }

    @Test
    fun `km to miles conversion is accurate`() {
        assertEquals(621.371, QiblaCalculator.kmToMiles(1000.0), 0.01)
    }

    @Test
    fun `shortest signed delta handles 359 to 0 wraparound`() {
        assertEquals(3.0, QiblaCalculator.shortestSignedAngleDelta(359.0, 2.0), 0.001)
        assertEquals(-3.0, QiblaCalculator.shortestSignedAngleDelta(2.0, 359.0), 0.001)
        assertEquals(180.0, QiblaCalculator.shortestSignedAngleDelta(0.0, 180.0), 0.001)
    }

    @Test
    fun `isAligned triggers within 3 degrees across 360 boundary`() {
        assertTrue(QiblaCalculator.isAligned(qiblaBearingDegrees = 1.0, deviceAzimuthDegrees = 358.5))
        assertTrue(QiblaCalculator.isAligned(qiblaBearingDegrees = 358.0, deviceAzimuthDegrees = 1.0))
        assertFalse(QiblaCalculator.isAligned(qiblaBearingDegrees = 1.0, deviceAzimuthDegrees = 357.5))
        assertFalse(QiblaCalculator.isAligned(qiblaBearingDegrees = 280.0, deviceAzimuthDegrees = 276.0))
    }

    @Test
    fun `smoothAngleDegrees interpolates across 0 degree boundary`() {
        val smoothed = QiblaCalculator.smoothAngleDegrees(
            previousDegrees = 358.0,
            targetDegrees = 2.0,
            alpha = 0.5f,
        )

        assertEquals(0.0, smoothed, 0.001)
    }

    @Test
    fun `cardinalDirection returns expected compass points`() {
        assertEquals("N", QiblaCalculator.cardinalDirection(359.0))
        assertEquals("E", QiblaCalculator.cardinalDirection(90.0))
        assertEquals("SE", QiblaCalculator.cardinalDirection(119.0))
        assertEquals("W", QiblaCalculator.cardinalDirection(280.0))
    }
}
