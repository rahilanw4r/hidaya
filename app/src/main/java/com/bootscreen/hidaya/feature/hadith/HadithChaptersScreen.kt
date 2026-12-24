package com.bootscreen.hidaya.feature.hadith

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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.RubElHizbBadge
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.HadithChapterInfo
import com.bootscreen.hidaya.feature.pro.ProViewModel
import com.bootscreen.hidaya.feature.pro.RewardedDownloadGateSheet

/**
 * Chapters directory for a Hadith collection with jump-to-number and offline pack controls.
 */
@Composable
fun HadithChaptersScreen(
    onBack: () -> Unit,
    onOpenChapter: (collectionId: String, chapterNumber: Int, targetHadith: String?) -> Unit,
    onOpenProUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HadithChaptersViewModel = hiltViewModel(),
    proViewModel: ProViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monetizationState by proViewModel.state.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val collection = uiState.collection
    var showDownloadGate by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = collection?.name ?: "Collection",
            subtitle = collection?.let { "${it.chapterCount} books  •  ${it.totalHadiths} hadiths" },
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = when {
                collection == null || collection.isBundled -> null
                collection.isDownloaded -> IslamicIcons.Trash
                else -> IslamicIcons.Download
            },
            actionContentDescription = if (collection?.isDownloaded == true) "Remove offline pack" else "Download offline pack",
            onActionClick = {
                if (collection == null || collection.isBundled) return@IslamicScreenHeader
                when {
                    collection.isDownloaded -> viewModel.deleteOffline()
                    monetizationState.hasAdFreeAccess -> viewModel.downloadOffline()
                    else -> showDownloadGate = true
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            uiState.downloadProgress?.let { dl ->
                if (dl.isRunning) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LinearProgressIndicator(
                            progress = { (dl.progressPercent / 100f).coerceIn(0f, 1f) },
                            color = colors.primaryGreen,
                            trackColor = colors.surfaceHigh,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Downloading collection... ${dl.progressPercent}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                            Text(
                                text = "Cancel",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.goldAccent,
                                modifier = Modifier.clickable(onClick = viewModel::cancelDownload),
                            )
                        }
                    }
                } else if (!dl.errorMessage.isNullOrBlank()) {
                    Text(
                        text = "Download failed: ${dl.errorMessage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.error,
                    )
                }
            }

            // Jump to Hadith by number
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 50.dp)
                        .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.jumpNumberQuery.isEmpty()) {
                            Text(
                                text = "Jump to hadith number (e.g. 1)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                        BasicTextField(
                            value = uiState.jumpNumberQuery,
                            onValueChange = viewModel::onJumpNumberChanged,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Go,
                            ),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    collection?.id?.let { cid ->
                                        viewModel.jumpToHadith { ch, num ->
                                            onOpenChapter(cid, ch, num)
                                        }
                                    }
                                },
                            ),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.goldAccent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.deepGreen,
                        border = BorderStroke(1.dp, colors.primaryGreen),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 38.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(enabled = !uiState.isJumping) {
                                collection?.id?.let { cid ->
                                    viewModel.jumpToHadith { ch, num ->
                                        onOpenChapter(cid, ch, num)
                                    }
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (uiState.isJumping) {
                                CircularProgressIndicator(
                                    color = colors.goldAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text(
                                    text = "Jump",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.goldAccent,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            uiState.jumpError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.error,
                )
            }

            // Filter chapters
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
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
                        if (uiState.chapterQuery.isEmpty()) {
                            Text(
                                text = "Filter chapters...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                        BasicTextField(
                            value = uiState.chapterQuery,
                            onValueChange = viewModel::onChapterQueryChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.goldAccent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            SectionHeader(
                title = "Chapters",
                trailing = "${uiState.chapters.size}",
            )

            val listState = remember(collection?.id) { LazyListState(0, 0) }
            LaunchedEffect(collection?.id, uiState.chapterQuery) {
                if (uiState.chapterQuery.isBlank() && uiState.chapters.isNotEmpty()) {
                    listState.scrollToItem(0)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(uiState.chapters, key = { "${it.collectionId}_${it.chapterNumber}" }) { chapter ->
                    ChapterRowCard(
                        chapter = chapter,
                        onClick = { onOpenChapter(chapter.collectionId, chapter.chapterNumber, null) },
                    )
                }
                item(key = "pad") {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    if (showDownloadGate && collection != null) {
        RewardedDownloadGateSheet(
            itemTitle = "${collection.name} (${collection.totalHadiths} hadiths)",
            monetizationState = monetizationState,
            proViewModel = proViewModel,
            onDismiss = { showDownloadGate = false },
            onUnlockedDownload = { viewModel.downloadOffline() },
            onOpenProUpgrade = onOpenProUpgrade,
        )
    }
}

@Composable
private fun ChapterRowCard(
    chapter: HadithChapterInfo,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                RubElHizbBadge(label = chapter.chapterNumber.toString(), size = 38.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    if (chapter.firstHadith > 0 && chapter.lastHadith >= chapter.firstHadith) {
                        Text(
                            text = "Hadith ${chapter.firstHadith} - ${chapter.lastHadith}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }
                }
            }
            Icon(
                imageVector = IslamicIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
