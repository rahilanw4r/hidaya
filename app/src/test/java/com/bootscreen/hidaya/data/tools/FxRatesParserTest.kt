package com.bootscreen.hidaya.data.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FxRatesParserTest {

    @Test
    fun `parses valid FX rates and places priority currencies first`() {
        val payload = """
            {
              "base": "USD",
              "time_last_update_utc": "2026-12-10",
              "rates": {
                "ZWL": 100.0,
                "INR": 84.5,
                "USD": 1.0,
                "PKR": 278.0,
                "INVALID": -5.0
              }
            }
        """.trimIndent()

        val snapshot = FxRatesParser.parseRatesJson(payload, isLive = true)
        assertTrue(snapshot.isLive)
        assertEquals("2026-12-10", snapshot.lastUpdatedLabel)
        assertEquals(4, snapshot.currencies.size)
        assertEquals("USD", snapshot.currencies[0].code)
        assertEquals("INR", snapshot.currencies[1].code)
        assertEquals("PKR", snapshot.currencies[2].code)
        assertEquals("ZWL", snapshot.currencies[3].code)
        assertEquals(84.5, snapshot.currencies[1].ratePerUsd, 0.001)
    }

    @Test
    fun `returns empty snapshot safely on malformed json`() {
        val snapshot = FxRatesParser.parseRatesJson("not json", isLive = false)
        assertFalse(snapshot.isLive)
        assertTrue(snapshot.currencies.isEmpty())
    }
}
