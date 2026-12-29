package com.bootscreen.hidaya.feature.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.BuildConfig
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.LocationPickerSheetContent
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.core.update.InAppUpdateDialog
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.core.theme.shortLabelRes
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationResolver
import com.bootscreen.hidaya.domain.model.AdhanAlertMode
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.AudioQuality
import com.bootscreen.hidaya.domain.model.DistanceUnit
import com.bootscreen.hidaya.domain.model.HighLatitudePreference
import com.bootscreen.hidaya.domain.model.PrayerCalculationMethod
import com.bootscreen.hidaya.domain.model.PrayerManualAdjustments
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.PresetCities
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.domain.model.MonetizationState
import com.bootscreen.hidaya.feature.pro.findActivity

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
    var showUpdateDialog by remember { mutableStateOf(false) }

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
        PresetCities.findById(prefs.manualCityId)
    }
    val locationSummaryValue = remember(prefs, selectedCity) {
        val customLat = prefs.customLatitude
        val customLon = prefs.customLongitude
        when {
            prefs.useDeviceLocation -> "GPS"
            prefs.useCustomCoordinates && customLat != null && customLon != null ->
                prefs.customLocationLabel?.takeIf { it.isNotBlank() }
                    ?: LocationResolver.formatCoordinates(customLat, customLon)
            else -> selectedCity.name
        }
    }

    val shareHidaya: () -> Unit = {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(
                Intent.EXTRA_TEXT,
                "Hidaya — Your companion for Salah, Quran, Duas and daily Islamic reminders.\n\nDownload Hidaya:\nhttps://play.google.com/store/apps/details?id=com.bootscreen.hidaya",
            )
        }
        context.startActivity(Intent.createChooser(sendIntent, context.getString(R.string.settings_share_app)))
    }

    val openExternalUrl: (String, String) -> Unit = { url, fallbackMessage ->
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url))
        runCatching {
            context.startActivity(intent)
        }.onFailure {
            android.widget.Toast.makeText(
                context,
                fallbackMessage,
                android.widget.Toast.LENGTH_LONG,
            ).show()
        }
    }

    val openTelegramChannel: () -> Unit = {
        openExternalUrl(
            "https://t.me/BootScreenLabs",
            "Open https://t.me/BootScreenLabs to join our channel",
        )
    }

    val openBuyMeACoffee: () -> Unit = {
        openExternalUrl(
            "https://buymeacoffee.com/RahilAnwar",
            "Support development at https://buymeacoffee.com/RahilAnwar",
        )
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            var showAdvancedPrayer by remember { mutableStateOf(false) }
            var cacheBytes by remember { mutableLongStateOf(viewModel.measureTemporaryCacheBytes()) }
            val cacheLabel = remember(cacheBytes) {
                val mb = cacheBytes / (1024.0 * 1024.0)
                if (mb < 0.1) "< 0.1 MB" else String.format(java.util.Locale.US, "%.1f MB", mb)
            }

            HidayaHeroBannerCard(
                monetizationState = monetizationState,
                onOpenProUpgrade = onOpenProUpgrade,
            )

            // 1. APPEARANCE
            SettingsGroupLabel(title = "Appearance")
            SettingsSectionCard {
                ThemeModeSegmentedRow(
                    selectedMode = prefs.themeMode,
                    onSelectMode = viewModel::setThemeMode,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Globe,
                    title = stringResource(R.string.settings_app_language),
                    subtitle = "App interface, notifications & widgets",
                    trailingValue = prefs.appLanguage.label,
                    isSelector = true,
                    onClick = { activeSheet = SettingsSheet.LANGUAGE },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsToggleRowWithIcon(
                    icon = IslamicIcons.FileText,
                    title = stringResource(R.string.settings_elder_mode),
                    subtitle = stringResource(R.string.settings_elder_mode_sub),
                    checked = prefs.elderFriendlyMode,
                    onCheckedChange = viewModel::setElderFriendlyMode,
                )
            }

            // 2. QUR'AN
            SettingsGroupLabel(title = stringResource(R.string.nav_quran))
            SettingsSectionCard {
                SettingsRowWithIcon(
                    icon = IslamicIcons.Quran,
                    title = stringResource(R.string.settings_quran_font),
                    subtitle = if (prefs.showQuranTranslationByDefault) {
                        "Arabic & translation shown in reader"
                    } else {
                        "Arabic only in reader by default"
                    },
                    trailingValue = when {
                        prefs.quranArabicFontSizeSp <= 26 -> "Small"
                        prefs.quranArabicFontSizeSp <= 30 -> "Medium"
                        prefs.quranArabicFontSizeSp <= 36 -> "Large"
                        else -> "Extra Large"
                    },
                    onClick = { activeSheet = SettingsSheet.QURAN_DEFAULTS },
                )
            }

            // 3. PRAYER
            SettingsGroupLabel(title = "Prayer")
            SettingsSectionCard {
                SettingsRowWithIcon(
                    icon = IslamicIcons.MapPin,
                    title = stringResource(R.string.settings_section_location),
                    subtitle = "Auto location or choose city",
                    trailingValue = locationSummaryValue,
                    onClick = { activeSheet = SettingsSheet.LOCATION_CITY },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Compass,
                    title = stringResource(R.string.settings_calc_method),
                    subtitle = "Regional dawn & night twilight angles",
                    trailingValue = prefs.prayerMethod.label,
                    onClick = { activeSheet = SettingsSheet.PRAYER_METHOD },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsToggleRowWithIcon(
                    icon = IslamicIcons.Clock,
                    title = stringResource(R.string.settings_clock_24h),
                    subtitle = "Show 14:30 instead of 2:30 PM",
                    checked = prefs.use24HourClock,
                    onCheckedChange = viewModel::setUse24HourClock,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Sliders,
                    title = "Advanced prayer options",
                    subtitle = if (showAdvancedPrayer) "Tap to collapse" else "Minute offsets, high-latitude & Qibla unit",
                    trailingValue = if (prefs.prayerAdjustments.hasAnyOffset) "Custom" else null,
                    isSelector = false,
                    onClick = { showAdvancedPrayer = !showAdvancedPrayer },
                )
                AnimatedVisibility(visible = showAdvancedPrayer) {
                    Column {
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                        SettingsRowWithIcon(
                            icon = IslamicIcons.Calendar,
                            title = stringResource(R.string.settings_manual_adj),
                            subtitle = "Shift individual prayer times by ±30 min",
                            trailingValue = if (prefs.prayerAdjustments.hasAnyOffset) "Custom" else "0 min",
                            onClick = { activeSheet = SettingsSheet.MANUAL_ADJUSTMENTS },
                        )
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                        SettingsRowWithIcon(
                            icon = IslamicIcons.Sun,
                            title = stringResource(R.string.settings_high_lat),
                            subtitle = "For northern/southern seasonal twilight",
                            trailingValue = prefs.highLatitudePreference.label,
                            onClick = { activeSheet = SettingsSheet.HIGH_LATITUDE },
                        )
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                        SettingsRowWithIcon(
                            icon = IslamicIcons.Compass,
                            title = stringResource(R.string.settings_qibla_unit),
                            subtitle = "Kilometres or miles to the Kaaba",
                            trailingValue = if (distanceUnit == DistanceUnit.KM) "km" else "miles",
                            isSelector = true,
                            onClick = { activeSheet = SettingsSheet.QIBLA_UNIT },
                        )
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                        SettingsRowWithIcon(
                            icon = IslamicIcons.Grid,
                            title = stringResource(R.string.tools_title),
                            subtitle = "Adhkar, Hisnul Muslim, Calendar & Zakat",
                            onClick = onOpenTools,
                        )
                        HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                        SettingsRowWithIcon(
                            icon = IslamicIcons.RotateCcw,
                            title = stringResource(R.string.settings_reset_defaults),
                            subtitle = "Restore original app preferences",
                            onClick = { showResetConfirm = true },
                        )
                    }
                }
            }

            // 4. NOTIFICATIONS
            SettingsGroupLabel(title = "Notifications")
            SettingsSectionCard {
                val alarmStatus = remember(prefs.prayerNotificationsEnabled, prefs.adhanAlertMode) {
                    viewModel.alarmPermissionStatus()
                }
                SettingsRowWithIcon(
                    icon = if (alarmStatus.notificationsGranted) IslamicIcons.CheckCircle else IslamicIcons.BellOff,
                    title = if (alarmStatus.notificationsGranted) {
                        "Notifications allowed"
                    } else {
                        "Notifications blocked"
                    },
                    subtitle = if (alarmStatus.exactAlarmsAllowed) {
                        "Exact alarm scheduling enabled"
                    } else {
                        "Approximate timing — tap to allow exact alarms"
                    },
                    onClick = {
                        if (!alarmStatus.notificationsGranted) {
                            com.bootscreen.hidaya.feature.home.PrayerAlarmScheduler.openNotificationSettings(context)
                        } else if (!alarmStatus.exactAlarmsAllowed) {
                            com.bootscreen.hidaya.feature.home.PrayerAlarmScheduler.openExactAlarmSettings(context)
                        }
                    },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsToggleRowWithIcon(
                    icon = IslamicIcons.Bell,
                    title = stringResource(R.string.settings_prayer_notif),
                    subtitle = "Notify you at each prayer time",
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
                if (prefs.prayerNotificationsEnabled) {
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.4f))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Individual prayer alerts",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textMuted,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            PrayerType.entries.filter { it.isFard }.forEach { prayer ->
                                val enabled = prayer in prefs.enabledPrayerReminders
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (enabled) {
                                        colors.primaryGreen.copy(alpha = 0.22f)
                                    } else {
                                        colors.surfaceHigh.copy(alpha = 0.45f)
                                    },
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (enabled) colors.primaryGreen else colors.outline.copy(alpha = 0.5f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            viewModel.setPrayerReminderEnabled(prayer, !enabled)
                                        },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                    ) {
                                        Text(
                                            text = prayer.displayName,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                                                fontSize = 10.5.sp,
                                                letterSpacing = (-0.25).sp,
                                            ),
                                            color = if (enabled) colors.goldAccent else colors.textMuted,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = if (prefs.adhanAlertMode == AdhanAlertMode.SILENT) IslamicIcons.BellOff else IslamicIcons.Bell,
                    title = stringResource(R.string.settings_adhan_mode),
                    subtitle = "Choose how prayer alerts notify you.",
                    trailingValue = when (prefs.adhanAlertMode) {
                        AdhanAlertMode.SOUND -> "Adhan"
                        AdhanAlertMode.ALARM -> "Alarm"
                        else -> stringResource(prefs.adhanAlertMode.labelRes())
                    },
                    isSelector = true,
                    onClick = { activeSheet = SettingsSheet.ADHAN_MODE },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Bell,
                    title = stringResource(R.string.quran_reminders_title),
                    subtitle = "Daily verse schedule & frequency",
                    onClick = onOpenQuranReminders,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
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
            }

            // 5. AUDIO
            SettingsGroupLabel(title = "Audio")
            SettingsSectionCard {
                SettingsRowWithIcon(
                    icon = IslamicIcons.Reciters,
                    title = stringResource(R.string.settings_audio_quality),
                    subtitle = "Choose audio clarity or save data",
                    trailingValue = stringResource(prefs.audioQuality.labelRes()),
                    isSelector = true,
                    onClick = { activeSheet = SettingsSheet.AUDIO_QUALITY },
                )
            }

            // 6. STORAGE
            SettingsGroupLabel(title = "Storage")
            SettingsSectionCard {
                SettingsRowWithIcon(
                    icon = IslamicIcons.Download,
                    title = stringResource(R.string.settings_my_downloads),
                    subtitle = "Manage offline Qur'an packs & audio",
                    onClick = onOpenDownloads,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Trash,
                    title = "Free up space",
                    subtitle = "Clear extra files without losing books or audio",
                    trailingValue = cacheLabel,
                    onClick = {
                        val freed = viewModel.clearTemporaryCache()
                        cacheBytes = viewModel.measureTemporaryCacheBytes()
                        val freedMb = String.format(java.util.Locale.US, "%.1f MB", freed / (1024.0 * 1024.0))
                        Toast.makeText(context, "Extra files cleared ($freedMb)", Toast.LENGTH_SHORT).show()
                    },
                )
            }

            // 7. ABOUT & SUPPORT
            SettingsGroupLabel(title = "About & Support")
            SettingsSectionCard {
                SettingsRowWithIcon(
                    icon = IslamicIcons.Info,
                    title = "About ${stringResource(R.string.app_name)}",
                    subtitle = "Telegram channel & support details",
                    trailingValue = "v${BuildConfig.VERSION_NAME}",
                    onClick = { activeSheet = SettingsSheet.ABOUT_APP },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.ShieldCheck,
                    title = stringResource(R.string.settings_privacy_policy),
                    onClick = onOpenPrivacyPolicy,
                )
                if (monetizationState.privacyOptionsRequired) {
                    HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                    SettingsRowWithIcon(
                        icon = IslamicIcons.Sliders,
                        title = "Privacy & Ad Consent",
                        onClick = {
                            context.findActivity()?.let(viewModel::openPrivacyOptions)
                        },
                    )
                }
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.FileText,
                    title = stringResource(R.string.settings_terms),
                    onClick = { activeSheet = SettingsSheet.TERMS },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Refresh,
                    title = "Check for updates",
                    subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = { showUpdateDialog = true },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Send,
                    title = "Join Telegram Channel",
                    trailingValue = "t.me/BootScreenLabs",
                    onClick = openTelegramChannel,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Coffee,
                    title = "Support Hidaya",
                    subtitle = "Optional contribution",
                    onClick = openBuyMeACoffee,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Share,
                    title = stringResource(R.string.settings_share_app),
                    onClick = shareHidaya,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Bug,
                    title = stringResource(R.string.settings_report_bug),
                    onClick = sendBugReportEmail,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                SettingsRowWithIcon(
                    icon = IslamicIcons.Lightbulb,
                    title = stringResource(R.string.settings_request_feature),
                    onClick = sendFeatureRequestEmail,
                )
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
                SettingsSheet.ADHAN_MODE -> {
                    var testAudioPlaying by remember { mutableStateOf(false) }
                    androidx.compose.runtime.DisposableEffect(Unit) {
                        onDispose {
                            com.bootscreen.hidaya.feature.home.PrayerReminderReceiver.stopTestPreview()
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OptionsSheetContent(
                            title = stringResource(R.string.settings_adhan_mode),
                            options = AdhanAlertMode.entries.map { mode ->
                                PickerOption(mode.label, prefs.adhanAlertMode == mode) {
                                    viewModel.setAdhanAlertMode(mode)
                                }
                            },
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (testAudioPlaying) {
                                    colors.goldAccent.copy(alpha = 0.18f)
                                } else {
                                    colors.surfaceHigh
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (testAudioPlaying) colors.goldAccent else colors.outline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (testAudioPlaying) {
                                            com.bootscreen.hidaya.feature.home.PrayerReminderReceiver.stopTestPreview()
                                            testAudioPlaying = false
                                        } else {
                                            ensureNotificationPermissionThen {
                                                val sent = com.bootscreen.hidaya.feature.home.PrayerReminderReceiver.showTestNotification(
                                                    context = context,
                                                    alertMode = prefs.adhanAlertMode,
                                                    onPlaybackComplete = { testAudioPlaying = false },
                                                )
                                                if (sent && (prefs.adhanAlertMode == AdhanAlertMode.SOUND || prefs.adhanAlertMode == AdhanAlertMode.ALARM)) {
                                                    testAudioPlaying = true
                                                }
                                                val message = if (sent) {
                                                    when (prefs.adhanAlertMode) {
                                                        AdhanAlertMode.SOUND -> "Playing Adhan preview"
                                                        AdhanAlertMode.ALARM -> "Playing Alarm preview"
                                                        AdhanAlertMode.VIBRATE -> "Test vibrate notification sent"
                                                        AdhanAlertMode.SILENT -> "Test silent notification sent"
                                                    }
                                                } else {
                                                    "Notification permission is blocked. Enable it in Settings."
                                                }
                                                android.widget.Toast.makeText(
                                                    context,
                                                    message,
                                                    android.widget.Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        }
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = if (testAudioPlaying) IslamicIcons.BellOff else IslamicIcons.Bell,
                                        contentDescription = null,
                                        tint = if (testAudioPlaying) colors.goldAccent else colors.selectedAccentText,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text(
                                        text = if (testAudioPlaying) "Stop" else "Test sound",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (testAudioPlaying) colors.goldAccent else colors.textPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.primaryGreen,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        com.bootscreen.hidaya.feature.home.PrayerReminderReceiver.stopTestPreview()
                                        testAudioPlaying = false
                                        activeSheet = null
                                    },
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                ) {
                                    Text(
                                        text = "Done",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = colors.onHeroPrimary,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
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
                SettingsSheet.LOCATION_CITY -> {
                    val hasLocPerm = viewModel.hasLocationPermission()
                    val locServicesOn = viewModel.isLocationServicesEnabled()
                    LocationPickerSheetContent(
                        useDeviceLocation = prefs.useDeviceLocation,
                        hasLocationPermission = hasLocPerm,
                        isLocationServicesEnabled = locServicesOn,
                        locationErrorReason = if (prefs.useDeviceLocation && !locServicesOn) {
                            LocationFailureReason.GPS_DISABLED
                        } else {
                            null
                        },
                        selectedCityId = prefs.manualCityId,
                        useCustomCoordinates = prefs.useCustomCoordinates,
                        customLatitude = prefs.customLatitude,
                        customLongitude = prefs.customLongitude,
                        customLocationLabel = prefs.customLocationLabel,
                        lastGpsLabel = prefs.lastGpsCityName,
                        onUseDeviceLocation = {
                            viewModel.setUseDeviceLocation(true)
                            activeSheet = null
                        },
                        onSelectCity = { cityId ->
                            viewModel.setManualCityId(cityId)
                            activeSheet = null
                        },
                        onSaveCustomCoordinates = { lat, lon, label ->
                            viewModel.saveCustomCoordinates(lat, lon, label)
                            activeSheet = null
                        },
                        onOpenLocationSettings = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        },
                        onOpenAppSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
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
                    headerIconRes = R.drawable.hidaya_logo_emblem,
                    paragraphs = listOf(
                        stringResource(R.string.app_name),
                        "Developed by Rahil Anwar",
                        "BootScreen Labs",
                        "Version ${BuildConfig.VERSION_NAME}",
                    ),
                )
            }
        }
    }

    if (showUpdateDialog) {
        InAppUpdateDialog(onDismiss = { showUpdateDialog = false })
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
                    Image(
                        painter = painterResource(id = R.drawable.hidaya_logo_emblem),
                        contentDescription = stringResource(R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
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
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        color = colors.goldAccent,
        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 2.dp),
    )
}

@Composable
private fun SettingsSectionCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            content = content,
        )
    }
}

@Composable
private fun ThemeModeSegmentedRow(
    selectedMode: ThemeMode,
    onSelectMode: (ThemeMode) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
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
                    imageVector = if (colors.isDark) IslamicIcons.Moon else IslamicIcons.Sun,
                    contentDescription = null,
                    tint = colors.textPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column {
                Text(
                    text = stringResource(R.string.settings_theme_mode),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM).forEach { mode ->
                val selected = selectedMode == mode
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                        colors.deepGreen.copy(alpha = if (colors.isDark) 0.55f else 0.14f)
                    } else {
                        colors.surfaceHigh
                    },
                    border = BorderStroke(
                        1.dp,
                        if (selected) colors.primaryGreen else colors.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Tab) { onSelectMode(mode) },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(mode.labelRes()),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                                if (colors.isDark) colors.goldAccent else colors.primaryGreen
                            } else {
                                colors.textPrimary
                            },
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRowWithIcon(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailingValue: String? = null,
    isSelector: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val hasValue = !trailingValue.isNullOrBlank()
    val isLongValue = hasValue && trailingValue!!.length > 14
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (isLongValue) {
                Text(
                    text = trailingValue!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.goldAccent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            } else if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (hasValue && !isLongValue) {
                Text(
                    text = trailingValue!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    softWrap = false,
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
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 2,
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
            items(options, key = { it.label }) { option ->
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
    @androidx.annotation.DrawableRes headerIconRes: Int? = null,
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
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (headerIconRes != null) {
                Image(
                    painter = painterResource(id = headerIconRes),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(11.dp)),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
        }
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
