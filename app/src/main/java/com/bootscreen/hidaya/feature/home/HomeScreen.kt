package com.bootscreen.hidaya.feature.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.res.painterResource
import com.bootscreen.hidaya.core.update.InAppUpdateDialog
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.BuildConfig
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicGeometricMotif
import com.bootscreen.hidaya.core.designsystem.components.LocalScaffoldBottomPadding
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
import com.bootscreen.hidaya.domain.NightPrayerCalculator
import com.bootscreen.hidaya.domain.PrayerPeriodStatus
import com.bootscreen.hidaya.domain.PrayerStateEngine
import com.bootscreen.hidaya.domain.model.AppLanguage
import com.bootscreen.hidaya.domain.model.AsrMadhab
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.FiqhPreference
import com.bootscreen.hidaya.domain.model.PrayerTimeEntry
import com.bootscreen.hidaya.domain.model.PrayerType
import com.bootscreen.hidaya.domain.model.ThemeMode
import com.bootscreen.hidaya.feature.pro.findActivity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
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
    onOpenGuide: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenFiqhPreference: () -> Unit = {},
    onOpenSalahGuide: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenProUpgrade: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenZakat: () -> Unit = {},
    onOpenNamesOfAllah: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    var showCitySheet by remember { mutableStateOf(false) }
    var showLanguageSheet by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var showMethodSheet by remember { mutableStateOf(false) }
    var selectedPrayerEntry by remember { mutableStateOf<PrayerTimeEntry?>(null) }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val drawerScope = rememberCoroutineScope()
    val closeDrawer: () -> Unit = { drawerScope.launch { drawerState.close() } }
    BackHandler(enabled = drawerState.isOpen) { closeDrawer() }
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

    val appLayoutDirection = LocalLayoutDirection.current
    val drawerShape = if (appLayoutDirection == LayoutDirection.Ltr) {
        RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
    } else {
        RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            scrimColor = Color.Black.copy(alpha = if (colors.isDark) 0.52f else 0.32f),
            drawerContent = {
                CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                    ModalDrawerSheet(
                        drawerContainerColor = if (colors.isDark) {
                            Color(0xFF15221C).copy(alpha = 0.96f)
                        } else {
                            Color(0xFFFAFBF9).copy(alpha = 0.97f)
                        },
                        drawerContentColor = colors.textPrimary,
                        drawerShape = drawerShape,
                        windowInsets = WindowInsets(0),
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .widthIn(max = 330.dp),
                    ) {
                        HomeMenuSheetContent(
                            themeMode = uiState.themeMode,
                            currentLanguageLabel = uiState.appLanguage.label,
                            currentFiqhLabel = uiState.fiqhPreference.displayName,
                            onSelectTheme = { mode -> viewModel.setThemeMode(mode) },
                            onOpenLanguage = {
                                closeDrawer()
                                showLanguageSheet = true
                            },
                            onOpenFiqhPreference = {
                                closeDrawer()
                                onOpenFiqhPreference()
                            },
                            onOpenGuide = {
                                closeDrawer()
                                onOpenGuide()
                            },
                            onOpenSettings = {
                                closeDrawer()
                                onOpenSettings()
                            },
                            onOpenReminders = {
                                closeDrawer()
                                onOpenQuranReminders()
                            },
                            onOpenDownloads = {
                                closeDrawer()
                                onOpenDownloads()
                            },
                            onOpenProUpgrade = {
                                closeDrawer()
                                onOpenProUpgrade()
                            },
                            onCheckUpdates = {
                                closeDrawer()
                                showUpdateDialog = true
                            },
                            onOpenTelegram = {
                                closeDrawer()
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/BootScreenLabs")),
                                    )
                                }
                            },
                            onOpenSupport = {
                                closeDrawer()
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/RahilAnw4r")),
                                    )
                                }
                            },
                            onOpenBuyMeACoffee = {
                                closeDrawer()
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://buymeacoffee.com/RahilAnwar")),
                                    )
                                }
                            },
                        )
                    }
                }
            },
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides appLayoutDirection) {
                Column(modifier = modifier.fillMaxSize()) {
                    HomeLocationTopBar(
                        locationLabel = uiState.locationLabel,
                        isResolvingLocation = uiState.isResolvingLocation,
                        onClickLocation = { showCitySheet = true },
                        onClickMenu = { drawerScope.launch { drawerState.open() } },
                    )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 0.dp,
                    bottom = LocalScaffoldBottomPadding.current + 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            var showMadhhabMenu by remember { mutableStateOf(false) }
            val currentMadhhabLabel = when (uiState.fiqhPreference) {
                FiqhPreference.HANAFI -> "Hanafi"
                FiqhPreference.SHAFI -> "Shafi'i"
                FiqhPreference.MALIKI -> "Maliki"
                FiqhPreference.HANBALI -> "Hanbali"
                FiqhPreference.SALAFI_ATHARI -> "Salafi"
                FiqhPreference.OTHER -> "Other"
                FiqhPreference.NOT_SURE -> "Fiqh"
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = stringResource(R.string.greeting_salam),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = schedule?.let { "${it.hijriDateLabel}  •  ${it.gregorianDateLabel}" }
                            ?: stringResource(R.string.home_daily_timetable),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClick = onOpenCalendar)
                            .padding(vertical = 2.dp),
                    )
                }
                Box {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button) { showMadhhabMenu = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = currentMadhhabLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.selectedAccentText,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = IslamicIcons.ChevronDown,
                                contentDescription = "Select Madhhab",
                                tint = colors.textMuted,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showMadhhabMenu,
                        onDismissRequest = { showMadhhabMenu = false },
                    ) {
                        FiqhPreference.entries.forEach { fiqh ->
                            val isSelected = uiState.fiqhPreference == fiqh
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = fiqh.displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) colors.goldAccent else colors.textPrimary,
                                    )
                                },
                                onClick = {
                                    showMadhhabMenu = false
                                    viewModel.selectMadhhab(fiqh)
                                },
                            )
                        }
                    }
                }
            }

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
                    currentPrayer = schedule.currentPrayer,
                    nextPrayer = schedule.nextPrayer,
                    nextPrayerTimeFormatted = timeFormatter.format(
                        Instant.ofEpochMilli(schedule.nextPrayerTimeEpochMillis),
                    ),
                    countdownText = uiState.countdownText,
                    notificationsEnabled = uiState.notificationsEnabled,
                    onToggleNotifications = onToggleReminders,
                )

                val maghribMillis = schedule.entries.firstOrNull {
                    it.type == PrayerType.MAGHRIB
                }?.timeEpochMillis
                val ishaMillis = schedule.entries.firstOrNull {
                    it.type == PrayerType.ISHA
                }?.timeEpochMillis
                val nowMillis = System.currentTimeMillis()
                val isFriday = remember(uiState.zoneId, schedule.gregorianDateLabel) {
                    LocalDate.now(uiState.zoneId).dayOfWeek == DayOfWeek.FRIDAY
                }
                val nightWindow = if (maghribMillis != null && ishaMillis != null &&
                    schedule.nextPrayer == PrayerType.FAJR
                ) {
                    val effectiveMaghrib = if (nowMillis >= maghribMillis) {
                        maghribMillis
                    } else {
                        maghribMillis - 86_400_000L
                    }
                    val effectiveIsha = if (nowMillis >= maghribMillis) {
                        ishaMillis
                    } else {
                        ishaMillis - 86_400_000L
                    }
                    NightPrayerCalculator.computeWindow(
                        maghribEpochMillis = effectiveMaghrib,
                        ishaEpochMillis = effectiveIsha,
                        nextFajrEpochMillis = schedule.nextPrayerTimeEpochMillis,
                        nowEpochMillis = nowMillis,
                    )
                } else {
                    null
                }

                if (nightWindow?.isCurrentlyLastThird == true) {
                    ContextualMomentBanner(
                        title = "Last Third of Night • Tahajjud",
                        subtitle = "${NightPrayerCalculator.formatDuration(nightWindow.remainingToFajrMillis)} until Fajr • Tap for Salah Guide",
                        icon = IslamicIcons.Moon,
                        onClick = onOpenSalahGuide,
                    )
                } else if (isFriday) {
                    ContextualMomentBanner(
                        title = "Jummah Mubarak • ${uiState.jummahTimeLabel}",
                        subtitle = "Read Surah Al-Kahf & prepare for Friday prayer",
                        icon = IslamicIcons.Quran,
                        onClick = { onOpenQuranReader(18, 1) },
                    )
                }
            }

            // Ask Hidaya AI placed directly below Upcoming Prayer and above Quick Actions
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button, onClick = onOpenGuide),
                shape = MaterialTheme.shapes.large,
                color = colors.surface,
                border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.goldAccent.copy(alpha = 0.16f),
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = IslamicIcons.Lightbulb,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Hidaya Guide",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "Quran, Hadith & daily guidance",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            maxLines = 1,
                        )
                    }
                    Icon(
                        imageVector = IslamicIcons.ChevronRight,
                        contentDescription = "Open Hidaya Guide",
                        tint = colors.goldAccent,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            SectionHeader(title = stringResource(R.string.quick_actions))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickActionCard(
                    icon = IslamicIcons.Quran,
                    label = "Salah",
                    subtitle = "Rakah Guide",
                    onClick = onOpenSalahGuide,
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
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                QuickActionCard(
                    icon = IslamicIcons.Calendar,
                    label = "Hijri",
                    subtitle = "Calendar",
                    onClick = onOpenCalendar,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.Sliders,
                    label = "Zakat",
                    subtitle = "Calculator",
                    onClick = onOpenZakat,
                    modifier = Modifier.weight(1f),
                )
                QuickActionCard(
                    icon = IslamicIcons.Star,
                    label = "99 Names",
                    subtitle = "Asma-ul-Husna",
                    onClick = onOpenNamesOfAllah,
                    modifier = Modifier.weight(1f),
                )
            }

            if (schedule != null) {
                Text(
                    text = stringResource(R.string.todays_prayers),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                PrayerTimetableCard(
                    entries = schedule.entries,
                    sunsetEpochMillis = schedule.sunsetEpochMillis,
                    zoneId = uiState.zoneId,
                    use24HourClock = uiState.use24HourClock,
                    jummahTimeLabel = uiState.jummahTimeLabel,
                    onSelectPrayer = { entry -> selectedPrayerEntry = entry },
                )
            }

            // Merged single card with clean segmented toggle: Daily Ayah | Daily Dhikr + Language pill
            var dailyTab by remember { mutableStateOf(0) }
            val dailyCardPrefs = remember {
                context.getSharedPreferences("hidaya_daily_card_prefs", android.content.Context.MODE_PRIVATE)
            }
            var dailyCardLang by remember {
                mutableStateOf(dailyCardPrefs.getString("language", "English") ?: "English")
            }
            var dailyShowPronunciation by remember {
                mutableStateOf(dailyCardPrefs.getBoolean("show_pronunciation", true))
            }
            var showDailyLanguageSheet by remember { mutableStateOf(false) }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surface,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf("Daily Ayah", "Daily Dhikr").forEachIndexed { index, label ->
                                val selected = dailyTab == index
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) colors.primaryGreen else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { dailyTab = index },
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (selected) colors.onHeroPrimary else colors.textMuted,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.surfaceHigh,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button) { showDailyLanguageSheet = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = if (dailyCardLang == "Arabic only") "Arabic" else dailyCardLang,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.goldAccent,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Icon(
                                imageVector = IslamicIcons.ChevronDown,
                                contentDescription = "Choose Daily card language",
                                tint = colors.goldAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                if (dailyTab == 0) {
                    uiState.dailyAyah?.let { ayah ->
                        DailyAyahCard(
                            ayah = ayah,
                            selectedLanguage = dailyCardLang,
                            showPronunciation = dailyShowPronunciation,
                            isPlaying = uiState.isDailyAyahPlaying,
                            onPlayToggle = viewModel::toggleDailyAyahPlayback,
                            onBookmarkToggle = viewModel::toggleDailyAyahBookmark,
                            onShare = {
                                val text = buildString {
                                    appendLine(ayah.textArabic)
                                    if (dailyCardLang != "Arabic only") {
                                        if (dailyShowPronunciation && !ayah.transliteration.isNullOrBlank()) {
                                            appendLine()
                                            appendLine(ayah.transliteration)
                                        }
                                        val localized = ayah.localizedTranslation?.takeIf {
                                            it.isNotBlank() && it != ayah.translationEnglish
                                        }
                                        val body = if (dailyCardLang != "English" && localized != null) {
                                            localized
                                        } else {
                                            ayah.translationEnglish
                                        }
                                        appendLine()
                                        appendLine("\"$body\"")
                                    }
                                    appendLine()
                                    appendLine("— Surah ${ayah.surahNameEnglish} (${ayah.surahId}:${ayah.ayahNumber})")
                                    append("Shared from Hidaya")
                                }
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, text)
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Daily Ayah"))
                            },
                            onOpenInQuran = { onOpenQuranReader(ayah.surahId, ayah.ayahNumber) },
                            onRefresh = viewModel::refreshDailyAyah,
                            onOpenReminders = onOpenQuranReminders,
                        )
                    }
                } else {
                    SmartDailyDhikrCard(
                        zoneId = uiState.zoneId,
                        selectedLanguage = dailyCardLang,
                        showPronunciation = dailyShowPronunciation,
                        onOpenTasbih = onOpenTasbih,
                        onShare = { text ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Daily Dhikr"))
                        },
                    )
                }
            }

            if (showDailyLanguageSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showDailyLanguageSheet = false },
                    containerColor = colors.surface,
                    contentColor = colors.textPrimary,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Daily Card Language",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                        )
                        if (dailyCardLang != "Arabic only") {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = colors.surfaceHigh,
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val next = !dailyShowPronunciation
                                            dailyShowPronunciation = next
                                            dailyCardPrefs.edit().putBoolean("show_pronunciation", next).apply()
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Show pronunciation",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = colors.textPrimary,
                                    )
                                    androidx.compose.material3.Switch(
                                        checked = dailyShowPronunciation,
                                        onCheckedChange = { checked ->
                                            dailyShowPronunciation = checked
                                            dailyCardPrefs.edit().putBoolean("show_pronunciation", checked).apply()
                                        },
                                    )
                                }
                            }
                        }
                        listOf("Arabic only", "English", "Hindi", "Hinglish", "Urdu", "Bengali").forEach { lang ->
                            val selected = dailyCardLang == lang
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.deepGreen else colors.surfaceHigh,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.goldAccent.copy(alpha = 0.7f) else colors.outline,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        dailyCardLang = lang
                                        dailyCardPrefs.edit().putString("language", lang).apply()
                                        viewModel.setDailyCardLanguage(lang)
                                        showDailyLanguageSheet = false
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = lang,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) colors.goldAccent else colors.textPrimary,
                                    )
                                    if (selected) {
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
        }
    }
    }

    if (showUpdateDialog) {
        InAppUpdateDialog(onDismiss = { showUpdateDialog = false })
    }

    if (showMethodSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMethodSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Calculation method",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                com.bootscreen.hidaya.domain.model.PrayerCalculationMethod.entries.forEach { method ->
                    val selected = uiState.calculationMethod == method
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.selectedTint else colors.surfaceHigh.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.selectedAccentText.copy(alpha = 0.6f) else colors.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.setPrayerMethod(method)
                                showMethodSheet = false
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = method.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Icon(
                                    imageVector = IslamicIcons.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = colors.goldAccent,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPrayerEntry?.let { entry ->
        val activeSchedule = uiState.schedule
        if (activeSchedule != null) {
            val status = PrayerStateEngine.statusFor(entry, System.currentTimeMillis())
            val endMillis = PrayerStateEngine.endTimeEpochMillis(entry.type, activeSchedule)
            val isFridayToday = LocalDate.now(uiState.zoneId).dayOfWeek == DayOfWeek.FRIDAY
            val jamahText = when {
                !entry.type.isFard -> "Not applicable"
                isFridayToday && entry.type == PrayerType.DHUHR -> uiState.jummahTimeLabel
                else -> PrayerStateEngine.jamahTimeEpochMillis(entry.type, entry.timeEpochMillis)
                    ?.let { timeFormatter.format(Instant.ofEpochMilli(it)) } ?: "Not set"
            }
            val alertEnabled = entry.type in uiState.enabledPrayerReminders && uiState.notificationsEnabled
            ModalBottomSheet(
                onDismissRequest = { selectedPrayerEntry = null },
                containerColor = colors.surface,
                contentColor = colors.textPrimary,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(entry.type.labelRes()),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = when (status) {
                                    PrayerPeriodStatus.CURRENT -> "Current prayer · Its time has begun"
                                    PrayerPeriodStatus.UPCOMING -> "Upcoming prayer"
                                    PrayerPeriodStatus.COMPLETED -> "Completed prayer"
                                    PrayerPeriodStatus.MILESTONE -> "Solar milestone"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = when (status) {
                                    PrayerPeriodStatus.CURRENT -> colors.primaryGreen
                                    PrayerPeriodStatus.UPCOMING -> colors.goldAccent
                                    else -> colors.textMuted
                                },
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = colors.surfaceHigh.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Starts at", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Text(
                                    text = timeFormatter.format(Instant.ofEpochMilli(entry.timeEpochMillis)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.textPrimary,
                                )
                            }
                            if (endMillis != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text("Ends at", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                    Text(
                                        text = timeFormatter.format(Instant.ofEpochMilli(endMillis)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.textPrimary,
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text("Jama'ah", style = MaterialTheme.typography.bodyMedium, color = colors.textMuted)
                                Text(
                                    text = jamahText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.selectedAccentText,
                                )
                            }
                        }
                    }

                    Text(
                        text = PrayerStateEngine.guidanceNote(entry.type),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )

                    if (entry.type.isFard) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (!uiState.notificationsEnabled) {
                                        viewModel.setNotificationsEnabled(true)
                                        viewModel.setPrayerReminderEnabled(entry.type, true)
                                    } else {
                                        viewModel.setPrayerReminderEnabled(
                                            entry.type,
                                            entry.type !in uiState.enabledPrayerReminders,
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (alertEnabled) colors.primaryGreen else colors.surfaceHigh,
                                    contentColor = if (alertEnabled) colors.onHeroPrimary else colors.textPrimary,
                                ),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(if (alertEnabled) "Alert On" else "Enable Alert")
                            }
                            OutlinedButton(
                                onClick = {
                                    selectedPrayerEntry = null
                                    onOpenSettings()
                                },
                                border = BorderStroke(1.dp, colors.outline),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("All Settings", color = colors.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLanguageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLanguageSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_app_language),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                AppLanguage.entries.forEach { lang ->
                    val selected = uiState.appLanguage == lang
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) colors.selectedTint else colors.surfaceHigh.copy(alpha = 0.6f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.selectedAccentText.copy(alpha = 0.6f) else colors.outline,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                viewModel.setAppLanguage(lang)
                                showLanguageSheet = false
                            },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = lang.label,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.selectedAccentText else colors.textPrimary,
                            )
                            if (selected) {
                                Icon(
                                    imageVector = IslamicIcons.CheckCircle,
                                    contentDescription = null,
                                    tint = colors.selectedAccentText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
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
private fun HomeLocationTopBar(
    locationLabel: String,
    isResolvingLocation: Boolean,
    onClickLocation: () -> Unit,
    onClickMenu: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val primaryName = remember(locationLabel) {
        locationLabel.substringBefore(",").trim().ifBlank { locationLabel }
    }
    val detailedAddress = remember(locationLabel, isResolvingLocation) {
        when {
            isResolvingLocation -> "Detecting location…"
            locationLabel.contains(",") -> locationLabel.substringAfter(",").trim()
            else -> "Tap to change location"
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 12.dp, top = 6.dp, bottom = 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClickLocation)
                .padding(vertical = 4.dp, horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = IslamicIcons.MapPin,
                contentDescription = null,
                tint = colors.primaryGreen,
                modifier = Modifier.size(20.dp),
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = primaryName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = IslamicIcons.ChevronDown,
                        contentDescription = "Change location",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = detailedAddress,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .padding(start = 6.dp)
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button, onClick = onClickMenu)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = IslamicIcons.Menu,
                contentDescription = "Open menu",
                tint = colors.textPrimary,
                modifier = Modifier.size(22.dp),
            )
            Text(
                text = "Menu",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = colors.textMuted,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun HomeMenuSheetContent(
    themeMode: ThemeMode,
    currentLanguageLabel: String,
    currentFiqhLabel: String,
    onSelectTheme: (ThemeMode) -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenFiqhPreference: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenProUpgrade: () -> Unit,
    onCheckUpdates: () -> Unit,
    onOpenTelegram: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenBuyMeACoffee: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current
    val bottomClearance = LocalScaffoldBottomPadding.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(start = 18.dp, end = 18.dp, top = 20.dp, bottom = bottomClearance + 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0C3623),
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(id = R.drawable.hidaya_logo_emblem),
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                }
                Column {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        text = "BootScreen Labs",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.selectedAccentText,
                        maxLines = 1,
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.goldAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(role = Role.Button, onClick = onOpenProUpgrade),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = IslamicIcons.Star,
                        contentDescription = null,
                        tint = colors.goldAccent,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Buy Pro",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.goldAccent,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "Appearance",
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.SYSTEM to "System",
                ).forEach { (mode, label) ->
                    val selected = themeMode == mode
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) colors.primaryGreen else colors.surfaceHigh,
                        border = BorderStroke(
                            1.dp,
                            if (selected) colors.primaryGreen else colors.outline,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onSelectTheme(mode) },
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) colors.onHeroPrimary else colors.textPrimary,
                            )
                        }
                    }
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceHigh.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                HomeMenuRow(
                    icon = IslamicIcons.Globe,
                    title = stringResource(R.string.settings_app_language),
                    subtitle = currentLanguageLabel,
                    onClick = onOpenLanguage,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Sliders,
                    title = "Fiqh Preference",
                    subtitle = "$currentFiqhLabel · Change",
                    onClick = onOpenFiqhPreference,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Settings,
                    title = stringResource(R.string.nav_settings),
                    subtitle = "Prayer, audio & preferences",
                    onClick = onOpenSettings,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Bell,
                    title = "Daily Ayah Reminders",
                    subtitle = "Daily Qur'anic verse alerts",
                    onClick = onOpenReminders,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Download,
                    title = "Offline Downloads",
                    subtitle = "Translations, Tajweed & audio",
                    onClick = onOpenDownloads,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Refresh,
                    title = "Check for updates",
                    subtitle = "Version ${BuildConfig.VERSION_NAME}",
                    onClick = onCheckUpdates,
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Share,
                    title = "Share Hidaya",
                    subtitle = "Share with family & friends",
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Hidaya — Calm, offline-first Islamic worship companion:\nhttps://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}",
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Hidaya"))
                    },
                )
                HorizontalDivider(color = colors.outline.copy(alpha = 0.6f))
                HomeMenuRow(
                    icon = IslamicIcons.Coffee,
                    title = "Buy Me a Coffee",
                    subtitle = "Support Hidaya development",
                    onClick = onOpenBuyMeACoffee,
                )
            }
        }
    }
}

@Composable
private fun HomeMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.primaryGreen,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = colors.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = IslamicIcons.ChevronRight,
            contentDescription = null,
            tint = colors.textMuted,
            modifier = Modifier.size(16.dp),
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
    currentPrayer: PrayerType?,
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

    val cardShape = MaterialTheme.shapes.extraLarge
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .animateContentSize(),
        shape = cardShape,
        color = cardBg,
        border = BorderStroke(
            width = 1.dp,
            color = if (colors.isDark) gold.copy(alpha = 0.28f) else colors.primaryGreen.copy(alpha = 0.18f),
        ),
        shadowElevation = 0.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape),
        ) {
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
                    Text(
                        text = "Upcoming prayer",
                        style = MaterialTheme.typography.labelLarge,
                        color = gold,
                        fontWeight = FontWeight.SemiBold,
                    )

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
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(nextPrayer.labelRes()),
                            style = MaterialTheme.typography.displaySmall,
                            color = onCardPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "Starts at $nextPrayerTimeFormatted",
                            style = MaterialTheme.typography.bodyMedium,
                            color = onCardMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (currentPrayer != null && currentPrayer.isFard) {
                            Text(
                                text = "Current: ${stringResource(currentPrayer.labelRes())} · In progress",
                                style = MaterialTheme.typography.labelMedium,
                                color = gold.copy(alpha = 0.9f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "In",
                            style = MaterialTheme.typography.labelMedium,
                            color = onCardMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFeatureSettings = "tnum",
                            ),
                            color = gold,
                            maxLines = 1,
                            softWrap = false,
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
        color = colors.surface,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = colors.surfaceHigh,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier
                        .padding(5.dp)
                        .size(15.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.25).sp,
                    ),
                    color = colors.textPrimary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = colors.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.fillMaxWidth(),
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
    jummahTimeLabel: String = "1:30 PM",
    onSelectPrayer: (PrayerTimeEntry) -> Unit = {},
) {
    val context = LocalContext.current
    val jamahPrefs = remember { context.getSharedPreferences("hidaya_jamah_prefs", android.content.Context.MODE_PRIVATE) }
    var jamahRevision by remember { mutableStateOf(0) }
    val colors = IslamicThemeTokens.colors
    val activeLocale = Locale.getDefault()
    val formatter = remember(zoneId, use24HourClock, activeLocale) {
        val pattern = if (use24HourClock) "HH:mm" else "h:mm a"
        DateTimeFormatter.ofPattern(pattern, activeLocale).withZone(zoneId)
    }
    val isFriday = remember(zoneId) { LocalDate.now(zoneId).dayOfWeek == DayOfWeek.FRIDAY }
    val nowMillis = System.currentTimeMillis()

    fun jamahLabelFor(entry: PrayerTimeEntry): String {
        val rev = jamahRevision
        if (!entry.type.isFard || rev < 0) return "—"
        val customH = jamahPrefs.getInt("${entry.type.name}_h", -1)
        val customM = jamahPrefs.getInt("${entry.type.name}_m", -1)
        if (customH in 0..23 && customM in 0..59) {
            val zdt = LocalDate.now(zoneId).atTime(customH, customM).atZone(zoneId)
            return formatter.format(zdt.toInstant())
        }
        if (isFriday && entry.type == PrayerType.DHUHR) return jummahTimeLabel
        return PrayerStateEngine.jamahTimeEpochMillis(entry.type, entry.timeEpochMillis)
            ?.let { formatter.format(Instant.ofEpochMilli(it)) } ?: "—"
    }

    fun openJamahPicker(entry: PrayerTimeEntry) {
        if (!entry.type.isFard) return
        val defaultMillis = PrayerStateEngine.jamahTimeEpochMillis(entry.type, entry.timeEpochMillis)
            ?: entry.timeEpochMillis
        val defaultZdt = Instant.ofEpochMilli(defaultMillis).atZone(zoneId)
        val initH = jamahPrefs.getInt("${entry.type.name}_h", defaultZdt.hour).coerceIn(0, 23)
        val initM = jamahPrefs.getInt("${entry.type.name}_m", defaultZdt.minute).coerceIn(0, 59)
        val dialog = android.app.TimePickerDialog(
            context,
            { _, hour, minute ->
                jamahPrefs.edit()
                    .putInt("${entry.type.name}_h", hour)
                    .putInt("${entry.type.name}_m", minute)
                    .apply()
                jamahRevision += 1
            },
            initH,
            initM,
            use24HourClock,
        )
        dialog.setTitle("${entry.type.displayName} Jama'ah")
        dialog.setButton(
            android.content.DialogInterface.BUTTON_NEUTRAL,
            "Reset",
        ) { _, _ ->
            jamahPrefs.edit()
                .remove("${entry.type.name}_h")
                .remove("${entry.type.name}_m")
                .apply()
            jamahRevision += 1
        }
        dialog.show()
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Prayer",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.weight(1.50f),
                )
                Text(
                    text = "Start",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(0.75f),
                )
                Text(
                    text = "Jamah",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.selectedAccentText,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.End,
                    modifier = Modifier.weight(0.75f),
                )
            }
            HorizontalDivider(
                color = colors.outline.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            )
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
                if (entry.type == PrayerType.SUNRISE) {
                    SolarMilestoneRow(
                        label = stringResource(R.string.prayer_sunrise),
                        icon = IslamicIcons.Sunrise,
                        formattedTime = formatter.format(Instant.ofEpochMilli(entry.timeEpochMillis)),
                    )
                } else {
                    PrayerTimeRow(
                        entry = entry,
                        status = PrayerStateEngine.statusFor(entry, nowMillis),
                        formattedTime = formatter.format(Instant.ofEpochMilli(entry.timeEpochMillis)),
                        formattedJamah = jamahLabelFor(entry),
                        onClick = { onSelectPrayer(entry) },
                        onClickJamah = { openJamahPicker(entry) },
                    )
                }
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
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1.50f),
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
                    maxLines = 1,
                )
            }
            Text(
                text = formattedTime,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = colors.textPrimary,
                fontWeight = FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(0.75f),
            )
            Text(
                text = "—",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted.copy(alpha = 0.6f),
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                modifier = Modifier.weight(0.75f),
            )
        }
    }
}

@Composable
private fun PrayerTimeRow(
    entry: PrayerTimeEntry,
    status: PrayerPeriodStatus,
    formattedTime: String,
    formattedJamah: String,
    onClick: () -> Unit,
    onClickJamah: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val isCompleted = status == PrayerPeriodStatus.COMPLETED
    val isCurrent = status == PrayerPeriodStatus.CURRENT
    val isNextImmediate = entry.isNext
    val isUpcoming = status == PrayerPeriodStatus.UPCOMING && isNextImmediate
    val rowBg = when {
        isCurrent -> colors.deepGreen.copy(alpha = if (colors.isDark) 0.52f else 0.12f)
        isUpcoming -> colors.surfaceHigh.copy(alpha = 0.55f)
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
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .alpha(if (isCompleted) 0.58f else 1f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 52.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1.50f),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = when {
                        isCurrent -> colors.primaryGreen
                        entry.isNext -> colors.goldAccent
                        else -> colors.textMuted
                    },
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(entry.type.labelRes()),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (entry.type.isFard) colors.textPrimary else colors.textMuted,
                    fontWeight = if (isCurrent || isUpcoming) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
                if (isCurrent) {
                    Text(
                        text = "Current",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.primaryGreen,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                } else if (isNextImmediate) {
                    Text(
                        text = "Next",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.goldAccent,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            Text(
                text = formattedTime,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (isNextImmediate) colors.goldAccent else colors.textPrimary,
                fontWeight = if (isCurrent || isNextImmediate) FontWeight.SemiBold else FontWeight.Medium,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.weight(0.75f),
            )
            Text(
                text = formattedJamah,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                color = if (entry.type.isFard) colors.selectedAccentText else colors.textMuted.copy(alpha = 0.6f),
                fontWeight = if (entry.type.isFard) FontWeight.SemiBold else FontWeight.Normal,
                textAlign = androidx.compose.ui.text.style.TextAlign.End,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .weight(0.75f)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = entry.type.isFard, onClick = onClickJamah)
                    .padding(vertical = 4.dp),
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
    selectedLanguage: String,
    showPronunciation: Boolean,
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
                        modifier = Modifier.size(48.dp),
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
                        modifier = Modifier.size(48.dp),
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

            if (selectedLanguage != "Arabic only") {
                if (showPronunciation) {
                    ayah.transliteration?.takeIf { it.isNotBlank() }?.let { translit ->
                        Text(
                            text = translit,
                            style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                            color = colors.goldAccent.copy(alpha = 0.9f),
                        )
                    }
                }

                val isRtlLanguage = selectedLanguage == "Urdu"
                val localizedMatch = ayah.localizedTranslation?.takeIf {
                    it.isNotBlank() && it != ayah.translationEnglish
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (selectedLanguage != "English" && localizedMatch != null) {
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (isRtlLanguage) LayoutDirection.Rtl else LayoutDirection.Ltr,
                        ) {
                            Text(
                                text = localizedMatch,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textPrimary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        ayah.localizedTranslationSource?.takeIf { it.isNotBlank() }?.let { src ->
                            Text(
                                text = stringResource(R.string.daily_ayah_translation_src, src),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textMuted.copy(alpha = 0.8f),
                            )
                        }
                    } else {
                        Text(
                            text = ayah.translationEnglish,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textMuted,
                        )
                        if (selectedLanguage != "English") {
                            Text(
                                text = "Showing English",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.goldAccent.copy(alpha = 0.85f),
                            )
                        }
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

@Composable
private fun ContextualMomentBanner(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.primaryGreen.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(colors.goldAccent.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = IslamicIcons.ChevronRight,
                contentDescription = null,
                tint = colors.goldAccent,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private data class SmartDhikrEntry(
    val badge: String,
    val arabic: String,
    val transliteration: String,
    val translation: String,
    val translationsByLang: Map<String, String> = emptyMap(),
    val reference: String,
)

@Composable
private fun SmartDailyDhikrCard(
    zoneId: ZoneId,
    selectedLanguage: String,
    showPronunciation: Boolean,
    onOpenTasbih: () -> Unit,
    onShare: (String) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val entry = remember(zoneId) {
        val now = java.time.ZonedDateTime.now(zoneId)
        val hour = now.hour
        when {
            now.dayOfWeek == DayOfWeek.FRIDAY -> SmartDhikrEntry(
                badge = "Jummah Salawat",
                arabic = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَىٰ نَبِيِّنَا مُحَمَّدٍ",
                transliteration = "Allahumma salli wa sallim 'ala nabiyyina Muhammad",
                translation = "O Allah, send peace and blessings upon our Prophet Muhammad.",
                translationsByLang = mapOf(
                    "Hindi" to "ऐ अल्लाह, हमारे नबी मुहम्मद पर रहमत और सलाम नाज़िल फ़रमा।",
                    "Hinglish" to "Aye Allah, hamare Nabi Muhammad par rehmat aur salam nazil farma.",
                    "Urdu" to "اے اللہ! ہمارے نبی محمد ﷺ پر رحمت اور سلام نازل فرما۔",
                    "Bengali" to "হে আল্লাহ, আমাদের নবী মুহাম্মদের উপর শান্তি ও রহমত বর্ষণ করুন।",
                ),
                reference = "Friday Sunnah Remembrance",
            )
            hour in 4..11 -> SmartDhikrEntry(
                badge = "Morning Adhkar",
                arabic = "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ",
                transliteration = "Asbahna wa asbahal-mulku lillah, wal-hamdu lillah",
                translation = "We have reached the morning and all sovereignty belongs to Allah, and all praise is for Allah.",
                translationsByLang = mapOf(
                    "Hindi" to "हमने सुबह की और सारी बादशाहत अल्लाह ही की है, और तमाम तारीफ़ अल्लाह के लिए है।",
                    "Hinglish" to "Humne subah ki aur sari badshahat Allah hi ki hai, aur tamam tareef Allah ke liye hai.",
                    "Urdu" to "ہم نے صبح کی اور ساری بادشاہت اللہ ہی کی ہے، اور تمام تعریفیں اللہ کے لیے ہیں۔",
                    "Bengali" to "আমরা সকালে উপনীত হয়েছি এবং সমস্ত সার্বভৌমত্ব আল্লাহরই, এবং সমস্ত প্রশংসা আল্লাহর জন্য।",
                ),
                reference = "Sahih Muslim 2723",
            )
            hour in 12..18 -> SmartDhikrEntry(
                badge = "Evening Adhkar",
                arabic = "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ",
                transliteration = "Amsayna wa amsal-mulku lillah, wal-hamdu lillah",
                translation = "We have reached the evening and all sovereignty belongs to Allah, and all praise is for Allah.",
                translationsByLang = mapOf(
                    "Hindi" to "हमने शाम की और सारी बादशाहत अल्लाह ही की है, और तमाम तारीफ़ अल्लाह के लिए है।",
                    "Hinglish" to "Humne shaam ki aur sari badshahat Allah hi ki hai, aur tamam tareef Allah ke liye hai.",
                    "Urdu" to "ہم نے شام کی اور ساری بادشاہت اللہ ہی کی ہے، اور تمام تعریفیں اللہ کے لیے ہیں۔",
                    "Bengali" to "আমরা সন্ধ্যায় উপনীত হয়েছি এবং সমস্ত সার্বভৌমত্ব আল্লাহরই, এবং সমস্ত প্রশংসা আল্লাহর জন্য।",
                ),
                reference = "Sahih Muslim 2723",
            )
            else -> SmartDhikrEntry(
                badge = "Night Remembrance",
                arabic = "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
                transliteration = "Bismika Allahumma amutu wa ahya",
                translation = "In Your name, O Allah, I die and I live.",
                translationsByLang = mapOf(
                    "Hindi" to "ऐ अल्लाह, मैं तेरे नाम के साथ मरता (सोता) हूँ और जीता (जागता) हूँ।",
                    "Hinglish" to "Aye Allah, main tere naam ke saath marta (sota) hoon aur jeeta (jaagta) hoon.",
                    "Urdu" to "اے اللہ! میں تیرے نام کے ساتھ مرتا ہوں اور زندہ ہوتا ہوں۔",
                    "Bengali" to "হে আল্লাহ, আপনার নামেই আমি মৃত্যুবরণ করি এবং জীবিত হই।",
                ),
                reference = "Sahih al-Bukhari 6324",
            )
        }
    }
    val resolvedDhikrTranslation = when (selectedLanguage) {
        "Arabic only" -> null
        "English" -> entry.translation
        else -> entry.translationsByLang[selectedLanguage] ?: entry.translation
    }
    val isDhikrFallback = selectedLanguage != "Arabic only" &&
        selectedLanguage != "English" &&
        selectedLanguage !in entry.translationsByLang
    val isDhikrRtl = selectedLanguage == "Urdu"

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Daily Dhikr",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.goldAccent,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.primaryGreen.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = entry.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.selectedAccentText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        maxLines = 1,
                    )
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = entry.arabic,
                    style = ArabicTypography.title,
                    color = colors.textPrimary,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (selectedLanguage != "Arabic only") {
                if (showPronunciation) {
                    Text(
                        text = entry.transliteration,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.selectedAccentText,
                        fontStyle = FontStyle.Italic,
                    )
                }
                resolvedDhikrTranslation?.let { body ->
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isDhikrRtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
                    ) {
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (isDhikrFallback) {
                        Text(
                            text = "Showing English",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.goldAccent.copy(alpha = 0.85f),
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
                    text = entry.reference,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted.copy(alpha = 0.8f),
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val shareText = buildString {
                                appendLine(entry.arabic)
                                if (selectedLanguage != "Arabic only") {
                                    if (showPronunciation) {
                                        appendLine()
                                        appendLine(entry.transliteration)
                                    }
                                    resolvedDhikrTranslation?.let {
                                        appendLine()
                                        appendLine(it)
                                    }
                                }
                                appendLine()
                                append("— ${entry.reference} (Hidaya)")
                            }
                            onShare(shareText)
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = IslamicIcons.Share,
                            contentDescription = "Share Daily Dhikr",
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.primaryGreen.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.primaryGreen.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(role = Role.Button, onClick = onOpenTasbih),
                    ) {
                        Text(
                            text = "Tasbih",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.goldAccent,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }
            }
        }
    }
}
