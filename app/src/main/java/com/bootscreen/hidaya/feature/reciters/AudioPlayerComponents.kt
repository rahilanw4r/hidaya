package com.bootscreen.hidaya.feature.reciters

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.AudioLyricsSync
import com.bootscreen.hidaya.domain.model.AudioPlaybackState
import com.bootscreen.hidaya.domain.model.RecitationLyricsState
import java.util.Locale

private enum class FullPlayerTab {
    PLAYER,
    LYRICS,
}

/**
 * Compact persistent mini player shown above the navigation pill whenever audio is active,
 * including a close button to stop playback and dismiss the mini bar.
 */
@Composable
fun MiniPlayerBar(
    playbackState: AudioPlaybackState,
    onOpenFullPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onClose: () -> Unit,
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
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ReciterAvatar(reciter = reciter, size = 40.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = "${playbackState.currentSurahId}. ${playbackState.surahNameEnglish}",
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = playbackState.errorMessage?.takeIf { it.isNotBlank() } ?: reciter.name,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (!playbackState.errorMessage.isNullOrBlank()) colors.error else colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(40.dp)) {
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
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Close,
                            contentDescription = "Stop and close player",
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp),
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
 * Full-screen bottom sheet audio player with seek bar, next/prev, speed, repeat, sleep timer,
 * stop/close action, and Spotify-style synced Ayah Lyrics mode.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FullAudioPlayerSheet(
    playbackState: AudioPlaybackState,
    lyricsState: RecitationLyricsState,
    onDismiss: () -> Unit,
    onClosePlayback: () -> Unit,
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var activeTab by rememberSaveable { mutableStateOf(FullPlayerTab.PLAYER) }
    var showSleepTimerSheet by remember { mutableStateOf(false) }

    val activeAyahNumber = remember(lyricsState.timings, playbackState.positionMs) {
        AudioLyricsSync.activeAyahNumber(lyricsState.timings, playbackState.positionMs)
    }
    val activeAyah = remember(lyricsState.ayahs, activeAyahNumber) {
        lyricsState.ayahs.firstOrNull { it.ayahNumber == activeAyahNumber }
            ?: lyricsState.ayahs.firstOrNull()
    }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Centered segmented [ Player | Lyrics ] tabs
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerChip(
                        label = "Player",
                        selected = activeTab == FullPlayerTab.PLAYER,
                        onClick = { activeTab = FullPlayerTab.PLAYER },
                    )
                    PlayerChip(
                        label = "Lyrics",
                        selected = activeTab == FullPlayerTab.LYRICS,
                        onClick = { activeTab = FullPlayerTab.LYRICS },
                    )
                }
            }

            AnimatedContent(
                targetState = activeTab,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                },
                label = "full_player_tab",
            ) { tab ->
                if (tab == FullPlayerTab.PLAYER) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val reduceMotion = IslamicThemeTokens.reduceMotion
                        val pulseScale = if (playbackState.isPlaying && !reduceMotion) {
                            val inf = rememberInfiniteTransition(label = "avatar_aura")
                            inf.animateFloat(
                                initialValue = 1.0f,
                                targetValue = 1.16f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1400),
                                    repeatMode = RepeatMode.Reverse,
                                ),
                                label = "aura_scale",
                            ).value
                        } else {
                            1.0f
                        }
                        Box(contentAlignment = Alignment.Center) {
                            if (playbackState.isPlaying) {
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .scale(pulseScale)
                                        .background(
                                            color = colors.primaryGreen.copy(alpha = 0.20f),
                                            shape = CircleShape,
                                        ),
                                )
                            }
                            ReciterAvatar(reciter = reciter, size = 76.dp)
                        }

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
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "${reciter.name}  •  ${reciter.style}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }

                        // Compact Spotify-style live Lyrics preview card (tap to open full synced view)
                        if (activeAyah != null) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = Color(0xFF132D21),
                                border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.55f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable { activeTab = FullPlayerTab.LYRICS },
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "LYRICS  •  AYAH ${activeAyah.ayahNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color(0xFFE0B861),
                                        )
                                        Text(
                                            text = "Expand",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFC5D4CC),
                                        )
                                    }
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = activeAyah.textUthmani,
                                            style = ArabicTypography.title.copy(fontSize = 19.sp, lineHeight = 32.sp),
                                            color = Color(0xFFF2F5F3),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (activeAyah.translationText.isNotBlank()) {
                                        Text(
                                            text = activeAyah.translationText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFC5D4CC),
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Full Spotify-style scrollable, tap-to-seek Lyrics pane
                    SpotifyLyricsPanel(
                        surahTitle = "${playbackState.currentSurahId}. ${playbackState.surahNameEnglish}",
                        lyricsState = lyricsState,
                        activeAyahNumber = activeAyahNumber,
                        onTapAyahSeek = { ayahNum ->
                            val target = lyricsState.timings.firstOrNull { it.ayahNumber == ayahNum }
                            if (target != null) {
                                onSeekTo(target.startMs)
                            }
                        },
                    )
                }
            }

            if (!playbackState.errorMessage.isNullOrBlank()) {
                Text(
                    text = playbackState.errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.error,
                )
            }

            // Seek slider + duration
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

            // Transport controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    IconButton(onClick = onSkipPrevious, modifier = Modifier.size(50.dp)) {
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
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.size(64.dp)) {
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
                    IconButton(onClick = onSkipNext, modifier = Modifier.size(50.dp)) {
                        Icon(
                            imageVector = IslamicIcons.SkipNext,
                            contentDescription = "Next surah",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            if (activeTab == FullPlayerTab.PLAYER) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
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
                    val sleepSeconds = playbackState.sleepTimerRemainingSeconds
                    PlayerChip(
                        label = if (sleepSeconds != null) {
                            "Sleep ${sleepSeconds / 60}m ${sleepSeconds % 60}s"
                        } else {
                            "Sleep Timer"
                        },
                        selected = sleepSeconds != null,
                        onClick = { showSleepTimerSheet = true },
                    )
                }
            }

            // Prominent Stop & Close playback button
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.error.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                border = BorderStroke(1.dp, colors.error.copy(alpha = 0.45f)),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        onClosePlayback()
                        onDismiss()
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Close,
                        contentDescription = "Stop playback",
                        tint = colors.error,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Stop Playback",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.error,
                    )
                }
            }
        }
    }

    if (showSleepTimerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSleepTimerSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Sleep Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Automatically pause recitation after a set duration.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                val timerOptions = listOf<Pair<Int?, String>>(
                    null to "Off",
                    15 to "15 minutes",
                    30 to "30 minutes",
                    45 to "45 minutes",
                    60 to "60 minutes",
                )
                timerOptions.forEach { (minutes, label) ->
                    val isSelected = if (minutes == null) {
                        playbackState.sleepTimerRemainingSeconds == null
                    } else {
                        playbackState.sleepTimerRemainingSeconds?.let { it in ((minutes - 15) * 60 + 1)..(minutes * 60) } == true
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) colors.selectedTint else colors.surfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (isSelected) colors.selectedAccentText else colors.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectSleepTimer(minutes)
                                showSleepTimerSheet = false
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) colors.selectedAccentText else colors.textPrimary,
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = IslamicIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.selectedAccentText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpotifyLyricsPanel(
    surahTitle: String,
    lyricsState: RecitationLyricsState,
    activeAyahNumber: Int?,
    onTapAyahSeek: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    val activeIndex = remember(lyricsState.ayahs, activeAyahNumber) {
        lyricsState.ayahs.indexOfFirst { it.ayahNumber == activeAyahNumber }.takeIf { it >= 0 } ?: 0
    }

    LaunchedEffect(activeIndex, lyricsState.ayahs.size) {
        if (lyricsState.ayahs.isNotEmpty()) {
            listState.animateScrollToItem((activeIndex - 1).coerceAtLeast(0))
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0F241A),
        border = BorderStroke(1.dp, Color(0xFF2E9E6B).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(340.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF14513A),
                            Color(0xFF0F241A),
                            Color(0xFF0C1A13),
                        ),
                    ),
                ),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = surahTitle,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFF2F5F3),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFF0F1411).copy(alpha = 0.45f),
                    ) {
                        Text(
                            text = if (lyricsState.isExactSynced) "Synced Ayahs" else "Estimated Sync",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFE0B861),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                if (lyricsState.ayahs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color(0xFFE0B861))
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    ) {
                        itemsIndexed(
                            items = lyricsState.ayahs,
                            key = { _, ayah -> ayah.ayahKey },
                        ) { idx, ayah ->
                            val isActive = ayah.ayahNumber == activeAyahNumber
                            val isPast = idx < activeIndex
                            val rowAlpha = when {
                                isActive -> 1f
                                isPast -> 0.48f
                                else -> 0.70f
                            }
                            val cardBg by animateColorAsState(
                                targetValue = if (isActive) {
                                    Color(0xFF1F6B4E).copy(alpha = 0.55f)
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(durationMillis = 220),
                                label = "lyric_bg",
                            )
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = cardBg,
                                border = if (isActive) {
                                    BorderStroke(1.dp, Color(0xFFE0B861).copy(alpha = 0.55f))
                                } else {
                                    null
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onTapAyahSeek(ayah.ayahNumber) }
                                    .alpha(rowAlpha),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "Ayah ${ayah.ayahNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActive) Color(0xFFE0B861) else Color(0xFF9AA6A0),
                                    )
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = ayah.textUthmani,
                                            style = ArabicTypography.title.copy(
                                                fontSize = if (isActive) 22.sp else 19.sp,
                                                lineHeight = if (isActive) 38.sp else 32.sp,
                                            ),
                                            color = if (isActive) Color(0xFFFFFFFF) else Color(0xFFD6DFD9),
                                            textAlign = TextAlign.Right,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    if (ayah.translationText.isNotBlank()) {
                                        Text(
                                            text = ayah.translationText,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontWeight = if (isActive) FontWeight.Medium else FontWeight.Normal,
                                            ),
                                            color = if (isActive) Color(0xFFEAEFE9) else Color(0xFFB5C2BB),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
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
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onHeroPrimary else colors.textPrimary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                softWrap = false,
            )
        }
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
