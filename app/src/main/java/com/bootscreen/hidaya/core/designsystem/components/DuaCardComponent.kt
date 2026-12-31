package com.bootscreen.hidaya.core.designsystem.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.HidayaSpacing
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens

/**
 * Shared category selector pill with clean tonal selection and zero harsh borders.
 */
@Composable
fun HidayaCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.deepGreen else colors.surface,
        modifier = modifier
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(50))
            .semantics { this.selected = selected }
            .clickable(role = Role.Tab, onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = if (selected) colors.onHeroPrimary else colors.textMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

/**
 * Unified, balanced Dua / Adhkar card used across Adhkar and Sukoon screens.
 * Keeps Arabic generous, transliteration distinct, translation comfortable,
 * and source/actions cleanly docked together with 48dp touch targets.
 */
@Composable
fun HidayaDuaCard(
    arabic: String,
    translation: String,
    source: String,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "",
    badge: String = "",
    transliteration: String = "",
    note: String = "",
    highlighted: Boolean = false,
    trailingControl: (@Composable () -> Unit)? = null,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (highlighted) colors.deepGreen.copy(alpha = if (colors.isDark) 0.42f else 0.08f) else colors.surface,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = HidayaSpacing.md, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (title.isNotBlank() || badge.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (title.isNotBlank()) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.selectedAccentText,
                            )
                        }
                        if (badge.isNotBlank()) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.primaryGreen,
                                maxLines = 1,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(HidayaSpacing.minTouchTarget)) {
                            Icon(
                                imageVector = IslamicIcons.Copy,
                                contentDescription = "Copy",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onShare, modifier = Modifier.size(HidayaSpacing.minTouchTarget)) {
                            Icon(
                                imageVector = IslamicIcons.Share,
                                contentDescription = "Share",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = arabic,
                    style = ArabicTypography.title.copy(
                        lineHeight = ArabicTypography.title.lineHeight * 1.05f,
                    ),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (transliteration.isNotBlank()) {
                Text(
                    text = transliteration,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = colors.textMuted,
                )
            }

            Text(
                text = translation,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textPrimary,
            )

            if (note.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colors.surfaceHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            HorizontalDivider(color = colors.outline.copy(alpha = 0.45f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = source,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                )
                if (trailingControl != null) {
                    trailingControl()
                } else if (title.isBlank() && badge.isBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onCopy, modifier = Modifier.size(HidayaSpacing.minTouchTarget)) {
                            Icon(
                                imageVector = IslamicIcons.Copy,
                                contentDescription = "Copy",
                                tint = colors.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        IconButton(onClick = onShare, modifier = Modifier.size(HidayaSpacing.minTouchTarget)) {
                            Icon(
                                imageVector = IslamicIcons.Share,
                                contentDescription = "Share",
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
