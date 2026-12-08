package com.rahil.islamic.feature.quran

import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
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
import com.rahil.islamic.domain.model.AyahInfo
import kotlinx.coroutines.launch

private const val BISMILLAH_TEXT = "بِسْمِ ٱللَّهِ ٱلرَّحْمَـٰنِ ٱلرَّحِيمِ"

/**
 * Ayah-mode Quran reader displaying verified Uthmani Arabic script, optional translation,
 * reading progress tracking, and per-ayah bookmark, copy, and share actions.
 */
@Composable
fun QuranReaderScreen(
    onBack: () -> Unit,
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

    LaunchedEffect(uiState.ayahs, uiState.initialAyahNumber) {
        val targetAyah = uiState.initialAyahNumber
        if (!didScrollToInitial && uiState.ayahs.isNotEmpty()) {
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
            )

            ReaderControlsBar(
                showTranslation = uiState.showTranslation,
                fontSizeSp = uiState.arabicFontSizeSp,
                onToggleTranslation = viewModel::toggleTranslation,
                onCycleFontSize = viewModel::cycleFontSize,
            )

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
    }
}

@Composable
private fun ReaderControlsBar(
    showTranslation: Boolean,
    fontSizeSp: Int,
    onToggleTranslation: () -> Unit,
    onCycleFontSize: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (showTranslation) colors.deepGreen else colors.surface,
            border = BorderStroke(
                1.dp,
                if (showTranslation) colors.primaryGreen else colors.outline,
            ),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onToggleTranslation),
        ) {
            Text(
                text = if (showTranslation) "Arabic + English" else "Arabic only",
                style = MaterialTheme.typography.labelLarge,
                color = if (showTranslation) colors.goldAccent else colors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            )
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onCycleFontSize),
        ) {
            Text(
                text = "Text ${fontSizeSp}sp",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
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
    arabicFontSizeSp: Int,
    onToggleBookmark: () -> Unit,
    onMarkRead: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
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
                    text = ayah.textUthmani,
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
                        modifier = Modifier.size(44.dp),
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
                        modifier = Modifier.size(44.dp),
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
                        modifier = Modifier.size(44.dp),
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
