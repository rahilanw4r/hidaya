package com.rahil.islamic.feature.reciters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.ArabicTypography
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.AudioPlaybackState
import java.util.Locale

/**
 * Compact persistent mini player shown above the navigation pill whenever audio is active.
 */
@Composable
fun MiniPlayerBar(
    playbackState: AudioPlaybackState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val reciter = playbackState.reciter ?: return
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onOpenFullPlayer),
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ReciterInitialsAvatar(initials = reciter.initials, size = 38.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${playbackState.currentSurahId}. ${playbackState.surahNameEnglish}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = reciter.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(44.dp)) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = colors.goldAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) IslamicIcons.Pause else IslamicIcons.Play,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = colors.goldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = IslamicIcons.SkipNext,
                            contentDescription = "Next surah",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = colors.primaryGreen,
                trackColor = colors.surfaceHigh,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
            )
        }
    }
}

/**
 * Full-screen bottom sheet audio player with seek bar, next/prev, speed, repeat, and sleep timer.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullAudioPlayerSheet(
    playbackState: AudioPlaybackState,
    onDismiss: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCycleSpeed: () -> Unit,
    onCycleRepeat: () -> Unit,
    onSelectSleepTimer: (Int?) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val reciter = playbackState.reciter ?: return

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        contentColor = colors.textPrimary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ReciterInitialsAvatar(initials = reciter.initials, size = 72.dp)

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = playbackState.surahNameArabic,
                        style = ArabicTypography.display,
                        color = colors.goldAccent,
                    )
                }
                Text(
                    text = "${playbackState.currentSurahId}. ${playbackState.surahNameEnglish}",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = "${reciter.name}  •  ${reciter.style}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }

            if (!playbackState.errorMessage.isNullOrBlank()) {
                Text(
                    text = playbackState.errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.error,
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                val maxMs = playbackState.durationMs.coerceAtLeast(1L)
                Slider(
                    value = playbackState.positionMs.coerceIn(0L, maxMs).toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..maxMs.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = colors.goldAccent,
                        activeTrackColor = colors.primaryGreen,
                        inactiveTrackColor = colors.surfaceHigh,
                    ),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatDuration(playbackState.positionMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textMuted,
                    )
                    Text(
                        text = formatDuration(playbackState.durationMs),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = colors.textMuted,
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(52.dp)) {
                        Icon(
                            imageVector = IslamicIcons.SkipPrevious,
                            contentDescription = "Previous surah",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.primaryGreen,
                ) {
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(68.dp)) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = colors.background,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp),
                            )
                        } else {
                            Icon(
                                imageVector = if (playbackState.isPlaying) IslamicIcons.Pause else IslamicIcons.Play,
                                contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                                tint = colors.background,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(52.dp)) {
                        Icon(
                            imageVector = IslamicIcons.SkipNext,
                            contentDescription = "Next surah",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlayerChip(
                    label = "${playbackState.playbackSpeed}x",
                    selected = playbackState.playbackSpeed != 1.0f,
                    onClick = onCycleSpeed,
                )
                PlayerChip(
                    label = playbackState.repeatMode.label,
                    selected = playbackState.repeatMode.name != "OFF",
                    onClick = onCycleRepeat,
                )
                val sleepMinutes = playbackState.sleepTimerRemainingSeconds
                PlayerChip(
                    label = if (sleepMinutes != null) {
                        "Sleep ${sleepMinutes / 60}m ${sleepMinutes % 60}s"
                    } else {
                        "Sleep off"
                    },
                    selected = sleepMinutes != null,
                    onClick = {
                        val next = when {
                            sleepMinutes == null -> 15
                            sleepMinutes > 45 * 60 -> null
                            sleepMinutes > 30 * 60 -> 60
                            sleepMinutes > 15 * 60 -> 45
                            else -> 30
                        }
                        onSelectSleepTimer(next)
                    },
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}

@Composable
private fun PlayerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.deepGreen else colors.surfaceHigh,
        border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.goldAccent else colors.textPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

private fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }
}
