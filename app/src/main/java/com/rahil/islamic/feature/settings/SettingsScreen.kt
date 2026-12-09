package com.rahil.islamic.feature.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.BuildConfig
import com.rahil.islamic.R
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.SectionHeader
import com.rahil.islamic.core.designsystem.icons.IslamicIcons
import com.rahil.islamic.core.theme.IslamicThemeTokens
import com.rahil.islamic.domain.model.AdhanAlertMode
import com.rahil.islamic.domain.model.AppLanguage
import com.rahil.islamic.domain.model.AsrMadhab
import com.rahil.islamic.domain.model.AudioQuality
import com.rahil.islamic.domain.model.DistanceUnit
import com.rahil.islamic.domain.model.HighLatitudePreference
import com.rahil.islamic.domain.model.PrayerCalculationMethod
import com.rahil.islamic.domain.model.PrayerManualAdjustments
import com.rahil.islamic.domain.model.PresetCities
import com.rahil.islamic.domain.model.ThemeMode

private enum class SettingsSheet {
    PRAYER_METHOD,
    ASR_MADHAB,
    HIGH_LATITUDE,
    CITY,
    MANUAL_ADJUSTMENTS,
    PRIVACY_POLICY,
    TERMS,
}

/**
 * Complete settings screen covering appearance, localisation, audio, reminders,
 * prayer calculations & adjustments, location, downloads, feedback, and legal notices.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenDownloads: () -> Unit,
    onOpenTools: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    var activeSheet by remember { mutableStateOf<SettingsSheet?>(null) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingNotificationAction?.invoke()
        }
        pendingNotificationAction = null
    }

    val ensureNotificationPermissionThen: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                action()
            } else {
                pendingNotificationAction = action
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val selectedCity = remember(prefs.manualCityId) {
        PresetCities.ALL.firstOrNull { it.id == prefs.manualCityId } ?: PresetCities.DEFAULT
    }

    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }
    }

    val shareHidaya: () -> Unit = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Hidaya — Calm, offline-first Quran, Qibla, Prayer Times, Hadith, and Adhkar app: https://github.com/rahilanw4r/islamic",
            )
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.settings_share_app)))
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_settings),
            subtitle = stringResource(R.string.settings_subtitle),
            navigationIcon = if (onBack != null) IslamicIcons.ArrowLeft else null,
            navigationContentDescription = if (onBack != null) "Navigate back" else null,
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
            SectionHeader(title = stringResource(R.string.settings_section_appearance))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.settings_theme_mode),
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

                    HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))

                    Text(
                        text = stringResource(R.string.settings_app_language),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        AppLanguage.entries.forEach { language ->
                            SelectablePill(
                                label = language.label,
                                selected = prefs.appLanguage == language,
                                onClick = { viewModel.setAppLanguage(language) },
                            )
                        }
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.settings_section_prayer))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsRowItem(
                        title = stringResource(R.string.settings_calc_method),
                        value = prefs.prayerMethod.label,
                        onClick = { activeSheet = SettingsSheet.PRAYER_METHOD },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_asr_school),
                        value = prefs.asrMadhab.label,
                        onClick = { activeSheet = SettingsSheet.ASR_MADHAB },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_high_lat),
                        value = prefs.highLatitudePreference.label,
                        onClick = { activeSheet = SettingsSheet.HIGH_LATITUDE },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_manual_adj),
                        value = if (prefs.prayerAdjustments.hasAnyOffset) {
                            "Custom minute offsets active"
                        } else {
                            "0 min across all prayers"
                        },
                        onClick = { activeSheet = SettingsSheet.MANUAL_ADJUSTMENTS },
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_clock_24h),
                        subtitle = stringResource(R.string.settings_clock_24h_sub),
                        checked = prefs.use24HourClock,
                        onCheckedChange = viewModel::setUse24HourClock,
                    )
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_prayer_notif),
                        subtitle = stringResource(R.string.settings_prayer_notif_sub),
                        checked = prefs.prayerNotificationsEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                ensureNotificationPermissionThen {
                                    viewModel.setPrayerNotificationsEnabled(true)
                                }
                            } else {
                                viewModel.setPrayerNotificationsEnabled(false)
                            }
                        },
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_adhan_mode),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AdhanAlertMode.entries.forEach { mode ->
                                SelectablePill(
                                    label = mode.label,
                                    selected = prefs.adhanAlertMode == mode,
                                    onClick = { viewModel.setAdhanAlertMode(mode) },
                                )
                            }
                        }
                    }
                }
            }

            SectionHeader(title = stringResource(R.string.settings_section_reading))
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
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_quran_font),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        viewModel.setQuranArabicFontSizeSp(
                                            (prefs.quranArabicFontSizeSp - 2).coerceIn(20, 42),
                                        )
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text("-", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                }
                            }
                            Text(
                                text = "${prefs.quranArabicFontSizeSp} sp",
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                color = colors.goldAccent,
                            )
                            Surface(
                                shape = CircleShape,
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        viewModel.setQuranArabicFontSizeSp(
                                            (prefs.quranArabicFontSizeSp + 2).coerceIn(20, 42),
                                        )
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Text("+", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                }
                            }
                        }
                    }

                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_show_translation),
                        subtitle = stringResource(R.string.settings_show_translation_sub),
                        checked = prefs.showQuranTranslationByDefault,
                        onCheckedChange = viewModel::setShowQuranTranslationByDefault,
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_qibla_unit),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SelectablePill(
                                label = "Kilometres (km)",
                                selected = distanceUnit == DistanceUnit.KM,
                                onClick = { viewModel.setDistanceUnit(DistanceUnit.KM) },
                            )
                            SelectablePill(
                                label = "Miles (mi)",
                                selected = distanceUnit == DistanceUnit.MILES,
                                onClick = { viewModel.setDistanceUnit(DistanceUnit.MILES) },
                            )
                        }
                    }

                    SettingsRowItem(
                        title = stringResource(R.string.settings_open_tools),
                        value = stringResource(R.string.settings_open_tools_sub),
                        onClick = onOpenTools,
                    )
                }
            }

            SectionHeader(title = stringResource(R.string.settings_section_audio))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_audio_quality),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textMuted,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AudioQuality.entries.forEach { quality ->
                                SelectablePill(
                                    label = quality.label,
                                    selected = prefs.audioQuality == quality,
                                    onClick = { viewModel.setAudioQuality(quality) },
                                )
                            }
                        }
                    }
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_kahf_reminder),
                        subtitle = stringResource(R.string.settings_kahf_reminder_sub),
                        checked = prefs.surahKahfReminderEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                ensureNotificationPermissionThen {
                                    viewModel.setSurahKahfReminderEnabled(true)
                                }
                            } else {
                                viewModel.setSurahKahfReminderEnabled(false)
                            }
                        },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_my_downloads),
                        value = stringResource(R.string.settings_my_downloads_sub),
                        onClick = onOpenDownloads,
                    )
                }
            }

            SectionHeader(title = stringResource(R.string.settings_section_location))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsSwitchRow(
                        title = stringResource(R.string.settings_use_gps),
                        subtitle = stringResource(R.string.settings_use_gps_sub),
                        checked = prefs.useDeviceLocation,
                        onCheckedChange = viewModel::setUseDeviceLocation,
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_manual_city),
                        value = selectedCity.displayLabel,
                        onClick = { activeSheet = SettingsSheet.CITY },
                    )
                }
            }

            SectionHeader(title = stringResource(R.string.settings_section_about))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    SettingsRowItem(
                        title = stringResource(R.string.settings_share_app),
                        value = stringResource(R.string.settings_share_app_sub),
                        onClick = shareHidaya,
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_report_bug),
                        value = "Open issue tracker on GitHub",
                        onClick = { openUrl("https://github.com/rahilanw4r/islamic/issues/new?labels=bug") },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_request_feature),
                        value = "Share an idea on GitHub",
                        onClick = { openUrl("https://github.com/rahilanw4r/islamic/issues/new?labels=enhancement") },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_privacy_policy),
                        value = "Zero tracking, on-device calculation",
                        onClick = { activeSheet = SettingsSheet.PRIVACY_POLICY },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_terms),
                        value = "Verified Quran, Hadith, and Adhan sources",
                        onClick = { activeSheet = SettingsSheet.TERMS },
                    )
                    SettingsRowItem(
                        title = stringResource(R.string.settings_reset_defaults),
                        value = stringResource(R.string.settings_reset_defaults_sub),
                        onClick = { showResetConfirm = true },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_version),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = BuildConfig.VERSION_NAME,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    activeSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            when (sheet) {
                SettingsSheet.PRAYER_METHOD -> OptionsSheetContent(
                    title = "Calculation method",
                    options = PrayerCalculationMethod.entries.map {
                        PickerOption(it.label, prefs.prayerMethod == it) {
                            viewModel.setPrayerMethod(it)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.ASR_MADHAB -> OptionsSheetContent(
                    title = "Asr juristic school",
                    options = AsrMadhab.entries.map {
                        PickerOption(it.label, prefs.asrMadhab == it) {
                            viewModel.setAsrMadhab(it)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.HIGH_LATITUDE -> OptionsSheetContent(
                    title = "High-latitude rule",
                    options = HighLatitudePreference.entries.map {
                        PickerOption(it.label, prefs.highLatitudePreference == it) {
                            viewModel.setHighLatitudePreference(it)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.CITY -> OptionsSheetContent(
                    title = "Select manual city",
                    options = PresetCities.ALL.map { city ->
                        PickerOption(
                            city.displayLabel,
                            !prefs.useDeviceLocation && prefs.manualCityId == city.id,
                        ) {
                            viewModel.setManualCityId(city.id)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.MANUAL_ADJUSTMENTS -> ManualAdjustmentsSheetContent(
                    adjustments = prefs.prayerAdjustments,
                    onUpdate = viewModel::setPrayerAdjustments,
                )
                SettingsSheet.PRIVACY_POLICY -> InfoSheetContent(
                    title = stringResource(R.string.settings_privacy_policy),
                    paragraphs = listOf(
                        "Hidaya collects no analytics, telemetry, crash beacons, or advertising identifiers.",
                        "Your approximate city coordinates are processed strictly on-device to calculate prayer times, Qibla bearing, and magnetic declination.",
                        "Quran text, translations, bookmarks, reading progress, downloaded audio, and Hadith collections are stored locally on your device.",
                    ),
                )
                SettingsSheet.TERMS -> InfoSheetContent(
                    title = "Terms & verified sources",
                    paragraphs = listOf(
                        "Prayer times are computed on-device using the open-source Adhan library (batoulapps/adhan-kotlin).",
                        "Quran Uthmani text, Juz/page indexing, Tajweed markup, and translations are loaded from quran-json and Quran.com API v4.",
                        "Hadith collections and scholar gradings are loaded from the open hadith-api datasets (fawazahmed0).",
                        "Reciter portraits are bundled from Public Domain, GODL-India, and permissive Wikimedia Commons sources.",
                        "Adhkar and Asma-ul-Husna datasets are bundled from fitrahive/dua-dhikr and AlAdhan.",
                        "Typography uses Inter and Amiri Quran under the SIL Open Font License.",
                    ),
                )
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textMuted,
            title = { Text(stringResource(R.string.settings_reset_defaults)) },
            text = { Text(stringResource(R.string.settings_reset_defaults_sub)) },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.resetAllSettings()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryGreen,
                        contentColor = colors.background,
                    ),
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
        )
    }
}

private data class PickerOption(
    val label: String,
    val selected: Boolean,
    val onSelect: () -> Unit,
)

@Composable
private fun OptionsSheetContent(
    title: String,
    options: List<PickerOption>,
) {
    val colors = IslamicThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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

@Composable
private fun ManualAdjustmentsSheetContent(
    adjustments: PrayerManualAdjustments,
    onUpdate: (PrayerManualAdjustments) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Manual adjustments (min)",
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            TextButton(onClick = { onUpdate(PrayerManualAdjustments()) }) {
                Text(text = "Reset", color = colors.goldAccent)
            }
        }

        AdjustmentStepperRow("Fajr", adjustments.fajrMinutes) {
            onUpdate(adjustments.copy(fajrMinutes = it))
        }
        AdjustmentStepperRow("Sunrise", adjustments.sunriseMinutes) {
            onUpdate(adjustments.copy(sunriseMinutes = it))
        }
        AdjustmentStepperRow("Dhuhr", adjustments.dhuhrMinutes) {
            onUpdate(adjustments.copy(dhuhrMinutes = it))
        }
        AdjustmentStepperRow("Asr", adjustments.asrMinutes) {
            onUpdate(adjustments.copy(asrMinutes = it))
        }
        AdjustmentStepperRow("Maghrib", adjustments.maghribMinutes) {
            onUpdate(adjustments.copy(maghribMinutes = it))
        }
        AdjustmentStepperRow("Isha", adjustments.ishaMinutes) {
            onUpdate(adjustments.copy(ishaMinutes = it))
        }
    }
}

@Composable
private fun AdjustmentStepperRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onChange((value - 1).coerceIn(-30, 30)) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("-", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
            }
            Text(
                text = if (value > 0) "+$value m" else "$value m",
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (value != 0) colors.goldAccent else colors.textMuted,
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onChange((value + 1).coerceIn(-30, 30)) },
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("+", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
            }
        }
    }
}

@Composable
private fun InfoSheetContent(
    title: String,
    paragraphs: List<String>,
) {
    val colors = IslamicThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        paragraphs.forEach { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
    }
}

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
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.goldAccent else colors.textPrimary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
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
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.background,
                checkedTrackColor = colors.primaryGreen,
            ),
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
