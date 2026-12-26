package com.bootscreen.hidaya.feature.tools

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.data.tools.RakahSegment
import com.bootscreen.hidaya.data.tools.SalahGuideCatalog
import com.bootscreen.hidaya.data.tools.SalahPrayerGuide
import com.bootscreen.hidaya.data.tools.SalahRuling
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.NightPrayerCalculator
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.repository.AppPreferences
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SalahGuideViewModel @Inject constructor(
    private val preferencesRepository: AppPreferencesRepository,
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferences.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppPreferences(),
    )

    fun saveJummahTime(label: String) {
        viewModelScope.launch {
            preferencesRepository.setJummahTimeLabel(label)
        }
    }
}

/**
 * Complete interactive Salah & Rakah guide covering the 5 daily prayers,
 * Friday/Jummah guidance (with configurable congregation time), and Tahajjud
 * with calculated last-third-of-the-night window.
 */
@Composable
fun SalahGuideScreen(
    onBack: () -> Unit,
    onOpenFiqhPreference: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SalahGuideViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val guides = remember(prefs.fiqhPreference) {
        SalahGuideCatalog.guidesFor(prefs.fiqhPreference)
    }
    // Resolve the user's true location & timezone (matches Home screen) so Salah Guide opens on the real current prayer.
    val initialGuideData = remember(
        prefs.lastGpsLatitude,
        prefs.lastGpsLongitude,
        prefs.manualCityId,
        prefs.useCustomCoordinates,
        prefs.customLatitude,
        prefs.customLongitude,
        prefs.useDeviceLocation,
        prefs.prayerMethod,
        prefs.asrMadhab,
        prefs.highLatitudePreference,
        prefs.prayerAdjustments,
    ) {
        val resolved = LocationResolver.resolve(prefs = prefs, liveGps = null)
        val nowMillis = System.currentTimeMillis()
        val today = LocalDate.now(resolved.zoneId)
        val todaySched = PrayerTimeProvider.computeSchedule(
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            zoneId = resolved.zoneId,
            nowEpochMillis = nowMillis,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
        )
        val tomorrowSched = PrayerTimeProvider.computeScheduleForDate(
            date = today.plusDays(1),
            latitude = resolved.latitude,
            longitude = resolved.longitude,
            zoneId = resolved.zoneId,
            method = prefs.prayerMethod,
            madhab = prefs.asrMadhab,
            highLatitudeRule = prefs.highLatitudePreference,
            adjustments = prefs.prayerAdjustments,
        )
        val isFridayToday = today.dayOfWeek == DayOfWeek.FRIDAY
        val current = todaySched.currentPrayer?.takeIf { it.isFard } ?: todaySched.nextPrayer
        val autoGuideId = when {
            isFridayToday && current == PrayerType.DHUHR -> "jummah"
            current == PrayerType.FAJR -> "fajr"
            current == PrayerType.DHUHR -> "dhuhr"
            current == PrayerType.ASR -> "asr"
            current == PrayerType.MAGHRIB -> "maghrib"
            current == PrayerType.ISHA -> "isha"
            else -> "fajr"
        }
        val maghrib = todaySched.entries.firstOrNull { it.type == PrayerType.MAGHRIB }?.timeEpochMillis ?: 0L
        val isha = todaySched.entries.firstOrNull { it.type == PrayerType.ISHA }?.timeEpochMillis ?: 0L
        val nextFajr = tomorrowSched.entries.firstOrNull { it.type == PrayerType.FAJR }?.timeEpochMillis ?: 0L
        Pair(autoGuideId, NightPrayerCalculator.computeWindow(maghrib, isha, nextFajr))
    }
    val isFriday = remember { LocalDate.now().dayOfWeek == DayOfWeek.FRIDAY }
    var userManuallySelected by remember { mutableStateOf(false) }
    var selectedGuideId by remember { mutableStateOf(initialGuideData.first) }
    LaunchedEffect(initialGuideData.first) {
        if (!userManuallySelected) {
            selectedGuideId = initialGuideData.first
        }
    }
    val activeGuide = guides.firstOrNull { it.id == selectedGuideId } ?: guides.first()

    // Interactive step walkthrough state
    var stepIndex by remember(activeGuide.id) { mutableIntStateOf(0) }
    val steps = SalahGuideCatalog.STANDARD_RAKAH_STEPS
    val currentStep = steps[stepIndex.coerceIn(steps.indices)]
    val nightWindow = initialGuideData.second

    var editingJummah by remember { mutableStateOf(false) }
    var jummahInput by remember(prefs.jummahTimeLabel) { mutableStateOf(prefs.jummahTimeLabel) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = "Salah Guide",
            subtitle = "${prefs.fiqhPreference.displayName} preference",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
            actionIcon = IslamicIcons.Sliders,
            actionContentDescription = "Change Fiqh preference",
            onActionClick = onOpenFiqhPreference,
        )

        // Horizontal prayer selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            guides.forEach { guide ->
                val selected = guide.id == activeGuide.id
                FilterChip(
                    selected = selected,
                    onClick = {
                        userManuallySelected = true
                        selectedGuideId = guide.id
                    },
                    label = {
                        Text(
                            text = if (guide.id == "jummah" && isFriday) "Jummah (Today)" else guide.title,
                            maxLines = 1,
                            softWrap = false,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.deepGreen,
                        selectedLabelColor = colors.onHeroPrimary,
                        containerColor = colors.surface,
                        labelColor = colors.textMuted,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = colors.outline,
                        selectedBorderColor = colors.deepGreen,
                    ),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "overview_${activeGuide.id}") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.deepGreen,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = activeGuide.title,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = colors.onHeroPrimary,
                            )
                            Text(
                                text = activeGuide.arabicTitle,
                                style = ArabicTypography.title,
                                color = colors.onHeroGold,
                            )
                        }
                        Text(
                            text = activeGuide.overview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onHeroMuted,
                        )
                        Text(
                            text = "${activeGuide.totalRakahs} Rakahs in sequence • ${prefs.fiqhPreference.displayName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.onHeroGold,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (activeGuide.id == "jummah") {
                item(key = "jummah_time_card") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = "Masjid Jummah Time",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = prefs.jummahTimeLabel,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = colors.selectedAccentText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { editingJummah = !editingJummah },
                                    border = BorderStroke(1.dp, colors.outline),
                                ) {
                                    Text(if (editingJummah) "Close" else "Edit", color = colors.textPrimary)
                                }
                            }
                            if (editingJummah) {
                                OutlinedTextField(
                                    value = jummahInput,
                                    onValueChange = { jummahInput = it },
                                    label = { Text("Congregation time (e.g. 1:30 PM)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Button(
                                    onClick = {
                                        viewModel.saveJummahTime(jummahInput)
                                        editingJummah = false
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = colors.primaryGreen,
                                        contentColor = colors.onHeroPrimary,
                                    ),
                                ) {
                                    Text("Save Time")
                                }
                            }
                            Text(
                                text = "Sunnah Checklist: Ghusl • Clean attire • Miswak • Early arrival • Surah Al-Kahf • Abundant Salawat",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                    }
                }
            }

            if (activeGuide.id == "tahajjud") {
                item(key = "tahajjud_window") {
                    val zone = ZoneId.systemDefault()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "Tonight's Tahajjud Window",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Last third starts: ${NightPrayerCalculator.formatTime(nightWindow.lastThirdStartEpochMillis, zone, prefs.use24HourClock)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.selectedAccentText,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Next Fajr: ${NightPrayerCalculator.formatTime(nightWindow.nextFajrEpochMillis, zone, prefs.use24HourClock)} • Midpoint: ${NightPrayerCalculator.formatTime(nightWindow.midpointEpochMillis, zone, prefs.use24HourClock)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                            Text(
                                text = "Time until Fajr: ${NightPrayerCalculator.formatDuration(nightWindow.remainingToFajrMillis)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            items(activeGuide.segments, key = { it.id }) { segment ->
                RakahSegmentCard(segment = segment)
            }

            item(key = "fiqh_note") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceHigh.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Fiqh Note (${prefs.fiqhPreference.displayName})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.selectedAccentText,
                        )
                        Text(
                            text = activeGuide.fiqhNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            item(key = "interactive_walkthrough") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surface,
                    border = BorderStroke(1.dp, colors.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Interactive Step Guide",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Step ${stepIndex + 1} / ${steps.size}",
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.selectedAccentText,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (stepIndex + 1).toFloat() / steps.size.toFloat() },
                            color = colors.primaryGreen,
                            trackColor = colors.surfaceHigh,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = currentStep.position,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = currentStep.instruction,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = currentStep.arabic,
                                style = ArabicTypography.title,
                                color = colors.textPrimary,
                                textAlign = TextAlign.Right,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            text = currentStep.transliteration,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.selectedAccentText,
                        )
                        Text(
                            text = currentStep.translation,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = { if (stepIndex > 0) stepIndex-- },
                                enabled = stepIndex > 0,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("Previous", color = colors.textPrimary)
                            }
                            Button(
                                onClick = {
                                    stepIndex = if (stepIndex < steps.lastIndex) stepIndex + 1 else 0
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = colors.primaryGreen,
                                    contentColor = colors.onHeroPrimary,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (stepIndex < steps.lastIndex) "Next Step" else "Restart")
                            }
                        }
                    }
                }
            }

            item(key = "bottom_space") {
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RakahSegmentCard(segment: RakahSegment) {
    val colors = IslamicThemeTokens.colors
    val badgeColor = when (segment.ruling) {
        SalahRuling.FARD -> colors.primaryGreen
        SalahRuling.WAJIB -> colors.selectedAccentText
        else -> colors.textMuted
    }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.selectedTint,
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = "${segment.rakahs}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.selectedAccentText,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = segment.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = segment.ruling.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Text(
                    text = segment.timingNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}
