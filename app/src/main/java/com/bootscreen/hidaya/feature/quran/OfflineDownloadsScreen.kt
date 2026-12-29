package com.bootscreen.hidaya.feature.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.OfflineContentPack
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import com.bootscreen.hidaya.domain.model.TranslationPack
import com.bootscreen.hidaya.feature.pro.ProViewModel
import com.bootscreen.hidaya.feature.pro.RewardedDownloadGateSheet

/**
 * Screen for downloading and managing offline Quran translations, Tajweed script,
 * and 15-line Madani Mushaf packs via WorkManager.
 */
@Composable
fun OfflineDownloadsScreen(
    onBack: () -> Unit,
    onOpenProUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: OfflineDownloadsViewModel = hiltViewModel(),
    proViewModel: ProViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monetizationState by proViewModel.state.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    var gatedDownload by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.settings_my_downloads),
            subtitle = "${stringResource(R.string.translations_title)} • ${stringResource(R.string.mushaf_tajweed_title)}",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = stringResource(R.string.cd_back),
            onNavigationClick = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "study_packs_header") {
                SectionHeader(
                    title = stringResource(R.string.mushaf_tajweed_title),
                    trailing = stringResource(R.string.offline_packs_label),
                )
            }

            items(uiState.studyPacks, key = { it.id }) { pack ->
                StudyPackCard(
                    pack = pack,
                    progress = uiState.activeDownloads[pack.id],
                    onDownload = {
                        if (monetizationState.hasAdFreeAccess) {
                            viewModel.downloadStudyPack(pack.id)
                        } else {
                            gatedDownload = pack.title to { viewModel.downloadStudyPack(pack.id) }
                        }
                    },
                    onCancel = { viewModel.cancelDownload(pack.id) },
                    onToggleEnabled = { enabled -> viewModel.setStudyPackEnabled(pack.id, enabled) },
                    onDelete = { viewModel.deleteStudyPack(pack.id) },
                )
            }

            item(key = "translations_header") {
                Spacer(modifier = Modifier.height(6.dp))
                SectionHeader(
                    title = stringResource(R.string.translations_title),
                    trailing = stringResource(
                        R.string.offline_count_format,
                        uiState.translationPacks.count { it.isDownloaded },
                        uiState.translationPacks.size,
                    ),
                )
            }

            items(uiState.translationPacks, key = { it.id }) { pack ->
                TranslationPackCard(
                    pack = pack,
                    progress = uiState.activeDownloads[pack.id],
                    onDownload = {
                        if (monetizationState.hasAdFreeAccess) {
                            viewModel.downloadTranslation(pack)
                        } else {
                            gatedDownload = "${pack.name} (${pack.language})" to {
                                viewModel.downloadTranslation(pack)
                            }
                        }
                    },
                    onCancel = { viewModel.cancelDownload(pack.id) },
                    onSelect = { viewModel.selectTranslation(pack.id) },
                    onDelete = { viewModel.deleteTranslation(pack.id) },
                )
            }

            item(key = "downloads_footer") {
                Text(
                    text = stringResource(R.string.downloads_workmanager_note),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
                )
            }
        }
    }

    gatedDownload?.let { (label, launchDownload) ->
        RewardedDownloadGateSheet(
            itemTitle = label,
            monetizationState = monetizationState,
            proViewModel = proViewModel,
            onDismiss = { gatedDownload = null },
            onUnlockedDownload = launchDownload,
            onOpenProUpgrade = onOpenProUpgrade,
        )
    }
}

@Composable
private fun StudyPackCard(
    pack: OfflineContentPack,
    progress: PackDownloadProgress?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onDelete: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            1.dp,
            if (pack.isDownloaded && pack.isEnabled) colors.primaryGreen else colors.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = pack.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    val conciseSubtitle = when (pack.id) {
                        "tajweed_uthmani" -> "Colour-coded Uthmani script"
                        "mushaf_madani_lines" -> "604-page Madani layout"
                        else -> pack.subtitle
                    }
                    Text(
                        text = "$conciseSubtitle (${pack.sizeLabel})",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }

                if (pack.isDownloaded) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(
                            checked = pack.isEnabled,
                            onCheckedChange = onToggleEnabled,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.background,
                                checkedTrackColor = colors.primaryGreen,
                            ),
                        )
                        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = IslamicIcons.Trash,
                                contentDescription = "Remove ${pack.title}",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else if (progress?.isRunning == true) {
                    PackActionChip(
                        label = stringResource(R.string.action_cancel),
                        isPrimary = false,
                        onClick = onCancel,
                    )
                } else {
                    PackActionChip(
                        label = stringResource(R.string.action_download),
                        isPrimary = true,
                        onClick = onDownload,
                    )
                }
            }

            DownloadProgressSection(progress = progress)
        }
    }
}

@Composable
private fun TranslationPackCard(
    pack: TranslationPack,
    progress: PackDownloadProgress?,
    onDownload: () -> Unit,
    onCancel: () -> Unit,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .then(
                if (pack.isDownloaded) {
                    Modifier.clickable(onClick = onSelect)
                } else {
                    Modifier
                },
            ),
        shape = MaterialTheme.shapes.large,
        color = if (pack.isEnabled) colors.deepGreen.copy(alpha = if (colors.isDark) 0.52f else 0.10f) else colors.surface,
        border = BorderStroke(
            1.dp,
            if (pack.isEnabled) colors.primaryGreen else colors.outline,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = pack.language,
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.goldAccent,
                        )
                        if (pack.isBundled) {
                            Text(
                                text = "Bundled",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                    Text(
                        text = pack.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    if (pack.author.isNotBlank() && !pack.author.equals(pack.name, ignoreCase = true)) {
                        Text(
                            text = pack.author,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }
                }

                when {
                    progress?.isRunning == true -> {
                        PackActionChip(
                            label = stringResource(R.string.action_cancel),
                            isPrimary = false,
                            onClick = onCancel,
                        )
                    }

                    pack.isEnabled -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.primaryGreen.copy(alpha = 0.2f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(R.string.action_selected),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    pack.isDownloaded -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PackActionChip(
                                label = "Use",
                                isPrimary = true,
                                onClick = onSelect,
                            )
                            if (!pack.isBundled) {
                                IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
                                    Icon(
                                        imageVector = IslamicIcons.Trash,
                                        contentDescription = "Remove ${pack.name}",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        PackActionChip(
                            label = stringResource(R.string.action_download),
                            isPrimary = true,
                            onClick = onDownload,
                        )
                    }
                }
            }

            DownloadProgressSection(progress = progress)
        }
    }
}

@Composable
private fun PackActionChip(
    label: String,
    isPrimary: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (isPrimary) colors.selectedTint else colors.surfaceHigh,
        border = BorderStroke(1.dp, if (isPrimary) colors.primaryGreen else colors.outline),
        modifier = Modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (isPrimary) colors.selectedAccentText else colors.textPrimary,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DownloadProgressSection(progress: PackDownloadProgress?) {
    val colors = IslamicThemeTokens.colors
    if (progress == null) return

    if (progress.isRunning) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (progress.progressPercent > 0) {
                LinearProgressIndicator(
                    progress = { (progress.progressPercent / 100f).coerceIn(0f, 1f) },
                    color = colors.primaryGreen,
                    trackColor = colors.surfaceHigh,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                )
            } else {
                LinearProgressIndicator(
                    color = colors.primaryGreen,
                    trackColor = colors.surfaceHigh,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                )
            }
            Text(
                text = if (progress.progressPercent > 0) {
                    "Downloading... ${progress.progressPercent}%"
                } else {
                    "Queued for download..."
                },
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    } else if (!progress.errorMessage.isNullOrBlank()) {
        Text(
            text = "Download failed: ${progress.errorMessage}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.error,
        )
    }
}
