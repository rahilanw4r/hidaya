package com.bootscreen.hidaya.feature.qibla

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import com.bootscreen.hidaya.R
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.HidayaBrandFooter
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.LocationFailureReason
import com.bootscreen.hidaya.domain.QiblaCalculator
import com.bootscreen.hidaya.domain.model.CompassAccuracy
import com.bootscreen.hidaya.domain.model.DistanceUnit
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Qibla compass screen displaying true-north bearing, distance to the Kaaba,
 * live compass dial, alignment haptics within 3 degrees, and sensor calibration hints.
 */
@Composable
fun QiblaScreen(
    modifier: Modifier = Modifier,
    viewModel: QiblaViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    var wasAligned by remember { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResumeLifecycle()
    }

    val openLocationSettings: () -> Unit = {
        runCatching { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
    }
    LaunchedEffect(uiState.isAligned, uiState.hasMagnetometer, uiState.qiblaInfo) {
        val alignedNow = uiState.isAligned && uiState.hasMagnetometer && uiState.qiblaInfo != null
        if (alignedNow && !wasAligned) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
        wasAligned = alignedNow
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        viewModel.onPermissionResult(granted)
    }

    val requestLocationPermissions = {
        permissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_COARSE_LOCATION,
                Manifest.permission.ACCESS_FINE_LOCATION,
            ),
        )
    }

    val subtitle = when {
        uiState.userLocation?.cityName != null -> uiState.userLocation?.cityName
        uiState.userLocation != null -> {
            val loc = uiState.userLocation!!
            String.format(Locale.US, "%.2f, %.2f", loc.latitude, loc.longitude)
        }
        else -> stringResource(R.string.qibla_subtitle)
    }

    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = stringResource(R.string.nav_qibla),
            subtitle = subtitle,
            actionIcon = if (uiState.permissionStatus == LocationPermissionStatus.GRANTED) {
                IslamicIcons.Refresh
            } else {
                null
            },
            actionContentDescription = stringResource(R.string.cd_refresh_location),
            onActionClick = if (uiState.permissionStatus == LocationPermissionStatus.GRANTED) {
                { viewModel.refreshLocation() }
            } else {
                null
            },
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (uiState.permissionStatus) {
                LocationPermissionStatus.NEEDS_EXPLANATION -> {
                    LocationPermissionCard(
                        deniedPreviously = false,
                        onRequestPermission = requestLocationPermissions,
                        onOpenAppSettings = {},
                        onUseManualCity = viewModel::useManualCityFallback,
                    )
                }

                LocationPermissionStatus.DENIED -> {
                    LocationPermissionCard(
                        deniedPreviously = true,
                        onRequestPermission = requestLocationPermissions,
                        onOpenAppSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null),
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        onUseManualCity = viewModel::useManualCityFallback,
                    )
                }

                LocationPermissionStatus.GRANTED -> {
                    GrantedQiblaContent(
                        uiState = uiState,
                        onRetryLocation = viewModel::refreshLocation,
                        onOpenLocationSettings = openLocationSettings,
                        onUseManualCity = viewModel::useManualCityFallback,
                        onToggleDistanceUnit = viewModel::toggleDistanceUnit,
                    )
                }
            }

            Spacer(modifier = Modifier.height(com.bootscreen.hidaya.core.designsystem.components.LocalScaffoldBottomPadding.current + 20.dp))
        }
    }
}

@Composable
private fun GrantedQiblaContent(
    uiState: QiblaUiState,
    onRetryLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onUseManualCity: () -> Unit,
    onToggleDistanceUnit: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val qiblaInfo = uiState.qiblaInfo

    AnimatedVisibility(visible = !uiState.hasMagnetometer) {
        StatusNoticeBanner(
            icon = IslamicIcons.AlertTriangle,
            title = stringResource(R.string.qibla_static_title),
            message = stringResource(R.string.qibla_static_msg),
            accentColor = colors.goldAccent,
        )
    }

    AnimatedVisibility(
        visible = uiState.hasMagnetometer &&
            (uiState.compassAccuracy == CompassAccuracy.LOW ||
                uiState.compassAccuracy == CompassAccuracy.UNRELIABLE),
    ) {
        StatusNoticeBanner(
            icon = IslamicIcons.AlertTriangle,
            title = stringResource(R.string.qibla_low_accuracy_title),
            message = stringResource(R.string.qibla_low_accuracy_msg),
            accentColor = colors.goldAccent,
        )
    }

    if (uiState.isLoadingLocation && qiblaInfo == null) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                CircularProgressIndicator(
                    color = colors.primaryGreen,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(32.dp),
                )
                Text(
                    text = stringResource(R.string.qibla_finding_coords),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
        }
        return
    }

    if (uiState.locationError != null && qiblaInfo == null) {
        val isGpsDisabled = uiState.locationFailureReason == LocationFailureReason.GPS_DISABLED ||
            !uiState.locationServicesEnabled
        Surface(
            shape = MaterialTheme.shapes.large,
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        if (isGpsDisabled) R.string.qibla_gps_off_title else R.string.qibla_location_unavailable,
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = uiState.locationError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isGpsDisabled) {
                        Button(
                            onClick = onOpenLocationSettings,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryGreen,
                                contentColor = colors.background,
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(text = stringResource(R.string.action_location_settings))
                        }
                    } else {
                        Button(
                            onClick = onRetryLocation,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.primaryGreen,
                                contentColor = colors.background,
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text(text = stringResource(R.string.qibla_try_again))
                        }
                    }
                    OutlinedButton(
                        onClick = onUseManualCity,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(text = stringResource(R.string.qibla_use_saved_city), color = colors.textPrimary)
                    }
                }
            }
        }
        return
    }

    if (uiState.locationError != null && qiblaInfo != null) {
        StatusNoticeBanner(
            icon = IslamicIcons.AlertTriangle,
            title = if (uiState.locationFailureReason == LocationFailureReason.GPS_DISABLED) {
                "GPS turned off — using saved location"
            } else {
                "Showing saved location"
            },
            message = uiState.locationError,
            accentColor = colors.goldAccent,
        )
    }

    if (qiblaInfo != null) {
        AlignmentStatusPill(
            isAligned = uiState.isAligned,
            hasMagnetometer = uiState.hasMagnetometer,
            offsetDegrees = uiState.alignmentOffsetDegrees,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp),
            contentAlignment = Alignment.Center,
        ) {
            QiblaCompassCanvas(
                qiblaBearingDegrees = qiblaInfo.bearingDegrees,
                deviceAzimuthDegrees = uiState.deviceAzimuthDegrees,
                isAligned = uiState.isAligned,
                hasMagnetometer = uiState.hasMagnetometer,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val cardinal = QiblaCalculator.cardinalDirection(qiblaInfo.bearingDegrees)
            MetricCard(
                label = "Bearing",
                value = "${qiblaInfo.bearingDegrees.roundToInt()}° $cardinal",
                supportingText = "From true North",
                modifier = Modifier.weight(1f),
            )
            DistanceMetricCard(
                distanceKm = qiblaInfo.distanceKm,
                unit = uiState.distanceUnit,
                onToggleUnit = onToggleDistanceUnit,
                modifier = Modifier.weight(1f),
            )
        }

        uiState.userLocation?.let { location ->
            Text(
                text = String.format(
                    Locale.US,
                    "Kaaba 21.4225, 39.8262  •  Your position %.3f, %.3f",
                    location.latitude,
                    location.longitude,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun AlignmentStatusPill(
    isAligned: Boolean,
    hasMagnetometer: Boolean,
    offsetDegrees: Double,
) {
    val colors = IslamicThemeTokens.colors
    val label = when {
        !hasMagnetometer -> "Align top of phone with true North"
        isAligned -> "Aligned with the Qibla"
        offsetDegrees > 0 -> "Turn ${abs(offsetDegrees).roundToInt()}° right"
        else -> "Turn ${abs(offsetDegrees).roundToInt()}° left"
    }

    Surface(
        shape = RoundedCornerShape(50),
        color = if (isAligned) colors.selectedTint else colors.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAligned) colors.primaryGreen else colors.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isAligned) IslamicIcons.CheckCircle else IslamicIcons.Compass,
                contentDescription = null,
                tint = if (isAligned) colors.selectedAccentText else colors.textMuted,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textPrimary,
                fontWeight = if (isAligned) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    supportingText: String,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textMuted,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = supportingText,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun DistanceMetricCard(
    distanceKm: Double,
    unit: DistanceUnit,
    onToggleUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val formatter = remember { NumberFormat.getIntegerInstance() }
    val displayValue = when (unit) {
        DistanceUnit.KM -> "${formatter.format(distanceKm.roundToInt())} km"
        DistanceUnit.MILES -> "${formatter.format(QiblaCalculator.kmToMiles(distanceKm).roundToInt())} mi"
    }

    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .clickable(
                role = Role.Button,
                onClick = onToggleUnit,
            )
            .semantics {
                contentDescription = "Distance to Kaaba $displayValue. Tap to switch units."
            },
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Distance",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textMuted,
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Text(
                        text = if (unit == DistanceUnit.KM) "km / mi" else "mi / km",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.goldAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = displayValue,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
            )
            Text(
                text = "To the Kaaba",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }
    }
}

@Composable
private fun StatusNoticeBanner(
    icon: ImageVector,
    title: String,
    message: String,
    accentColor: Color,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = colors.surface,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun LocationPermissionCard(
    deniedPreviously: Boolean,
    onRequestPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onUseManualCity: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = IslamicIcons.MapPin,
                    contentDescription = null,
                    tint = colors.goldAccent,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = stringResource(R.string.qibla_permission_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
            }
            Text(
                text = stringResource(
                    if (deniedPreviously) R.string.qibla_permission_denied_msg else R.string.qibla_permission_ask_msg,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textMuted,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onRequestPermission,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryGreen,
                        contentColor = colors.background,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = stringResource(R.string.allow_location))
                }
                if (deniedPreviously) {
                    OutlinedButton(
                        onClick = onOpenAppSettings,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.action_app_settings),
                            color = colors.textPrimary,
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onUseManualCity,
                        border = BorderStroke(1.dp, colors.outline),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.qibla_use_saved_city),
                            color = colors.textPrimary,
                        )
                    }
                }
            }
        }
    }
}
