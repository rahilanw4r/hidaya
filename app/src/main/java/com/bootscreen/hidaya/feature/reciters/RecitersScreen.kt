package com.bootscreen.hidaya.feature.reciters

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.bootscreen.hidaya.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.components.VoiceSearchButton
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.ReciterInfo

/**
 * Reciters directory tab with search, country filter chips, Reciter of the Day,
 * favourites, popular reciters, and horizontal country rows with See All support.
 */
@Composable
fun RecitersScreen(
    onOpenReciter: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecitersViewModel = hiltViewModel(),
    audioPlayerViewModel: AudioPlayerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_reciters),
            subtitle = stringResource(R.string.reciters_subtitle),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "search_bar") {
                ReciterSearchBar(
                    query = uiState.searchQuery,
                    onQueryChange = viewModel::onSearchQueryChanged,
                )
            }

            item(key = "country_chips") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.countries.forEach { country ->
                        val selected = uiState.selectedCountry == country
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (selected) {
                                colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.14f)
                            } else {
                                colors.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.primaryGreen else colors.outline,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Tab) { viewModel.selectCountry(country) },
                        ) {
                            Text(
                                text = country,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) {
                                    if (colors.isDark) colors.goldAccent else colors.primaryGreen
                                } else {
                                    colors.textPrimary
                                },
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            if (uiState.isFiltering) {
                val primarySurah = uiState.matchedSurahs.firstOrNull()
                if (primarySurah != null) {
                    item(key = "surah_match_header") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.14f),
                            border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = "Surah ${primarySurah.id} · ${primarySurah.nameEnglish}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.goldAccent,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${primarySurah.meaning} · Tap any reciter below to play",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                                Icon(
                                    imageVector = IslamicIcons.Play,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                item(key = "filtered_header") {
                    SectionHeader(
                        title = when {
                            primarySurah != null -> "Play ${primarySurah.nameEnglish}"
                            uiState.selectedCountry != RecitersUiState.ALL_COUNTRIES -> uiState.selectedCountry
                            else -> stringResource(R.string.results_label)
                        },
                        trailing = stringResource(R.string.reciter_count_format, uiState.filteredReciters.size),
                    )
                }

                if (uiState.filteredReciters.isEmpty()) {
                    item(key = "no_matches") {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(R.string.no_matching_reciters),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredReciters,
                        key = { "filtered_${it.id}" },
                        contentType = { "reciter_row" },
                    ) { reciter ->
                        ReciterListRowCard(
                            reciter = reciter,
                            onClick = {
                                if (primarySurah != null) {
                                    audioPlayerViewModel.playSurahWithReciter(reciter, primarySurah)
                                } else {
                                    onOpenReciter(reciter.id)
                                }
                            },
                            onToggleFavourite = { viewModel.toggleFavourite(reciter.id) },
                        )
                    }
                }
            } else {
                uiState.reciterOfTheDay?.let { featured ->
                    item(key = "reciter_of_the_day") {
                        ReciterOfTheDayCard(
                            reciter = featured,
                            onClick = { onOpenReciter(featured.id) },
                        )
                    }
                }

                if (uiState.favouriteReciters.isNotEmpty()) {
                    item(key = "favs_section") {
                        SectionHeader(
                            title = stringResource(R.string.my_favourites),
                            trailing = "${uiState.favouriteReciters.size}",
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ReciterHorizontalRow(
                            reciters = uiState.favouriteReciters,
                            onOpenReciter = onOpenReciter,
                            onToggleFavourite = viewModel::toggleFavourite,
                        )
                    }
                }

                item(key = "popular_section") {
                    SectionHeader(
                        title = stringResource(R.string.popular_reciters),
                        trailing = "${uiState.popularReciters.size}",
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    ReciterHorizontalRow(
                        reciters = uiState.popularReciters,
                        onOpenReciter = onOpenReciter,
                        onToggleFavourite = viewModel::toggleFavourite,
                    )
                }

                uiState.groupedByCountry.forEach { (country, reciters) ->
                    item(key = "country_$country") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = country,
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "See all",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { viewModel.selectCountry(country) }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        ReciterHorizontalRow(
                            reciters = reciters,
                            onOpenReciter = onOpenReciter,
                            onToggleFavourite = viewModel::toggleFavourite,
                        )
                    }
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(com.bootscreen.hidaya.core.designsystem.components.LocalScaffoldBottomPadding.current + 16.dp))
            }
        }
    }
}

@Composable
private fun ReciterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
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
                if (query.isEmpty()) {
                    Text(
                        text = "Search reciter or surah",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.goldAccent),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            VoiceSearchButton(
                prompt = "Speak a reciter name or country",
                onResult = onQueryChange,
                buttonSize = 32.dp,
            )
        }
    }
}

@Composable
private fun ReciterOfTheDayCard(
    reciter: ReciterInfo,
    onClick: () -> Unit,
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
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.extraLarge,
        color = cardBg,
        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.55f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier.matchParentSize(),
                accentColor = gold,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                ReciterAvatar(
                    reciter = reciter,
                    size = 64.dp,
                    containerColor = Color(0xFF0F1411).copy(alpha = 0.48f),
                    textColor = gold,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "RECITER OF THE DAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = gold,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = reciter.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = onCardPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${reciter.country}  •  ${reciter.style}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = onCardMuted,
                    )
                }
                Icon(
                    imageVector = IslamicIcons.Play,
                    contentDescription = "Open reciter",
                    tint = gold,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun ReciterHorizontalRow(
    reciters: List<ReciterInfo>,
    onOpenReciter: (Int) -> Unit,
    onToggleFavourite: (Int) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(
            items = reciters,
            key = { it.id },
            contentType = { "reciter_card" },
        ) { reciter ->
            Surface(
                modifier = Modifier
                    .width(176.dp)
                    .clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button) { onOpenReciter(reciter.id) },
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReciterAvatar(reciter = reciter, size = 58.dp)
                        IconButton(
                            onClick = { onToggleFavourite(reciter.id) },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = IslamicIcons.Star,
                                contentDescription = if (reciter.isFavourite) "Unfavourite" else "Favourite",
                                tint = if (reciter.isFavourite) colors.goldAccent else colors.textMuted.copy(alpha = 0.5f),
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = reciter.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = reciter.style,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReciterListRowCard(
    reciter: ReciterInfo,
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
                ReciterAvatar(reciter = reciter, size = 56.dp)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = reciter.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${reciter.country}  •  ${reciter.style}",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
            }

            IconButton(
                onClick = onToggleFavourite,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = IslamicIcons.Star,
                    contentDescription = if (reciter.isFavourite) "Remove favourite" else "Favourite reciter",
                    tint = if (reciter.isFavourite) colors.goldAccent else colors.textMuted.copy(alpha = 0.5f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/** Circular reciter portrait with automatic gold-ringed initials fallback. */
@Composable
fun ReciterAvatar(
    reciter: ReciterInfo,
    size: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = IslamicThemeTokens.colors.surfaceHigh,
    textColor: Color = IslamicThemeTokens.colors.goldAccent,
) {
    val portraitRes = reciterPortraitDrawableRes(reciter.id)
    if (portraitRes != null) {
        val colors = IslamicThemeTokens.colors
        Surface(
            modifier = modifier.size(size),
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(2.dp, colors.goldAccent.copy(alpha = 0.85f)),
            shadowElevation = 4.dp,
        ) {
            Image(
                painter = painterResource(id = portraitRes),
                contentDescription = reciter.name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    } else {
        ReciterInitialsAvatar(
            initials = reciter.initials,
            size = size,
            modifier = modifier,
            containerColor = containerColor,
            textColor = textColor,
        )
    }
}

@DrawableRes
fun reciterPortraitDrawableRes(reciterId: Int): Int? = when (reciterId) {
    7 -> R.drawable.reciter_afasy
    3 -> R.drawable.reciter_sudais
    10 -> R.drawable.reciter_shuraim
    4 -> R.drawable.reciter_shatri
    5 -> R.drawable.reciter_rifai
    97 -> R.drawable.reciter_dosari
    161 -> R.drawable.reciter_tunaiji
    1001 -> R.drawable.reciter_muaiqly
    1002 -> R.drawable.reciter_ghamdi
    1003 -> R.drawable.reciter_hudhaify
    1004 -> R.drawable.reciter_bukhatir
    1, 2 -> R.drawable.reciter_abdulbaset
    6, 12 -> R.drawable.reciter_husary
    8, 9 -> R.drawable.reciter_minshawi
    1005 -> R.drawable.reciter_mustafa
    1006 -> R.drawable.reciter_noreen
    1007 -> R.drawable.reciter_zain
    1008 -> R.drawable.reciter_qazabri
    1009 -> R.drawable.reciter_abbad
    1010 -> R.drawable.reciter_baleela
    1011 -> R.drawable.reciter_qatami
    1012 -> R.drawable.reciter_juhany
    1013 -> R.drawable.reciter_alijaber
    1014 -> R.drawable.reciter_ayyub
    1015 -> R.drawable.reciter_ajmi
    1016 -> R.drawable.reciter_abkr
    1017 -> R.drawable.reciter_banna
    1018 -> R.drawable.reciter_jibreel
    1019 -> R.drawable.reciter_koshi
    1020 -> R.drawable.reciter_benkirane
    1021 -> R.drawable.reciter_gharbi
    1022 -> R.drawable.reciter_jazairi
    1023 -> R.drawable.reciter_sohaib
    1024 -> R.drawable.reciter_osman
    1025 -> R.drawable.reciter_suwayd
    1026 -> R.drawable.reciter_hawwa
    1027 -> R.drawable.reciter_raad
    1028 -> R.drawable.reciter_taher
    1029 -> R.drawable.reciter_soufi
    1030 -> R.drawable.reciter_dokali
    1031 -> R.drawable.reciter_wadee
    1032 -> R.drawable.reciter_alijon
    1033 -> R.drawable.reciter_sanankoua
    1034 -> R.drawable.reciter_kameny
    1035 -> R.drawable.reciter_budair
    1036 -> R.drawable.reciter_qasim
    1037 -> R.drawable.reciter_kalbani
    else -> null
}

/** High-contrast ornamental initials crest displayed cleanly when no open portrait photo is bundled. */
@Composable
fun ReciterInitialsAvatar(
    initials: String,
    size: Dp,
    modifier: Modifier = Modifier,
    containerColor: Color = IslamicThemeTokens.colors.surfaceHigh,
    textColor: Color = IslamicThemeTokens.colors.goldAccent,
) {
    val colors = IslamicThemeTokens.colors
    val crestBrush = Brush.radialGradient(
        colors = listOf(
            colors.deepGreen,
            containerColor,
        ),
    )
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = colors.deepGreen,
        border = BorderStroke(1.75.dp, colors.goldAccent.copy(alpha = 0.75f)),
        shadowElevation = 3.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(crestBrush),
            contentAlignment = Alignment.Center,
        ) {
            IslamicGeometricMotif(
                modifier = Modifier.fillMaxSize(),
                accentColor = textColor.copy(alpha = 0.28f),
            )
            Text(
                text = initials,
                style = MaterialTheme.typography.titleMedium,
                color = textColor,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
