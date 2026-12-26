package com.bootscreen.hidaya.data.monetization

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.bootscreen.hidaya.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Coordinates Google User Messaging Platform (UMP) consent, AdMob initialization,
 * and preloading/showing Rewarded Video ads.
 */
@Singleton
class ConsentAndAdsManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val adsInitialized = AtomicBoolean(false)

    private val consentInformation: ConsentInformation by lazy {
        UserMessagingPlatform.getConsentInformation(context)
    }

    private var rewardedAd: RewardedAd? = null

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private val _isAdLoading = MutableStateFlow(false)
    val isAdLoading: StateFlow<Boolean> = _isAdLoading.asStateFlow()

    private val _privacyOptionsRequired = MutableStateFlow(false)
    val privacyOptionsRequired: StateFlow<Boolean> = _privacyOptionsRequired.asStateFlow()

    /**
     * Refreshes UMP consent status, displays a consent form if required in the user's region,
     * and initializes AdMob + preloads a rewarded video when permitted.
     */
    fun gatherConsentAndInitialize(activity: Activity, shouldPreloadAds: Boolean) {
        val params = ConsentRequestParameters.Builder()
            .setTagForUnderAgeOfConsent(false)
            .build()

        consentInformation.requestConsentInfoUpdate(
            activity,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) {
                    updatePrivacyRequirementFlag()
                    if (consentInformation.canRequestAds()) {
                        initializeMobileAds(shouldPreloadAds)
                    }
                }
            },
            {
                updatePrivacyRequirementFlag()
                if (consentInformation.canRequestAds()) {
                    initializeMobileAds(shouldPreloadAds)
                }
            },
        )

        if (consentInformation.canRequestAds()) {
            initializeMobileAds(shouldPreloadAds)
        }
        updatePrivacyRequirementFlag()
    }

    fun showPrivacyOptionsForm(activity: Activity, onDismissed: () -> Unit = {}) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) {
            updatePrivacyRequirementFlag()
            onDismissed()
        }
    }

    fun preloadRewardedAdIfNeeded() {
        if (!consentInformation.canRequestAds()) return
        mainHandler.post {
            if (rewardedAd != null || _isAdLoading.value) return@post
            _isAdLoading.value = true
            RewardedAd.load(
                context,
                BuildConfig.ADMOB_REWARDED_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        _isAdLoading.value = false
                        _isAdReady.value = true
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w("ConsentAndAdsManager", "Preload rewarded ad failed: code=${error.code}, domain=${error.domain}, msg=${error.message}")
                        rewardedAd = null
                        _isAdLoading.value = false
                        _isAdReady.value = false
                    }
                },
            )
        }
    }

    /**
     * Shows a preloaded Rewarded Video ad (or loads on-demand once) and invokes
     * [onRewardEarned] only when the user completes watching the reward video.
     */
    fun showRewardedVideo(
        activity: Activity,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        if (!consentInformation.canRequestAds()) {
            onUnavailable("Ad consent has not finished loading yet. Please try again in a moment.")
            return
        }

        initializeMobileAds(shouldPreloadAds = false)

        mainHandler.post {
            val loaded = rewardedAd
            if (loaded != null) {
                presentLoadedRewardedAd(activity, loaded, onRewardEarned, onUnavailable)
                return@post
            }

            if (_isAdLoading.value) {
                onUnavailable("Video ad is still loading. Please try again in a few seconds.")
                return@post
            }

            _isAdLoading.value = true
            RewardedAd.load(
                context,
                BuildConfig.ADMOB_REWARDED_AD_UNIT_ID,
                AdRequest.Builder().build(),
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        _isAdLoading.value = false
                        rewardedAd = ad
                        _isAdReady.value = true
                        presentLoadedRewardedAd(activity, ad, onRewardEarned, onUnavailable)
                    }

                    override fun onAdFailedToLoad(error: LoadAdError) {
                        Log.w("ConsentAndAdsManager", "On-demand rewarded ad failed: code=${error.code}, domain=${error.domain}, msg=${error.message}")
                        rewardedAd = null
                        _isAdLoading.value = false
                        _isAdReady.value = false
                        val reason = when (error.code) {
                            3 -> "No ad inventory right now (code 3). Try again later or go Pro."
                            2 -> "Network error while loading ad (code 2). Check your internet."
                            1 -> "Invalid ad request configuration (code 1)."
                            else -> "No video ad available right now (code ${error.code})."
                        }
                        onUnavailable(reason)
                    }
                },
            )
        }
    }

    private fun presentLoadedRewardedAd(
        activity: Activity,
        ad: RewardedAd,
        onRewardEarned: () -> Unit,
        onUnavailable: (String) -> Unit,
    ) {
        if (activity.isFinishing || activity.isDestroyed) {
            onUnavailable("Unable to present video ad right now.")
            return
        }
        rewardedAd = null
        _isAdReady.value = false
        var earnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                preloadRewardedAdIfNeeded()
                if (earnedReward) {
                    onRewardEarned()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                preloadRewardedAdIfNeeded()
                onUnavailable("Video ad could not be shown right now. Please try again.")
            }
        }

        ad.show(activity) {
            earnedReward = true
        }
    }

    private fun initializeMobileAds(shouldPreloadAds: Boolean) {
        if (adsInitialized.compareAndSet(false, true)) {
            mainHandler.post {
                MobileAds.initialize(context) {
                    if (shouldPreloadAds) {
                        preloadRewardedAdIfNeeded()
                    }
                }
            }
        } else if (shouldPreloadAds) {
            preloadRewardedAdIfNeeded()
        }
    }

    private fun updatePrivacyRequirementFlag() {
        _privacyOptionsRequired.value =
            consentInformation.privacyOptionsRequirementStatus ==
                ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED
    }
}
