package com.rahil.islamic.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.BuildConfig
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.SectionHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.HighLatitudePreference
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ThemeMode

private enum class SettingsPicker {
    PRAYER_METHOD,
    ASR_MADHAB,
    HIGH_LATITUDE,
    CITY,
}

/**
 * Interactive settings screen controlling appearance, prayer calculation parameters,
 * location source, and app metadata.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    var activePicker by remember { mutableStateOf<SettingsPicker?>(null) }

    val selectedCity = remember(prefs.manualCityId) {
        PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId } ?: PresetCities.DEFAULT
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Settings",
            subtitle = "Appearance, prayer calculation, and location",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            SectionHeader(title = "Appearance")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Theme mode",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            SelectablePill(
                                label = mode.label,
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                            )
                        }
                    }
                }
            }

            SectionHeader(title = "Location")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 56.dp)
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use device location",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Approximate city coordinates via GPS",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                        Switch(
                            checked = prefs.useDeviceLocation,
                            onCheckedChange = viewModel::setUseDeviceLocation,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.background,
                                checkedTrackColor = colors.primaryGreen,
                            ),
                        )
                    }
                    SettingsRowItem(
                        title = "Manual city",
                        value = selectedCity.displayLabel,
                        onClick = { activePicker = SettingsPicker.CITY },
                    )
                }
            }

            SectionHeader(title = "Prayer times")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsRowItem(
                        title = "Calculation method",
                        value = prefs.prayerMethod.label,
                        onClick = { activePicker = SettingsPicker.PRAYER_METHOD },
                    )
                    SettingsRowItem(
                        title = "Asr juristic school",
                        value = prefs.asrMadhab.label,
                        onClick = { activePicker = SettingsPicker.ASR_MADHAB },
                    )
                    SettingsRowItem(
                        title = "High-latitude rule",
                        value = prefs.highLatitudePreference.label,
                        onClick = { activePicker = SettingsPicker.HIGH_LATITUDE },
                    )
                }
            }

            SectionHeader(title = "Downloads")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                SettingsRowItem(
                    title = "My downloads",
                    value = "Quran translations, Tajweed, and 15-line Mushaf",
                    onClick = onOpenDownloads,
                )
            }

            SectionHeader(title = "About")
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Rahil Islamic ${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "On-device prayer calculation, Qibla direction, and privacy-first offline tools with zero tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    activePicker?.let { picker ->
        ModalBottomSheet(
            onDismissRequest = { activePicker = null },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            val (sheetTitle, options) = when (picker) {
                SettingsPicker.PRAYER_METHOD -> {
                    "Calculation method" to PrayerCalculationMethod.entries.map {
                        PickerOption(
                            label = it.label,
                            selected = prefs.prayerMethod == it,
                            onSelect = {
                                viewModel.setPrayerMethod(it)
                                activePicker = null
                            },
                        )
                    }
                }
                SettingsPicker.ASR_MADHAB -> {
                    "Asr juristic school" to AsrMadhab.entries.map {
                        PickerOption(
                            label = it.label,
                            selected = prefs.asrMadhab == it,
                            onSelect = {
                                viewModel.setAsrMadhab(it)
                                activePicker = null
                            },
                        )
                    }
                }
                SettingsPicker.HIGH_LATITUDE -> {
                    "High-latitude rule" to HighLatitudePreference.entries.map {
                        PickerOption(
                            label = it.label,
                            selected = prefs.highLatitudePreference == it,
                            onSelect = {
                                viewModel.setHighLatitudePreference(it)
                                activePicker = null
                            },
                        )
                    }
                }
                SettingsPicker.CITY -> {
                    "Select manual city" to PresetCities.ALL.map { city ->
                        PickerOption(
                            label = city.displayLabel,
                            selected = !prefs.useDeviceLocation && prefs.manualCityId == city.id,
                            onSelect = {
                                viewModel.setManualCityId(city.id)
                                activePicker = null
                            },
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = sheetTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(options) { option ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (option.selected) colors.deepGreen else colors.surfaceHigh,
                            border = BorderStroke(
                                1.dp,
                                if (option.selected) colors.primaryGreen else colors.outline,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = option.onSelect),
                        ) {
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 48.dp)
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    fontWeight = if (option.selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                                if (option.selected) {
                                    Icon(
                                        imageVector = IslamicIcons.CheckCircle,
                                        contentDescription = null,
                                        tint = colors.goldAccent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PickerOption(
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

@Composable
private fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) colors.deepGreen else colors.surfaceHigh,
        border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.goldAccent else colors.textPrimary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        )
    }
}

@Composable
private fun SettingsRowItem(
    title: String,
    value: String,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
        Icon(
            imageVector = IslamicIcons.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}
