package com.bootscreen.hidaya.feature.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bootscreen.hidaya.core.designsystem.components.IslamicScreenHeader
import com.bootscreen.hidaya.core.designsystem.components.SectionHeader
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons
import com.bootscreen.hidaya.core.theme.IslamicThemeTokens
import com.bootscreen.hidaya.domain.IslamicCalendarProvider
import com.bootscreen.hidaya.domain.PrayerTimeProvider
import com.bootscreen.hidaya.domain.model.HijriCalendarDay
import com.bootscreen.hidaya.domain.model.IslamicEvent
import com.bootscreen.hidaya.domain.model.RamadanDayEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TIME_FORMATTER_12H = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
private val TIME_FORMATTER_24H = DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH)
private val SHORT_DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
private val WEEKDAYS = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")

/**
 * Combined Hijri Calendar (with notable Islamic events) and Ramadan Sehri/Iftar timetable screen.
 */
@Composable
fun HijriCalendarScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HijriCalendarViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = IslamicThemeTokens.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        IslamicScreenHeader(
            title = uiState.activeTab.label,
            subtitle = if (uiState.activeTab == CalendarToolTab.HIJRI) {
                "Umm al-Qura Hijri calendar & key dates"
            } else {
                "${uiState.locationLabel} • ${uiState.methodLabel}"
            },
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CalendarToolTab.entries.forEach { tab ->
                val selected = tab == uiState.activeTab
                FilterChip(
                    selected = selected,
                    onClick = { viewModel.selectTab(tab) },
                    label = { Text(tab.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = colors.primaryGreen.copy(alpha = 0.22f),
                        selectedLabelColor = colors.goldAccent,
                        containerColor = colors.surface,
                        labelColor = colors.textMuted,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))

        when (uiState.activeTab) {
            CalendarToolTab.HIJRI -> HijriCalendarContent(
                uiState = uiState,
                onStepMonth = viewModel::stepMonth,
                onJumpToToday = viewModel::jumpToToday,
                onSelectDay = viewModel::selectDay,
                onAdjustmentChange = viewModel::setHijriAdjustmentDays,
            )

            CalendarToolTab.RAMADAN -> RamadanTimetableContent(
                uiState = uiState,
                onStepYear = viewModel::stepRamadanYear,
            )
        }
    }
}

@Composable
private fun HijriCalendarContent(
    uiState: HijriCalendarUiState,
    onStepMonth: (Int) -> Unit,
    onJumpToToday: () -> Unit,
    onSelectDay: (HijriCalendarDay) -> Unit,
    onAdjustmentChange: (Int) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    val grid = uiState.grid
    val totalSlots = grid.firstDayOfWeekOffset + grid.days.size
    val weeks = (totalSlots + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { onStepMonth(-1) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.ChevronRight,
                            contentDescription = "Previous Hijri month",
                            tint = colors.textPrimary,
                            modifier = Modifier.rotate(180f),
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${grid.monthName} ${grid.hijriYear} AH",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.goldAccent,
                        )
                        TextButton(
                            onClick = onJumpToToday,
                            modifier = Modifier.heightIn(min = 36.dp),
                        ) {
                            Text("Today", style = MaterialTheme.typography.labelMedium, color = colors.primaryGreen)
                        }
                    }
                    IconButton(onClick = { onStepMonth(1) }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = IslamicIcons.ChevronRight,
                            contentDescription = "Next Hijri month",
                            tint = colors.textPrimary,
                        )
                    }
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    WEEKDAYS.forEach { dayName ->
                        Text(
                            text = dayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.textMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                for (week in 0 until weeks) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        for (col in 0 until 7) {
                            val index = week * 7 + col - grid.firstDayOfWeekOffset
                            if (index in grid.days.indices) {
                                val day = grid.days[index]
                                val isSelected = uiState.displayedDay?.hijriDay == day.hijriDay &&
                                    uiState.displayedDay?.hijriMonth == day.hijriMonth
                                HijriDayCell(
                                    day = day,
                                    isSelected = isSelected,
                                    onClick = { onSelectDay(day) },
                                    modifier = Modifier.weight(1f),
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        uiState.displayedDay?.let { selected ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = colors.surface,
                border = BorderStroke(1.dp, colors.goldAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "${selected.hijriDay} ${grid.monthName} ${selected.hijriYear} AH",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.goldAccent,
                    )
                    Text(
                        text = PrayerTimeProvider.formatGregorianDate(selected.gregorianDate),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                    )
                    selected.events.forEach { event ->
                        Text(
                            text = "${event.title}: ${event.description}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.primaryGreen,
                        )
                    }
                }
            }
        }

        // Moon-sighting offset pill selector
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Moon-sighting adjustment",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary,
                    )
                    Text(
                        text = when {
                            uiState.hijriAdjustmentDays > 0 -> "+${uiState.hijriAdjustmentDays}d"
                            else -> "${uiState.hijriAdjustmentDays}d"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.goldAccent,
                    )
                }
                Text(
                    text = "Shift the Hijri date to match your local moon sighting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    (-2..2).forEach { offset ->
                        val selected = uiState.hijriAdjustmentDays == offset
                        val label = if (offset > 0) "+$offset" else offset.toString()
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) colors.primaryGreen.copy(alpha = 0.22f) else colors.surfaceHigh.copy(alpha = 0.5f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (selected) colors.primaryGreen else colors.outline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onAdjustmentChange(offset) },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) colors.goldAccent else colors.textPrimary,
                                )
                            }
                        }
                    }
                }
            }
        }

        SectionHeader(title = "Notable Islamic Dates")
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val events = grid.eventsInMonth.ifEmpty { IslamicCalendarProvider.ISLAMIC_EVENTS }
            events.forEach { event ->
                EventRow(event = event)
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HijriDayCell(
    day: HijriCalendarDay,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = IslamicThemeTokens.colors
    val borderColor = when {
        day.isToday -> colors.goldAccent
        isSelected -> colors.primaryGreen
        else -> colors.outline.copy(alpha = 0.4f)
    }
    val bgColor = when {
        day.isToday -> colors.goldAccent.copy(alpha = 0.16f)
        isSelected -> colors.primaryGreen.copy(alpha = 0.16f)
        else -> colors.surfaceHigh.copy(alpha = 0.35f)
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .aspectRatio(0.9f)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = day.hijriDay.toString(),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                ),
                color = if (day.isToday) colors.goldAccent else colors.textPrimary,
            )
            Text(
                text = "${day.gregorianDate.dayOfMonth}/${day.gregorianDate.monthValue}",
                style = MaterialTheme.typography.labelSmall,
                color = colors.textMuted,
            )
            if (day.events.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(colors.goldAccent, CircleShape),
                )
            } else {
                Spacer(modifier = Modifier.size(5.dp))
            }
        }
    }
}

@Composable
private fun EventRow(event: IslamicEvent) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = colors.surfaceHigh,
            ) {
                Text(
                    text = "${event.day} ${IslamicCalendarProvider.monthName(event.month)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.goldAccent,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = event.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.textPrimary,
                )
                Text(
                    text = event.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                )
            }
        }
    }
}

@Composable
private fun RamadanTimetableContent(
    uiState: HijriCalendarUiState,
    onStepYear: (Int) -> Unit,
) {
    val colors = IslamicThemeTokens.colors
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = { onStepYear(-1) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = IslamicIcons.ChevronRight,
                    contentDescription = "Previous Ramadan year",
                    tint = colors.textPrimary,
                    modifier = Modifier.rotate(180f),
                )
            }
            Text(
                text = "Ramadan ${uiState.ramadanYear} AH",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = colors.goldAccent,
            )
            IconButton(onClick = { onStepYear(1) }, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = IslamicIcons.ChevronRight,
                    contentDescription = "Next Ramadan year",
                    tint = colors.textPrimary,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Day", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(0.7f))
            Text("Date", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1.1f))
            Text("Sehri (Fajr)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
            Text("Iftar (Maghrib)", style = MaterialTheme.typography.labelSmall, color = colors.textMuted, modifier = Modifier.weight(1.1f), textAlign = TextAlign.End)
        }
        HorizontalDivider(color = colors.outline, modifier = Modifier.padding(horizontal = 20.dp))

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(uiState.ramadanEntries, key = { it.ramadanDay }) { entry ->
                RamadanDayRow(
                    entry = entry,
                    zoneId = uiState.zoneId,
                    use24HourClock = uiState.use24HourClock,
                )
            }
        }
    }
}

@Composable
private fun RamadanDayRow(
    entry: RamadanDayEntry,
    zoneId: ZoneId,
    use24HourClock: Boolean,
) {
    val colors = IslamicThemeTokens.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (entry.isToday) colors.primaryGreen.copy(alpha = 0.16f) else colors.surface,
        border = BorderStroke(1.dp, if (entry.isToday) colors.goldAccent else colors.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${entry.ramadanDay}",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (entry.isToday) colors.goldAccent else colors.textPrimary,
                modifier = Modifier.weight(0.7f),
            )
            Text(
                text = SHORT_DATE_FORMATTER.format(entry.gregorianDate),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.weight(1.1f),
            )
            Text(
                text = formatTime(entry.sehriEpochMillis, zoneId, use24HourClock),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.1f),
            )
            Text(
                text = formatTime(entry.iftarEpochMillis, zoneId, use24HourClock),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.goldAccent,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1.1f),
            )
        }
    }
}

private fun formatTime(epochMillis: Long, zoneId: ZoneId, use24HourClock: Boolean): String =
    (if (use24HourClock) TIME_FORMATTER_24H else TIME_FORMATTER_12H)
        .format(Instant.ofEpochMilli(epochMillis).atZone(zoneId))
