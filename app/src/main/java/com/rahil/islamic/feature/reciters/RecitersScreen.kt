package com.rahil.islamic.feature.reciters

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
 * Reciters tab screen.
 * Audio playback, Media3 service, and offline recitations arrive in Milestone 6.
 */
@Composable
fun RecitersScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Reciters",
            subtitle = "Tilawah and offline audio library",
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "6",
                title = "Background audio",
                description = "Reciter directory, Media3 ExoPlayer service, sleep timer, and offline surah downloads arrive in Milestone 6.",
            )
        }
    }
}
