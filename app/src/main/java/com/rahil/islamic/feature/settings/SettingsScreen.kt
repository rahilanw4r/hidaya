package com.rahil.islamic.feature.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rahil.islamic.BuildConfig
import com.rahil.islamic.R
import com.rahil.islamic.core.designsystem.components.IslamicGeometricMotif
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.RubElHizbBadge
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
import com.rahil.islamic.domain.model.MonetizationState
import com.rahil.islamic.feature.pro.findActivity

private const val SUPPORT_EMAIL = "bootsreencircle@gmail.com"

private enum class SettingsSheet {
    APPEARANCE,
    LANGUAGE,
    PRAYER_METHOD,
    ASR_MADHAB,
    HIGH_LATITUDE,
    MANUAL_ADJUSTMENTS,
    ADHAN_MODE,
    AUDIO_QUALITY,
    QURAN_DEFAULTS,
    QIBLA_UNIT,
    LOCATION_CITY,
    TERMS,
    ABOUT_APP,
}

/**
 * Clean, distraction-free Settings screen with circular leading icons, compact selector values,
 * direct support email submission, and navigation to the full Privacy Policy screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenDownloads: () -> Unit,
    onOpenTools: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
    onOpenQuranReminders: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val distanceUnit by viewModel.distanceUnit.collectAsStateWithLifecycle()
    val monetizationState by viewModel.monetizationState.collectAsStateWithLifecycle()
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

    val shareHidaya: () -> Unit = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Hidaya — Calm, offline-first Quran, Qibla, Prayer Times, Hadith, and Adhkar app: https://t.me/HidayaApp",
            )
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.settings_share_app)))
    }

    val openTelegramChannel: () -> Unit = {
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/HidayaApp"))
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            android.widget.Toast.makeText(
                context,
                "Open https://t.me/HidayaApp to join our channel",
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }

    val sendBugReportEmail: () -> Unit = {
        val body = buildString {
            appendLine("Please describe the issue:")
            appendLine()
            appendLine("---")
            appendLine("App Version: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android API: ${Build.VERSION.SDK_INT}")
            appendLine("Language: ${prefs.appLanguage.label}")
        }
        launchEmailIntent(
            context = context,
            subject = "[Hidaya Bug Report] v${BuildConfig.VERSION_NAME}",
            body = body,
        )
    }

    val sendFeatureRequestEmail: () -> Unit = {
        val body = buildString {
            appendLine("Feature idea:")
            appendLine()
            appendLine("How this helps your daily worship:")
            appendLine()
        }
        launchEmailIntent(
            context = context,
            subject = "[Hidaya Feature Request] v${BuildConfig.VERSION_NAME}",
            body = body,
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_settings),
            navigationIcon = if (onBack != null) IslamicIcons.ArrowLeft else null,
            navigationContentDescription = if (onBack != null) "Navigate back" else null,
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            HidayaHeroBannerCard(
                monetizationState = monetizationState,
                onOpenProUpgrade = onOpenProUpgrade,
            )

            Spacer(modifier = Modifier.height(8.dp))

            SettingsRowWithIcon(
                icon = IslamicIcons.Moon,
                title = stringResource(R.string.settings_theme_mode),
                trailingValue = prefs.themeMode.label,
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.APPEARANCE },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Globe,
                title = stringResource(R.string.settings_app_language),
                trailingValue = prefs.appLanguage.label,
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.LANGUAGE },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.MapPin,
                title = stringResource(R.string.settings_section_location),
                trailingValue = if (prefs.useDeviceLocation) "GPS" else selectedCity.name,
                onClick = { activeSheet = SettingsSheet.LOCATION_CITY },
            )
            SettingsToggleRowWithIcon(
                icon = IslamicIcons.FileText,
                title = "Easy Reading Mode (Elder-Friendly)",
                subtitle = "Larger text and clear button labels",
                checked = prefs.elderFriendlyMode,
                onCheckedChange = viewModel::setElderFriendlyMode,
            )

            SettingsGroupLabel(title = stringResource(R.string.settings_section_audio))
            SettingsRowWithIcon(
                icon = IslamicIcons.Reciters,
                title = stringResource(R.string.settings_audio_quality),
                trailingValue = if (prefs.audioQuality == AudioQuality.HIGH) "High" else "Standard",
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.AUDIO_QUALITY },
            )
            SettingsToggleRowWithIcon(
                icon = IslamicIcons.Bell,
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
            SettingsRowWithIcon(
                icon = IslamicIcons.Bell,
                title = "Qur'anic Reminders",
                trailingValue = "Daily Ayah",
                onClick = onOpenQuranReminders,
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Download,
                title = stringResource(R.string.settings_my_downloads),
                onClick = onOpenDownloads,
            )

            SettingsGroupLabel(title = stringResource(R.string.settings_section_prayer))
            SettingsRowWithIcon(
                icon = IslamicIcons.Compass,
                title = stringResource(R.string.settings_calc_method),
                trailingValue = prefs.prayerMethod.label,
                onClick = { activeSheet = SettingsSheet.PRAYER_METHOD },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Sliders,
                title = stringResource(R.string.settings_asr_school),
                trailingValue = prefs.asrMadhab.label,
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.ASR_MADHAB },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Calendar,
                title = stringResource(R.string.settings_manual_adj),
                trailingValue = if (prefs.prayerAdjustments.hasAnyOffset) "Custom" else "0 min",
                onClick = { activeSheet = SettingsSheet.MANUAL_ADJUSTMENTS },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Sun,
                title = stringResource(R.string.settings_high_lat),
                trailingValue = prefs.highLatitudePreference.label,
                onClick = { activeSheet = SettingsSheet.HIGH_LATITUDE },
            )
            SettingsToggleRowWithIcon(
                icon = IslamicIcons.Bell,
                title = stringResource(R.string.settings_prayer_notif),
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
            SettingsRowWithIcon(
                icon = IslamicIcons.BellOff,
                title = stringResource(R.string.settings_adhan_mode),
                trailingValue = prefs.adhanAlertMode.label,
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.ADHAN_MODE },
            )
            SettingsToggleRowWithIcon(
                icon = IslamicIcons.Calendar,
                title = stringResource(R.string.settings_clock_24h),
                checked = prefs.use24HourClock,
                onCheckedChange = viewModel::setUse24HourClock,
            )

            SettingsGroupLabel(title = stringResource(R.string.settings_section_reading))
            SettingsRowWithIcon(
                icon = IslamicIcons.Quran,
                title = stringResource(R.string.settings_quran_font),
                trailingValue = "${prefs.quranArabicFontSizeSp} sp",
                onClick = { activeSheet = SettingsSheet.QURAN_DEFAULTS },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Compass,
                title = stringResource(R.string.settings_qibla_unit),
                trailingValue = if (distanceUnit == DistanceUnit.KM) "km" else "miles",
                isSelector = true,
                onClick = { activeSheet = SettingsSheet.QIBLA_UNIT },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Grid,
                title = stringResource(R.string.tools_title),
                trailingValue = "Adhkar, Zakat, Calendar",
                onClick = onOpenTools,
            )

            SettingsGroupLabel(title = "Feedback & Support")
            SettingsRowWithIcon(
                icon = IslamicIcons.Send,
                title = "Join Telegram Channel",
                trailingValue = "t.me/HidayaApp",
                onClick = openTelegramChannel,
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Share,
                title = stringResource(R.string.settings_share_app),
                onClick = shareHidaya,
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Bug,
                title = stringResource(R.string.settings_report_bug),
                onClick = sendBugReportEmail,
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Lightbulb,
                title = stringResource(R.string.settings_request_feature),
                onClick = sendFeatureRequestEmail,
            )

            SettingsGroupLabel(title = "About")
            SettingsRowWithIcon(
                icon = IslamicIcons.Star,
                title = "Hidaya Pro & Ad-Free Pass",
                trailingValue = when {
                    monetizationState.isPro -> "Pro Active"
                    monetizationState.isRewardedPassActive -> "24h Pass"
                    else -> "₹29/mo"
                },
                onClick = onOpenProUpgrade,
            )
            if (monetizationState.privacyOptionsRequired) {
                SettingsRowWithIcon(
                    icon = IslamicIcons.Sliders,
                    title = "Privacy & Ad Consent",
                    onClick = {
                        context.findActivity()?.let(viewModel::openPrivacyOptions)
                    },
                )
            }
            SettingsRowWithIcon(
                icon = IslamicIcons.ShieldCheck,
                title = stringResource(R.string.settings_privacy_policy),
                onClick = onOpenPrivacyPolicy,
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.FileText,
                title = stringResource(R.string.settings_terms),
                onClick = { activeSheet = SettingsSheet.TERMS },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.Info,
                title = "About ${stringResource(R.string.app_name)}",
                onClick = { activeSheet = SettingsSheet.ABOUT_APP },
            )
            SettingsRowWithIcon(
                icon = IslamicIcons.RotateCcw,
                title = stringResource(R.string.settings_reset_defaults),
                onClick = { showResetConfirm = true },
            )

            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp),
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
                    text = "${stringResource(R.string.settings_version)} ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    activeSheet?.let { sheet ->
        ModalBottomSheet(
            onDismissRequest = { activeSheet = null },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            when (sheet) {
                SettingsSheet.APPEARANCE -> OptionsSheetContent(
                    title = stringResource(R.string.settings_theme_mode),
                    options = ThemeMode.entries.map { mode ->
                        PickerOption(mode.label, prefs.themeMode == mode) {
                            viewModel.setThemeMode(mode)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.LANGUAGE -> OptionsSheetContent(
                    title = stringResource(R.string.settings_app_language),
                    options = AppLanguage.entries.map { lang ->
                        PickerOption(lang.label, prefs.appLanguage == lang) {
                            viewModel.setAppLanguage(lang)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.PRAYER_METHOD -> OptionsSheetContent(
                    title = stringResource(R.string.settings_calc_method),
                    options = PrayerCalculationMethod.entries.map { method ->
                        PickerOption(method.label, prefs.prayerMethod == method) {
                            viewModel.setPrayerMethod(method)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.ASR_MADHAB -> OptionsSheetContent(
                    title = stringResource(R.string.settings_asr_school),
                    options = AsrMadhab.entries.map { madhab ->
                        PickerOption(madhab.label, prefs.asrMadhab == madhab) {
                            viewModel.setAsrMadhab(madhab)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.HIGH_LATITUDE -> OptionsSheetContent(
                    title = stringResource(R.string.settings_high_lat),
                    options = HighLatitudePreference.entries.map { rule ->
                        PickerOption(rule.label, prefs.highLatitudePreference == rule) {
                            viewModel.setHighLatitudePreference(rule)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.ADHAN_MODE -> OptionsSheetContent(
                    title = stringResource(R.string.settings_adhan_mode),
                    options = AdhanAlertMode.entries.map { mode ->
                        PickerOption(mode.label, prefs.adhanAlertMode == mode) {
                            viewModel.setAdhanAlertMode(mode)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.AUDIO_QUALITY -> OptionsSheetContent(
                    title = stringResource(R.string.settings_audio_quality),
                    options = AudioQuality.entries.map { quality ->
                        PickerOption(quality.label, prefs.audioQuality == quality) {
                            viewModel.setAudioQuality(quality)
                            activeSheet = null
                        }
                    },
                )
                SettingsSheet.QIBLA_UNIT -> OptionsSheetContent(
                    title = stringResource(R.string.settings_qibla_unit),
                    options = listOf(
                        PickerOption("Kilometres (km)", distanceUnit == DistanceUnit.KM) {
                            viewModel.setDistanceUnit(DistanceUnit.KM)
                            activeSheet = null
                        },
                        PickerOption("Miles (mi)", distanceUnit == DistanceUnit.MILES) {
                            viewModel.setDistanceUnit(DistanceUnit.MILES)
                            activeSheet = null
                        },
                    ),
                )
                SettingsSheet.QURAN_DEFAULTS -> QuranDefaultsSheetContent(
                    fontSizeSp = prefs.quranArabicFontSizeSp,
                    showTranslation = prefs.showQuranTranslationByDefault,
                    onFontSizeChange = viewModel::setQuranArabicFontSizeSp,
                    onToggleTranslation = viewModel::setShowQuranTranslationByDefault,
                )
                SettingsSheet.LOCATION_CITY -> LocationCitySheetContent(
                    useDeviceLocation = prefs.useDeviceLocation,
                    selectedCityId = prefs.manualCityId,
                    onToggleDeviceLocation = viewModel::setUseDeviceLocation,
                    onSelectCity = { cityId ->
                        viewModel.setManualCityId(cityId)
                        activeSheet = null
                    },
                )
                SettingsSheet.MANUAL_ADJUSTMENTS -> ManualAdjustmentsSheetContent(
                    adjustments = prefs.prayerAdjustments,
                    onUpdate = viewModel::setPrayerAdjustments,
                )
                SettingsSheet.TERMS -> InfoSheetContent(
                    title = stringResource(R.string.settings_terms),
                    paragraphs = listOf(
                        "Prayer times are computed on-device using standard astronomical calculations.",
                        "Quran Uthmani text, Juz and page indexing, Qira'at scripts, Tajweed markup, and translations are compiled from verified scholarly editions.",
                        "Hadith collections and classical grading annotations are presented from authentic Sunnah compilations.",
                        "Adhkar, Hisnul Muslim, Sukoon supplications, and the 99 Names of Allah are curated from verified Sunnah works.",
                        "Typography uses Inter and Amiri Quran under open font licensing.",
                    ),
                )
                SettingsSheet.ABOUT_APP -> InfoSheetContent(
                    title = "About ${stringResource(R.string.app_name)}",
                    paragraphs = listOf(
                        "Hidaya is an independent, offline-first Islamic worship companion. Core prayer times, Qibla, Quran reading, and Adhkar stay ad-free, supported optionally by rewarded download passes and Hidaya Pro.",
                        "Updates & announcements channel: https://t.me/HidayaApp",
                        "Support, bug reports & feature requests: $SUPPORT_EMAIL",
                        "Version ${BuildConfig.VERSION_NAME} • Package ${BuildConfig.APPLICATION_ID}",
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

@Composable
private fun HidayaHeroBannerCard(
    monetizationState: MonetizationState,
    onOpenProUpgrade: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val bannerBg = if (colors.isDark) colors.deepGreen.copy(alpha = 0.55f) else colors.deepGreen

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = bannerBg,
        border = BorderStroke(1.dp, Color(0xFFE0B861).copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onOpenProUpgrade),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier.matchParentSize(),
                accentColor = Color(0xFFE0B861),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFF0F1411).copy(alpha = 0.45f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        RubElHizbBadge(label = "", size = 30.dp)
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (monetizationState.isPro) {
                                "${stringResource(R.string.app_name)} Pro Active"
                            } else {
                                "${stringResource(R.string.app_name)} Pro"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = Color(0xFFF2F5F3),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = when {
                                monetizationState.isPro -> "${monetizationState.activePlanId?.title ?: "Pro"} • Ad-free"
                                monetizationState.isRewardedPassActive -> "24h Ad-Free Pass Active"
                                else -> "₹29/mo • ₹199/yr • ₹299 Lifetime"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE0B861),
                            maxLines = 1,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFFF2F5F3),
                ) {
                    Text(
                        text = if (monetizationState.isPro) "ACTIVE" else "UPGRADE",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFF0F1411),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupLabel(title: String) {
    val colors = IslamicThemeTokens.colors
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = colors.textMuted,
        modifier = Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun SettingsRowWithIcon(
    icon: ImageVector,
    title: String,
    trailingValue: String? = null,
    isSelector: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(colors.surfaceHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!trailingValue.isNullOrBlank()) {
                Text(
                    text = trailingValue,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = if (isSelector) IslamicIcons.UnfoldMore else IslamicIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRowWithIcon(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .padding(horizontal = 4.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .background(colors.surfaceHigh, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.textPrimary,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        HorizontalDivider(color = colors.outline)
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(options) { option ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (option.selected) {
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.5f else 0.12f)
                    } else {
                        colors.surfaceHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (option.selected) colors.primaryGreen else colors.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = option.onSelect),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        if (option.selected) {
                            Icon(
                                imageVector = IslamicIcons.CheckCircle,
                                contentDescription = "Selected",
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
private fun QuranDefaultsSheetContent(
    fontSizeSp: Int,
    showTranslation: Boolean,
    onFontSizeChange: (Int) -> Unit,
    onToggleTranslation: (Boolean) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(R.string.settings_section_reading),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        AdjustmentStepperRow(
            label = stringResource(R.string.settings_quran_font),
            valueText = "$fontSizeSp sp",
            onDecrease = { onFontSizeChange((fontSizeSp - 2).coerceIn(20, 42)) },
            onIncrease = { onFontSizeChange((fontSizeSp + 2).coerceIn(20, 42)) },
        )
        HorizontalDivider(color = colors.outline)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_show_translation),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.settings_show_translation_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            Switch(
                checked = showTranslation,
                onCheckedChange = onToggleTranslation,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.background,
                    checkedTrackColor = colors.primaryGreen,
                ),
            )
        }
    }
}

@Composable
private fun LocationCitySheetContent(
    useDeviceLocation: Boolean,
    selectedCityId: String,
    onToggleDeviceLocation: (Boolean) -> Unit,
    onSelectCity: (String) -> Unit,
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
            text = stringResource(R.string.settings_section_location),
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_use_gps),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.settings_use_gps_sub),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
            Switch(
                checked = useDeviceLocation,
                onCheckedChange = onToggleDeviceLocation,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = colors.background,
                    checkedTrackColor = colors.primaryGreen,
                ),
            )
        }
        HorizontalDivider(color = colors.outline)
        LazyColumn(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(PresetCities.ALL, key = { it.id }) { city ->
                val selected = !useDeviceLocation && selectedCityId == city.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.5f else 0.12f)
                    } else {
                        colors.surfaceHigh
                    },
                    border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onSelectCity(city.id) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = city.displayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.textPrimary,
                        )
                        if (selected) {
                            Icon(
                                imageVector = IslamicIcons.CheckCircle,
                                contentDescription = "Selected",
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

        MinuteStepperRow("Fajr", adjustments.fajrMinutes) {
            onUpdate(adjustments.copy(fajrMinutes = it))
        }
        MinuteStepperRow("Sunrise", adjustments.sunriseMinutes) {
            onUpdate(adjustments.copy(sunriseMinutes = it))
        }
        MinuteStepperRow("Dhuhr", adjustments.dhuhrMinutes) {
            onUpdate(adjustments.copy(dhuhrMinutes = it))
        }
        MinuteStepperRow("Asr", adjustments.asrMinutes) {
            onUpdate(adjustments.copy(asrMinutes = it))
        }
        MinuteStepperRow("Maghrib", adjustments.maghribMinutes) {
            onUpdate(adjustments.copy(maghribMinutes = it))
        }
        MinuteStepperRow("Isha", adjustments.ishaMinutes) {
            onUpdate(adjustments.copy(ishaMinutes = it))
        }
    }
}

@Composable
private fun MinuteStepperRow(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
) {
    AdjustmentStepperRow(
        label = label,
        valueText = if (value > 0) "+$value m" else "$value m",
        highlight = value != 0,
        onDecrease = { onChange((value - 1).coerceIn(-30, 30)) },
        onIncrease = { onChange((value + 1).coerceIn(-30, 30)) },
    )
}

@Composable
private fun AdjustmentStepperRow(
    label: String,
    valueText: String,
    highlight: Boolean = true,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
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
            modifier = Modifier.weight(1f),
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
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDecrease),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text("-", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                }
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                color = if (highlight) colors.goldAccent else colors.textMuted,
            )
            Surface(
                shape = CircleShape,
                color = colors.surfaceHigh,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onIncrease),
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

private fun launchEmailIntent(
    context: Context,
    subject: String,
    body: String,
) {
    val mailtoUri = Uri.parse(
        "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
    )
    val intent = Intent(Intent.ACTION_SENDTO, mailtoUri)
    if (intent.resolveActivity(context.packageManager) != null) {
        context.startActivity(intent)
        return
    }
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    cm.setPrimaryClip(ClipData.newPlainText("Support Email", SUPPORT_EMAIL))
    Toast.makeText(
        context,
        "No email app found — copied $SUPPORT_EMAIL to clipboard",
        Toast.LENGTH_LONG,
    ).show()
}
