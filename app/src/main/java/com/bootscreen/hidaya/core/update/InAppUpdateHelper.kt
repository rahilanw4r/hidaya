package com.bootscreen.hidaya.core.update

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bootscreen.hidaya.BuildConfig
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.feature.pro.findActivity
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability

private const val PLAY_STORE_URL =
    "https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"

/** States for the official Google Play In-App Update dialog. */
sealed interface UpdateCheckUiState {
    data object Checking : UpdateCheckUiState
    data object UpToDate : UpdateCheckUiState
    data class UpdateAvailable(val updateInfo: AppUpdateInfo) : UpdateCheckUiState
    data class Downloading(val progress: Float) : UpdateCheckUiState
    data object ReadyToInstall : UpdateCheckUiState
    data object PlayStoreFallback : UpdateCheckUiState
}

/**
 * Checks Google Play for app updates using the official Play In-App Updates API
 * (preferring the flexible flow), falling back safely to the Play Store listing
 * when Play Services / store update info is unavailable or the device is offline.
 */
@Composable
fun InAppUpdateDialog(
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val appUpdateManager = remember(context) {
        runCatching { AppUpdateManagerFactory.create(context.applicationContext) }.getOrNull()
    }
    var state by remember { mutableStateOf<UpdateCheckUiState>(UpdateCheckUiState.Checking) }
    var progress by remember { mutableFloatStateOf(0f) }

    val installListener = remember {
        InstallStateUpdatedListener { installState ->
            when (installState.installStatus()) {
                InstallStatus.DOWNLOADING -> {
                    val total = installState.totalBytesToDownload()
                    val downloaded = installState.bytesDownloaded()
                    progress = if (total > 0L) (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
                    state = UpdateCheckUiState.Downloading(progress)
                }

                InstallStatus.DOWNLOADED -> {
                    state = UpdateCheckUiState.ReadyToInstall
                }

                InstallStatus.FAILED, InstallStatus.CANCELED -> {
                    state = UpdateCheckUiState.PlayStoreFallback
                }

                else -> Unit
            }
        }
    }

    DisposableEffect(appUpdateManager) {
        appUpdateManager?.registerListener(installListener)
        onDispose {
            appUpdateManager?.unregisterListener(installListener)
        }
    }

    LaunchedEffect(appUpdateManager) {
        val manager = appUpdateManager
        if (manager == null) {
            state = UpdateCheckUiState.PlayStoreFallback
            return@LaunchedEffect
        }
        runCatching {
            manager.appUpdateInfo
                .addOnSuccessListener { info ->
                    state = when {
                        info.installStatus() == InstallStatus.DOWNLOADED ->
                            UpdateCheckUiState.ReadyToInstall

                        info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                            info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) ->
                            UpdateCheckUiState.UpdateAvailable(info)

                        info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE ->
                            UpdateCheckUiState.PlayStoreFallback

                        else ->
                            UpdateCheckUiState.UpToDate
                    }
                }
                .addOnFailureListener {
                    state = UpdateCheckUiState.PlayStoreFallback
                }
        }.onFailure {
            state = UpdateCheckUiState.PlayStoreFallback
        }
    }

    val colors = IslamicThemeTokens.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textMuted,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (state) {
                    is UpdateCheckUiState.Checking -> CircularProgressIndicator(
                        color = colors.primaryGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )

                    is UpdateCheckUiState.UpToDate -> Icon(
                        imageVector = IslamicIcons.CheckCircle,
                        contentDescription = null,
                        tint = colors.primaryGreen,
                        modifier = Modifier.size(22.dp),
                    )

                    is UpdateCheckUiState.UpdateAvailable,
                    is UpdateCheckUiState.ReadyToInstall,
                    -> Icon(
                        imageVector = IslamicIcons.Download,
                        contentDescription = null,
                        tint = colors.selectedAccentText,
                        modifier = Modifier.size(22.dp),
                    )

                    is UpdateCheckUiState.Downloading -> CircularProgressIndicator(
                        color = colors.primaryGreen,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(20.dp),
                    )

                    is UpdateCheckUiState.PlayStoreFallback -> Icon(
                        imageVector = IslamicIcons.Info,
                        contentDescription = null,
                        tint = colors.selectedAccentText,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Text(
                    text = when (state) {
                        is UpdateCheckUiState.Checking -> "Checking for updates..."
                        is UpdateCheckUiState.UpToDate -> "You're up to date"
                        is UpdateCheckUiState.UpdateAvailable -> "Hidaya Update Available"
                        is UpdateCheckUiState.Downloading -> "Downloading update..."
                        is UpdateCheckUiState.ReadyToInstall -> "Update ready to install"
                        is UpdateCheckUiState.PlayStoreFallback -> "Check Google Play"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.textPrimary,
                )
            }
        },
        text = {
            when (val current = state) {
                is UpdateCheckUiState.Checking -> {
                    Text("Connecting to Google Play to check for the latest version of Hidaya.")
                }

                is UpdateCheckUiState.UpToDate -> {
                    Text("You're using the latest version of Hidaya.")
                }

                is UpdateCheckUiState.UpdateAvailable -> {
                    Text("A new version of Hidaya is available. Update now to enjoy the latest improvements and features.")
                }

                is UpdateCheckUiState.Downloading -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("You can continue using Hidaya while the update downloads.")
                        LinearProgressIndicator(
                            progress = { current.progress },
                            color = colors.primaryGreen,
                            trackColor = colors.surfaceHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                        )
                    }
                }

                is UpdateCheckUiState.ReadyToInstall -> {
                    Text("The update has finished downloading. Restart Hidaya to complete installation.")
                }

                is UpdateCheckUiState.PlayStoreFallback -> {
                    Text("In-app update status is unavailable right now. You can check for updates directly on Google Play.")
                }
            }
        },
        confirmButton = {
            when (val current = state) {
                is UpdateCheckUiState.UpdateAvailable -> {
                    Button(
                        onClick = {
                            val started = startFlexibleUpdate(appUpdateManager, activity, current.updateInfo)
                            if (!started) {
                                openPlayStoreListing(context)
                                onDismiss()
                            } else {
                                state = UpdateCheckUiState.Downloading(0f)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.onHeroPrimary,
                        ),
                    ) {
                        Text("Update Now")
                    }
                }

                is UpdateCheckUiState.ReadyToInstall -> {
                    Button(
                        onClick = {
                            runCatching { appUpdateManager?.completeUpdate() }
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.onHeroPrimary,
                        ),
                    ) {
                        Text("Restart to install")
                    }
                }

                is UpdateCheckUiState.PlayStoreFallback -> {
                    Button(
                        onClick = {
                            openPlayStoreListing(context)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.onHeroPrimary,
                        ),
                    ) {
                        Text("Open Play Store")
                    }
                }

                else -> {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primaryGreen,
                            contentColor = colors.onHeroPrimary,
                        ),
                    ) {
                        Text("OK")
                    }
                }
            }
        },
        dismissButton = {
            if (state is UpdateCheckUiState.UpdateAvailable ||
                state is UpdateCheckUiState.ReadyToInstall ||
                state is UpdateCheckUiState.PlayStoreFallback
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    border = BorderStroke(1.dp, colors.outline),
                ) {
                    Text("Later", color = colors.textPrimary)
                }
            } else if (state is UpdateCheckUiState.Downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Hide", color = colors.textMuted)
                }
            }
        },
    )
}

private fun startFlexibleUpdate(
    manager: com.google.android.play.core.appupdate.AppUpdateManager?,
    activity: Activity?,
    info: AppUpdateInfo,
): Boolean {
    if (manager == null || activity == null) return false
    return runCatching {
        manager.startUpdateFlowForResult(
            info,
            activity,
            AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE),
            UPDATE_REQUEST_CODE,
        )
    }.getOrDefault(false)
}

private fun openPlayStoreListing(context: Context) {
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${BuildConfig.APPLICATION_ID}"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_URL))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching {
        context.startActivity(marketIntent)
    }.onFailure {
        runCatching { context.startActivity(webIntent) }
    }
}

private const val UPDATE_REQUEST_CODE = 4082
