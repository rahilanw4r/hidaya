package com.rahil.islamic.feature.quran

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
 * Quran tab screen.
 * Surah/Juz lists, search, bookmarks, and ayah-mode reader arrive in Milestone 4.
 */
@Composable
fun QuranScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Quran",
            subtitle = "Surahs, juz, bookmarks, and reader",
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "4",
                title = "Offline Quran reader",
                description = "Room-backed Uthmani script, search, progress tracking, and downloadable translations arrive in Milestones 4 and 5.",
            )
        }
    }
}
