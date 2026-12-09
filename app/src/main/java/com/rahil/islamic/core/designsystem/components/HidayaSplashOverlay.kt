package com.rahil.islamic.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rahil.islamic.R
import com.rahil.islamic.core.theme.ArabicTypography
import com.rahil.islamic.core.theme.DarkBackground
import com.rahil.islamic.core.theme.DarkGoldAccent
import com.rahil.islamic.core.theme.DarkTextMuted
import com.rahil.islamic.core.theme.DarkTextPrimary
import com.rahil.islamic.core.theme.DeepGreen
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.core.theme.PrimaryGreen
import kotlinx.coroutines.delay

/**
 * Calm dark-green and gold geometric splash overlay shown briefly on cold launch.
 */
@Composable
fun HidayaSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = IslamicThemeTokens.reduceMotion
    var revealed by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        revealed = true
        delay(if (reduceMotion) 350L else 1350L)
        onDismiss()
    }

    val scale by animateFloatAsState(
        targetValue = if (revealed) 1f else 0.88f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 650, easing = FastOutSlowInEasing),
        label = "splash_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 550),
        label = "splash_alpha",
    )
    val starRotation by animateFloatAsState(
        targetValue = if (revealed) 0f else -18f,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 800, easing = FastOutSlowInEasing),
        label = "splash_star_rotation",
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = if (reduceMotion) 0 else 360)),
        modifier = modifier,
    ) {
        val appTitle = stringResource(R.string.app_name)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            DeepGreen.copy(alpha = 0.52f),
                            DarkBackground,
                            DarkBackground,
                        ),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .semantics { contentDescription = appTitle },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .scale(scale)
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Canvas(modifier = Modifier.size(132.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerRadius = size.minDimension * 0.45f
                    drawCircle(
                        color = DarkGoldAccent.copy(alpha = 0.22f),
                        radius = outerRadius,
                        center = center,
                        style = Stroke(width = 1.5.dp.toPx()),
                    )

                    val side = size.minDimension * 0.56f
                    val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                    val starStroke = Stroke(width = 2.2.dp.toPx())

                    rotate(degrees = starRotation, pivot = center) {
                        drawRect(
                            color = DarkGoldAccent,
                            topLeft = topLeft,
                            size = Size(side, side),
                            style = starStroke,
                        )
                    }
                    rotate(degrees = 45f + starRotation, pivot = center) {
                        drawRect(
                            color = DarkGoldAccent,
                            topLeft = topLeft,
                            size = Size(side, side),
                            style = starStroke,
                        )
                    }

                    drawCircle(
                        color = PrimaryGreen.copy(alpha = 0.28f),
                        radius = size.minDimension * 0.14f,
                        center = center,
                    )
                    drawCircle(
                        color = PrimaryGreen,
                        radius = size.minDimension * 0.08f,
                        center = center,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                        style = ArabicTypography.title.copy(fontSize = 21.sp),
                        color = DarkGoldAccent.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = appTitle,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.5.sp,
                    ),
                    color = DarkTextPrimary,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = stringResource(R.string.hidaya_tagline),
                    style = MaterialTheme.typography.bodyMedium,
                    color = DarkTextMuted,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
