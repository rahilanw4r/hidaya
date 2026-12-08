package com.rahil.islamic.feature.settings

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
 * Settings screen reachable from the Home header.
 * Theme, prayer calculation rules, location, and downloads preferences arrive in Milestone 8.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Settings",
            subtitle = "Appearance, prayer, and storage",
            navigationIcon = IslamicIcons.ArrowLeft,
            navigationContentDescription = "Navigate back",
            onNavigationClick = onBack,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "8",
                title = "Preferences",
                description = "Appearance mode, prayer calculation method, madhab, and offline downloads management arrive in Milestone 8.",
            )
        }
    }
}
