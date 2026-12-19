package com.bootscreen.hidaya.feature.qibla

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bootscreen.hidaya.domain.QiblaCalculator
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive Qibla compass dial that rotates smoothly across the 359 to 0 boundary
 * and highlights in emerald and gold when aligned within 3 degrees.
 *
 * When [hasMagnetometer] is false, renders a static true-north dial pointing to [qiblaBearingDegrees].
 */
@Composable
fun QiblaCompassCanvas(
    qiblaBearingDegrees: Double,
    deviceAzimuthDegrees: Double,
    isAligned: Boolean,
    hasMagnetometer: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val reduceMotion = IslamicThemeTokens.reduceMotion
    val textMeasurer = rememberTextMeasurer()

    val targetAzimuth = if (hasMagnetometer) deviceAzimuthDegrees else 0.0
    var continuousAzimuth by remember { mutableFloatStateOf(targetAzimuth.toFloat()) }
    var lastWrappedAzimuth by remember { mutableStateOf<Double?>(null) }

    LaunchedEffect(targetAzimuth) {
        val previous = lastWrappedAzimuth
        if (previous == null) {
            continuousAzimuth = targetAzimuth.toFloat()
        } else {
            val delta = QiblaCalculator.shortestSignedAngleDelta(previous, targetAzimuth)
            continuousAzimuth += delta.toFloat()
        }
        lastWrappedAzimuth = targetAzimuth
    }

    val animatedAzimuth by animateFloatAsState(
        targetValue = continuousAzimuth,
        animationSpec = if (reduceMotion) {
            tween(durationMillis = 0)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "compassAzimuth",
    )

    val ringAccent by animateColorAsState(
        targetValue = if (isAligned) colors.primaryGreen else colors.outline,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "ringAccent",
    )
    val needleAccent by animateColorAsState(
        targetValue = if (isAligned) colors.primaryGreen else colors.goldAccent,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 220),
        label = "needleAccent",
    )

    val description = buildString {
        append("Qibla compass bearing ${qiblaBearingDegrees.roundToInt()} degrees. ")
        if (!hasMagnetometer) {
            append("Static north-up view without magnetometer.")
        } else if (isAligned) {
            append("Aligned with Qibla.")
        } else {
            append("Device heading ${deviceAzimuthDegrees.roundToInt()} degrees.")
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(8.dp)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f - 12.dp.toPx()
            val dialRadius = outerRadius - 12.dp.toPx()

            // Fixed top alignment notch representing the top of the phone.
            val topNotch = Path().apply {
                moveTo(center.x, center.y - outerRadius - 6.dp.toPx())
                lineTo(center.x - 6.dp.toPx(), center.y - outerRadius - 14.dp.toPx())
                lineTo(center.x + 6.dp.toPx(), center.y - outerRadius - 14.dp.toPx())
                close()
            }
            drawPath(
                path = topNotch,
                color = if (isAligned) colors.primaryGreen else colors.goldAccent,
            )

            // Outer bezel ring
            drawCircle(
                color = colors.surface,
                radius = outerRadius,
                center = center,
            )
            drawCircle(
                color = ringAccent,
                radius = outerRadius,
                center = center,
                style = Stroke(width = if (isAligned) 3.dp.toPx() else 1.5.dp.toPx()),
            )
            drawCircle(
                color = colors.surfaceHigh,
                radius = dialRadius * 0.72f,
                center = center,
            )

            // Rotating compass dial (tick marks + N/E/S/W)
            rotate(degrees = -animatedAzimuth, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val isMajor = deg % 30 == 0
                    val isCardinal = deg % 90 == 0
                    val tickLength = when {
                        isCardinal -> 14.dp.toPx()
                        isMajor -> 9.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    val angleRad = Math.toRadians((deg - 90).toDouble())
                    val start = Offset(
                        x = center.x + ((dialRadius - tickLength) * cos(angleRad)).toFloat(),
                        y = center.y + ((dialRadius - tickLength) * sin(angleRad)).toFloat(),
                    )
                    val end = Offset(
                        x = center.x + (dialRadius * cos(angleRad)).toFloat(),
                        y = center.y + (dialRadius * sin(angleRad)).toFloat(),
                    )
                    drawLine(
                        color = when {
                            deg == 0 -> colors.goldAccent
                            isMajor -> colors.textMuted
                            else -> colors.outline
                        },
                        start = start,
                        end = end,
                        strokeWidth = if (isMajor) 1.75.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                val cardinals = listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
                val labelRadius = dialRadius - 26.dp.toPx()
                cardinals.forEach { (deg, label) ->
                    val angleRad = Math.toRadians((deg - 90).toDouble())
                    val style = TextStyle(
                        color = if (deg == 0) colors.goldAccent else colors.textMuted,
                        fontSize = 13.sp,
                        fontWeight = if (deg == 0) FontWeight.Bold else FontWeight.Medium,
                    )
                    val measured = textMeasurer.measure(label, style = style)
                    val labelCenter = Offset(
                        x = center.x + (labelRadius * cos(angleRad)).toFloat(),
                        y = center.y + (labelRadius * sin(angleRad)).toFloat(),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            x = labelCenter.x - measured.size.width / 2f,
                            y = labelCenter.y - measured.size.height / 2f,
                        ),
                    )
                }
            }

            // Qibla needle pointing to (qiblaBearing - animatedAzimuth)
            val needleRotation = qiblaBearingDegrees.toFloat() - animatedAzimuth
            rotate(degrees = needleRotation, pivot = center) {
                val tipY = center.y - dialRadius * 0.68f
                val tailY = center.y + dialRadius * 0.34f
                val halfWidth = 10.dp.toPx()

                // Forward Qibla pointer
                val forwardPath = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x + halfWidth, center.y)
                    lineTo(center.x, center.y - 8.dp.toPx())
                    lineTo(center.x - halfWidth, center.y)
                    close()
                }
                drawPath(path = forwardPath, color = needleAccent)

                // Counter-tail line
                drawLine(
                    color = colors.textMuted.copy(alpha = 0.55f),
                    start = Offset(center.x, center.y + 8.dp.toPx()),
                    end = Offset(center.x, tailY),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )

                // Holy Kaaba emblem near the Qibla tip
                val badgeRadius = 15.dp.toPx()
                val badgeCenter = Offset(
                    x = center.x,
                    y = tipY - badgeRadius - 6.dp.toPx(),
                )
                drawCircle(
                    color = colors.surface.copy(alpha = 0.94f),
                    radius = badgeRadius,
                    center = badgeCenter,
                )
                drawCircle(
                    color = if (isAligned) colors.primaryGreen else colors.goldAccent.copy(alpha = 0.78f),
                    radius = badgeRadius,
                    center = badgeCenter,
                    style = Stroke(width = if (isAligned) 2.dp.toPx() else 1.25.dp.toPx()),
                )
                val kaabaEmoji = textMeasurer.measure(
                    text = "\uD83D\uDD4B",
                    style = TextStyle(fontSize = 18.sp),
                )
                drawText(
                    textLayoutResult = kaabaEmoji,
                    topLeft = Offset(
                        x = badgeCenter.x - kaabaEmoji.size.width / 2f,
                        y = badgeCenter.y - kaabaEmoji.size.height / 2f,
                    ),
                )
            }

            // Center pivot cap
            drawCircle(
                color = colors.surface,
                radius = 9.dp.toPx(),
                center = center,
            )
            drawCircle(
                color = needleAccent,
                radius = 5.dp.toPx(),
                center = center,
            )
        }
    }
}
