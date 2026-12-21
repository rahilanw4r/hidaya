package com.bootscreen.hidaya.data.monetization

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.bootscreen.hidaya.domain.model.ProPlanId
import com.bootscreen.hidaya.domain.model.ProProductUi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Google Play Billing v8 client managing Hidaya Pro subscriptions (`hidaya_pro_monthly`,
 * `hidaya_pro_yearly`), lifetime purchase (`hidaya_pro_lifetime`), purchase acknowledgement,
 * and cross-launch restore.
 */
@Singleton
class PlayBillingManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val dataStore: MonetizationDataStore,
) : PurchasesUpdatedListener {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val productDetailsMap = ConcurrentHashMap<String, ProductDetails>()

    private val _products = MutableStateFlow(ProPlanId.entries.map { ProProductUi(plan = it) })
    val products: StateFlow<List<ProProductUi>> = _products.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val billingClient: BillingClient by lazy {
        BillingClient.newBuilder(context)
            .setListener(this)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build(),
            )
            .enableAutoServiceReconnection()
            .build()
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    /** Connects to Play Billing, queries product prices, and syncs active entitlements. */
    fun refreshCatalogAndPurchases(userInitiatedRestore: Boolean = false) {
        scope.launch {
            if (!ensureConnected()) {
                if (userInitiatedRestore) {
                    _statusMessage.value =
                        "Google Play Billing is unavailable on this device or you are offline."
                }
                return@launch
            }
            queryAllProducts()
            queryAndApplyActivePurchases(userInitiatedRestore = userInitiatedRestore)
        }
    }

    /** Starts the Google Play purchase sheet for the selected [plan]. */
    fun launchPurchase(activity: Activity, plan: ProPlanId) {
        scope.launch {
            _isBusy.value = true
            try {
                if (!ensureConnected()) {
                    _statusMessage.value =
                        "Unable to connect to Google Play Store. Please check your connection."
                    return@launch
                }

                var details = productDetailsMap[plan.productId]
                if (details == null) {
                    queryAllProducts()
                    details = productDetailsMap[plan.productId]
                }

                if (details == null) {
                    _statusMessage.value =
                        "This plan (${plan.productId}) is not active in Play Console yet. Once published to Internal Testing or Production, Play Store checkout opens here."
                    return@launch
                }

                val productParamsBuilder = BillingFlowParams.ProductDetailsParams.newBuilder()
                    .setProductDetails(details)

                if (plan.isSubscription) {
                    val offerToken = details.subscriptionOfferDetails
                        ?.firstOrNull()
                        ?.offerToken
                    if (offerToken.isNullOrBlank()) {
                        _statusMessage.value = "Subscription offer is not configured in Play Console."
                        return@launch
                    }
                    productParamsBuilder.setOfferToken(offerToken)
                }

                val flowParams = BillingFlowParams.newBuilder()
                    .setProductDetailsParamsList(listOf(productParamsBuilder.build()))
                    .build()

                val launchResult = withContext(Dispatchers.Main.immediate) {
                    billingClient.launchBillingFlow(activity, flowParams)
                }
                if (launchResult.responseCode != BillingClient.BillingResponseCode.OK &&
                    launchResult.responseCode != BillingClient.BillingResponseCode.USER_CANCELED
                ) {
                    _statusMessage.value =
                        launchResult.debugMessage.ifBlank { "Unable to launch Google Play checkout." }
                }
            } finally {
                _isBusy.value = false
            }
        }
    }

    override fun onPurchasesUpdated(
        billingResult: BillingResult,
        purchases: MutableList<Purchase>?,
    ) {
        when (billingResult.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                if (!purchases.isNullOrEmpty()) {
                    scope.launch {
                        processPurchases(purchases, notifySuccess = true)
                    }
                }
            }

            BillingClient.BillingResponseCode.USER_CANCELED -> {
                _statusMessage.value = "Purchase cancelled."
            }

            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                refreshCatalogAndPurchases(userInitiatedRestore = true)
            }

            else -> {
                _statusMessage.value = billingResult.debugMessage.ifBlank {
                    "Play Billing error (${billingResult.responseCode})."
                }
            }
        }
    }

    private suspend fun ensureConnected(): Boolean {
        if (billingClient.isReady) return true
        return suspendCancellableCoroutine { cont ->
            billingClient.startConnection(
                object : BillingClientStateListener {
                    override fun onBillingSetupFinished(result: BillingResult) {
                        if (cont.isActive) {
                            cont.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                        }
                    }

                    override fun onBillingServiceDisconnected() {
                        if (cont.isActive) {
                            cont.resume(false)
                        }
                    }
                },
            )
        }
    }

    private suspend fun queryAllProducts() {
        val subsPlans = ProPlanId.entries.filter { it.isSubscription }
        val inAppPlans = ProPlanId.entries.filter { !it.isSubscription }

        if (subsPlans.isNotEmpty()) {
            queryProductGroup(subsPlans, BillingClient.ProductType.SUBS)
        }
        if (inAppPlans.isNotEmpty()) {
            queryProductGroup(inAppPlans, BillingClient.ProductType.INAPP)
        }

        _products.value = ProPlanId.entries.map { plan ->
            val details = productDetailsMap[plan.productId]
            val price = if (plan.isSubscription) {
                details?.subscriptionOfferDetails
                    ?.firstOrNull()
                    ?.pricingPhases
                    ?.pricingPhaseList
                    ?.firstOrNull()
                    ?.formattedPrice
            } else {
                details?.oneTimePurchaseOfferDetails?.formattedPrice
            }
            ProProductUi(
                plan = plan,
                formattedPrice = price ?: plan.fallbackPrice,
                isStoreReady = details != null,
            )
        }
    }

    private suspend fun queryProductGroup(
        plans: List<ProPlanId>,
        productType: String,
    ) {
        val productList = plans.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(productType)
                .build()
        }
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(productList)
            .build()

        suspendCancellableCoroutine { cont ->
            billingClient.queryProductDetailsAsync(params) { result, queryProductDetailsResult ->
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    queryProductDetailsResult.productDetailsList.forEach { details ->
                        productDetailsMap[details.productId] = details
                    }
                }
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }

    private suspend fun queryAndApplyActivePurchases(userInitiatedRestore: Boolean) {
        val subsResult = queryOwnedPurchases(BillingClient.ProductType.SUBS)
        val inAppResult = queryOwnedPurchases(BillingClient.ProductType.INAPP)

        val allSucceeded = subsResult.first && inAppResult.first
        if (!allSucceeded) {
            if (userInitiatedRestore) {
                _statusMessage.value = "Could not verify purchases with Google Play right now."
            }
            return
        }

        val combined = subsResult.second + inAppResult.second
        val activePlan = processPurchases(combined, notifySuccess = userInitiatedRestore)

        if (activePlan == null) {
            dataStore.setProEntitlement(isPro = false, planId = null)
            if (userInitiatedRestore) {
                _statusMessage.value = "No active Hidaya Pro purchases found on this Google account."
            }
        }
    }

    private suspend fun queryOwnedPurchases(productType: String): Pair<Boolean, List<Purchase>> {
        val params = QueryPurchasesParams.newBuilder()
            .setProductType(productType)
            .build()

        return suspendCancellableCoroutine { cont ->
            billingClient.queryPurchasesAsync(params) { result, purchases ->
                if (cont.isActive) {
                    cont.resume(
                        (result.responseCode == BillingClient.BillingResponseCode.OK) to purchases,
                    )
                }
            }
        }
    }

    private suspend fun processPurchases(
        purchases: List<Purchase>,
        notifySuccess: Boolean,
    ): ProPlanId? {
        var highestActivePlan: ProPlanId? = null
        var hasPending = false

        for (purchase in purchases) {
            when (purchase.purchaseState) {
                Purchase.PurchaseState.PURCHASED -> {
                    val matchedPlan = purchase.products
                        .firstNotNullOfOrNull { id ->
                            ProPlanId.entries.firstOrNull { it.productId == id }
                        }
                    if (matchedPlan != null) {
                        if (!purchase.isAcknowledged) {
                            acknowledge(purchase)
                        }
                        if (matchedPlan == ProPlanId.LIFETIME || highestActivePlan == null) {
                            highestActivePlan = matchedPlan
                        }
                    }
                }

                Purchase.PurchaseState.PENDING -> {
                    hasPending = true
                }
            }
        }

        if (highestActivePlan != null) {
            dataStore.setProEntitlement(isPro = true, planId = highestActivePlan)
            if (notifySuccess) {
                _statusMessage.value = "${highestActivePlan.title} is active. JazakAllahu Khayran!"
            }
        } else if (hasPending && notifySuccess) {
            _statusMessage.value =
                "Payment is pending confirmation from Google Play. Pro unlocks once completed."
        }

        return highestActivePlan
    }

    private suspend fun acknowledge(purchase: Purchase) {
        val params = AcknowledgePurchaseParams.newBuilder()
            .setPurchaseToken(purchase.purchaseToken)
            .build()
        suspendCancellableCoroutine { cont ->
            billingClient.acknowledgePurchase(params) {
                if (cont.isActive) cont.resume(Unit)
            }
        }
    }
}
