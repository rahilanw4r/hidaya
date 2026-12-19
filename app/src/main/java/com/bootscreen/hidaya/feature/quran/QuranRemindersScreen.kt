package com.bootscreen.hidaya.feature.quran

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.ArabicTypography
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.QuranReminderSchedulerMath
import com.bootscreen.hidaya.domain.model.QuranReminderSettings
import java.util.Locale

private enum class TimePickerTarget {
    WINDOW_START,
    WINDOW_END,
    QUIET_START,
    QUIET_END,
}

private val DAY_LABELS = listOf(
    1 to "M",
    2 to "T",
    3 to "W",
    4 to "T",
    5 to "F",
    6 to "S",
    7 to "S",
)

/**
 * Configuration screen for Qur'anic Reminders (randomized non-repeating daily verse alerts),
 * quiet hours, active days, translation language, notification preview, and test trigger.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuranRemindersScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuranRemindersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings
    val colors = IslamicThemeTokens.colors
    val context = LocalContext.current

    var activeTimePicker by remember { mutableStateOf<TimePickerTarget?>(null) }
    var showTranslationSheet by remember { mutableStateOf(false) }
    var pendingPermissionAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            pendingPermissionAction?.invoke()
        }
        pendingPermissionAction = null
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
                pendingPermissionAction = action
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            action()
        }
    }

    val selectedPackLabel = remember(settings.translationPackId, uiState.downloadedPacks) {
        if (settings.translationPackId == QuranReminderSettings.PACK_ACTIVE) {
            "Follow App Language"
        } else {
            uiState.downloadedPacks.firstOrNull { it.id == settings.translationPackId }
                ?.let { "${it.language} (${it.name})" }
                ?: "English (Saheeh International)"
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        IslamicScreenHeader(
            title = androidx.compose.ui.res.stringResource(com.bootscreen.hidaya.R.string.quran_reminders_title),
            subtitle = androidx.compose.ui.res.stringResource(com.bootscreen.hidaya.R.string.quran_reminders_sub),
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = androidx.compose.ui.res.stringResource(com.bootscreen.hidaya.R.string.cd_back),
            onNavigationClick = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(
                    1.dp,
                    if (settings.enabled) colors.primaryGreen else colors.outline,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = "Enable Qur'anic Reminders",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "Non-repeating verses spaced calmly in your active window",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                        )
                    }
                    Switch(
                        checked = settings.enabled,
                        onCheckedChange = { enable ->
                            if (enable) {
                                ensureNotificationPermissionThen { viewModel.setEnabled(true) }
                            } else {
                                viewModel.setEnabled(false)
                            }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.background,
                            checkedTrackColor = colors.primaryGreen,
                        ),
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Reminders per day",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (count in QuranReminderSettings.MIN_REMINDERS_PER_DAY..QuranReminderSettings.MAX_REMINDERS_PER_DAY) {
                            val selected = settings.remindersPerDay == count
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.setRemindersPerDay(count) },
                                label = { Text("$count") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.selectedTint,
                                    selectedLabelColor = colors.selectedAccentText,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Text(
                        text = "Active time window",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TimeSlotChip(
                            label = "Start",
                            value = QuranReminderSchedulerMath.formatMinuteOfDay(settings.startMinuteOfDay),
                            onClick = { activeTimePicker = TimePickerTarget.WINDOW_START },
                            modifier = Modifier.weight(1f),
                        )
                        TimeSlotChip(
                            label = "End",
                            value = QuranReminderSchedulerMath.formatMinuteOfDay(settings.endMinuteOfDay),
                            onClick = { activeTimePicker = TimePickerTarget.WINDOW_END },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "Quiet hours (no notifications)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        TimeSlotChip(
                            label = "Quiet from",
                            value = QuranReminderSchedulerMath.formatMinuteOfDay(settings.quietStartMinuteOfDay),
                            onClick = { activeTimePicker = TimePickerTarget.QUIET_START },
                            modifier = Modifier.weight(1f),
                        )
                        TimeSlotChip(
                            label = "Quiet until",
                            value = QuranReminderSchedulerMath.formatMinuteOfDay(settings.quietEndMinuteOfDay),
                            onClick = { activeTimePicker = TimePickerTarget.QUIET_END },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = "Selected days",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DAY_LABELS.forEach { (dayNum, shortLabel) ->
                            val selected = dayNum in settings.selectedDays
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) colors.selectedTint else colors.surfaceHigh,
                                    )
                                    .clickable(role = Role.Checkbox) { viewModel.toggleDay(dayNum) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (selected) colors.selectedAccentText else colors.textMuted,
                                )
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.outline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(role = Role.Button) { showTranslationSheet = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Translation language",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = selectedPackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.goldAccent,
                            )
                        }
                        Icon(
                            imageVector = IslamicIcons.ChevronRight,
                            contentDescription = null,
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Optional transliteration",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = "Show Latin transliteration on Home Daily Ayah when available",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textMuted,
                            )
                        }
                        Switch(
                            checked = settings.showDailyAyahTransliteration,
                            onCheckedChange = viewModel::setShowTransliteration,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.background,
                                checkedTrackColor = colors.primaryGreen,
                            ),
                        )
                    }
                }
            }

            uiState.previewAyah?.let { preview ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceHigh,
                    border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = IslamicIcons.Bell,
                                contentDescription = null,
                                tint = colors.goldAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Notification Preview • ${preview.surahNameEnglish} (${preview.surahId}:${preview.ayahNumber})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.goldAccent,
                            )
                        }
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = preview.textArabic,
                                style = ArabicTypography.title,
                                color = colors.textPrimary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        val translation = preview.localizedTranslation?.takeIf { it.isNotBlank() }
                            ?: preview.translationEnglish
                        val source = preview.localizedTranslationSource?.takeIf { it.isNotBlank() }
                            ?: "Saheeh International"
                        Text(
                            text = translation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = "— $source",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                        )
                    }
                }
            }

            if (!uiState.statusMessage.isNullOrBlank()) {
                Text(
                    text = uiState.statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.goldAccent,
                )
            }

            Button(
                onClick = {
                    ensureNotificationPermissionThen { viewModel.sendTestNotification() }
                },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primaryGreen,
                    contentColor = colors.background,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp),
            ) {
                Icon(
                    imageVector = IslamicIcons.Bell,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    text = "Send Test Notification",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                )
            }

            Text(
                text = "Reminders are delivered in the background via Android WorkManager within your active window and outside quiet hours. Exact delivery minutes may vary slightly based on device battery optimization.",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
                modifier = Modifier.padding(bottom = 18.dp),
            )
        }
    }

    activeTimePicker?.let { target ->
        val initialMinutes = when (target) {
            TimePickerTarget.WINDOW_START -> settings.startMinuteOfDay
            TimePickerTarget.WINDOW_END -> settings.endMinuteOfDay
            TimePickerTarget.QUIET_START -> settings.quietStartMinuteOfDay
            TimePickerTarget.QUIET_END -> settings.quietEndMinuteOfDay
        }
        val pickerState = rememberTimePickerState(
            initialHour = initialMinutes / 60,
            initialMinute = initialMinutes % 60,
            is24Hour = false,
        )
        AlertDialog(
            onDismissRequest = { activeTimePicker = null },
            containerColor = colors.surface,
            title = {
                Text(
                    text = when (target) {
                        TimePickerTarget.WINDOW_START -> "Window Start Time"
                        TimePickerTarget.WINDOW_END -> "Window End Time"
                        TimePickerTarget.QUIET_START -> "Quiet Hours Start"
                        TimePickerTarget.QUIET_END -> "Quiet Hours End"
                    },
                    color = colors.textPrimary,
                )
            },
            text = { TimePicker(state = pickerState) },
            confirmButton = {
                Button(
                    onClick = {
                        val pickedMinutes = pickerState.hour * 60 + pickerState.minute
                        when (target) {
                            TimePickerTarget.WINDOW_START -> viewModel.setActiveWindow(
                                pickedMinutes,
                                settings.endMinuteOfDay,
                            )
                            TimePickerTarget.WINDOW_END -> viewModel.setActiveWindow(
                                settings.startMinuteOfDay,
                                pickedMinutes,
                            )
                            TimePickerTarget.QUIET_START -> viewModel.setQuietHours(
                                pickedMinutes,
                                settings.quietEndMinuteOfDay,
                            )
                            TimePickerTarget.QUIET_END -> viewModel.setQuietHours(
                                settings.quietStartMinuteOfDay,
                                pickedMinutes,
                            )
                        }
                        activeTimePicker = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primaryGreen,
                        contentColor = colors.background,
                    ),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeTimePicker = null }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
        )
    }

    if (showTranslationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTranslationSheet = false },
            containerColor = colors.surface,
            contentColor = colors.textPrimary,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Reminder Translation Language",
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                TranslationChoiceRow(
                    title = "Follow App Language",
                    subtitle = "Automatically matches downloaded pack or English",
                    selected = settings.translationPackId == QuranReminderSettings.PACK_ACTIVE,
                    onClick = {
                        viewModel.setTranslationPack(QuranReminderSettings.PACK_ACTIVE)
                        showTranslationSheet = false
                    },
                )
                uiState.downloadedPacks.forEach { pack ->
                    TranslationChoiceRow(
                        title = "${pack.language} — ${pack.name}",
                        subtitle = pack.author,
                        selected = settings.translationPackId == pack.id,
                        onClick = {
                            viewModel.setTranslationPack(pack.id)
                            showTranslationSheet = false
                        },
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun TimeSlotChip(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surfaceHigh,
        border = BorderStroke(1.dp, colors.outline),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.goldAccent,
            )
        }
    }
}

@Composable
private fun TranslationChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) colors.deepGreen else colors.surfaceHigh,
        border = BorderStroke(1.dp, if (selected) colors.primaryGreen else colors.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                )
            }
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
