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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.core.theme.PrimaryGreen
import kotlinx.coroutines.delay

/**
 * Full-screen opaque dark-green and gold geometric splash overlay shown briefly on launch.
 */
@Composable
fun HidayaSplashOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = IslamicThemeTokens.reduceMotion
    var bloomed by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        bloomed = true
        delay(if (reduceMotion) 300L else 1200L)
        onDismiss()
    }

    val haloScale by animateFloatAsState(
        targetValue = if (bloomed) 1f else 0.90f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 700,
            easing = FastOutSlowInEasing,
        ),
        label = "splash_halo_scale",
    )
    val starRotation by animateFloatAsState(
        targetValue = if (bloomed) 0f else -12f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 700,
            easing = FastOutSlowInEasing,
        ),
        label = "splash_star_rotation",
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220)),
        modifier = modifier,
    ) {
        val appTitle = stringResource(R.string.app_name)
        // Base solid opaque DarkBackground first so no underlying UI can ever bleed through.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0F1411),
                            Color(0xFF132D21),
                            Color(0xFF0F1411),
                        ),
                    ),
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                )
                .statusBarsPadding()
                .navigationBarsPadding()
                .semantics { contentDescription = appTitle },
            contentAlignment = Alignment.Center,
        ) {
            // Subtle architectural concentric arc geometry across the backdrop
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.44f)
                val ringStroke = Stroke(width = 1.dp.toPx())
                drawCircle(
                    color = DarkGoldAccent.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.46f,
                    center = center,
                    style = ringStroke,
                )
                drawCircle(
                    color = PrimaryGreen.copy(alpha = 0.12f),
                    radius = size.minDimension * 0.34f,
                    center = center,
                    style = ringStroke,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Canvas(
                        modifier = Modifier
                            .size(136.dp)
                            .scale(haloScale),
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        drawCircle(
                            color = Color(0xFF14513A).copy(alpha = 0.55f),
                            radius = size.minDimension * 0.48f,
                            center = center,
                        )
                        drawCircle(
                            color = DarkGoldAccent.copy(alpha = 0.30f),
                            radius = size.minDimension * 0.48f,
                            center = center,
                            style = Stroke(width = 1.25.dp.toPx()),
                        )

                        val side = size.minDimension * 0.54f
                        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)
                        val starStroke = Stroke(width = 2.4.dp.toPx())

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
                            color = PrimaryGreen.copy(alpha = 0.35f),
                            radius = size.minDimension * 0.14f,
                            center = center,
                        )
                        drawCircle(
                            color = PrimaryGreen,
                            radius = size.minDimension * 0.085f,
                            center = center,
                        )
                    }

                    Spacer(modifier = Modifier.height(26.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = ArabicTypography.title.copy(fontSize = 22.sp),
                            color = DarkGoldAccent,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.width(36.dp),
                            color = DarkGoldAccent.copy(alpha = 0.4f),
                        )
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(DarkGoldAccent.copy(alpha = 0.7f)),
                        )
                        HorizontalDivider(
                            modifier = Modifier.width(36.dp),
                            color = DarkGoldAccent.copy(alpha = 0.4f),
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.8.sp,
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

                Text(
                    text = "Offline-first • Quran • Qibla • Prayer Times",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkTextMuted.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
