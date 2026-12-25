package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.data.tools.SalahGuideCatalog
import com.bootscreen.hidaya.data.tools.SalahRuling
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.FiqhRegionalRecommender
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FiqhAndNightPrayerTest {

    @Test
    fun regionalRecommenderSuggestsWithoutHardcoding() {
        val india = FiqhRegionalRecommender.suggestForCountryCode("IN")
        assertNotNull(india)
        assertEquals(FiqhPreference.HANAFI, india?.preference)

        val morocco = FiqhRegionalRecommender.suggestForCountryCode("MA")
        assertEquals(FiqhPreference.MALIKI, morocco?.preference)

        val indonesia = FiqhRegionalRecommender.suggestForCountryCode("ID")
        assertEquals(FiqhPreference.SHAFI, indonesia?.preference)
    }

    @Test
    fun salafiIsMarkedAsMethodologyNotMadhhab() {
        assertTrue(FiqhPreference.SALAFI_ATHARI.isMethodologyNote)
        assertFalse(FiqhPreference.HANAFI.isMethodologyNote)
    }

    @Test
    fun salahGuideAdaptsWitrToHanafiPreference() {
        val hanafiIsha = SalahGuideCatalog.guidesFor(FiqhPreference.HANAFI).first { it.id == "isha" }
        val witr = hanafiIsha.segments.first { it.id == "isha_witr" }
        assertEquals(SalahRuling.WAJIB, witr.ruling)
        assertEquals(3, witr.rakahs)

        val shafiIsha = SalahGuideCatalog.guidesFor(FiqhPreference.SHAFI).first { it.id == "isha" }
        val shafiWitr = shafiIsha.segments.first { it.id == "isha_witr" }
        assertEquals(SalahRuling.SUNNAH_MUAKKADAH, shafiWitr.ruling)
    }

    @Test
    fun nightPrayerWindowCalculatesLastThirdCorrectly() {
        // 12-hour night: 18:00 (0ms) to 06:00 (12h) -> midpoint 6h, last third starts at 8h
        val maghrib = 0L
        val isha = 1L * 3_600_000L
        val nextFajr = 12L * 3_600_000L
        val window = NightPrayerCalculator.computeWindow(
            maghribEpochMillis = maghrib,
            ishaEpochMillis = isha,
            nextFajrEpochMillis = nextFajr,
            nowEpochMillis = 9L * 3_600_000L,
        )
        assertEquals(6L * 3_600_000L, window.midpointEpochMillis)
        assertEquals(8L * 3_600_000L, window.lastThirdStartEpochMillis)
        assertTrue(window.isCurrentlyNight)
        assertTrue(window.isCurrentlyLastThird)
        assertEquals("3h 0m", NightPrayerCalculator.formatDuration(window.remainingToFajrMillis))
    }
}
