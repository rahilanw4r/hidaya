package com.bootscreen.hidaya.data.monetization

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.bootscreen.hidaya.domain.model.MonetizationProgressMath
import com.bootscreen.hidaya.domain.model.ProPlanId
import com.bootscreen.hidaya.domain.model.RewardProgressResult
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.monetizationStore: DataStore<Preferences> by preferencesDataStore(
    name = "monetization_preferences",
)

/** Snapshot persisted across launches for offline Pro & 3-video Rewarded Pass continuity. */
data class StoredEntitlements(
    val isPro: Boolean = false,
    val activePlanId: ProPlanId? = null,
    val rewardedVideosWatched: Int = 0,
    val rewardedPassExpiresAtMillis: Long = 0L,
)

/**
 * Dedicated DataStore keeping Pro entitlement & 3-video Rewarded Pass state isolated from
 * user settings resets.
 */
@Singleton
class MonetizationDataStore @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    val entitlements: Flow<StoredEntitlements> = context.monetizationStore.data.map { prefs ->
        StoredEntitlements(
            isPro = prefs[KEY_IS_PRO] ?: false,
            activePlanId = prefs[KEY_ACTIVE_PLAN_ID]?.let { id ->
                ProPlanId.entries.firstOrNull { it.productId == id }
            },
            rewardedVideosWatched = prefs[KEY_REWARDED_VIDEOS_WATCHED] ?: 0,
            rewardedPassExpiresAtMillis = prefs[KEY_REWARDED_PASS_EXPIRES_AT] ?: 0L,
        )
    }

    suspend fun setProEntitlement(isPro: Boolean, planId: ProPlanId?) {
        context.monetizationStore.edit { prefs ->
            prefs[KEY_IS_PRO] = isPro
            if (isPro && planId != null) {
                prefs[KEY_ACTIVE_PLAN_ID] = planId.productId
            } else if (!isPro) {
                prefs.remove(KEY_ACTIVE_PLAN_ID)
            }
        }
    }

    suspend fun recordRewardedVideo(nowMillis: Long = System.currentTimeMillis()): RewardProgressResult {
        var outcome = RewardProgressResult(0, 0L, unlockedPassNow = false)
        context.monetizationStore.edit { prefs ->
            val currentCount = prefs[KEY_REWARDED_VIDEOS_WATCHED] ?: 0
            val currentExpiry = prefs[KEY_REWARDED_PASS_EXPIRES_AT] ?: 0L
            outcome = MonetizationProgressMath.recordRewardedVideoCompletion(
                currentCount = currentCount,
                currentExpiresAtMillis = currentExpiry,
                nowMillis = nowMillis,
            )
            prefs[KEY_REWARDED_VIDEOS_WATCHED] = outcome.videosWatched
            prefs[KEY_REWARDED_PASS_EXPIRES_AT] = outcome.passExpiresAtMillis
        }
        return outcome
    }

    private companion object {
        val KEY_IS_PRO = booleanPreferencesKey("is_pro")
        val KEY_ACTIVE_PLAN_ID = stringPreferencesKey("active_plan_id")
        val KEY_REWARDED_VIDEOS_WATCHED = intPreferencesKey("rewarded_videos_watched")
        val KEY_REWARDED_PASS_EXPIRES_AT = longPreferencesKey("rewarded_pass_expires_at")
    }
}
