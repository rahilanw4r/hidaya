package com.bootscreen.hidaya.feature.hadith

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import com.bootscreen.hidaya.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.downloads.HadithCollectionDownloadWorker
import com.bootscreen.hidaya.domain.model.HadithCatalogAttribution
import com.bootscreen.hidaya.domain.model.HadithCollectionInfo
import com.bootscreen.hidaya.domain.model.HadithItem
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import com.bootscreen.hidaya.feature.pro.ProViewModel
import com.bootscreen.hidaya.feature.pro.RewardedDownloadGateSheet
import java.text.NumberFormat

/**
 * Books (Hadith library) tab featuring original book-cover collection cards, search discovery,
 * reading history, category filters, Hisn al-Muslim shortcut, and attribution disclosures.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BooksScreen(
    onOpenCollection: (collectionId: String) -> Unit,
    onOpenHadith: (collectionId: String, chapterNumber: Int, hadithNumber: String) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenHisnulMuslim: () -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: BooksViewModel = hiltViewModel(),
    proViewModel: ProViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val monetizationState by proViewModel.state.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    var gatedCollection by remember { mutableStateOf<HadithCollectionInfo?>(null) }
    var showAttributionSheet by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(uiState.selectedTab, uiState.selectedCategories) {
        listState.scrollToItem(0)
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_books),
            subtitle = stringResource(R.string.books_subtitle),
            actionIcon = IslamicIcons.Search,
            actionContentDescription = stringResource(R.string.cd_search_hadith),
            onActionClick = onOpenSearch,
        )

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "books_search_bar") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.Button, onClick = onOpenSearch),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 13.dp),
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
                            text = "Search hadiths or narrators",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            uiState.readingHistory?.let { history ->
                item(key = "hadith_reading_history") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.12f),
                        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(role = Role.Button) {
                                onOpenHadith(
                                    history.collectionId,
                                    history.chapterNumber,
                                    history.hadithNumber,
                                )
                            },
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
                                    text = stringResource(R.string.hadith_continue_reading),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.goldAccent,
                                )
                                Text(
                                    text = "${history.collectionName} • ${history.chapterTitle}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = IslamicIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            item(key = "books_tabs") {
                BooksTabBar(
                    selectedTab = uiState.selectedTab,
                    bookmarkCount = uiState.bookmarks.size,
                    onSelectTab = viewModel::selectTab,
                )
            }

            if (uiState.selectedTab == BooksTab.COLLECTIONS) {
                item(key = "books_filter_bar") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        val activeCount = uiState.activeFilterCount
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (activeCount > 0) colors.selectedTint else colors.surface,
                            border = BorderStroke(
                                1.dp,
                                if (activeCount > 0) colors.selectedAccentText.copy(alpha = 0.6f) else colors.outline,
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(role = Role.Button) { showFilterSheet = true },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.Sliders,
                                    contentDescription = null,
                                    tint = if (activeCount > 0) colors.selectedAccentText else colors.textPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (activeCount > 0) "Filter ($activeCount)" else "Filter",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (activeCount > 0) colors.selectedAccentText else colors.textPrimary,
                                )
                            }
                        }

                        if (activeCount > 0) {
                            TextButton(onClick = viewModel::clearCategoryFilters) {
                                Text(
                                    text = "Clear all",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textMuted,
                                )
                            }
                        } else {
                            Text(
                                text = "${uiState.collections.size} collections",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }

            when (uiState.selectedTab) {
                BooksTab.COLLECTIONS -> {
                    val gridEntries = uiState.collections.map { BookGridEntry.Collection(it) } +
                        BookGridEntry.HisnulMuslim
                    items(
                        items = gridEntries.chunked(2),
                        key = { pair -> pair.joinToString("_") { it.key } },
                    ) { rowPair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            rowPair.forEach { entry ->
                                when (entry) {
                                    is BookGridEntry.Collection -> {
                                        val collection = entry.info
                                        val progress = uiState.activeDownloads[
                                            HadithCollectionDownloadWorker.packKey(collection.id),
                                        ]
                                        HadithBookCoverCard(
                                            collection = collection,
                                            downloadProgress = progress,
                                            onClick = { onOpenCollection(collection.id) },
                                            onDownloadClick = {
                                                if (monetizationState.hasAdFreeAccess) {
                                                    viewModel.downloadCollection(collection.id)
                                                } else {
                                                    gatedCollection = collection
                                                }
                                            },
                                            onCancelDownload = { viewModel.cancelDownload(collection.id) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }

                                    BookGridEntry.HisnulMuslim -> {
                                        HisnulMuslimBookCoverCard(
                                            onClick = onOpenHisnulMuslim,
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                            if (rowPair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                BooksTab.BOOKMARKS -> {
                    if (uiState.bookmarks.isEmpty()) {
                        item(key = "empty_bookmarks") {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = colors.surface,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(22.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.hadith_empty_bookmarks),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = colors.textPrimary,
                                    )
                                    Text(
                                        text = "Bookmark any Hadith while reading to revisit it offline anytime.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.bookmarks, key = { it.hadithKey }) { hadith ->
                            BookmarkedHadithCard(
                                hadith = hadith,
                                onClick = {
                                    onOpenHadith(
                                        hadith.collectionId,
                                        hadith.chapterNumber,
                                        hadith.hadithNumber,
                                    )
                                },
                                onRemoveBookmark = { viewModel.toggleBookmark(hadith) },
                            )
                        }
                    }
                }
            }

            if (uiState.selectedTab == BooksTab.COLLECTIONS) {
                item(key = "hadith_attribution_card") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceHigh,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { showAttributionSheet = true },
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
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = IslamicIcons.Info,
                                    contentDescription = null,
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Sources & licensing",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.textMuted,
                                )
                            }
                            Icon(
                                imageVector = IslamicIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.textMuted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            item(key = "bottom_pad") {
                HidayaBrandFooter()
            }
        }
    }

    if (showFilterSheet) {
        val availableFilterCategories = remember(uiState.categories) {
            uiState.categories.filter { it != BooksUiState.ALL_CATEGORIES }
        }
        var draftSelection by remember(uiState.selectedCategories, showFilterSheet) {
            mutableStateOf(uiState.selectedCategories)
        }
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Filter Collections",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                    )
                    TextButton(onClick = { draftSelection = emptySet() }) {
                        Text(
                            text = "Clear all",
                            color = colors.textMuted,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    availableFilterCategories.forEach { category ->
                        val isSelected = category in draftSelection
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) colors.selectedTint else colors.surfaceHigh.copy(alpha = 0.6f),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) colors.selectedAccentText.copy(alpha = 0.6f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    draftSelection = if (isSelected) {
                                        draftSelection - category
                                    } else {
                                        draftSelection + category
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = category,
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { showFilterSheet = false },
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Cancel", color = colors.textPrimary)
                    }
                    Button(
                        onClick = {
                            viewModel.applyCategories(draftSelection)
                            showFilterSheet = false
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.onHeroPrimary,
                        ),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            if (draftSelection.isEmpty()) "Show all" else "Apply (${draftSelection.size})",
                        )
                    }
                }
            }
        }
    }

    if (showAttributionSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttributionSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                item(key = "attr_header") {
                    Text(
                        text = "Hadith Sources & Extended Editions",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Hidaya preserves original Arabic text, chapter references, narrators, and available scholar gradings from open-licensed compilations (The Unlicense & ISC) without fabricating or scraping unverified text.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                }
                item(key = "attr_future_label") {
                    Text(
                        text = "Primary Editions Awaiting Open Datasets",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.goldAccent,
                    )
                }
                items(HadithCatalogAttribution.FUTURE_PRIMARY_SOURCES, key = { it.name }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.surfaceHigh,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "${item.name} • ${item.nameArabic}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = item.compiler,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.goldAccent,
                            )
                            Text(
                                text = item.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }

    gatedCollection?.let { collection ->
        RewardedDownloadGateSheet(
            itemTitle = "${collection.name} (${collection.totalHadiths} hadiths)",
            monetizationState = monetizationState,
            proViewModel = proViewModel,
            onDismiss = { gatedCollection = null },
            onUnlockedDownload = { viewModel.downloadCollection(collection.id) },
            onOpenProUpgrade = onOpenProUpgrade,
        )
    }
}

@Composable
private fun BooksTabBar(
    selectedTab: BooksTab,
    bookmarkCount: Int,
    onSelectTab: (BooksTab) -> Unit,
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
            BooksTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val baseLabel = stringResource(
                    when (tab) {
                        BooksTab.COLLECTIONS -> R.string.books_tab_collections
                        BooksTab.BOOKMARKS -> R.string.books_tab_bookmarks
                    },
                )
                val label = if (tab == BooksTab.BOOKMARKS && bookmarkCount > 0) {
                    "$baseLabel ($bookmarkCount)"
                } else {
                    baseLabel
                }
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
                        .clickable(role = Role.Tab) { onSelectTab(tab) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                if (colors.isDark) colors.goldAccent else colors.primaryGreen
                            } else {
                                colors.textMuted
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithBookCoverCard(
    collection: HadithCollectionInfo,
    downloadProgress: PackDownloadProgress?,
    onClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onCancelDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val coverColor = runCatching {
        Color(android.graphics.Color.parseColor(collection.accentHex))
    }.getOrElse { Color(0xFF14513A) }
    val gold = Color(0xFFE0B861)
    val onCoverPrimary = Color(0xFFF2F5F3)
    val onCoverMuted = Color(0xFFC8D3CC)
    val formatter = remember { NumberFormat.getIntegerInstance() }

    Surface(
        modifier = modifier
            .height(216.dp)
            .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp),
        color = coverColor,
        border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            // Left book spine binding
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(gold.copy(alpha = 0.4f)),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                IslamicGeometricMotif(
                    modifier = Modifier.matchParentSize(),
                    accentColor = gold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = collection.nameArabic,
                                style = ArabicTypography.title.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = gold,
                                maxLines = 2,
                            )
                        }
                        Text(
                            text = collection.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = onCoverPrimary,
                            maxLines = 2,
                        )
                        Text(
                            text = collection.author,
                            style = MaterialTheme.typography.labelSmall,
                            color = onCoverMuted,
                            maxLines = 2,
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (downloadProgress?.isRunning == true) {
                            LinearProgressIndicator(
                                progress = { (downloadProgress.progressPercent / 100f).coerceIn(0f, 1f) },
                                color = gold,
                                trackColor = Color.Black.copy(alpha = 0.3f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatter.format(collection.totalHadiths),
                                style = MaterialTheme.typography.labelSmall,
                                color = onCoverMuted,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )

                            when {
                                downloadProgress?.isRunning == true -> {
                                    Text(
                                        text = "${downloadProgress.progressPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = gold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable(onClick = onCancelDownload)
                                            .padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }

                                collection.isDownloaded -> {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.28f),
                                    ) {
                                        Text(
                                            text = "Offline",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = gold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }

                                else -> {
                                    IconButton(
                                        onClick = onDownloadClick,
                                        modifier = Modifier.size(48.dp),
                                    ) {
                                        Icon(
                                            imageVector = IslamicIcons.Download,
                                            contentDescription = "Download ${collection.name}",
                                            tint = gold,
                                            modifier = Modifier.size(16.dp),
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
private fun BookmarkedHadithCard(
    hadith: HadithItem,
    onClick: () -> Unit,
    onRemoveBookmark: () -> Unit,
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
                    text = "${hadith.collectionName}  •  #${hadith.hadithNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.goldAccent,
                )
                IconButton(onClick = onRemoveBookmark, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = IslamicIcons.Bookmark,
                        contentDescription = "Remove bookmark",
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (hadith.textArabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hadith.textArabic,
                        style = ArabicTypography.title,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            Text(
                text = hadith.textEnglish,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${hadith.chapterTitle}  •  ${hadith.grading}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.primaryGreen,
            )
        }
    }
}

private sealed class BookGridEntry(val key: String) {
    data class Collection(val info: HadithCollectionInfo) : BookGridEntry(info.id)
    data object HisnulMuslim : BookGridEntry("hisnul_muslim_book")
}

@Composable
private fun HisnulMuslimBookCoverCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val gold = Color(0xFFE0B861)
    val onCoverPrimary = Color(0xFFF2F5F3)
    val onCoverMuted = Color(0xFFC8D3CC)

    Surface(
        modifier = modifier
            .height(216.dp)
            .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 20.dp, bottomEnd = 20.dp),
        color = Color(0xFF14513A),
        border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
    ) {
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .fillMaxHeight()
                    .background(Color.Black.copy(alpha = 0.28f)),
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .background(gold.copy(alpha = 0.4f)),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                IslamicGeometricMotif(
                    modifier = Modifier.matchParentSize(),
                    accentColor = gold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = "حصن المسلم",
                                style = ArabicTypography.title.copy(
                                    fontSize = androidx.compose.ui.unit.TextUnit(17f, androidx.compose.ui.unit.TextUnitType.Sp),
                                ),
                                color = gold,
                                maxLines = 2,
                            )
                        }
                        Text(
                            text = "Hisn al-Muslim",
                            style = MaterialTheme.typography.titleMedium,
                            color = onCoverPrimary,
                            maxLines = 2,
                        )
                        Text(
                            text = "Fortress of the Muslim",
                            style = MaterialTheme.typography.labelSmall,
                            color = onCoverMuted,
                            maxLines = 2,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "267 duas",
                            style = MaterialTheme.typography.labelSmall,
                            color = onCoverMuted,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.28f),
                        ) {
                            Text(
                                text = "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = gold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
