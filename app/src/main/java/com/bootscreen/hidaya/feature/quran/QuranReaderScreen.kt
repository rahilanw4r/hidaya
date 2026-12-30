package com.bootscreen.hidaya.feature.quran

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.quran.QuranRiwayah
import com.bootscreen.hidaya.domain.QuranTextParser
import com.bootscreen.hidaya.domain.TajweedRule
import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.MushafLine
import com.bootscreen.hidaya.domain.model.SurahInfo
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

private const val BISMILLAH_TEXT = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"

private sealed interface ContinuousQuranRow {
    val key: String
    val surahId: Int

    data class SurahHeader(val surah: SurahInfo) : ContinuousQuranRow {
        override val key: String = "surah_hdr_${surah.id}"
        override val surahId: Int = surah.id
    }

    data class AyahRow(val ayah: AyahInfo) : ContinuousQuranRow {
        override val key: String = ayah.ayahKey
        override val surahId: Int = ayah.surahId
    }
}

private data class QuranBookPage(
    val surah: SurahInfo?,
    val isFirstPageOfSurah: Boolean,
    val ayahs: List<AyahInfo>,
)

/**
 * Dual-mode Quran reader supporting Ayah-by-Ayah mode (with optional Tajweed colours and
 * active translation) and 604-page Madani Mushaf mode.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderScreen(
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranReaderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val listState = remember(uiState.initialTargetSurahId, uiState.initialTargetAyahNumber) {
        androidx.compose.foundation.lazy.LazyListState(0, 0)
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var didScrollToInitial by remember(uiState.initialTargetSurahId, uiState.initialTargetAyahNumber) {
        mutableStateOf(false)
    }
    var showModeSheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showFontSheet by remember { mutableStateOf(false) }
    var showRiwayahSheet by remember { mutableStateOf(false) }
    var showReciterSheet by remember { mutableStateOf(false) }

    val readerRows = remember(uiState.ayahs, uiState.surahMap) {
        if (uiState.ayahs.isEmpty()) {
            emptyList()
        } else {
            buildList {
                var lastSurah = -1
                uiState.ayahs.forEach { ayah ->
                    if (ayah.surahId != lastSurah) {
                        lastSurah = ayah.surahId
                        uiState.surahMap[ayah.surahId]?.let { surah ->
                            add(ContinuousQuranRow.SurahHeader(surah))
                        }
                    }
                    add(ContinuousQuranRow.AyahRow(ayah))
                }
            }
        }
    }

    LaunchedEffect(uiState.riwayahError) {
        val err = uiState.riwayahError
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
        }
    }

    LaunchedEffect(uiState.audioErrorMessage) {
        val err = uiState.audioErrorMessage
        if (!err.isNullOrBlank()) {
            snackbarHostState.showSnackbar(err)
            viewModel.clearAudioError()
        }
    }

    LaunchedEffect(readerRows, uiState.initialTargetSurahId, uiState.initialTargetAyahNumber, uiState.mode) {
        if (!didScrollToInitial && uiState.mode == QuranReaderMode.AYAH && readerRows.isNotEmpty()) {
            val targetSurah = uiState.initialTargetSurahId
            val targetAyah = uiState.initialTargetAyahNumber
            val targetIndex = if (targetAyah <= 1) {
                readerRows.indexOfFirst { it is ContinuousQuranRow.SurahHeader && it.surahId == targetSurah }
                    .takeIf { it >= 0 }
                    ?: readerRows.indexOfFirst { it.surahId == targetSurah }
            } else {
                readerRows.indexOfFirst {
                    it is ContinuousQuranRow.AyahRow &&
                        it.ayah.surahId == targetSurah &&
                        it.ayah.ayahNumber == targetAyah
                }
            }.coerceAtLeast(0)
            listState.scrollToItem(targetIndex)
            viewModel.onVisibleSurahChanged(targetSurah)
            didScrollToInitial = true
        }
    }

    LaunchedEffect(listState, readerRows, uiState.mode) {
        if (uiState.mode == QuranReaderMode.AYAH && readerRows.isNotEmpty()) {
            snapshotFlow { listState.firstVisibleItemIndex }
                .mapNotNull { idx -> readerRows.getOrNull(idx)?.surahId }
                .distinctUntilChanged()
                .collect { visibleSurah ->
                    viewModel.onVisibleSurahChanged(visibleSurah)
                }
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
                isLoadingRiwayah = uiState.isLoadingRiwayah,
                selectedRiwayahLabel = uiState.selectedRiwayah.label,
                onOpenModeSheet = { showModeSheet = true },
                onOpenLanguageSheet = { showLanguageSheet = true },
                onOpenFontSheet = { showFontSheet = true },
            )

            when (uiState.mode) {
                QuranReaderMode.AYAH -> {
                    val isRtlTranslation = uiState.activeTranslationLanguage.equals("Urdu", ignoreCase = true) ||
                        uiState.activeTranslationLanguage.equals("Persian", ignoreCase = true) ||
                        uiState.activeTranslationLanguage.equals("Arabic", ignoreCase = true)
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding(),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(readerRows, key = { it.key }) { row ->
                            when (row) {
                                is ContinuousQuranRow.SurahHeader -> {
                                    SurahBannerCard(
                                        surah = row.surah,
                                        isPlayingThisSurah = uiState.isAudioPlaying &&
                                            uiState.activePlaybackSurahId == row.surah.id,
                                        onPlaySurah = { viewModel.togglePlayRecitation(row.surah.id) },
                                    )
                                }

                                is ContinuousQuranRow.AyahRow -> {
                                    val ayah = row.ayah
                                    val isSurahPlaying = uiState.isAudioPlaying &&
                                        uiState.activePlaybackSurahId == ayah.surahId
                                    val isActiveRecited = uiState.activePlaybackSurahId == ayah.surahId &&
                                        uiState.activeRecitedAyahNumber == ayah.ayahNumber
                                    AyahCard(
                                        ayah = ayah,
                                        isHighlighted = isActiveRecited,
                                        isSurahPlaying = isSurahPlaying,
                                        elderFriendlyMode = uiState.elderFriendlyMode,
                                        showTranslation = uiState.showTranslation,
                                        isRtlTranslation = isRtlTranslation,
                                        showTajweedColors = uiState.showTajweedColors,
                                        arabicFontSizeSp = uiState.arabicFontSizeSp,
                                        onPlayRecitation = { viewModel.togglePlayRecitation(ayah.surahId) },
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
                            }
                        }

                        item(key = "reader_footer") {
                            Spacer(modifier = Modifier.height(16.dp))
                        }
                    }
                }

                QuranReaderMode.BOOK -> {
                    QuranBookPagerView(
                        surahMap = uiState.surahMap,
                        riwayahLabel = uiState.selectedRiwayah.label,
                        ayahs = uiState.ayahs,
                        initialSurahId = uiState.activeSurahId,
                        initialAyahNumber = uiState.initialTargetAyahNumber,
                        showTranslation = uiState.showTranslation,
                        isRtlTranslation = uiState.activeTranslationLanguage.equals("Urdu", ignoreCase = true) ||
                            uiState.activeTranslationLanguage.equals("Persian", ignoreCase = true) ||
                            uiState.activeTranslationLanguage.equals("Arabic", ignoreCase = true),
                        arabicFontSizeSp = uiState.arabicFontSizeSp,
                        activePlaybackSurahId = uiState.activePlaybackSurahId,
                        activeRecitedAyahNumber = uiState.activeRecitedAyahNumber,
                        isAudioPlaying = uiState.isAudioPlaying,
                        onPlaySurah = { sid -> viewModel.togglePlayRecitation(sid) },
                        onVisibleSurahChanged = viewModel::onVisibleSurahChanged,
                    )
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

    if (showModeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showModeSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Reading Mode",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        Triple(QuranReaderMode.AYAH, "Ayah Mode", "Verse-by-verse with translation & audio"),
                        Triple(QuranReaderMode.BOOK, "Book Mode", "Turnable pages with Arabic & meaning together"),
                        Triple(QuranReaderMode.MUSHAF, "Mushaf Mode", "Classic 604-page Madani layout"),
                    ).forEach { (entry, title, desc) ->
                        val selected = uiState.mode == entry
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.setMode(entry)
                                    showModeSheet = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = colors.outline.copy(alpha = 0.5f))

                Text(
                    text = "Qira'at & Reciter",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textMuted,
                )
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showModeSheet = false
                            showRiwayahSheet = true
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Qira'at / Script", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(uiState.selectedRiwayah.label, style = MaterialTheme.typography.bodySmall, color = colors.goldAccent)
                        }
                        Icon(IslamicIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            showModeSheet = false
                            showReciterSheet = true
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Reciter", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Text(uiState.selectedReciter.name, style = MaterialTheme.typography.bodySmall, color = colors.textMuted, maxLines = 1)
                        }
                        Icon(IslamicIcons.ChevronRight, contentDescription = null, tint = colors.textMuted, modifier = Modifier.size(18.dp))
                    }
                }
                if (uiState.mode == QuranReaderMode.AYAH && uiState.selectedRiwayah == QuranRiwayah.HAFS) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiState.showTajweedColors) colors.deepGreen else colors.surfaceHigh,
                        border = BorderStroke(1.dp, if (uiState.showTajweedColors) colors.goldAccent.copy(alpha = 0.6f) else colors.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                if (uiState.isTajweedDownloaded) {
                                    viewModel.toggleTajweedColors()
                                } else {
                                    showModeSheet = false
                                    onOpenDownloads()
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (uiState.isTajweedDownloaded) {
                                    if (uiState.showTajweedColors) "Tajweed Colors: On" else "Tajweed Colors: Off"
                                } else {
                                    "Download Tajweed Colors"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (uiState.showTajweedColors) colors.goldAccent else colors.textPrimary,
                            )
                            Icon(
                                imageVector = if (uiState.isTajweedDownloaded) IslamicIcons.CheckCircle else IslamicIcons.Download,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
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
                    text = "Reading Language",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "arabic_only") {
                        val selected = !uiState.showTranslation
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.selectArabicOnly()
                                    showLanguageSheet = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Arabic only",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) colors.goldAccent else colors.textPrimary,
                                )
                                if (selected) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }

                    items(uiState.translationPacks, key = { it.id }) { pack ->
                        val isActive = uiState.showTranslation && pack.isEnabled
                        val isReady = pack.isDownloaded || pack.isBundled
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isActive) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (isActive) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    viewModel.selectTranslationPack(pack)
                                    if (isReady) {
                                        showLanguageSheet = false
                                    } else {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Downloading ${pack.language}…")
                                        }
                                    }
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Arabic + ${pack.language}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isActive) colors.goldAccent else colors.textPrimary,
                                    )
                                    Text(
                                        text = pack.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                        maxLines = 1,
                                    )
                                }
                                if (isActive) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                } else if (!isReady) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = colors.primaryGreen.copy(alpha = 0.16f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = IslamicIcons.Download,
                                                contentDescription = null,
                                                tint = colors.goldAccent,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "Download",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.goldAccent,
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

    if (showFontSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFontSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "Text Size",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        "Small" to 24,
                        "Medium" to 28,
                        "Large" to 34,
                        "Extra Large" to 40,
                    ).forEach { (label, sp) ->
                        val selected = when (label) {
                            "Small" -> uiState.arabicFontSizeSp <= 26
                            "Medium" -> uiState.arabicFontSizeSp in 27..30
                            "Large" -> uiState.arabicFontSizeSp in 31..36
                            else -> uiState.arabicFontSizeSp >= 37
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) colors.primaryGreen else colors.surfaceHigh,
                            border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    viewModel.setArabicFontSize(sp)
                                },
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        fontSize = 11.5.sp,
                                    ),
                                    color = if (selected) colors.onHeroPrimary else colors.textPrimary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRiwayahSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRiwayahSheet = false },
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
                    text = "Qira'at & Script Readings",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = "Switch between authentic canonical transmissions (Qira'at) and scripts",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(QuranRiwayah.entries, key = { it.id }) { riwayah ->
                        val selected = uiState.selectedRiwayah == riwayah
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectRiwayah(riwayah)
                                    showRiwayahSheet = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = riwayah.label,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                    )
                                    Text(
                                        text = "${riwayah.imam}  •  ${riwayah.region}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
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

    if (showReciterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showReciterSheet = false },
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
                    text = "Select Reciter",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(uiState.allReciters, key = { it.id }) { reciter ->
                        val selected = uiState.selectedReciter.id == reciter.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (selected) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.selectReciter(reciter.id)
                                    showReciterSheet = false
                                },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = reciter.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                    )
                                    Text(
                                        text = "${reciter.country}  •  ${reciter.style}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textMuted,
                                    )
                                }
                                if (selected) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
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
}

@Composable
private fun ReaderControlsBar(
    mode: QuranReaderMode,
    showTranslation: Boolean,
    activeLanguage: String,
    isLoadingRiwayah: Boolean,
    selectedRiwayahLabel: String,
    onOpenModeSheet: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onOpenFontSheet: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenModeSheet),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = mode.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = IslamicIcons.ChevronDown,
                        contentDescription = "Choose mode",
                        tint = colors.goldAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .weight(1.2f)
                    .defaultMinSize(minHeight = 42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenLanguageSheet),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (showTranslation) activeLanguage else "Arabic",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = IslamicIcons.ChevronDown,
                        contentDescription = "Choose language",
                        tint = colors.goldAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .defaultMinSize(minWidth = 56.dp, minHeight = 42.dp)
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onOpenFontSheet),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "Aa",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.goldAccent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        if (isLoadingRiwayah) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = colors.goldAccent,
                )
                Text(
                    text = "Loading $selectedRiwayahLabel...",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun QuranBookPagerView(
    surahMap: Map<Int, SurahInfo>,
    riwayahLabel: String,
    ayahs: List<AyahInfo>,
    initialSurahId: Int,
    initialAyahNumber: Int,
    showTranslation: Boolean,
    isRtlTranslation: Boolean,
    arabicFontSizeSp: Int,
    activePlaybackSurahId: Int?,
    activeRecitedAyahNumber: Int?,
    isAudioPlaying: Boolean,
    onPlaySurah: (Int) -> Unit,
    onVisibleSurahChanged: (Int) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val scope = rememberCoroutineScope()
    val ayahsPerPage = if (showTranslation) 4 else 8
    val bookPages = remember(ayahs, surahMap, ayahsPerPage) {
        if (ayahs.isEmpty()) {
            listOf(QuranBookPage(null, true, emptyList()))
        } else {
            buildList {
                val grouped = ayahs.groupBy { it.surahId }
                grouped.keys.sorted().forEach { sid ->
                    val sInfo = surahMap[sid]
                    grouped[sid].orEmpty().chunked(ayahsPerPage).forEachIndexed { chunkIdx, chunk ->
                        add(
                            QuranBookPage(
                                surah = sInfo,
                                isFirstPageOfSurah = chunkIdx == 0,
                                ayahs = chunk,
                            ),
                        )
                    }
                }
            }
        }
    }

    val targetPageIdx = remember(bookPages, initialSurahId, initialAyahNumber) {
        bookPages.indexOfFirst { page ->
            page.surah?.id == initialSurahId &&
                (initialAyahNumber <= 1 || page.ayahs.any { it.ayahNumber == initialAyahNumber })
        }.coerceAtLeast(0)
    }

    val pagerState = rememberPagerState(
        initialPage = targetPageIdx,
        pageCount = { bookPages.size },
    )

    var didJumpToInitial by remember { mutableStateOf(false) }
    LaunchedEffect(bookPages.size, targetPageIdx) {
        if (!didJumpToInitial && bookPages.isNotEmpty()) {
            pagerState.scrollToPage(targetPageIdx)
            didJumpToInitial = true
        }
    }

    LaunchedEffect(pagerState.currentPage, bookPages) {
        bookPages.getOrNull(pagerState.currentPage)?.surah?.id?.let { sid ->
            onVisibleSurahChanged(sid)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIdx ->
                val bookPage = bookPages.getOrNull(pageIdx)
                val pageAyahs = bookPage?.ayahs.orEmpty()
                val pageSurah = bookPage?.surah
                val pageOffset = ((pagerState.currentPage - pageIdx) + pagerState.currentPageOffsetFraction).coerceIn(-1f, 1f)
                val spineShadow = Brush.horizontalGradient(
                    colors = listOf(
                        colors.background.copy(alpha = 0.24f),
                        Color.Transparent,
                    ),
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .graphicsLayer {
                            val absOff = pageOffset.absoluteValue
                            rotationY = pageOffset * -7f
                            scaleX = 1f - absOff * 0.04f
                            scaleY = 1f - absOff * 0.03f
                            cameraDistance = 12f * density
                        },
                ) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 22.dp, bottomEnd = 22.dp),
                        color = colors.surface,
                        border = BorderStroke(1.5.dp, colors.goldAccent.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(16.dp)
                                    .background(spineShadow)
                                    .align(Alignment.CenterStart),
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "${pageSurah?.nameEnglish ?: "Quran"}  •  $riwayahLabel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.goldAccent,
                                        modifier = Modifier.weight(1f),
                                    )
                                    val playingThisSurah = pageSurah != null &&
                                        isAudioPlaying &&
                                        activePlaybackSurahId == pageSurah.id
                                    pageSurah?.let { s ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (playingThisSurah) colors.primaryGreen else colors.surfaceHigh,
                                            border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.55f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable { onPlaySurah(s.id) },
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (playingThisSurah) IslamicIcons.Pause else IslamicIcons.Play,
                                                    contentDescription = "Recite surah",
                                                    tint = if (playingThisSurah) colors.background else colors.goldAccent,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = if (playingThisSurah) "Pause" else "Recite",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (playingThisSurah) colors.background else colors.goldAccent,
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = colors.goldAccent.copy(alpha = 0.25f))

                                if (bookPage?.isFirstPageOfSurah == true && pageSurah != null && pageSurah.bismillahPre) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Text(
                                            text = "${pageSurah.nameArabic}\n$BISMILLAH_TEXT",
                                            style = ArabicTypography.title.copy(fontSize = 21.sp, lineHeight = 36.sp),
                                            color = colors.goldAccent,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    HorizontalDivider(color = colors.goldAccent.copy(alpha = 0.2f))
                                }

                                pageAyahs.forEach { ayah ->
                                    val highlighted = activePlaybackSurahId == ayah.surahId &&
                                        activeRecitedAyahNumber == ayah.ayahNumber
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .then(
                                                if (highlighted) {
                                                    Modifier
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .background(colors.primaryGreen.copy(alpha = 0.14f))
                                                        .padding(8.dp)
                                                } else {
                                                    Modifier
                                                },
                                            ),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                            Text(
                                                text = "${ayah.textUthmani}  ﴿${QuranTextParser.toArabicIndicDigits(ayah.ayahNumber)}﴾",
                                                style = ArabicTypography.display.copy(
                                                    fontSize = arabicFontSizeSp.sp,
                                                    lineHeight = (arabicFontSizeSp * 1.85f).sp,
                                                ),
                                                color = if (highlighted) colors.goldAccent else colors.textPrimary,
                                                textAlign = TextAlign.Right,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        }
                                        if (showTranslation) {
                                            CompositionLocalProvider(
                                                LocalLayoutDirection provides if (isRtlTranslation) LayoutDirection.Rtl else LayoutDirection.Ltr,
                                            ) {
                                                Text(
                                                    text = "${ayah.ayahNumber}. ${ayah.translationText}",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = colors.textMuted,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = colors.outline.copy(alpha = 0.35f))
                                    }
                                }
                            }
                            }
                        }
                    }
                }
            }
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PagerArrowChip(
                    label = "Next",
                    isLeftArrow = true,
                    enabled = pagerState.currentPage < bookPages.lastIndex,
                    onClick = {
                        val next = (pagerState.currentPage + 1).coerceAtMost(bookPages.lastIndex)
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                )
                Text(
                    text = "Page ${bookPages.size} / ${pagerState.currentPage + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                )
                PagerArrowChip(
                    label = "Prev",
                    isLeftArrow = false,
                    enabled = pagerState.currentPage > 0,
                    onClick = {
                        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                )
            }
        }
    }
}

@Composable
private fun PagerArrowChip(
    label: String,
    isLeftArrow: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val contentColor = if (enabled) colors.textPrimary else colors.textMuted.copy(alpha = 0.45f)
    Surface(
        shape = RoundedCornerShape(50),
        color = colors.surface,
        border = BorderStroke(1.dp, if (enabled) colors.outline else colors.outline.copy(alpha = 0.4f)),
        modifier = Modifier
            .defaultMinSize(minWidth = 88.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            if (isLeftArrow) {
                Icon(
                    imageVector = IslamicIcons.ArrowLeft,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor, maxLines = 1)
            } else {
                Text(label, style = MaterialTheme.typography.labelLarge, color = contentColor, maxLines = 1)
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = IslamicIcons.ArrowLeft,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier
                        .size(16.dp)
                        .graphicsLayer { scaleX = -1f },
                )
            }
        }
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
            .defaultMinSize(minHeight = 38.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onHeroPrimary else colors.textPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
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

    LaunchedEffect(currentPage) {
        val target = (currentPage - 1).coerceIn(0, 603)
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage + 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            HorizontalPager(
                state = pagerState,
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
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
        }

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PagerArrowChip(
                    label = "Next",
                    isLeftArrow = true,
                    enabled = pagerState.currentPage < 603,
                    onClick = {
                        val next = (pagerState.currentPage + 1).coerceAtMost(603)
                        scope.launch { pagerState.animateScrollToPage(next) }
                    },
                )
                Text(
                    text = "Page 604 / ${pagerState.currentPage + 1}",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                )
                PagerArrowChip(
                    label = "Prev",
                    isLeftArrow = false,
                    enabled = pagerState.currentPage > 0,
                    onClick = {
                        val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                        scope.launch { pagerState.animateScrollToPage(prev) }
                    },
                )
            }
        }
    }
}

@Composable
private fun SurahBannerCard(
    surah: SurahInfo,
    isPlayingThisSurah: Boolean,
    onPlaySurah: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.deepGreen.copy(alpha = if (colors.isDark) 0.58f else 0.14f),
        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(modifier = Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Surah ${surah.id}  •  ${surah.nameEnglish}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldAccent,
                            maxLines = 1,
                        )
                        Text(
                            text = "${surah.meaning}  •  ${surah.ayahCount} ayahs",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (isPlayingThisSurah) colors.primaryGreen else colors.surface,
                        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .defaultMinSize(minWidth = 92.dp, minHeight = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onPlaySurah),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (isPlayingThisSurah) IslamicIcons.Pause else IslamicIcons.Play,
                                contentDescription = if (isPlayingThisSurah) "Pause recitation" else "Play surah recitation",
                                tint = if (isPlayingThisSurah) colors.background else colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isPlayingThisSurah) "Pause" else "Recite",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isPlayingThisSurah) colors.background else colors.goldAccent,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
                if (surah.bismillahPre) {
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
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahCard(
    ayah: AyahInfo,
    isHighlighted: Boolean,
    isSurahPlaying: Boolean,
    elderFriendlyMode: Boolean,
    showTranslation: Boolean,
    isRtlTranslation: Boolean = false,
    showTajweedColors: Boolean,
    arabicFontSizeSp: Int,
    onPlayRecitation: () -> Unit,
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
        color = if (isHighlighted) colors.deepGreen else colors.surface,
        border = BorderStroke(
            width = if (isHighlighted) 1.5.dp else 1.dp,
            color = if (isHighlighted) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
        ),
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
                CompositionLocalProvider(
                    LocalLayoutDirection provides if (isRtlTranslation) LayoutDirection.Rtl else LayoutDirection.Ltr,
                ) {
                    Text(
                        text = ayah.translationText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textMuted,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AyahActionPill(
                    icon = if (isSurahPlaying) IslamicIcons.Pause else IslamicIcons.Play,
                    label = if (isSurahPlaying) "Pause" else "Recite",
                    highlighted = isSurahPlaying,
                    minHeight = if (elderFriendlyMode) 46.dp else 40.dp,
                    onClick = onPlayRecitation,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Bookmark,
                            contentDescription = if (ayah.isBookmarked) "Remove bookmark" else "Bookmark Ayah",
                            tint = if (ayah.isBookmarked) colors.goldAccent else colors.textMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onMarkRead, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.CheckCircle,
                            contentDescription = "Mark last read",
                            tint = colors.primaryGreen,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Copy,
                            contentDescription = "Copy Ayah",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share Ayah",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AyahActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    highlighted: Boolean,
    minHeight: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (highlighted) colors.selectedTint else colors.surfaceHigh,
        border = BorderStroke(
            1.dp,
            if (highlighted) colors.primaryGreen else colors.outline,
        ),
        modifier = Modifier
            .defaultMinSize(minHeight = minHeight)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (highlighted) colors.selectedAccentText else colors.primaryGreen,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (highlighted) colors.goldAccent else colors.textPrimary,
            )
        }
    }
}
