package com.bootscreen.hidaya.data.monetization

import android.app.Activity
import com.bootscreen.hidaya.domain.model.MonetizationState
import com.bootscreen.hidaya.domain.model.ProPlanId
import com.bootscreen.hidaya.domain.model.RewardProgressResult
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Single source of truth for Hidaya Pro subscriptions, Lifetime entitlement,
 * 3-video Rewarded Ad-Free Pass, and UMP privacy consent.
 */
@Singleton
class MonetizationManager @Inject constructor(
    private val dataStore: MonetizationDataStore,
    private val billingManager: PlayBillingManager,
    private val adsManager: ConsentAndAdsManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val adStatusMessage = MutableStateFlow<String?>(null)

    val state: StateFlow<MonetizationState> = combine(
        dataStore.entitlements,
        billingManager.products,
        billingManager.isBusy,
        adsManager.isAdReady,
        adsManager.isAdLoading,
        adsManager.privacyOptionsRequired,
        billingManager.statusMessage,
        adStatusMessage,
    ) { values ->
        val entitlements = values[0] as StoredEntitlements
        @Suppress("UNCHECKED_CAST")
        val products = values[1] as List<com.bootscreen.hidaya.domain.model.ProProductUi>
        val isBillingBusy = values[2] as Boolean
        val isAdReady = values[3] as Boolean
        val isAdLoading = values[4] as Boolean
        val privacyRequired = values[5] as Boolean
        val billingMsg = values[6] as String?
        val adMsg = values[7] as String?

        MonetizationState(
            isPro = entitlements.isPro,
            activePlanId = entitlements.activePlanId,
            rewardedVideosWatched = entitlements.rewardedVideosWatched,
            rewardedPassExpiresAtMillis = entitlements.rewardedPassExpiresAtMillis,
            nowMillis = System.currentTimeMillis(),
            products = products,
            isBillingBusy = isBillingBusy,
            isRewardedAdReady = isAdReady,
            isRewardedAdLoading = isAdLoading,
            privacyOptionsRequired = privacyRequired,
            statusMessage = adMsg ?: billingMsg,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = MonetizationState(),
    )

    fun onActivityStarted(activity: Activity) {
        billingManager.refreshCatalogAndPurchases(userInitiatedRestore = false)
        adsManager.gatherConsentAndInitialize(
            activity = activity,
            shouldPreloadAds = !state.value.hasAdFreeAccess,
        )
    }

    fun launchPurchase(activity: Activity, plan: ProPlanId) {
        clearStatusMessage()
        billingManager.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        clearStatusMessage()
        billingManager.refreshCatalogAndPurchases(userInitiatedRestore = true)
    }

    fun showPrivacyOptions(activity: Activity) {
        adsManager.showPrivacyOptionsForm(activity)
    }

    fun watchRewardedVideo(
        activity: Activity,
        onCompleted: (RewardProgressResult) -> Unit = {},
    ) {
        clearStatusMessage()
        if (state.value.hasAdFreeAccess) {
            onCompleted(
                RewardProgressResult(
                    videosWatched = MonetizationState.REQUIRED_REWARDED_VIDEOS,
                    passExpiresAtMillis = state.value.rewardedPassExpiresAtMillis,
                    unlockedPassNow = false,
                ),
            )
            return
        }

        adsManager.showRewardedVideo(
            activity = activity,
            onRewardEarned = {
                scope.launch {
                    val result = dataStore.recordRewardedVideo()
                    adStatusMessage.value = if (result.unlockedPassNow) {
                        "3/3 videos watched — 24h Ad-Free Offline Pass unlocked!"
                    } else {
                        "Reward earned (${result.videosWatched}/${MonetizationState.REQUIRED_REWARDED_VIDEOS} toward 24h Ad-Free Pass)."
                    }
                    onCompleted(result)
                }
            },
            onUnavailable = { errorText ->
                adStatusMessage.value = errorText
            },
        )
    }

    fun clearStatusMessage() {
        adStatusMessage.value = null
        billingManager.clearStatusMessage()
    }
}
