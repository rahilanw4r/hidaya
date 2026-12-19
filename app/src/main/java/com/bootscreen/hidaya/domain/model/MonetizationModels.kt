package com.bootscreen.hidaya.domain.model

/**
 * Play Store product IDs and fallback INR pricing for Hidaya Pro plans.
 */
enum class ProPlanId(
    val productId: String,
    val isSubscription: Boolean,
    val title: String,
    val subtitle: String,
    val fallbackPrice: String,
    val periodLabel: String,
    val badge: String? = null,
) {
    MONTHLY(
        productId = "hidaya_pro_monthly",
        isSubscription = true,
        title = "Monthly Pro",
        subtitle = "Cancel anytime in Google Play",
        fallbackPrice = "₹29",
        periodLabel = "/ month",
    ),
    YEARLY(
        productId = "hidaya_pro_yearly",
        isSubscription = true,
        title = "Yearly Pro",
        subtitle = "Billed once a year • Save over 42%",
        fallbackPrice = "₹199",
        periodLabel = "/ year",
        badge = "Most Popular",
    ),
    LIFETIME(
        productId = "hidaya_pro_lifetime",
        isSubscription = false,
        title = "Lifetime Pro",
        subtitle = "One-time purchase • Yours forever",
        fallbackPrice = "₹299",
        periodLabel = "whole life",
        badge = "Best Value",
    ),
}

/** Product display entry populated from live Play Billing details or INR fallback pricing. */
data class ProProductUi(
    val plan: ProPlanId,
    val formattedPrice: String = plan.fallbackPrice,
    val isStoreReady: Boolean = false,
)

/** Unified Pro subscription, lifetime entitlement, and 3-video Rewarded Pass state. */
data class MonetizationState(
    val isPro: Boolean = false,
    val activePlanId: ProPlanId? = null,
    val rewardedVideosWatched: Int = 0,
    val rewardedPassExpiresAtMillis: Long = 0L,
    val nowMillis: Long = System.currentTimeMillis(),
    val products: List<ProProductUi> = ProPlanId.entries.map { ProProductUi(plan = it) },
    val isBillingBusy: Boolean = false,
    val isRewardedAdReady: Boolean = false,
    val isRewardedAdLoading: Boolean = false,
    val privacyOptionsRequired: Boolean = false,
    val statusMessage: String? = null,
) {
    val isRewardedPassActive: Boolean
        get() = rewardedPassExpiresAtMillis > nowMillis

    val hasAdFreeAccess: Boolean
        get() = isPro || isRewardedPassActive

    val effectiveVideosWatched: Int
        get() = when {
            isRewardedPassActive -> REQUIRED_REWARDED_VIDEOS
            rewardedPassExpiresAtMillis > 0L && rewardedPassExpiresAtMillis <= nowMillis -> 0
            else -> rewardedVideosWatched.coerceIn(0, REQUIRED_REWARDED_VIDEOS)
        }

    companion object {
        const val REQUIRED_REWARDED_VIDEOS = 3
        const val REWARDED_PASS_DURATION_MS = 24L * 60L * 60L * 1000L
    }
}

/** Outcome of recording one completed rewarded video view. */
data class RewardProgressResult(
    val videosWatched: Int,
    val passExpiresAtMillis: Long,
    val unlockedPassNow: Boolean,
)

/** Pure unit-testable calculator for the 3-video Rewarded Ad-Free Pass progression. */
object MonetizationProgressMath {

    fun recordRewardedVideoCompletion(
        currentCount: Int,
        currentExpiresAtMillis: Long,
        nowMillis: Long,
    ): RewardProgressResult {
        if (currentExpiresAtMillis > nowMillis) {
            return RewardProgressResult(
                videosWatched = MonetizationState.REQUIRED_REWARDED_VIDEOS,
                passExpiresAtMillis = currentExpiresAtMillis,
                unlockedPassNow = false,
            )
        }
        val effectiveStart = if (currentExpiresAtMillis in 1L..nowMillis) 0 else currentCount.coerceAtLeast(0)
        val nextCount = (effectiveStart + 1).coerceAtMost(MonetizationState.REQUIRED_REWARDED_VIDEOS)
        val unlocked = nextCount >= MonetizationState.REQUIRED_REWARDED_VIDEOS
        val nextExpiry = if (unlocked) {
            nowMillis + MonetizationState.REWARDED_PASS_DURATION_MS
        } else {
            0L
        }
        return RewardProgressResult(
            videosWatched = nextCount,
            passExpiresAtMillis = nextExpiry,
            unlockedPassNow = unlocked,
        )
    }
}
