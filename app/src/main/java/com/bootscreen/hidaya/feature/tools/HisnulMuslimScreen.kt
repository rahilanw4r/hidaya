package com.bootscreen.hidaya.feature.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.tools.ToolsRepository
import com.bootscreen.hidaya.domain.model.HisnulChapter
import com.bootscreen.hidaya.domain.model.HisnulItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HisnulMuslimUiState(
    val isLoading: Boolean = true,
    val chapters: List<HisnulChapter> = emptyList(),
    val searchQuery: String = "",
    val expandedChapterIds: Set<Int> = setOf(1),
    val completedRepeats: Map<String, Int> = emptyMap(),
) {
    val visibleChapters: List<HisnulChapter>
        get() {
            val q = searchQuery.trim()
            if (q.isBlank()) return chapters
            return chapters.filter { ch ->
                ch.titleArabic.contains(q, ignoreCase = true) ||
                    ch.titleEnglish.contains(q, ignoreCase = true) ||
                    ch.items.any { item ->
                        item.arabic.contains(q, ignoreCase = true) ||
                            item.translation.contains(q, ignoreCase = true)
                    }
            }
        }
}

@HiltViewModel
class HisnulMuslimViewModel @Inject constructor(
    private val toolsRepository: ToolsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HisnulMuslimUiState())
    val uiState: StateFlow<HisnulMuslimUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val chapters = toolsRepository.loadHisnulMuslim()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    chapters = chapters,
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleChapter(chapterId: Int) {
        _uiState.update { state ->
            val updated = if (chapterId in state.expandedChapterIds) {
                state.expandedChapterIds - chapterId
            } else {
                state.expandedChapterIds + chapterId
            }
            state.copy(expandedChapterIds = updated)
        }
    }

    fun incrementItem(item: HisnulItem) {
        _uiState.update { state ->
            val current = state.completedRepeats[item.id] ?: 0
            val next = if (current >= item.repeatCount) 0 else current + 1
            state.copy(completedRepeats = state.completedRepeats + (item.id to next))
        }
    }
}

/** Complete 132-chapter Hisnul Muslim (Fortress of the Muslim) supplications screen. */
@Composable
fun HisnulMuslimScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HisnulMuslimViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Hisnul Muslim",
            subtitle = "Fortress of the Muslim  •  132 authentic chapters",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                singleLine = true,
                placeholder = { Text("Search chapter, Arabic text, or meaning...") },
                leadingIcon = {
                    Icon(
                        imageVector = IslamicIcons.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(18.dp),
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.primaryGreen,
                    unfocusedBorderColor = colors.outline,
                    focusedTextColor = colors.textPrimary,
                    unfocusedTextColor = colors.textPrimary,
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        if (uiState.isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = colors.primaryGreen)
            }
        } else {
            val chapters = uiState.visibleChapters
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(chapters, key = { it.id }) { chapter ->
                    val expanded = chapter.id in uiState.expandedChapterIds || uiState.searchQuery.isNotBlank()
                    HisnulChapterCard(
                        chapter = chapter,
                        expanded = expanded,
                        completedRepeats = uiState.completedRepeats,
                        onToggleExpand = { viewModel.toggleChapter(chapter.id) },
                        onTapCount = { item ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.incrementItem(item)
                        },
                        onCopy = { item ->
                            copySupplication(context, chapter.titleEnglish, item.arabic, item.translation, item.source)
                        },
                        onShare = { item ->
                            shareSupplication(context, chapter.titleEnglish, item.arabic, item.translation, item.source)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HisnulChapterCard(
    chapter: HisnulChapter,
    expanded: Boolean,
    completedRepeats: Map<String, Int>,
    onToggleExpand: () -> Unit,
    onTapCount: (HisnulItem) -> Unit,
    onCopy: (HisnulItem) -> Unit,
    onShare: (HisnulItem) -> Unit,
) {
    val colors = IslamicThemeTokens.colors

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) colors.goldAccent.copy(alpha = 0.45f) else colors.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = chapter.id.toString(),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.goldAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = chapter.titleEnglish,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = chapter.titleArabic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.goldAccent,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Text(
                    text = "${chapter.items.size}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    chapter.items.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))
                        } else {
                            HorizontalDivider(color = colors.outline)
                        }
                        val doneCount = completedRepeats[item.id] ?: 0
                        val isComplete = doneCount >= item.repeatCount
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Text(
                                    text = item.arabic,
                                    style = ArabicTypography.title,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Right,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (item.transliteration.isNotBlank()) {
                                Text(
                                    text = item.transliteration,
                                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                    color = colors.textMuted,
                                )
                            }
                            if (item.translation.isNotBlank()) {
                                Text(
                                    text = item.translation,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textPrimary,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isComplete) colors.primaryGreen else colors.surfaceHigh,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isComplete) colors.primaryGreen else colors.goldAccent.copy(alpha = 0.55f),
                                    ),
                                    modifier = Modifier.clickable { onTapCount(item) },
                                ) {
                                    Text(
                                        text = if (isComplete) {
                                            "Completed (${item.repeatCount}/${item.repeatCount})"
                                        } else {
                                            "Recite $doneCount / ${item.repeatCount}"
                                        },
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (isComplete) colors.background else colors.goldAccent,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onCopy(item) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            imageVector = IslamicIcons.Copy,
                                            contentDescription = "Copy supplication",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(17.dp),
                                        )
                                    }
                                    IconButton(onClick = { onShare(item) }, modifier = Modifier.size(34.dp)) {
                                        Icon(
                                            imageVector = IslamicIcons.Share,
                                            contentDescription = "Share supplication",
                                            tint = colors.textMuted,
                                            modifier = Modifier.size(17.dp),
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

private fun copySupplication(
    context: Context,
    title: String,
    arabic: String,
    translation: String,
    source: String,
) {
    val text = buildString {
        appendLine(title)
        appendLine(arabic)
        if (translation.isNotBlank()) {
            appendLine()
            appendLine(translation)
        }
        if (source.isNotBlank()) {
            append("Source: $source")
        }
    }
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText(title, text))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun shareSupplication(
    context: Context,
    title: String,
    arabic: String,
    translation: String,
    source: String,
) {
    val text = buildString {
        appendLine(title)
        appendLine(arabic)
        if (translation.isNotBlank()) {
            appendLine()
            appendLine(translation)
        }
        if (source.isNotBlank()) {
            append("Source: $source")
        }
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, title))
}
