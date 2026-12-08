package com.rahil.islamic.feature.quran

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.core.designsystem.components.IslamicGeometricMotif
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.ArabicTypography
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.QuranTextParser
import com.rahil.islamic.domain.TajweedRule
import com.rahil.islamic.domain.model.AyahInfo
import com.rahil.islamic.domain.model.MushafLine
import kotlinx.coroutines.launch

private const val BISMILLAH_TEXT = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"

/**
 * Dual-mode Quran reader supporting Ayah-by-Ayah mode (with optional Tajweed colours and
 * active translation) and 604-page Madani Mushaf mode.
 */
@Composable
fun QuranReaderScreen(
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranReaderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var didScrollToInitial by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.ayahs, uiState.initialAyahNumber, uiState.mode) {
        val targetAyah = uiState.initialAyahNumber
        if (!didScrollToInitial && uiState.mode == QuranReaderMode.AYAH && uiState.ayahs.isNotEmpty()) {
            val targetIndex = if (targetAyah != null) {
                uiState.ayahs.indexOfFirst { it.ayahNumber == targetAyah }.coerceAtLeast(0)
            } else {
                0
            }
            val headerOffset = if (uiState.surah?.bismillahPre == true) 1 else 0
            if (targetIndex > 0) {
                listState.scrollToItem(targetIndex + headerOffset)
            }
            uiState.ayahs.getOrNull(targetIndex)?.let { firstVisible ->
                viewModel.markAyahRead(firstVisible)
            }
            didScrollToInitial = true
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
        ) {
            IslamicScreenHeader(
                title = uiState.title,
                subtitle = uiState.subtitle,
                navigationIcon = IslamicIcons.ArrowLeft,
                navigationContentDescription = "Navigate back",
                onNavigationClick = onBack,
                actionIcon = IslamicIcons.Download,
                actionContentDescription = "Offline packs",
                onActionClick = onOpenDownloads,
            )

            ReaderControlsBar(
                mode = uiState.mode,
                showTranslation = uiState.showTranslation,
                activeLanguage = uiState.activeTranslationLanguage,
                isTajweedDownloaded = uiState.isTajweedDownloaded,
                showTajweedColors = uiState.showTajweedColors,
                fontSizeSp = uiState.arabicFontSizeSp,
                onSelectMode = viewModel::setMode,
                onToggleTranslation = viewModel::toggleTranslation,
                onToggleTajweed = {
                    if (uiState.isTajweedDownloaded) {
                        viewModel.toggleTajweedColors()
                    } else {
                        onOpenDownloads()
                    }
                },
                onCycleFontSize = viewModel::cycleFontSize,
            )

            when (uiState.mode) {
                QuranReaderMode.AYAH -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (uiState.surah?.bismillahPre == true) {
                            item(key = "bismillah_banner") {
                                BismillahCard(arabicName = uiState.surah?.nameArabic ?: "")
                            }
                        }

                        items(uiState.ayahs, key = { it.ayahKey }) { ayah ->
                            AyahCard(
                                ayah = ayah,
                                showTranslation = uiState.showTranslation,
                                showTajweedColors = uiState.showTajweedColors,
                                arabicFontSizeSp = uiState.arabicFontSizeSp,
                                onToggleBookmark = { viewModel.toggleBookmark(ayah) },
                                onMarkRead = {
                                    viewModel.markAyahRead(ayah)
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Progress saved at ${ayah.ayahKey}")
                                    }
                                },
                                onCopy = {
                                    val formatted = "${ayah.textUthmani}\n\n${ayah.translationText}\n— Quran ${ayah.ayahKey}"
                                    clipboard.setText(AnnotatedString(formatted))
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied Ayah ${ayah.ayahKey}")
                                    }
                                },
                                onShare = {
                                    val formatted = "${ayah.textUthmani}\n\n${ayah.translationText}\n— Quran ${ayah.ayahKey}"
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, formatted)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Ayah"))
                                },
                            )
                        }

                        item(key = "reader_footer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                QuranReaderMode.MUSHAF -> {
                    MushafPagerView(
                        currentPage = uiState.currentMushafPage,
                        pageAyahs = uiState.mushafPageAyahs,
                        pageLines = uiState.mushafPageLines,
                        arabicFontSizeSp = uiState.arabicFontSizeSp,
                        onPageChanged = viewModel::onMushafPageChanged,
                        onOpenDownloads = onOpenDownloads,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReaderControlsBar(
    mode: QuranReaderMode,
    showTranslation: Boolean,
    activeLanguage: String,
    isTajweedDownloaded: Boolean,
    showTajweedColors: Boolean,
    fontSizeSp: Int,
    onSelectMode: (QuranReaderMode) -> Unit,
    onToggleTranslation: () -> Unit,
    onToggleTajweed: () -> Unit,
    onCycleFontSize: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        QuranReaderMode.entries.forEach { entry ->
            val selected = mode == entry
            ControlChip(
                label = "${entry.label} mode",
                selected = selected,
                onClick = { onSelectMode(entry) },
            )
        }

        if (mode == QuranReaderMode.AYAH) {
            ControlChip(
                label = if (showTranslation) "Arabic + $activeLanguage" else "Arabic only",
                selected = showTranslation,
                onClick = onToggleTranslation,
            )
            ControlChip(
                label = if (isTajweedDownloaded) {
                    if (showTajweedColors) "Tajweed on" else "Tajweed off"
                } else {
                    "Get Tajweed"
                },
                selected = showTajweedColors,
                onClick = onToggleTajweed,
            )
        }

        ControlChip(
            label = "${fontSizeSp}sp",
            selected = false,
            onClick = onCycleFontSize,
        )
    }
}

@Composable
private fun ControlChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.deepGreen else colors.surface,
        border = BorderStroke(
            1.dp,
            if (selected) colors.primaryGreen else colors.outline,
        ),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.goldAccent else colors.textPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun MushafPagerView(
    currentPage: Int,
    pageAyahs: List<AyahInfo>,
    pageLines: List<MushafLine>,
    arabicFontSizeSp: Int,
    onPageChanged: (Int) -> Unit,
    onOpenDownloads: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(
        initialPage = (currentPage - 1).coerceIn(0, 603),
        pageCount = { 604 },
    )

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage + 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        HorizontalPager(
            state = pagerState,
            reverseLayout = true,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) { pageIndex ->
            val pageNumber = pageIndex + 1
            val showLoadedData = pageNumber == currentPage

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = MaterialTheme.shapes.extraLarge,
                    color = colors.surface,
                    border = BorderStroke(1.5.dp, colors.goldAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Page $pageNumber",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.goldAccent,
                                fontWeight = FontWeight.SemiBold,
                            )
                            if (showLoadedData && pageAyahs.isNotEmpty()) {
                                Text(
                                    text = "Juz ${pageAyahs.first().juzNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textMuted,
                                )
                            }
                        }

                        if (showLoadedData && pageLines.isNotEmpty()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    pageLines.forEach { line ->
                                        Text(
                                            text = line.textUthmani,
                                            style = ArabicTypography.display.copy(
                                                fontSize = (arabicFontSizeSp - 2).coerceAtLeast(20).sp,
                                                lineHeight = ((arabicFontSizeSp - 2).coerceAtLeast(20) * 1.75f).sp,
                                            ),
                                            color = colors.textPrimary,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        } else if (showLoadedData && pageAyahs.isNotEmpty()) {
                            val combined = buildString {
                                pageAyahs.forEachIndexed { idx, ayah ->
                                    if (idx > 0) append("  ")
                                    append(ayah.textUthmani)
                                    append(" ﴿")
                                    append(QuranTextParser.toArabicIndicDigits(ayah.ayahNumber))
                                    append("﴾")
                                }
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = combined,
                                    style = ArabicTypography.display.copy(
                                        fontSize = arabicFontSizeSp.sp,
                                        lineHeight = (arabicFontSizeSp * 1.9f).sp,
                                    ),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Justify,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                if (showLoadedData && pageLines.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(onClick = onOpenDownloads),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Download 15-line Madani Mushaf layout for exact page lines",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textMuted,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = IslamicIcons.Download,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ControlChip(
                label = "Next page",
                selected = false,
                onClick = {
                    val next = (pagerState.currentPage + 1).coerceAtMost(603)
                    scope.launch { pagerState.animateScrollToPage(next) }
                },
            )
            Text(
                text = "Swipe right-to-left  •  ${pagerState.currentPage + 1} / 604",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
            ControlChip(
                label = "Prev",
                selected = false,
                onClick = {
                    val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                    scope.launch { pagerState.animateScrollToPage(prev) }
                },
            )
        }
    }
}

@Composable
private fun BismillahCard(arabicName: String) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.5f else 0.12f),
        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.45f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (arabicName.isNotBlank()) {
                    Text(
                        text = arabicName,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.goldAccent,
                    )
                }
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = BISMILLAH_TEXT,
                        style = ArabicTypography.title.copy(fontSize = 24.sp, lineHeight = 42.sp),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahCard(
    ayah: AyahInfo,
    showTranslation: Boolean,
    showTajweedColors: Boolean,
    arabicFontSizeSp: Int,
    onToggleBookmark: () -> Unit,
    onMarkRead: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val isDark = colors.isDark
    val arabicAnnotated = remember(ayah.textUthmani, ayah.textTajweed, showTajweedColors, isDark) {
        if (showTajweedColors && !ayah.textTajweed.isNullOrBlank()) {
            buildAnnotatedString {
                QuranTextParser.parseTajweedSegments(ayah.textTajweed).forEach { segment ->
                    val spanColor = when (segment.rule) {
                        TajweedRule.NONE -> colors.textPrimary
                        TajweedRule.SILENT -> colors.textMuted
                        TajweedRule.MADDAH -> if (isDark) Color(0xFFE0B861) else Color(0xFFA66B14)
                        TajweedRule.GHUNNAH_IKHFA -> if (isDark) Color(0xFF43C588) else Color(0xFF167B4C)
                        TajweedRule.QALQALAH -> if (isDark) Color(0xFF63C5DA) else Color(0xFF1D7489)
                        TajweedRule.IQLAB -> if (isDark) Color(0xFFE28773) else Color(0xFFB54935)
                    }
                    pushStyle(SpanStyle(color = spanColor))
                    append(segment.text)
                    pop()
                }
            }
        } else {
            AnnotatedString(ayah.textUthmani)
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Text(
                        text = ayah.ayahKey,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.goldAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Text(
                    text = "Juz ${ayah.juzNumber}  •  Page ${ayah.pageNumber}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = arabicAnnotated,
                    style = ArabicTypography.display.copy(
                        fontSize = arabicFontSizeSp.sp,
                        lineHeight = (arabicFontSizeSp * 1.85f).sp,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (showTranslation) {
                Text(
                    text = ayah.translationText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onMarkRead),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.CheckCircle,
                            contentDescription = null,
                            tint = colors.primaryGreen,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "Mark read",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textPrimary,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Bookmark,
                            contentDescription = if (ayah.isBookmarked) "Remove bookmark" else "Bookmark ayah",
                            tint = if (ayah.isBookmarked) colors.goldAccent else colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Copy,
                            contentDescription = "Copy ayah",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share ayah",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}
