package com.rahil.islamic.feature.hadith

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.ArabicTypography
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.HadithItem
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
                                onToggleBookmark = { viewModel.toggleBookmark(hadith) },
                                onCopy = {
                                    val formatted = buildString {
                                        if (hadith.textArabic.isNotBlank()) {
                                            append(hadith.textArabic)
                                            append("\n\n")
                                        }
                                        append(hadith.textEnglish)
                                        append("\n— ${hadith.collectionName} #${hadith.hadithNumber} (${hadith.grading})")
                                    }
                                    clipboard.setText(AnnotatedString(formatted))
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied Hadith #${hadith.hadithNumber}")
                                    }
                                },
                                onShare = {
                                    val formatted = buildString {
                                        if (hadith.textArabic.isNotBlank()) {
                                            append(hadith.textArabic)
                                            append("\n\n")
                                        }
                                        append(hadith.textEnglish)
                                        append("\n— ${hadith.collectionName} #${hadith.hadithNumber} (${hadith.grading})")
                                    }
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

@Composable
private fun HadithCard(
    hadith: HadithItem,
    highlighted: Boolean,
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

            if (hadith.textArabic.isNotBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = hadith.textArabic,
                        style = ArabicTypography.title.copy(fontSize = 22.sp, lineHeight = 40.sp),
                        color = colors.textPrimary,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Text(
                text = hadith.textEnglish,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textMuted,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = hadith.collectionName,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )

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
