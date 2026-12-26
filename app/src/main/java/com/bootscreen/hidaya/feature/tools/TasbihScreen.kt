package com.bootscreen.hidaya.feature.tools

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens

private data class DhikrPreset(
    val arabic: String,
    val transliteration: String,
    val translation: String,
)

private val DHIKR_PRESETS = listOf(
    DhikrPreset("سُبْحَانَ اللَّهِ", "SubhanAllah", "Glory be to Allah"),
    DhikrPreset("الْحَمْدُ لِلَّهِ", "Alhamdulillah", "All praise is for Allah"),
    DhikrPreset("اللَّهُ أَكْبَرُ", "Allahu Akbar", "Allah is the Greatest"),
    DhikrPreset("أَسْتَغْفِرُ اللَّهَ", "Astaghfirullah", "I seek forgiveness from Allah"),
)

private val TARGET_OPTIONS = listOf(33, 99, 0)

/**
 * Tactile digital Tasbih counter with Amiri Quran Arabic typography and haptic feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val view = LocalView.current

    var selectedPresetIndex by rememberSaveable { mutableIntStateOf(0) }
    var targetCount by rememberSaveable { mutableIntStateOf(33) }
    var count by rememberSaveable { mutableIntStateOf(0) }

    val preset = DHIKR_PRESETS[selectedPresetIndex]
    val progress = if (targetCount > 0) {
        (count.toFloat() / targetCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val reduceMotion = IslamicThemeTokens.reduceMotion
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tasbih_progress",
    )
    val tapScale = remember { Animatable(1f) }
    LaunchedEffect(count) {
        if (!reduceMotion && count > 0) {
            tapScale.snapTo(0.95f)
            tapScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val onTapCounter: () -> Unit = {
        val next = count + 1
        count = next
        if (targetCount > 0 && next % targetCount == 0) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.tasbih_title),
            subtitle = stringResource(R.string.tasbih_subtitle),
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = IslamicIcons.RotateCcw,
            actionContentDescription = "Reset counter",
            onActionClick = { count = 0 },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                DHIKR_PRESETS.forEachIndexed { index, item ->
                    val selected = index == selectedPresetIndex
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) colors.deepGreen else colors.surface,
                        border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                selectedPresetIndex = index
                                count = 0
                            },
                    ) {
                        Text(
                            text = item.transliteration,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.goldAccent else colors.textPrimary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = preset.arabic,
                        style = ArabicTypography.display,
                        color = colors.goldAccent,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    text = preset.translation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
            }

            Box(
                modifier = Modifier
                    .size(232.dp)
                    .scale(tapScale.value)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onTapCounter)
                    .semantics {
                        contentDescription = "Tap to count dhikr. Current count $count"
                    },
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface,
                    modifier = Modifier.size(204.dp),
                ) {}
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 8.dp.toPx()
                    drawCircle(
                        color = colors.outline,
                        style = Stroke(width = strokeWidth),
                    )
                    val sweepProgress = if (reduceMotion) progress else animatedProgress
                    if (targetCount > 0 && sweepProgress > 0f) {
                        drawArc(
                            color = if (count >= targetCount) colors.goldAccent else colors.primaryGreen,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepProgress,
                            useCenter = false,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = if (targetCount > 0) "of $targetCount" else "Tap to count",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Target",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                    textAlign = TextAlign.Center,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TARGET_OPTIONS.forEach { target ->
                            val selected = target == targetCount
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.deepGreen else colors.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.primaryGreen else colors.outline,
                                ),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 72.dp, minHeight = 42.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { targetCount = target },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = if (target == 0) "Open" else target.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
