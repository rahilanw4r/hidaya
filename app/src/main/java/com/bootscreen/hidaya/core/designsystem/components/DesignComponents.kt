package com.bootscreen.hidaya.core.designsystem.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.hidaya.BuildConfig
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.navigation.BottomNavDestination
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens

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

/** Luminous specular rim brush mimicking translucent liquid-glass depth. */
fun liquidGlassBorderBrush(
    accentColor: Color,
    outlineColor: Color,
    isDark: Boolean,
): Brush = Brush.verticalGradient(
    colors = listOf(
        if (isDark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.72f),
        accentColor.copy(alpha = if (isDark) 0.35f else 0.25f),
        outlineColor.copy(alpha = 0.45f),
    ),
)

/**
 * Dynamic bottom overlay height (floating nav pill + system navigation bar insets + mini player)
 * exposed by the root [Scaffold] so scrollable tabs extend edge-to-edge behind the bottom bar
 * while keeping their final content item comfortably above it without hardcoded heights.
 */
val LocalScaffoldBottomPadding = compositionLocalOf { 0.dp }

/**
 * Floating pill bottom navigation bar with a seamless edge-to-edge liquid-glass backdrop
 * that extends continuously behind the system gesture / navigation bar.
 */
@Composable
fun FloatingNavPill(
    destinations: List<BottomNavDestination>,
    currentRoute: String?,
    onSelect: (BottomNavDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val backdropBrush = if (colors.isDark) {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.28f to colors.background.copy(alpha = 0.60f),
                0.65f to colors.background.copy(alpha = 0.88f),
                1.0f to colors.background.copy(alpha = 0.96f),
            ),
        )
    } else {
        Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.28f to colors.background.copy(alpha = 0.65f),
                0.65f to colors.background.copy(alpha = 0.90f),
                1.0f to colors.background.copy(alpha = 0.97f),
            ),
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(backdropBrush)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        val pillShape = RoundedCornerShape(32.dp)
        val glassBrush = if (colors.isDark) {
            Brush.verticalGradient(
                listOf(
                    Color(0xFF1F3329).copy(alpha = 0.88f),
                    Color(0xFF16251D).copy(alpha = 0.86f),
                ),
            )
        } else {
            Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0xFFF3F6F4).copy(alpha = 0.89f),
                ),
            )
        }
        val glassRimBrush = Brush.verticalGradient(
            listOf(
                if (colors.isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.98f),
                if (colors.isDark) colors.primaryGreen.copy(alpha = 0.24f) else colors.outline.copy(alpha = 0.55f),
            ),
        )
        Surface(
            shape = pillShape,
            color = Color.Transparent,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(width = 1.dp, brush = glassRimBrush),
            modifier = Modifier
                .fillMaxWidth()
                .clip(pillShape)
                .background(brush = glassBrush, shape = pillShape),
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
    val reduceMotion = IslamicThemeTokens.reduceMotion
    val label = stringResource(destination.labelRes)
    val targetBg = if (selected) {
        if (colors.isDark) {
            colors.primaryGreen.copy(alpha = 0.24f)
        } else {
            colors.primaryGreen.copy(alpha = 0.14f)
        }
    } else {
        Color.Transparent
    }
    val containerColor by animateColorAsState(
        targetValue = targetBg,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
        label = "nav_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.selectedAccentText else colors.textMuted,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 200),
        label = "nav_pill_tint",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected && !reduceMotion) 1.08f else 1f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 180),
        label = "nav_pill_scale",
    )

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
            modifier = Modifier
                .size(19.dp)
                .scale(iconScale),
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/**
 * Consistent app attribution footer shown at the bottom of main tabs above the floating nav bar.
 */
@Composable
fun HidayaBrandFooter(
    bottomPadding: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val scaffoldBottom = LocalScaffoldBottomPadding.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = scaffoldBottom + bottomPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleSmall,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
        Text(
            text = "Developed by Rahil Anwar",
            style = MaterialTheme.typography.labelMedium,
            color = colors.selectedAccentText.copy(alpha = 0.92f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = "BootScreen Labs",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted.copy(alpha = 0.85f),
            textAlign = TextAlign.Center,
        )
        Text(
            text = "${stringResource(R.string.settings_version)} ${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted.copy(alpha = 0.72f),
            textAlign = TextAlign.Center,
        )
    }
}
