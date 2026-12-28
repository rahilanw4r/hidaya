package com.bootscreen.hidaya.feature.reciters

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.RubElHizbBadge
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.feature.pro.ProViewModel
import com.bootscreen.hidaya.feature.pro.RewardedDownloadGateSheet

/**
 * Reciter detail screen listing all 114 Surahs with play, offline download, repeat, and speed controls.
 */
@Composable
fun ReciterDetailScreen(
    onBack: () -> Unit,
    onOpenProUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: ReciterDetailViewModel = hiltViewModel(),
    proViewModel: ProViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monetizationState by proViewModel.state.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val reciter = uiState.reciter
    var gatedTrack by remember { mutableStateOf<ReciterTrack?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(reciter?.id) {
        listState.scrollToItem(0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = reciter?.name ?: "Reciter",
            subtitle = reciter?.let { "${it.country}  •  ${it.style}" },
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = IslamicIcons.Star,
            actionContentDescription = "Favourite reciter",
            onActionClick = viewModel::toggleFavourite,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                reciter?.let {
                    ReciterAvatar(reciter = it, size = 44.dp)
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = viewModel::cycleSpeed),
                ) {
                    Text(
                        text = "Speed ${uiState.playbackState.playbackSpeed}x",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = viewModel::cycleRepeat),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Repeat,
                            contentDescription = null,
                            tint = colors.goldAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = uiState.playbackState.repeatMode.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textPrimary,
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 46.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Search,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.surahQuery.isEmpty()) {
                            Text(
                                text = "Filter 114 surahs...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                        BasicTextField(
                            value = uiState.surahQuery,
                            onValueChange = viewModel::onSurahQueryChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.goldAccent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.tracks, key = { it.trackKey }) { track ->
                    val isCurrent = uiState.playbackState.reciter?.id == track.reciterId &&
                        uiState.playbackState.currentSurahId == track.surahId
                    val isPlaying = isCurrent && uiState.playbackState.isPlaying
                    val dlProgress = uiState.activeDownloads[track.trackKey]

                    SurahAudioRowCard(
                        track = track,
                        isCurrent = isCurrent,
                        isPlaying = isPlaying,
                        downloadProgress = dlProgress,
                        onPlayClick = { viewModel.playSurah(track.surahId) },
                        onDownloadClick = {
                            if (monetizationState.hasAdFreeAccess) {
                                viewModel.downloadSurah(track)
                            } else {
                                gatedTrack = track
                            }
                        },
                        onCancelDownload = { viewModel.cancelDownload(track) },
                        onDeleteDownload = { viewModel.deleteDownload(track) },
                    )
                }

                item(key = "bottom_pad") {
                    Spacer(modifier = Modifier.height(72.dp))
                }
            }
        }
    }

    gatedTrack?.let { track ->
        RewardedDownloadGateSheet(
            itemTitle = "Surah ${track.surahNameEnglish} (${reciter?.name ?: "Reciter"})",
            monetizationState = monetizationState,
            proViewModel = proViewModel,
            onDismiss = { gatedTrack = null },
            onUnlockedDownload = { viewModel.downloadSurah(track) },
            onOpenProUpgrade = onOpenProUpgrade,
        )
    }
}

@Composable
private fun SurahAudioRowCard(
    track: ReciterTrack,
    isCurrent: Boolean,
    isPlaying: Boolean,
    downloadProgress: PackDownloadProgress?,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    onDeleteDownload: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onPlayClick),
        shape = MaterialTheme.shapes.large,
        color = if (isCurrent) colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.10f) else colors.surface,
        border = BorderStroke(1.dp, if (isCurrent) colors.primaryGreen else colors.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                RubElHizbBadge(label = track.surahId.toString(), size = 38.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = track.surahNameEnglish,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (track.isDownloaded) {
                            "${track.ayahCount} ayahs  •  Offline"
                        } else {
                            "${track.ayahCount} ayahs  •  Stream"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (track.isDownloaded) colors.primaryGreen else colors.textMuted,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = track.surahNameArabic,
                        style = ArabicTypography.title,
                        color = colors.goldAccent,
                    )
                }

                when {
                    downloadProgress?.isRunning == true -> {
                        IconButton(onClick = onCancelDownload, modifier = Modifier.size(48.dp)) {
                            if (downloadProgress.progressPercent > 0) {
                                Text(
                                    text = "${downloadProgress.progressPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                CircularProgressIndicator(
                                    color = colors.primaryGreen,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    track.isDownloaded -> {
                        IconButton(onClick = onDeleteDownload, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = IslamicIcons.Trash,
                                contentDescription = "Delete downloaded audio",
                                tint = colors.textMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }

                    else -> {
                        IconButton(onClick = onDownloadClick, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = IslamicIcons.Download,
                                contentDescription = "Download surah audio",
                                tint = colors.textMuted,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = if (isCurrent) colors.primaryGreen else colors.surfaceHigh,
                    border = BorderStroke(1.dp, if (isCurrent) colors.primaryGreen else colors.outline),
                ) {
                    IconButton(
                        onClick = onPlayClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) IslamicIcons.Pause else IslamicIcons.Play,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = if (isCurrent) colors.background else colors.goldAccent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
