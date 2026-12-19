package com.bootscreen.hidaya.feature.pro

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.MonetizationState

/**
 * Calm opt-in bottom sheet shown before starting an offline download when neither Hidaya Pro
 * nor a 24h Rewarded Pass is active. Users choose either 1 Rewarded Video (advancing their 3-video
 * 24h pass and immediately unlocking the download) or upgrading to Hidaya Pro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RewardedDownloadGateSheet(
    itemTitle: String,
    monetizationState: MonetizationState,
    proViewModel: ProViewModel,
    onDismiss: () -> Unit,
    onUnlockedDownload: () -> Unit,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val watched = monetizationState.effectiveVideosWatched

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(colors.goldAccent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = IslamicIcons.Download,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Unlock Offline Download",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = itemTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "3-Video 24h Ad-Free Pass",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "$watched / ${MonetizationState.REQUIRED_REWARDED_VIDEOS} videos",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.goldAccent,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (slot in 1..MonetizationState.REQUIRED_REWARDED_VIDEOS) {
                            val completed = watched >= slot
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (completed) {
                                    colors.primaryGreen.copy(alpha = 0.22f)
                                } else {
                                    colors.surface
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (completed) colors.primaryGreen else colors.outline,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (completed) "Video $slot ✓" else "Video $slot",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (completed) colors.primaryGreen else colors.textMuted,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = "Watch 1 short video to download now, or complete 3 videos for 24h unlimited downloads.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
            }

            if (!monetizationState.statusMessage.isNullOrBlank()) {
                Text(
                    text = monetizationState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.goldAccent,
                )
            }

            Button(
                onClick = {
                    val activity = context.findActivity() ?: return@Button
                    proViewModel.watchRewardedVideo(activity) {
                        onDismiss()
                        onUnlockedDownload()
                    }
                },
                enabled = !monetizationState.isRewardedAdLoading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryGreen,
                    contentColor = colors.background,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
            ) {
                if (monetizationState.isRewardedAdLoading) {
                    CircularProgressIndicator(
                        color = colors.background,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                }
                Text(
                    text = if (monetizationState.isRewardedAdLoading) {
                        "Loading video ad..."
                    } else {
                        "Watch Rewarded Video to Download"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenProUpgrade()
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
            ) {
                Text(
                    text = "Go Pro — ₹29/mo · ₹199/yr · ₹299 Lifetime",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.goldAccent,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
