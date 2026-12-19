package com.bootscreen.hidaya.feature.tools

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.model.AdhkarItem

/**
 * Adhkar & Duas screen featuring Morning/Evening Adhkar, After Salah dhikr,
 * and Daily/Selected Duas with interactive per-dhikr repetition counters.
 */
@Composable
fun AdhkarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AdhkarViewModel = hiltViewModel(),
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
            title = "Adhkar & Duas",
            subtitle = "Verified morning, evening, and daily supplications",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(modifier = Modifier.padding(horizontal = 20.dp)) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = viewModel::updateSearchQuery,
                singleLine = true,
                placeholder = { Text("Search adhkar or dua...") },
                leadingIcon = {
                    Icon(
                        imageVector = IslamicIcons.Search,
                        contentDescription = null,
                        tint = colors.textMuted,
                    )
                },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.surface,
                    unfocusedContainerColor = colors.surface,
                    focusedBorderColor = colors.goldAccent,
                    unfocusedBorderColor = colors.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.categories.forEach { cat ->
                    val selected = cat.id == uiState.selectedCategoryId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCategory(cat.id) },
                        label = { Text("${cat.title} (${cat.items.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = colors.primaryGreen.copy(alpha = 0.22f),
                            selectedLabelColor = colors.goldAccent,
                            containerColor = colors.surface,
                            labelColor = colors.textMuted,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = colors.outline,
                            selectedBorderColor = colors.goldAccent.copy(alpha = 0.6f),
                        ),
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colors.goldAccent)
            }
        } else if (uiState.filteredItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No matching adhkar or duas found.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(uiState.filteredItems, key = { it.id }) { item ->
                    val currentCount = uiState.progressCounts[item.id] ?: 0
                    AdhkarCard(
                        item = item,
                        currentCount = currentCount,
                        onTapCount = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.incrementCount(item.id, item.repeatCount)
                        },
                        onResetCount = { viewModel.resetCount(item.id) },
                        onCopy = { copyAdhkar(context, item) },
                        onShare = { shareAdhkar(context, item) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AdhkarCard(
    item: AdhkarItem,
    currentCount: Int,
    onTapCount: () -> Unit,
    onResetCount: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val completed = currentCount >= item.repeatCount

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (completed) colors.primaryGreen.copy(alpha = 0.65f) else colors.outline,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldAccent,
                        )
                    }
                    if (item.notes.isNotBlank()) {
                        Text(
                            text = item.notes,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.primaryGreen,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopy, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Copy,
                            contentDescription = "Copy",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(onClick = onShare, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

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
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.textMuted,
                )
            }

            Text(
                text = item.translation,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
            )

            if (item.benefit.isNotBlank()) {
                HorizontalDivider(color = colors.outline)
                Text(
                    text = item.benefit,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = item.source,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (currentCount > 0) {
                        IconButton(onClick = onResetCount, modifier = Modifier.size(48.dp)) {
                            Icon(
                                imageVector = IslamicIcons.RotateCcw,
                                contentDescription = "Reset counter",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (completed) colors.primaryGreen else colors.surfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (completed) colors.primaryGreen else colors.goldAccent.copy(alpha = 0.5f),
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clickable(onClick = onTapCount),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (completed) {
                                Icon(
                                    imageVector = IslamicIcons.CheckCircle,
                                    contentDescription = "Completed",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            Text(
                                text = "$currentCount / ${item.repeatCount}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = if (completed) MaterialTheme.colorScheme.onPrimary else colors.goldAccent,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatAdhkarShareText(item: AdhkarItem): String = buildString {
    if (item.title.isNotBlank()) appendLine(item.title)
    appendLine(item.arabic)
    if (item.transliteration.isNotBlank()) appendLine(item.transliteration)
    appendLine(item.translation)
    if (item.source.isNotBlank()) append("— ${item.source}")
}.trim()

private fun copyAdhkar(context: Context, item: AdhkarItem) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText(item.title.ifBlank { "Adhkar" }, formatAdhkarShareText(item)))
    Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
}

private fun shareAdhkar(context: Context, item: AdhkarItem) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, formatAdhkarShareText(item))
    }
    context.startActivity(Intent.createChooser(sendIntent, "Share Dhikr"))
}
