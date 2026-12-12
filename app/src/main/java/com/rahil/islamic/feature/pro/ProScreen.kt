package com.rahil.islamic.feature.pro

import android.text.format.DateUtils
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.core.designsystem.components.IslamicGeometricMotif
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.MonetizationState
import com.rahil.islamic.domain.model.ProPlanId
import com.rahil.islamic.domain.model.ProProductUi

/**
 * Full-screen Hidaya Pro & 3-Video Rewarded Pass page featuring Monthly (₹29), Yearly (₹199),
 * Lifetime (₹299) Play Billing plans alongside the opt-in 3-video Rewarded Ad-Free Pass.
 */
@Composable
fun ProScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ProViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        IslamicScreenHeader(
            title = "Hidaya Pro",
            subtitle = "Ad-free worship & unlimited offline packs",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            ProStatusHeroCard(state = state)

            if (!state.statusMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = state.statusMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::clearStatusMessage) {
                            Text("OK", color = colors.goldAccent)
                        }
                    }
                }
            }

            if (!state.isPro) {
                RewardedPassCard(
                    state = state,
                    onWatchVideo = {
                        val activity = context.findActivity() ?: return@RewardedPassCard
                        viewModel.watchRewardedVideo(activity)
                    },
                )
            }

            Text(
                text = "Choose a Pro Plan",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
                modifier = Modifier.padding(top = 4.dp),
            )

            state.products.forEach { product ->
                ProPlanCard(
                    product = product,
                    isActivePlan = state.isPro && state.activePlanId == product.plan,
                    isBusy = state.isBillingBusy,
                    onSelect = {
                        val activity = context.findActivity() ?: return@ProPlanCard
                        viewModel.purchasePlan(activity, product.plan)
                    },
                )
            }

            ProBenefitsCard()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(
                    onClick = viewModel::restorePurchases,
                    enabled = !state.isBillingBusy,
                ) {
                    Text(
                        text = "Restore Purchases",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.goldAccent,
                    )
                }
            }

            Text(
                text = "Subscriptions renew automatically via Google Play unless cancelled at least 24 hours before the end of the current period. Lifetime Pro is a one-time payment tied to your Google Play account.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(bottom = 18.dp),
            )
        }
    }
}

@Composable
private fun ProStatusHeroCard(state: MonetizationState) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.58f else 0.94f),
        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier.matchParentSize(),
                accentColor = colors.goldAccent,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(0xFF0F1411).copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Star,
                            contentDescription = null,
                            tint = Color(0xFFE0B861),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = when {
                                state.isPro -> "Hidaya Pro Active"
                                state.isRewardedPassActive -> "24h Ad-Free Pass Active"
                                else -> "Support Hidaya • Go Ad-Free"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFF2F5F3),
                        )
                        val expiryText = if (!state.isPro && state.isRewardedPassActive) {
                            DateUtils.getRelativeTimeSpanString(
                                state.rewardedPassExpiresAtMillis,
                                System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS,
                            ).toString()
                        } else null
                        Text(
                            text = when {
                                state.isPro -> "${state.activePlanId?.title ?: "Pro"} • Zero video ads"
                                state.isRewardedPassActive -> "Unlimited downloads & ad-free until $expiryText"
                                else -> "Zero forced ads during Prayer, Qibla, or Quran reading"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0B861),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardedPassCard(
    state: MonetizationState,
    onWatchVideo: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val watched = state.effectiveVideosWatched

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Watch 3 Videos • Unlock 24h Ad-Free",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = "$watched / ${MonetizationState.REQUIRED_REWARDED_VIDEOS}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = colors.goldAccent,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (index in 1..MonetizationState.REQUIRED_REWARDED_VIDEOS) {
                    val done = watched >= index
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (done) {
                            colors.primaryGreen.copy(alpha = 0.2f)
                        } else {
                            colors.surfaceHigh
                        },
                        border = BorderStroke(
                            1.dp,
                            if (done) colors.primaryGreen else colors.outline,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (done) IslamicIcons.CheckCircle else IslamicIcons.Play,
                                contentDescription = null,
                                tint = if (done) colors.primaryGreen else colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Video $index",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (done) colors.textPrimary else colors.textMuted,
                            )
                        }
                    }
                }
            }

            Text(
                text = if (state.isRewardedPassActive) {
                    "Your 24-hour ad-free offline pass is unlocked. All Quran, Reciter, and Hadith downloads run with no ads."
                } else {
                    "Prefer not to subscribe? Watch 3 short rewarded videos to unlock 24 hours of unlimited offline downloads with zero prompts."
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )

            if (!state.isRewardedPassActive) {
                Button(
                    onClick = onWatchVideo,
                    enabled = !state.isRewardedAdLoading,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceHigh,
                        contentColor = colors.goldAccent,
                    ),
                    border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    if (state.isRewardedAdLoading) {
                        CircularProgressIndicator(
                            color = colors.goldAccent,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                    }
                    Text(
                        text = if (state.isRewardedAdLoading) {
                            "Loading rewarded video..."
                        } else {
                            "Watch Video ${watched + 1} of ${MonetizationState.REQUIRED_REWARDED_VIDEOS}"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    )
                }
            }
        }
    }
}

@Composable
private fun ProPlanCard(
    product: ProProductUi,
    isActivePlan: Boolean,
    isBusy: Boolean,
    onSelect: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val highlighted = product.plan == ProPlanId.LIFETIME || isActivePlan

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = when {
                isActivePlan -> colors.primaryGreen
                product.plan == ProPlanId.LIFETIME -> colors.goldAccent
                else -> colors.outline
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(enabled = !isBusy && !isActivePlan, role = Role.Button, onClick = onSelect),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = product.plan.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    product.plan.badge?.let { badge ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.goldAccent.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.goldAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Text(
                    text = product.plan.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = product.formattedPrice,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (isActivePlan) colors.primaryGreen else colors.goldAccent,
                )
                Text(
                    text = if (isActivePlan) "Active" else product.plan.periodLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isActivePlan) colors.primaryGreen else colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun ProBenefitsCard() {
    val colors = IslamicThemeTokens.colors
    val benefits = listOf(
        "Completely removes all rewarded video prompts across the app",
        "Instant one-tap downloads for Quran translations, 15-line Mushaf, Tajweed, Reciters MP3 & Hadith books",
        "Supports ongoing Islamic library hosting and future Hidaya updates",
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "What Hidaya Pro Includes",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.textPrimary,
            )
            benefits.forEach { item ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = IslamicIcons.CheckCircle,
                        contentDescription = null,
                        tint = colors.primaryGreen,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(16.dp),
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }
        }
    }
}
