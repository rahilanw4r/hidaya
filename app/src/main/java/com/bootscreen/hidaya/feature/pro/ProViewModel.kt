package com.bootscreen.hidaya.feature.pro

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.lifecycle.ViewModel
import com.bootscreen.hidaya.data.monetization.MonetizationManager
import com.bootscreen.hidaya.domain.model.MonetizationState
import com.bootscreen.hidaya.domain.model.ProPlanId
import com.bootscreen.hidaya.domain.model.RewardProgressResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/**
 * Unwraps [ContextWrapper] chains (including `ContextThemeWrapper` used for in-app locales)
 * to recover the host [Activity] needed by Play Billing, AdMob, and UMP consent dialogs.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Shared Hilt ViewModel exposing Pro purchase flows, 3-video Rewarded Pass controls,
 * and download-gate entitlement state.
 */
@HiltViewModel
class ProViewModel @Inject constructor(
    private val monetizationManager: MonetizationManager,
) : ViewModel() {

    val state: StateFlow<MonetizationState> = monetizationManager.state

    fun purchasePlan(activity: Activity, plan: ProPlanId) {
        monetizationManager.launchPurchase(activity, plan)
    }

    fun restorePurchases() {
        monetizationManager.restorePurchases()
    }

    fun watchRewardedVideo(
        activity: Activity,
        onCompleted: (RewardProgressResult) -> Unit = {},
    ) {
        monetizationManager.watchRewardedVideo(activity, onCompleted)
    }

    fun clearStatusMessage() {
        monetizationManager.clearStatusMessage()
    }
}
