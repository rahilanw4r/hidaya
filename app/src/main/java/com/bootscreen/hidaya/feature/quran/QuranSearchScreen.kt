package com.bootscreen.hidaya.feature.quran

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.RubElHizbBadge
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.components.VoiceSearchButton
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.AyahSearchHit

/**
 * Full-text and reference search screen supporting `2:255`, `juz 30`, `page 604`,
 * surah names, and Arabic/English word search.
 */
@Composable
fun QuranSearchScreen(
    onBack: () -> Unit,
    onOpenSurah: (surahId: Int, ayahNumber: Int?) -> Unit,
    onOpenJuz: (juzNumber: Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranSearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Search Quran",
            subtitle = "Surah, 2:255, juz, page, or words",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 52.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Search,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.query.isEmpty()) {
                            Text(
                                text = "Try 2:255, juz 30, page 604, Kahf, or mercy",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = uiState.query,
                            onValueChange = viewModel::onQueryChanged,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = colors.textPrimary,
                            ),
                            cursorBrush = SolidColor(colors.goldAccent),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (uiState.isSearching) {
                        CircularProgressIndicator(
                            color = colors.primaryGreen,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp),
                        )
                    } else {
                        VoiceSearchButton(
                            prompt = "Speak a surah, ayah, or keyword",
                            onResult = viewModel::onQueryChanged,
                            buttonSize = 32.dp,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                uiState.directAyahJump?.let { hit ->
                    item(key = "direct_ayah") {
                        SectionHeader(title = "Direct reference")
                        Spacer(modifier = Modifier.height(6.dp))
                        SearchHitCard(
                            hit = hit,
                            onClick = { onOpenSurah(hit.surahId, hit.ayahNumber) },
                        )
                    }
                }

                uiState.directJuzJump?.let { juz ->
                    item(key = "direct_juz") {
                        SectionHeader(title = "Juz shortcut")
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onOpenJuz(juz) },
                            shape = MaterialTheme.shapes.large,
                            color = colors.deepGreen,
                            border = BorderStroke(1.dp, colors.primaryGreen),
                        ) {
                            Row(
                                modifier = Modifier.padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Open Juz $juz",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = IslamicIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                )
                            }
                        }
                    }
                }

                uiState.directPageJump?.let { hit ->
                    item(key = "direct_page") {
                        SectionHeader(title = "Page ${hit.pageNumber}")
                        Spacer(modifier = Modifier.height(6.dp))
                        SearchHitCard(
                            hit = hit,
                            onClick = { onOpenSurah(hit.surahId, hit.ayahNumber) },
                        )
                    }
                }

                if (uiState.matchingSurahs.isNotEmpty()) {
                    item(key = "surahs_header") {
                        SectionHeader(
                            title = "Surahs",
                            trailing = "${uiState.matchingSurahs.size}",
                        )
                    }
                    items(uiState.matchingSurahs, key = { "match_surah_${it.id}" }) { surah ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(MaterialTheme.shapes.large)
                                .clickable { onOpenSurah(surah.id, null) },
                            shape = MaterialTheme.shapes.large,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    RubElHizbBadge(label = surah.id.toString())
                                    Column {
                                        Text(
                                            text = surah.nameEnglish,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = colors.textPrimary,
                                        )
                                        Text(
                                            text = "${surah.meaning}  •  ${surah.ayahCount} ayahs",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.textMuted,
                                        )
                                    }
                                }
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = surah.nameArabic,
                                        style = ArabicTypography.title,
                                        color = colors.goldAccent,
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.matchingAyahs.isNotEmpty()) {
                    item(key = "ayahs_header") {
                        SectionHeader(
                            title = "Ayahs",
                            trailing = "${uiState.matchingAyahs.size}",
                        )
                    }
                    items(uiState.matchingAyahs, key = { "match_ayah_${it.ayahKey}" }) { hit ->
                        SearchHitCard(
                            hit = hit,
                            onClick = { onOpenSurah(hit.surahId, hit.ayahNumber) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchHitCard(
    hit: AyahSearchHit,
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
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "${hit.surahNameEnglish} ${hit.ayahKey}  •  Juz ${hit.juzNumber}  •  Page ${hit.pageNumber}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.goldAccent,
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = hit.textUthmani,
                    style = ArabicTypography.title,
                    color = colors.textPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Text(
                text = hit.translationText,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
