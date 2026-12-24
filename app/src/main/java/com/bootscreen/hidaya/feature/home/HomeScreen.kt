package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.LocationPickerSheetContent
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.components.liquidGlassBorderBrush
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.core.theme.labelRes
import com.bootscreen.hidaya.core.theme.shortLabelRes
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.LocationSource
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.PrayerTimeEntry
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.feature.pro.findActivity
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.delay

/**
 * Home tab screen showing Hijri + Gregorian date, live next-prayer countdown,
 * daily prayer timetable, and quick actions.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToQibla: () -> Unit,
    onOpenTasbih: () -> Unit,
    onOpenAdhkar: () -> Unit,
    onOpenSukoon: () -> Unit,
    onOpenNearbyMosques: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenQuranReader: (surahId: Int, ayahNumber: Int?) -> Unit,
    onOpenQuranReminders: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    var showCitySheet by remember { mutableStateOf(false) }
    var showNotificationRationale by remember { mutableStateOf(false) }
    var showLocationRationale by remember { mutableStateOf(false) }
    var hasDeniedLocationInSession by remember { mutableStateOf(false) }

    val activity = context.findActivity()
    val openAppSettings: () -> Unit = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        runCatching { context.startActivity(intent) }
    }
    val openLocationSettings: () -> Unit = {
        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResumeLifecycle()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasDeniedLocationInSession = !granted
        viewModel.onLocationPermissionResult(granted)
    }

    val launchLocationPermissionOrSettings: () -> Unit = {
        val permanentlyDenied = hasDeniedLocationInSession &&
            activity != null &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) &&
            !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.ACCESS_FINE_LOCATION,
            )
        if (permanentlyDenied) {
            openAppSettings()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    LaunchedEffect(uiState.shouldPromptLocationOnLaunch) {
        if (uiState.shouldPromptLocationOnLaunch) {
            delay(1_850L)
            viewModel.markLocationPromptedOnLaunch()
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setNotificationsEnabled(true)
        }
    }

    val onToggleReminders = {
        if (uiState.notificationsEnabled) {
            viewModel.setNotificationsEnabled(false)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.setNotificationsEnabled(true)
            } else {
                showNotificationRationale = true
            }
        } else {
            viewModel.setNotificationsEnabled(true)
        }
    }

    val activeLocale = Locale.getDefault()
    val schedule = uiState.schedule
    val timeFormatter = remember(uiState.zoneId, uiState.use24HourClock, activeLocale) {
        val pattern = if (uiState.use24HourClock) "HH:mm" else "h:mm a"
        DateTimeFormatter.ofPattern(pattern, activeLocale).withZone(uiState.zoneId)
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.greeting_salam),
            subtitle = schedule?.let { "${it.hijriDateLabel}  •  ${it.gregorianDateLabel}" }
                ?: stringResource(R.string.home_daily_timetable),
            actionIcon = if (colors.isDark) IslamicIcons.Sun else IslamicIcons.Moon,
            actionContentDescription = if (colors.isDark) {
                stringResource(R.string.cd_theme_light)
            } else {
                stringResource(R.string.cd_theme_dark)
            },
            onActionClick = { viewModel.toggleDarkTheme(colors.isDark) },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            LocationSummaryBar(
                locationLabel = uiState.locationLabel,
                locationSource = uiState.locationSource,
                isResolvingLocation = uiState.isResolvingLocation,
                madhab = uiState.asrMadhab,
                onClickLocation = { showCitySheet = true },
            )

            val showLocationNotice = uiState.isGpsPreferenceEnabled && (
                !uiState.hasLocationPermission ||
                    !uiState.locationServicesEnabled ||
                    uiState.locationErrorReason == LocationFailureReason.GPS_DISABLED ||
                    uiState.locationErrorReason == LocationFailureReason.TIMEOUT ||
                    uiState.locationErrorReason == LocationFailureReason.SERVICE_UNAVAILABLE
                )
            if (showLocationNotice) {
                HomeLocationStatusNotice(
                    hasPermission = uiState.hasLocationPermission,
                    locationServicesEnabled = uiState.locationServicesEnabled,
                    errorReason = uiState.locationErrorReason,
                    onAllowLocation = { showLocationRationale = true },
                    onOpenLocationSettings = openLocationSettings,
                    onOpenAppSettings = openAppSettings,
                    onRetryGps = viewModel::refreshDeviceLocation,
                    onChooseCity = { showCitySheet = true },
                )
            }

            if (schedule != null) {
                NextPrayerHeroCard(
                    nextPrayer = schedule.nextPrayer,
                    nextPrayerTimeFormatted = timeFormatter.format(
                        Instant.ofEpochMilli(schedule.nextPrayerTimeEpochMillis),
                    ),
                    countdownText = uiState.countdownText,
                    notificationsEnabled = uiState.notificationsEnabled,
                    onToggleNotifications = onToggleReminders,
                )
            }

            SectionHeader(title = stringResource(R.string.quick_actions))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionCard(
                    icon = IslamicIcons.Compass,
                    label = stringResource(R.string.nav_qibla),
                    subtitle = stringResource(R.string.qa_compass_sub),
                    onClick = onNavigateToQibla,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.Beads,
                    label = stringResource(R.string.tasbih_title),
                    subtitle = stringResource(R.string.qa_counter_sub),
                    onClick = onOpenTasbih,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.Sun,
                    label = stringResource(R.string.adhkar_title),
                    subtitle = stringResource(R.string.adhkar_full_title),
                    onClick = onOpenAdhkar,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QuickActionCard(
                    icon = IslamicIcons.Moon,
                    label = stringResource(R.string.qa_sukoon_title),
                    subtitle = stringResource(R.string.qa_sukoon_sub),
                    onClick = onOpenSukoon,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.MapPin,
                    label = stringResource(R.string.qa_mosques_title),
                    subtitle = stringResource(R.string.qa_mosques_sub),
                    onClick = onOpenNearbyMosques,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.Grid,
                    label = stringResource(R.string.qa_tools_short),
                    subtitle = stringResource(R.string.qa_tools_sub),
                    onClick = onOpenTools,
                    modifier = Modifier.weight(1f),
                )
            }

            uiState.dailyAyah?.let { ayah ->
                DailyAyahCard(
                    ayah = ayah,
                    isPlaying = uiState.isDailyAyahPlaying,
                    onPlayToggle = viewModel::toggleDailyAyahPlayback,
                    onBookmarkToggle = viewModel::toggleDailyAyahBookmark,
                    onShare = {
                        viewModel.dailyAyahShareText()?.let { text ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Daily Ayah"))
                        }
                    },
                    onOpenInQuran = { onOpenQuranReader(ayah.surahId, ayah.ayahNumber) },
                    onRefresh = viewModel::refreshDailyAyah,
                    onOpenReminders = onOpenQuranReminders,
                )
            }

            if (schedule != null) {
                SectionHeader(
                    title = stringResource(R.string.todays_prayers),
                    trailing = uiState.calculationMethod.label,
                )
                PrayerTimetableCard(
                    entries = schedule.entries,
                    sunsetEpochMillis = schedule.sunsetEpochMillis,
                    zoneId = uiState.zoneId,
                    use24HourClock = uiState.use24HourClock,
                )
            }

            SectionHeader(title = stringResource(R.string.nav_quran))
            HomeContinueReadingCard(
                progress = uiState.readingProgress,
                onClick = {
                    val prog = uiState.readingProgress
                    if (prog != null) {
                        onOpenQuranReader(prog.surahId, prog.ayahNumber)
                    } else {
                        onOpenQuranReader(1, 1)
                    }
                },
            )

            HidayaBrandFooter()
        }
    }

    if (showCitySheet) {
        ModalBottomSheet(
            onDismissRequest = { showCitySheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            LocationPickerSheetContent(
                useDeviceLocation = uiState.isGpsPreferenceEnabled,
                hasLocationPermission = uiState.hasLocationPermission,
                isLocationServicesEnabled = uiState.locationServicesEnabled,
                locationErrorReason = uiState.locationErrorReason,
                selectedCityId = uiState.manualCityId,
                useCustomCoordinates = uiState.useCustomCoordinates,
                customLatitude = uiState.customLatitude,
                customLongitude = uiState.customLongitude,
                customLocationLabel = uiState.customLocationLabel,
                lastGpsLabel = uiState.lastGpsLabel,
                onUseDeviceLocation = {
                    if (uiState.hasLocationPermission) {
                        viewModel.useDeviceLocation()
                        showCitySheet = false
                    } else {
                        showCitySheet = false
                        showLocationRationale = true
                    }
                },
                onSelectCity = { cityId ->
                    viewModel.selectPresetCity(cityId)
                    showCitySheet = false
                },
                onSaveCustomCoordinates = { lat, lon, label ->
                    viewModel.saveCustomCoordinates(lat, lon, label)
                    showCitySheet = false
                },
                onOpenLocationSettings = openLocationSettings,
                onOpenAppSettings = openAppSettings,
            )
        }
    }

    if (showLocationRationale) {
        AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textMuted,
            title = { Text(stringResource(R.string.location_perm_title)) },
            text = { Text(stringResource(R.string.location_perm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showLocationRationale = false
                        launchLocationPermissionOrSettings()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryGreen,
                        contentColor = colors.background,
                    ),
                ) {
                    Text(stringResource(R.string.allow_location))
                }
            },
            dismissButton = {
                TextButton(onClick = { showLocationRationale = false }) {
                    Text(stringResource(R.string.not_now), color = colors.textMuted)
                }
            },
        )
    }

    if (showNotificationRationale) {
        AlertDialog(
            onDismissRequest = { showNotificationRationale = false },
            containerColor = colors.surface,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textMuted,
            title = { Text(stringResource(R.string.prayer_perm_title)) },
            text = { Text(stringResource(R.string.prayer_perm_body)) },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationRationale = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryGreen,
                        contentColor = colors.background,
                    ),
                ) {
                    Text(stringResource(R.string.allow_notifications))
                }
            },
            dismissButton = {
                TextButton(onClick = { showNotificationRationale = false }) {
                    Text(stringResource(R.string.action_cancel), color = colors.textMuted)
                }
            },
        )
    }
}

@Composable
private fun LocationSummaryBar(
    locationLabel: String,
    locationSource: LocationSource,
    isResolvingLocation: Boolean,
    madhab: AsrMadhab,
    onClickLocation: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val badgeText = when {
        isResolvingLocation -> stringResource(R.string.badge_locating)
        locationSource == LocationSource.LIVE_GPS -> stringResource(R.string.badge_gps)
        locationSource == LocationSource.CACHED_GPS -> stringResource(R.string.badge_saved_gps)
        locationSource == LocationSource.CUSTOM_COORDINATES -> stringResource(R.string.badge_custom)
        else -> stringResource(R.string.badge_city)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier
                .weight(1f, fill = false)
                .clip(RoundedCornerShape(50))
                .clickable(role = Role.Button, onClick = onClickLocation),
        ) {
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = IslamicIcons.MapPin,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = locationLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.primaryGreen,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }

        Text(
            text = stringResource(madhab.shortLabelRes()),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
}

@Composable
private fun HomeLocationStatusNotice(
    hasPermission: Boolean,
    locationServicesEnabled: Boolean,
    errorReason: LocationFailureReason?,
    onAllowLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onRetryGps: () -> Unit,
    onChooseCity: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val message = when {
        !hasPermission -> stringResource(R.string.location_notice_perm)
        !locationServicesEnabled || errorReason == LocationFailureReason.GPS_DISABLED ->
            stringResource(R.string.location_notice_gps_off)
        errorReason == LocationFailureReason.TIMEOUT || errorReason == LocationFailureReason.SERVICE_UNAVAILABLE ->
            stringResource(R.string.location_notice_timeout)
        else -> null
    } ?: return

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = IslamicIcons.AlertTriangle,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textPrimary,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                when {
                    !hasPermission -> {
                        OutlinedButton(
                            onClick = onAllowLocation,
                            border = BorderStroke(1.dp, colors.primaryGreen),
                        ) {
                            Text(stringResource(R.string.action_allow_gps), color = colors.primaryGreen)
                        }
                        TextButton(onClick = onOpenAppSettings) {
                            Text(stringResource(R.string.action_app_settings), color = colors.textMuted)
                        }
                    }
                    !locationServicesEnabled || errorReason == LocationFailureReason.GPS_DISABLED -> {
                        OutlinedButton(
                            onClick = onOpenLocationSettings,
                            border = BorderStroke(1.dp, colors.primaryGreen),
                        ) {
                            Text(stringResource(R.string.action_location_settings), color = colors.primaryGreen)
                        }
                    }
                    else -> {
                        OutlinedButton(
                            onClick = onRetryGps,
                            border = BorderStroke(1.dp, colors.primaryGreen),
                        ) {
                            Text(stringResource(R.string.action_retry_gps), color = colors.primaryGreen)
                        }
                    }
                }
                TextButton(onClick = onChooseCity) {
                    Text(stringResource(R.string.action_choose_city), color = colors.goldAccent)
                }
            }
        }
    }
}

@Composable
private fun NextPrayerHeroCard(
    nextPrayer: PrayerType,
    nextPrayerTimeFormatted: String,
    countdownText: String,
    notificationsEnabled: Boolean,
    onToggleNotifications: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val reduceMotion = IslamicThemeTokens.reduceMotion
    val cardBg = if (colors.isDark) colors.deepGreen else Color(0xFF14513A)
    val onCardPrimary = Color(0xFFF2F5F3)
    val onCardMuted = Color(0xFFC5D4CC)
    val gold = Color(0xFFE0B861)

    val beaconAlpha = if (reduceMotion) {
        1f
    } else {
        val transition = rememberInfiniteTransition(label = "next_prayer_beacon")
        transition.animateFloat(
            initialValue = 0.38f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "beacon_alpha",
        ).value
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = MaterialTheme.shapes.extraLarge,
        color = cardBg.copy(alpha = if (colors.isDark) 0.90f else 0.96f),
        border = BorderStroke(
            width = 1.dp,
            brush = liquidGlassBorderBrush(
                accentColor = gold,
                outlineColor = colors.primaryGreen,
                isDark = colors.isDark,
            ),
        ),
        shadowElevation = 8.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IslamicGeometricMotif(
                modifier = Modifier.matchParentSize(),
                accentColor = gold,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .alpha(beaconAlpha)
                                .background(gold, CircleShape),
                        )
                        Text(
                            text = stringResource(R.string.next_prayer_label).uppercase(Locale.getDefault()),
                            style = MaterialTheme.typography.labelMedium,
                            color = gold,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF0F1411).copy(alpha = 0.38f),
                        border = BorderStroke(1.dp, gold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Switch, onClick = onToggleNotifications)
                            .semantics {
                                contentDescription = if (notificationsEnabled) {
                                    "Prayer reminders enabled. Tap to disable."
                                } else {
                                    "Prayer reminders disabled. Tap to enable."
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (notificationsEnabled) IslamicIcons.Bell else IslamicIcons.BellOff,
                                contentDescription = null,
                                tint = if (notificationsEnabled) gold else onCardMuted,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (notificationsEnabled) "Reminders on" else "Notify me",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (notificationsEnabled) onCardPrimary else onCardMuted,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(nextPrayer.labelRes()),
                            style = MaterialTheme.typography.displaySmall,
                            color = onCardPrimary,
                        )
                        Text(
                            text = nextPrayerTimeFormatted,
                            style = MaterialTheme.typography.bodyMedium,
                            color = onCardMuted,
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "In",
                            style = MaterialTheme.typography.labelMedium,
                            color = onCardMuted,
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = gold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    icon: ImageVector,
    label: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface.copy(alpha = if (colors.isDark) 0.86f else 0.94f),
        border = BorderStroke(
            width = 1.dp,
            brush = liquidGlassBorderBrush(
                accentColor = colors.primaryGreen,
                outlineColor = colors.outline,
                isDark = colors.isDark,
            ),
        ),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = colors.surfaceHigh,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PrayerTimetableCard(
    entries: List<PrayerTimeEntry>,
    sunsetEpochMillis: Long,
    zoneId: ZoneId,
    use24HourClock: Boolean,
) {
    val colors = IslamicThemeTokens.colors
    val activeLocale = Locale.getDefault()
    val formatter = remember(zoneId, use24HourClock, activeLocale) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        DateTimeFormatter.ofPattern(pattern, activeLocale).withZone(zoneId)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            entries.forEachIndexed { index, entry ->
                if (entry.type == PrayerType.MAGHRIB && sunsetEpochMillis > 0L) {
                    SolarMilestoneRow(
                        label = stringResource(R.string.prayer_sunset),
                        icon = IslamicIcons.Sunset,
                        formattedTime = formatter.format(Instant.ofEpochMilli(sunsetEpochMillis)),
                    )
                    HorizontalDivider(
                        color = colors.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
                PrayerTimeRow(
                    entry = entry,
                    formattedTime = formatter.format(Instant.ofEpochMilli(entry.timeEpochMillis)),
                )
                if (index < entries.lastIndex) {
                    HorizontalDivider(
                        color = colors.outline.copy(alpha = 0.6f),
                        modifier = Modifier.padding(horizontal = 18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SolarMilestoneRow(
    label: String,
    icon: ImageVector,
    formattedTime: String,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        color = Color.Transparent,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textMuted,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textMuted,
                    fontWeight = FontWeight.Medium,
                )
            }
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun PrayerTimeRow(
    entry: PrayerTimeEntry,
    formattedTime: String,
) {
    val colors = IslamicThemeTokens.colors
    val rowBg = when {
        entry.isNext -> colors.deepGreen.copy(alpha = if (colors.isDark) 0.48f else 0.10f)
        entry.isCurrent -> colors.surfaceHigh.copy(alpha = 0.7f)
        else -> Color.Transparent
    }
    val icon = when (entry.type) {
        PrayerType.FAJR -> IslamicIcons.Moon
        PrayerType.SUNRISE -> IslamicIcons.Sunrise
        PrayerType.DHUHR -> IslamicIcons.Sun
        PrayerType.ASR -> IslamicIcons.Sun
        PrayerType.MAGHRIB -> IslamicIcons.Sunset
        PrayerType.ISHA -> IslamicIcons.Moon
    }

    Surface(
        color = rowBg,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        entry.isNext -> colors.goldAccent
                        entry.isCurrent -> colors.primaryGreen
                        else -> colors.textMuted
                    },
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(entry.type.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.type.isFard) colors.textPrimary else colors.textMuted,
                    fontWeight = if (entry.isNext || entry.isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                )
                if (entry.isNext) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.goldAccent.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(R.string.badge_next),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                } else if (entry.isCurrent) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primaryGreen.copy(alpha = 0.16f),
                    ) {
                        Text(
                            text = stringResource(R.string.badge_now),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.primaryGreen,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }

            Text(
                text = formattedTime,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (entry.isNext) colors.goldAccent else colors.textPrimary,
                fontWeight = if (entry.isNext) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun HomeContinueReadingCard(
    progress: com.bootscreen.hidaya.domain.model.ReadingProgress?,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(role = Role.Button, onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.surfaceHigh,
                ) {
                    Icon(
                        imageVector = IslamicIcons.Quran,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(20.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(
                            if (progress != null) R.string.continue_reading else R.string.read_the_quran,
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textMuted,
                    )
                    Text(
                        text = progress?.let {
                            "${it.surahNameEnglish}  •  ${stringResource(R.string.ayah_number_format, it.ayahNumber)}"
                        } ?: stringResource(R.string.quran_begin_offline),
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                imageVector = IslamicIcons.ChevronRight,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun DailyAyahCard(
    ayah: DailyAyah,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit,
    onBookmarkToggle: () -> Unit,
    onShare: () -> Unit,
    onOpenInQuran: () -> Unit,
    onRefresh: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.daily_ayah_title),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.goldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    ayah.themeLabel?.let { theme ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.primaryGreen.copy(alpha = 0.16f),
                        ) {
                            Text(
                                text = theme,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.primaryGreen,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    androidx.compose.material3.IconButton(
                        onClick = onOpenReminders,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Bell,
                            contentDescription = stringResource(R.string.cd_config_reminders),
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Refresh,
                            contentDescription = stringResource(R.string.cd_another_ayah),
                            tint = colors.textMuted,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${ayah.surahNameEnglish}  •  ${stringResource(R.string.ayah_number_format, ayah.ayahNumber)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.textPrimary,
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = ayah.surahNameArabic,
                        style = ArabicTypography.title,
                        color = colors.goldAccent,
                    )
                }
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = ayah.textArabic,
                    style = ArabicTypography.display,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ayah.transliteration?.takeIf { it.isNotBlank() }?.let { translit ->
                Text(
                    text = translit,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = colors.goldAccent.copy(alpha = 0.9f),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = ayah.translationEnglish,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
                ayah.localizedTranslation?.takeIf {
                    it.isNotBlank() && it != ayah.translationEnglish
                }?.let { localText ->
                    Text(
                        text = localText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                    )
                    ayah.localizedTranslationSource?.takeIf { it.isNotBlank() }?.let { src ->
                        Text(
                            text = stringResource(R.string.daily_ayah_translation_src, src),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    androidx.compose.material3.IconButton(
                        onClick = onPlayToggle,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = if (isPlaying) IslamicIcons.Pause else IslamicIcons.Play,
                            contentDescription = if (isPlaying) "Pause recitation" else "Play recitation",
                            tint = if (isPlaying) colors.primaryGreen else colors.goldAccent,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = onBookmarkToggle,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Bookmark,
                            contentDescription = if (ayah.isBookmarked) "Remove bookmark" else "Bookmark Ayah",
                            tint = if (ayah.isBookmarked) colors.goldAccent else colors.textMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                    androidx.compose.material3.IconButton(
                        onClick = onShare,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share Daily Ayah",
                            tint = colors.textMuted,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF14513A),
                    border = BorderStroke(1.dp, colors.primaryGreen),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button, onClick = onOpenInQuran),
                ) {
                    Text(
                        text = stringResource(R.string.action_open_in_quran),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color(0xFFE0B861),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    )
                }
            }
        }
    }
}
