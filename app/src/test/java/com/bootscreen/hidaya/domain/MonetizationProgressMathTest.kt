package com.bootscreen.hidaya.domain

import com.bootscreen.hidaya.domain.model.MonetizationProgressMath
import com.bootscreen.hidaya.domain.model.MonetizationState
import com.bootscreen.hidaya.domain.model.ProPlanId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MonetizationProgressMathTest {

    @Test
    fun threeVideosUnlock24HourPass() {
        val t0 = 1_000_000L

        val step1 = MonetizationProgressMath.recordRewardedVideoCompletion(0, 0L, t0)
        assertEquals(1, step1.videosWatched)
        assertEquals(0L, step1.passExpiresAtMillis)
        assertFalse(step1.unlockedPassNow)

        val step2 = MonetizationProgressMath.recordRewardedVideoCompletion(step1.videosWatched, 0L, t0 + 1_000L)
        assertEquals(2, step2.videosWatched)
        assertEquals(0L, step2.passExpiresAtMillis)
        assertFalse(step2.unlockedPassNow)

        val step3 = MonetizationProgressMath.recordRewardedVideoCompletion(step2.videosWatched, 0L, t0 + 2_000L)
        assertEquals(3, step3.videosWatched)
        assertTrue(step3.unlockedPassNow)
        assertEquals(
            t0 + 2_000L + MonetizationState.REWARDED_PASS_DURATION_MS,
            step3.passExpiresAtMillis,
        )
    }

    @Test
    fun expiredPassResetsProgressToFirstVideo() {
        val expiredAt = 5_000_000L
        val afterExpiry = expiredAt + 60_000L
        val restart = MonetizationProgressMath.recordRewardedVideoCompletion(3, expiredAt, afterExpiry)
        assertEquals(1, restart.videosWatched)
        assertEquals(0L, restart.passExpiresAtMillis)
        assertFalse(restart.unlockedPassNow)
    }

    @Test
    fun configuredProSkusAndFallbackPricesMatchInrSpec() {
        assertEquals("hidaya_pro_monthly", ProPlanId.MONTHLY.productId)
        assertEquals("₹29", ProPlanId.MONTHLY.fallbackPrice)
        assertEquals("hidaya_pro_yearly", ProPlanId.YEARLY.productId)
        assertEquals("₹199", ProPlanId.YEARLY.fallbackPrice)
        assertEquals("hidaya_pro_lifetime", ProPlanId.LIFETIME.productId)
        assertEquals("₹299", ProPlanId.LIFETIME.fallbackPrice)
    }
}
