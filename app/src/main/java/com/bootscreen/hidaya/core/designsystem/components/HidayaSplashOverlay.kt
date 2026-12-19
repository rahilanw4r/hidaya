package com.bootscreen.hidaya.core.designsystem.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.DarkGoldAccent
import com.bootscreen.hidaya.core.theme.DarkTextMuted
import com.bootscreen.hidaya.core.theme.DarkTextPrimary
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import kotlinx.coroutines.delay

/**
 * Full-screen deep emerald and gold splash overlay blended seamlessly to the Hidaya emblem.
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
        delay(if (reduceMotion) 300L else 1350L)
        onDismiss()
    }

    val emblemScale by animateFloatAsState(
        targetValue = if (bloomed) 1f else 0.94f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 650,
            easing = FastOutSlowInEasing,
        ),
        label = "splash_emblem_scale",
    )
    val contentAlpha by animateFloatAsState(
        targetValue = if (bloomed) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reduceMotion) 0 else 520,
            easing = FastOutSlowInEasing,
        ),
        label = "splash_content_alpha",
    )

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(animationSpec = tween(durationMillis = if (reduceMotion) 0 else 260)),
        modifier = modifier,
    ) {
        val appTitle = stringResource(R.string.app_name)
        val emeraldEdge = Color(0xFF06180F)
        val emeraldMid = Color(0xFF0A2719)
        val emeraldCore = Color(0xFF0D3321)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(emeraldEdge)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            emeraldEdge,
                            emeraldMid,
                            emeraldCore,
                            emeraldMid,
                            emeraldEdge,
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
            // Soft ambient emerald-and-gold luminescence behind the emblem with zero harsh borders or rings
            Canvas(modifier = Modifier.fillMaxSize()) {
                val glowCenter = Offset(size.width / 2f, size.height * 0.39f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF134830).copy(alpha = 0.60f),
                            DarkGoldAccent.copy(alpha = 0.08f),
                            emeraldMid.copy(alpha = 0.25f),
                            Color.Transparent,
                        ),
                        center = glowCenter,
                        radius = size.minDimension * 0.56f,
                    ),
                    radius = size.minDimension * 0.56f,
                    center = glowCenter,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 28.dp)
                    .alpha(contentAlpha),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(216.dp)
                            .scale(emblemScale),
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        DarkGoldAccent.copy(alpha = 0.16f),
                                        Color(0xFF0E3A25).copy(alpha = 0.35f),
                                        Color.Transparent,
                                    ),
                                    center = center,
                                    radius = size.minDimension * 0.50f,
                                ),
                                radius = size.minDimension * 0.50f,
                                center = center,
                            )
                        }
                        Image(
                            painter = painterResource(id = R.drawable.hidaya_logo_emblem),
                            contentDescription = appTitle,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(164.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Text(
                            text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                            style = ArabicTypography.title.copy(fontSize = 22.sp),
                            color = DarkGoldAccent,
                            textAlign = TextAlign.Center,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.width(34.dp),
                            color = DarkGoldAccent.copy(alpha = 0.38f),
                        )
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(DarkGoldAccent.copy(alpha = 0.72f)),
                        )
                        HorizontalDivider(
                            modifier = Modifier.width(34.dp),
                            color = DarkGoldAccent.copy(alpha = 0.38f),
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = appTitle,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 34.sp,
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
                        color = Color(0xFFB5C7BD),
                        textAlign = TextAlign.Center,
                    )
                }

                Text(
                    text = "Offline-first • Quran • Qibla • Prayer Times",
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkTextMuted.copy(alpha = 0.68f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
