package com.rahil.islamic.feature.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.MilestoneScaffoldCard
import com.rahil.islamic.core.designsystem.icons.IslamicIcons

/**
 * Home tab screen.
 * Prayer times, daily reminders, and quick actions will be wired in Milestone 3.
 */
@Composable
fun HomeScreen(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Home",
            subtitle = "Daily prayers and quick access",
            actionIcon = IslamicIcons.Settings,
            actionContentDescription = "Open settings",
            onActionClick = onOpenSettings,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "3",
                title = "Prayer times",
                description = "On-device Adhan calculation, live next-prayer countdown, and Hijri date arrive in Milestone 3.",
            )
        }
    }
}
