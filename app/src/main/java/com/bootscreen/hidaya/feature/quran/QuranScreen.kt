package com.bootscreen.hidaya.feature.quran

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.bootscreen.hidaya.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.RubElHizbBadge
import com.bootscreen.hidaya.core.designsystem.components.VoiceSearchButton
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.BookmarkItem
import com.bootscreen.hidaya.domain.model.JuzSummary
import com.bootscreen.hidaya.domain.model.KhatamGoal
import com.bootscreen.hidaya.domain.model.ReadingProgress
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.model.TranslationPack

/**
 * Quran tab screen featuring search entry, continue-reading hero card,
 * daily Khatam goal ring, translations summary, and Surahs/Juz/Favourites/Bookmarks tabs.
 */
@Composable
fun QuranScreen(
    onOpenSearch: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSurah: (surahId: Int, ayahNumber: Int?) -> Unit,
    onOpenJuz: (juzNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    onVoiceSearch: (String) -> Unit = { onOpenSearch() },
    viewModel: QuranViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_quran),
            subtitle = stringResource(R.string.quran_subtitle),
            actionIcon = IslamicIcons.Search,
            actionContentDescription = stringResource(R.string.cd_search_quran),
            onActionClick = onOpenSearch,
        )

        if (uiState.isImporting && uiState.surahs.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = colors.primaryGreen)
                    Text(
                        text = stringResource(R.string.quran_preparing),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }
            return
        }

        val listState = rememberLazyListState()
        LaunchedEffect(uiState.selectedTab) {
            listState.scrollToItem(0)
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search_bar") {
                QuranSearchTrigger(
                    onClick = onOpenSearch,
                    onVoiceQuery = onVoiceSearch,
                )
            }

            item(key = "continue_reading") {
                ContinueReadingCard(
                    progress = uiState.readingProgress,
                    onResume = {
                        val prog = uiState.readingProgress
                        if (prog != null) {
                            onOpenSurah(prog.surahId, prog.ayahNumber)
                        } else {
                            onOpenSurah(1, 1)
                        }
                    },
                )
            }

            item(key = "khatam_and_packs") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KhatamGoalCard(
                        goal = uiState.khatamGoal,
                        onSelectTarget = viewModel::setDailyKhatamTarget,
                        modifier = Modifier.weight(1f),
                    )
                    TranslationsOverviewCard(
                        packs = uiState.translationPacks,
                        onClick = onOpenDownloads,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "tabs") {
                QuranTabSelector(
                    selectedTab = uiState.selectedTab,
                    onSelectTab = viewModel::selectTab,
                )
            }

            when (uiState.selectedTab) {
                QuranTab.SURAHS -> {
                    items(uiState.surahs, key = { "surah_${it.id}" }) { surah ->
                        SurahListItemCard(
                            surah = surah,
                            onClick = { onOpenSurah(surah.id, null) },
                            onToggleFavourite = { viewModel.toggleSurahFavourite(surah.id) },
                        )
                    }
                }

                QuranTab.JUZ -> {
                    items(uiState.juzList, key = { "juz_${it.juzNumber}" }) { juz ->
                        JuzListItemCard(
                            juz = juz,
                            onClick = { onOpenJuz(juz.juzNumber) },
                        )
                    }
                }

                QuranTab.FAVOURITES -> {
                    if (uiState.favouriteSurahs.isEmpty()) {
                        item(key = "empty_favs") {
                            EmptyTabCard(
                                title = stringResource(R.string.empty_fav_surahs_title),
                                message = stringResource(R.string.empty_fav_surahs_msg),
                            )
                        }
                    } else {
                        items(uiState.favouriteSurahs, key = { "fav_${it.id}" }) { surah ->
                            SurahListItemCard(
                                surah = surah,
                                onClick = { onOpenSurah(surah.id, null) },
                                onToggleFavourite = { viewModel.toggleSurahFavourite(surah.id) },
                            )
                        }
                    }
                }

                QuranTab.BOOKMARKS -> {
                    if (uiState.bookmarks.isEmpty()) {
                        item(key = "empty_bookmarks") {
                            EmptyTabCard(
                                title = stringResource(R.string.empty_bookmarks_title),
                                message = stringResource(R.string.empty_bookmarks_msg),
                            )
                        }
                    } else {
                        items(uiState.bookmarks, key = { "bm_${it.ayahKey}" }) { bookmark ->
                            BookmarkListItemCard(
                                bookmark = bookmark,
                                onClick = { onOpenSurah(bookmark.surahId, bookmark.ayahNumber) },
                                onRemove = {
                                    viewModel.removeBookmark(
                                        ayahKey = bookmark.ayahKey,
                                        surahId = bookmark.surahId,
                                        ayahNumber = bookmark.ayahNumber,
                                    )
                                },
                            )
                        }
                    }
                }
            }

            item(key = "bottom_spacer") {
                HidayaBrandFooter()
            }
        }
    }
}

@Composable
private fun QuranSearchTrigger(
    onClick: () -> Unit,
    onVoiceQuery: (String) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = IslamicIcons.Search,
                contentDescription = null,
                tint = colors.goldAccent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.quran_search_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            VoiceSearchButton(
                prompt = "Speak a surah, ayah, or keyword",
                onResult = onVoiceQuery,
                buttonSize = 36.dp,
            )
        }
    }
}

@Composable
private fun ContinueReadingCard(
    progress: ReadingProgress?,
    onResume: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val cardBg = if (colors.isDark) colors.deepGreen else Color(0xFF14513A)
    val onCardPrimary = Color(0xFFF2F5F3)
    val onCardMuted = Color(0xFFC5D4CC)
    val gold = Color(0xFFE0B861)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .clickable(role = Role.Button, onClick = onResume),
        shape = MaterialTheme.shapes.extraLarge,
        color = cardBg,
        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier.matchParentSize(),
                accentColor = gold,
            )
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (progress == null) "START READING" else "CONTINUE READING",
                        style = MaterialTheme.typography.labelMedium,
                        color = gold,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = progress?.let { "Page ${it.pageNumber} / 604" } ?: "Page 1 / 604",
                        style = MaterialTheme.typography.labelMedium,
                        color = onCardMuted,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = progress?.surahNameEnglish ?: "Al-Fatihah",
                            style = MaterialTheme.typography.titleLarge,
                            color = onCardPrimary,
                        )
                        Text(
                            text = progress?.let {
                                "Ayah ${it.ayahNumber} of ${it.totalAyahsInSurah}"
                            } ?: "The Opener  •  7 ayahs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onCardMuted,
                        )
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = progress?.surahNameArabic ?: "الفاتحة",
                            style = ArabicTypography.title,
                            color = gold,
                        )
                    }
                }

                val ratio = progress?.let {
                    (it.ayahNumber.toFloat() / it.totalAyahsInSurah.coerceAtLeast(1).toFloat())
                        .coerceIn(0.03f, 1f)
                } ?: 0f
                LinearProgressIndicator(
                    progress = { ratio },
                    color = gold,
                    trackColor = Color(0xFF0F1411).copy(alpha = 0.45f),
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp),
                )
            }
        }
    }
}

@Composable
private fun KhatamGoalCard(
    goal: KhatamGoal,
    onSelectTarget: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    var expanded by remember { mutableStateOf(false) }
    val progress = (goal.pagesReadToday.toFloat() / goal.dailyPagesTarget.coerceAtLeast(1))
        .coerceIn(0f, 1f)

    Box(modifier = modifier) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable(role = Role.Button, onClick = { expanded = true }),
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(44.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                        drawCircle(color = colors.outline, style = stroke)
                        if (progress > 0f) {
                            drawArc(
                                color = colors.primaryGreen,
                                startAngle = -90f,
                                sweepAngle = 360f * progress,
                                useCenter = false,
                                style = stroke,
                            )
                        }
                    }
                    Text(
                        text = "${goal.pagesReadToday}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Khatam goal",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${goal.pagesReadToday}/${goal.dailyPagesTarget} pages today",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = colors.surface,
        ) {
            listOf(2, 4, 8, 10, 20).forEach { target ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "$target pages / day",
                            color = if (target == goal.dailyPagesTarget) colors.goldAccent else colors.textPrimary,
                        )
                    },
                    onClick = {
                        onSelectTarget(target)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun TranslationsOverviewCard(
    packs: List<TranslationPack>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val activePack = packs.firstOrNull { it.isEnabled }
    val downloadedCount = packs.count { it.isDownloaded }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Offline packs",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
            )
            Text(
                text = activePack?.language ?: "English",
                style = MaterialTheme.typography.titleMedium,
                color = colors.goldAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$downloadedCount/${packs.size} translations",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun QuranTabSelector(
    selectedTab: QuranTab,
    onSelectTab: (QuranTab) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QuranTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (selected) {
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.14f)
                    } else {
                        Color.Transparent
                    },
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Tab, onClick = { onSelectTab(tab) }),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(tab.labelRes),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                if (colors.isDark) colors.goldAccent else colors.primaryGreen
                            } else {
                                colors.textMuted
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahListItemCard(
    surah: SurahInfo,
    onClick: () -> Unit,
    onToggleFavourite: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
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
                RubElHizbBadge(label = surah.id.toString())
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = surah.nameEnglish,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${surah.meaning}  •  ${surah.ayahCount} ayahs",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                        maxLines = 2,
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = surah.nameArabic,
                        style = ArabicTypography.title,
                        color = colors.goldAccent,
                    )
                }
                IconButton(
                    onClick = onToggleFavourite,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Star,
                        contentDescription = if (surah.isFavourite) "Remove favourite" else "Favourite surah",
                        tint = if (surah.isFavourite) colors.goldAccent else colors.textMuted.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun JuzListItemCard(
    juz: JuzSummary,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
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
            ) {
                RubElHizbBadge(label = juz.juzNumber.toString())
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Juz ${juz.juzNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "Starts at ${juz.startSurahName} ${juz.startSurahId}:${juz.startAyahNumber}  •  ${juz.ayahCount} ayahs",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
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

@Composable
private fun BookmarkListItemCard(
    bookmark: BookmarkItem,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${bookmark.surahNameEnglish} ${bookmark.ayahKey}  •  Page ${bookmark.pageNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.goldAccent,
                )
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = "Remove bookmark" },
                ) {
                    Icon(
                        imageVector = IslamicIcons.Bookmark,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = bookmark.textUthmani,
                    style = ArabicTypography.title,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = bookmark.translationText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyTabCard(
    title: String,
    message: String,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
    }
}
