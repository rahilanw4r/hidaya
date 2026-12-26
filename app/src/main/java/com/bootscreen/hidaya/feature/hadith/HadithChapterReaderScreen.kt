package com.bootscreen.hidaya.feature.hadith

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.HadithItem
import kotlin.math.absoluteValue
import kotlinx.coroutines.launch

/**
 * Chapter reader showing Hadiths with Arabic script, translation, collection/book/number,
 * scholar grading, bookmarking, copy, and share actions.
 */
@Composable
fun HadithChapterReaderScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HadithChapterReaderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var didScroll by remember { mutableStateOf(false) }
    var bookMode by remember { mutableStateOf(false) }
    var showArabic by remember { mutableStateOf(true) }
    var translationFontSp by remember { mutableStateOf(16) }

    LaunchedEffect(uiState.hadiths, uiState.targetHadithNumber) {
        val target = uiState.targetHadithNumber
        if (!didScroll && target != null && uiState.hadiths.isNotEmpty()) {
            val idx = uiState.hadiths.indexOfFirst { it.hadithNumber == target }
            if (idx > 0) {
                listState.scrollToItem(idx)
            }
            didScroll = true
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
                title = uiState.chapterTitle,
                subtitle = "${uiState.collectionName}  •  Book ${uiState.chapterNumber}",
                navigationIcon = IslamicIcons.ArrowLeft,
                navigationContentDescription = "Navigate back",
                onNavigationClick = onBack,
            )

            when {
                uiState.isLoading -> {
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
                                text = "Loading hadiths...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                    }
                }

                uiState.errorMessage != null && uiState.hadiths.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Unable to load chapter",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = uiState.errorMessage ?: "Connect to the internet or download this collection for offline reading.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                                Button(
                                    onClick = viewModel::loadChapter,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryGreen,
                                        contentColor = colors.background,
                                    ),
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Text("Retry")
                                }
                            }
                        }
                    }
                }

                else -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FilterChip(
                            selected = !bookMode,
                            onClick = { bookMode = false },
                            label = { Text("Scroll") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.selectedTint,
                                selectedLabelColor = colors.selectedAccentText,
                                containerColor = colors.surface,
                                labelColor = colors.textMuted,
                            ),
                        )
                        FilterChip(
                            selected = bookMode,
                            onClick = { bookMode = true },
                            label = { Text("Book") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.selectedTint,
                                selectedLabelColor = colors.selectedAccentText,
                                containerColor = colors.surface,
                                labelColor = colors.textMuted,
                            ),
                        )
                        FilterChip(
                            selected = showArabic,
                            onClick = { showArabic = !showArabic },
                            label = { Text("Arabic") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.selectedTint,
                                selectedLabelColor = colors.selectedAccentText,
                                containerColor = colors.surface,
                                labelColor = colors.textMuted,
                            ),
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.surface,
                            border = BorderStroke(1.dp, colors.outline),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { translationFontSp = (translationFontSp - 1).coerceAtLeast(13) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Text("A-", style = MaterialTheme.typography.labelMedium, color = colors.textMuted)
                                }
                                IconButton(
                                    onClick = { translationFontSp = (translationFontSp + 1).coerceAtMost(24) },
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Text("A+", style = MaterialTheme.typography.labelMedium, color = colors.goldAccent)
                                }
                            }
                        }
                    }

                    if (bookMode && uiState.hadiths.isNotEmpty()) {
                        HadithBookPagerView(
                            hadiths = uiState.hadiths,
                            collectionName = uiState.collectionName,
                            initialTargetNumber = uiState.targetHadithNumber,
                            showArabic = showArabic,
                            translationFontSp = translationFontSp,
                            onToggleBookmark = viewModel::toggleBookmark,
                            onCopy = { hadith ->
                                val formatted = formatHadithText(hadith)
                                clipboard.setText(AnnotatedString(formatted))
                                scope.launch {
                                    snackbarHostState.showSnackbar("Copied Hadith #${hadith.hadithNumber}")
                                }
                            },
                            onShare = { hadith ->
                                val formatted = formatHadithText(hadith)
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, formatted)
                                }
                                context.startActivity(Intent.createChooser(intent, "Share Hadith"))
                            },
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .navigationBarsPadding(),
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(uiState.hadiths, key = { it.hadithKey }) { hadith ->
                                val highlighted = uiState.targetHadithNumber == hadith.hadithNumber
                                HadithCard(
                                    hadith = hadith,
                                    highlighted = highlighted,
                                    showArabic = showArabic,
                                    translationFontSp = translationFontSp,
                                    onToggleBookmark = { viewModel.toggleBookmark(hadith) },
                                    onCopy = {
                                        val formatted = formatHadithText(hadith)
                                        clipboard.setText(AnnotatedString(formatted))
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Copied Hadith #${hadith.hadithNumber}")
                                        }
                                    },
                                    onShare = {
                                        val formatted = formatHadithText(hadith)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, formatted)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share Hadith"))
                                    },
                                )
                            }
                            item(key = "bottom_pad") {
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HadithCard(
    hadith: HadithItem,
    highlighted: Boolean,
    showArabic: Boolean,
    translationFontSp: Int,
    onToggleBookmark: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(
            width = if (highlighted) 1.5.dp else 1.dp,
            color = if (highlighted) colors.goldAccent else colors.outline,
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
                        text = "#${hadith.hadithNumber}  •  Book ${hadith.chapterNumber}",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.goldAccent,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.primaryGreen.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = hadith.grading,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryGreen,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (showArabic && hadith.textArabic.isNotBlank()) {
                val arabicSize = (translationFontSp + 6).coerceIn(19, 32)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hadith.textArabic,
                        style = ArabicTypography.title.copy(
                            fontSize = arabicSize.sp,
                            lineHeight = (arabicSize * 1.75f).sp,
                        ),
                        color = colors.textPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (hadith.narrator.isNotBlank()) {
                Text(
                    text = hadith.narrator,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.goldAccent,
                )
            }

            Text(
                text = com.bootscreen.hidaya.data.hadith.BasetHadithParser.cleanEnglishText(hadith.textEnglish),
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = translationFontSp.sp,
                    lineHeight = (translationFontSp * 1.55f).sp,
                ),
                color = colors.textMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hadith.referenceText.ifBlank { hadith.collectionName },
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                    if (hadith.translationSource.isNotBlank()) {
                        Text(
                            text = "Source: ${hadith.translationSource}",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted.copy(alpha = 0.72f),
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(onClick = onToggleBookmark, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Bookmark,
                            contentDescription = if (hadith.isBookmarked) "Remove bookmark" else "Bookmark hadith",
                            tint = if (hadith.isBookmarked) colors.goldAccent else colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Copy,
                            contentDescription = "Copy hadith",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share hadith",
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
private fun HadithBookPagerView(
    hadiths: List<HadithItem>,
    collectionName: String,
    initialTargetNumber: String?,
    showArabic: Boolean,
    translationFontSp: Int,
    onToggleBookmark: (HadithItem) -> Unit,
    onCopy: (HadithItem) -> Unit,
    onShare: (HadithItem) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val scope = rememberCoroutineScope()
    val startIdx = remember(hadiths, initialTargetNumber) {
        initialTargetNumber?.let { target ->
            hadiths.indexOfFirst { it.hadithNumber == target }.takeIf { it >= 0 }
        } ?: 0
    }
    val pagerState = rememberPagerState(initialPage = startIdx, pageCount = { hadiths.size })

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { pageIdx ->
            val hadith = hadiths[pageIdx]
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
                                .padding(horizontal = 22.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "$collectionName  •  #${hadith.hadithNumber}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = colors.goldAccent,
                                )
                                Text(
                                    text = hadith.grading,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.primaryGreen,
                                )
                            }
                            HorizontalDivider(color = colors.goldAccent.copy(alpha = 0.25f))

                            if (showArabic && hadith.textArabic.isNotBlank()) {
                                val arabicSize = (translationFontSp + 7).coerceIn(20, 34)
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                    Text(
                                        text = hadith.textArabic,
                                        style = ArabicTypography.title.copy(
                                            fontSize = arabicSize.sp,
                                            lineHeight = (arabicSize * 1.75f).sp,
                                        ),
                                        color = colors.textPrimary,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }

                            if (hadith.narrator.isNotBlank()) {
                                Text(
                                    text = hadith.narrator,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                    color = colors.goldAccent,
                                )
                            }

                            Text(
                                text = com.bootscreen.hidaya.data.hadith.BasetHadithParser.cleanEnglishText(hadith.textEnglish),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = translationFontSp.sp,
                                    lineHeight = (translationFontSp * 1.55f).sp,
                                ),
                                color = colors.textPrimary,
                            )

                            if (hadith.referenceText.isNotBlank()) {
                                Text(
                                    text = hadith.referenceText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textMuted,
                                )
                            }

                            Spacer(modifier = Modifier.weight(1f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                IconButton(onClick = { onToggleBookmark(hadith) }) {
                                    Icon(
                                        imageVector = IslamicIcons.Bookmark,
                                        contentDescription = "Bookmark hadith",
                                        tint = if (hadith.isBookmarked) colors.goldAccent else colors.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onCopy(hadith) }) {
                                    Icon(
                                        imageVector = IslamicIcons.Copy,
                                        contentDescription = "Copy hadith",
                                        tint = colors.textMuted,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(onClick = { onShare(hadith) }) {
                                    Icon(
                                        imageVector = IslamicIcons.Share,
                                        contentDescription = "Share hadith",
                                        tint = colors.textMuted,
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = false,
                onClick = {
                    val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                    scope.launch { pagerState.animateScrollToPage(prev) }
                },
                label = { Text("< Prev Page") },
            )
            Text(
                text = "Page ${pagerState.currentPage + 1} / ${hadiths.size}",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
            FilterChip(
                selected = false,
                onClick = {
                    val next = (pagerState.currentPage + 1).coerceAtMost(hadiths.lastIndex)
                    scope.launch { pagerState.animateScrollToPage(next) }
                },
                label = { Text("Next Page >") },
            )
        }
    }
}

private fun formatHadithText(hadith: HadithItem): String = buildString {
    if (hadith.textArabic.isNotBlank()) {
        appendLine(hadith.textArabic)
        appendLine()
    }
    if (hadith.narrator.isNotBlank()) {
        appendLine(hadith.narrator)
    }
    appendLine(hadith.textEnglish)
    val ref = hadith.referenceText.ifBlank { "${hadith.collectionName} #${hadith.hadithNumber}" }
    append("— $ref (${hadith.grading})")
}
