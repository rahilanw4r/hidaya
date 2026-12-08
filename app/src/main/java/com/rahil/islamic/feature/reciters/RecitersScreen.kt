package com.rahil.islamic.feature.reciters

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rahil.islamic.core.designsystem.components.IslamicScreenHeader
import com.rahil.islamic.core.designsystem.components.MilestonePreviewCard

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestonePreviewCard(
                badge = "6",
                title = "Background tilawah player",
                subtitle = "Media3 ExoPlayer & offline packs in Milestone 6",
                capabilities = listOf(
                    "Reciters grouped by region with favourites and search",
                    "Background MediaSession playback with lockscreen controls",
                    "Playback speed, surah repeat, and sleep timer",
                    "Offline surah audio downloads managed via WorkManager",
                ),
            )
        }
    }
}
