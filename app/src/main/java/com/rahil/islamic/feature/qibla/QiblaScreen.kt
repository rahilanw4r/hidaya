package com.rahil.islamic.feature.qibla

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.MilestoneScaffoldCard

/**
 * Qibla tab screen (Milestone 1 shell placeholder, replaced in Milestone 2).
 */
@Composable
fun QiblaScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Qibla",
            subtitle = "Direction and distance to the Kaaba",
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "2",
                title = "Qibla compass",
                description = "Live rotation-vector compass, Kaaba bearing and distance, and alignment haptics arrive next in Milestone 2.",
            )
        }
    }
}
