package com.rahil.islamic.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahil.islamic.core.navigation.BottomNavDestination
import com.rahil.islamic.core.theme.IslamicThemeTokens

/**
 * Calm screen header with a subtle top surface fade into the screen background.
 */
@Composable
fun IslamicScreenHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    navigationIcon: ImageVector? = null,
    navigationContentDescription: String? = null,
    onNavigationClick: (() -> Unit)? = null,
    actionIcon: ImageVector? = null,
    actionContentDescription: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = IslamicThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.24f else 0.08f),
                        colors.background,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (navigationIcon != null && onNavigationClick != null) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                    ) {
                        IconButton(
                            onClick = onNavigationClick,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = navigationIcon,
                                contentDescription = navigationContentDescription,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (actionIcon != null && onActionClick != null) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    IconButton(
                        onClick = onActionClick,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = actionContentDescription,
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating pill bottom navigation bar with primary destinations including Settings at the end.
 */
@Composable
fun FloatingNavPill(
    destinations: List<BottomNavDestination>,
    currentRoute: String?,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = colors.surface,
            tonalElevation = 4.dp,
            shadowElevation = 10.dp,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                destinations.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavPillItem(
                        destination = destination,
                        selected = selected,
                        onClick = { onSelect(destination) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun NavPillItem(
    destination: BottomNavDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val label = stringResource(destination.labelRes)
    val containerColor = if (selected) {
        colors.deepGreen.copy(alpha = if (colors.isDark) 0.72f else 0.14f)
    } else {
        Color.Transparent
    }
    val contentColor = if (selected) colors.goldAccent else colors.textMuted

    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(22.dp))
            .background(containerColor)
            .clickable(
                role = Role.Tab,
                onClick = onClick,
            )
            .semantics {
                this.selected = selected
                contentDescription = label
            }
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Icon(
            imageVector = destination.icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.textPrimary else colors.textMuted,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Custom 8-point star (Rub el Hizb) badge used for surah numbers and calm geometric accents.
 */
@Composable
fun RubElHizbBadge(
    label: String,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val colors = IslamicThemeTokens.colors
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val side = this.size.minDimension * 0.62f
            val topLeft = Offset((this.size.width - side) / 2f, (this.size.height - side) / 2f)
            val stroke = Stroke(width = 1.5.dp.toPx())
            drawRect(
                color = colors.goldAccent,
                topLeft = topLeft,
                size = Size(side, side),
                style = stroke,
            )
            rotate(degrees = 45f) {
                drawRect(
                    color = colors.goldAccent,
                    topLeft = topLeft,
                    size = Size(side, side),
                    style = stroke,
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = colors.textPrimary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * Subtle geometric 8-point star & concentric ring motif used as calm background texture
 * inside hero prayer and feature cards.
 */
@Composable
fun IslamicGeometricMotif(
    modifier: Modifier = Modifier,
    accentColor: Color = IslamicThemeTokens.colors.goldAccent,
) {
    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.84f, size.height * 0.42f)
        val baseRadius = size.minDimension * 0.56f
        val stroke = Stroke(width = 1.2.dp.toPx())

        drawCircle(
            color = accentColor.copy(alpha = 0.14f),
            radius = baseRadius,
            center = center,
            style = stroke,
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.09f),
            radius = baseRadius * 0.72f,
            center = center,
            style = stroke,
        )

        val side = baseRadius * 1.15f
        val topLeft = Offset(center.x - side / 2f, center.y - side / 2f)
        rotate(degrees = 15f, pivot = center) {
            drawRect(
                color = accentColor.copy(alpha = 0.13f),
                topLeft = topLeft,
                size = Size(side, side),
                style = stroke,
            )
        }
        rotate(degrees = 60f, pivot = center) {
            drawRect(
                color = accentColor.copy(alpha = 0.13f),
                topLeft = topLeft,
                size = Size(side, side),
                style = stroke,
            )
        }
    }
}

/**
 * Clean section header row for Home and library lists.
 */
@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

/**
 * Minimal milestone card for upcoming library sections with planned capabilities.
 */
@Composable
fun MilestonePreviewCard(
    badge: String,
    title: String,
    subtitle: String,
    capabilities: List<String>,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier
                    .matchParentSize(),
            )
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RubElHizbBadge(label = badge)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    capabilities.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = colors.surfaceHigh.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, colors.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = item,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
