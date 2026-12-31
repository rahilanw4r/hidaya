package com.bootscreen.hidaya.feature.tools

import android.content.Context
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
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
import java.time.LocalDate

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
    DhikrPreset("لَا إِلَٰهَ إِلَّا اللَّهُ", "La ilaha illallah", "There is no god but Allah"),
    DhikrPreset("اللَّهُمَّ صَلِّ عَلَىٰ مُحَمَّدٍ", "Salawat", "O Allah, send peace upon Muhammad ﷺ"),
)

private val TARGET_OPTIONS = listOf(33, 99, 100, 0)

private const val TASBIH_PREFS = "hidaya_tasbih_prefs"
private const val KEY_PRESET = "preset_index"
private const val KEY_TARGET = "target_count"
private const val KEY_COUNT = "current_count"
private const val KEY_CYCLES = "cycles_count"
private const val KEY_TODAY_TOTAL = "today_total"
private const val KEY_TODAY_DATE = "today_date"

/**
 * Persistent, tactile digital Tasbih counter with authentic dhikr presets, cycle tracking,
 * daily total, Amiri Quran Arabic typography, and haptic feedback.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasbihScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val view = LocalView.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(TASBIH_PREFS, Context.MODE_PRIVATE) }
    val todayKey = remember { LocalDate.now().toString() }

    var selectedPresetIndex by remember {
        mutableIntStateOf(prefs.getInt(KEY_PRESET, 0).coerceIn(DHIKR_PRESETS.indices))
    }
    var targetCount by remember { mutableIntStateOf(prefs.getInt(KEY_TARGET, 33)) }
    var count by remember { mutableIntStateOf(prefs.getInt(KEY_COUNT, 0)) }
    var cycles by remember { mutableIntStateOf(prefs.getInt(KEY_CYCLES, 0)) }
    var todayTotal by remember {
        mutableIntStateOf(
            if (prefs.getString(KEY_TODAY_DATE, null) == todayKey) prefs.getInt(KEY_TODAY_TOTAL, 0) else 0,
        )
    }
    var showResetDialog by remember { mutableStateOf(false) }

    fun persist() {
        prefs.edit()
            .putInt(KEY_PRESET, selectedPresetIndex)
            .putInt(KEY_TARGET, targetCount)
            .putInt(KEY_COUNT, count)
            .putInt(KEY_CYCLES, cycles)
            .putInt(KEY_TODAY_TOTAL, todayTotal)
            .putString(KEY_TODAY_DATE, todayKey)
            .apply()
    }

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
    LaunchedEffect(todayTotal) {
        if (!reduceMotion && todayTotal > 0) {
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
        todayTotal += 1
        val next = count + 1
        if (targetCount > 0 && next >= targetCount) {
            cycles += 1
            count = 0
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
        } else {
            count = next
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        persist()
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset counter?") },
            text = { Text("This clears the current count and cycles for this session. Your daily total stays saved.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        count = 0
                        cycles = 0
                        persist()
                        showResetDialog = false
                    },
                ) {
                    Text("Reset", color = colors.goldAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
        )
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
            onActionClick = {
                if (count > 0 || cycles > 0) {
                    showResetDialog = true
                }
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            val selectPreset: (Int) -> Unit = { index ->
                selectedPresetIndex = index
                count = 0
                cycles = 0
                persist()
            }
            @Composable
            fun PresetPill(index: Int, modifier: Modifier = Modifier) {
                val item = DHIKR_PRESETS[index]
                val selected = index == selectedPresetIndex
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) colors.deepGreen else colors.surface,
                    border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
                    modifier = modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .semantics { this.selected = selected }
                        .clickable(role = Role.Tab) { selectPreset(index) },
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = item.transliteration,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) colors.goldAccent else colors.textPrimary,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PresetPill(0, Modifier.weight(1f))
                    PresetPill(1, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PresetPill(2, Modifier.weight(1f))
                    PresetPill(3, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PresetPill(4, Modifier.weight(1f))
                    PresetPill(5, Modifier.weight(1f))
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

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(232.dp)
                        .scale(tapScale.value)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onTapCounter)
                        .semantics {
                            contentDescription = if (targetCount > 0) {
                                "Tap to count dhikr. Current count $count of $targetCount"
                            } else {
                                "Tap to count dhikr. Current count $count"
                            }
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
                Text(
                    text = "Cycles: $cycles  •  Today: $todayTotal",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = colors.selectedAccentText,
                )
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                                    .defaultMinSize(minWidth = 64.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .semantics { this.selected = selected }
                                    .clickable(role = Role.Tab) {
                                        targetCount = target
                                        if (target > 0 && count >= target) {
                                            cycles += count / target
                                            count %= target
                                        }
                                        persist()
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = if (target == 0) "Open" else target.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}
