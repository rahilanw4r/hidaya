package com.rahil.islamic.feature.quran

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestonePreviewCard(
                badge = "4",
                title = "Offline Quran reader",
                subtitle = "Room-backed dataset in Milestones 4 & 5",
                capabilities = listOf(
                    "114 Surahs and 30 Juz index with 8-point star badges",
                    "Verified Uthmani script rendered with Amiri Quran",
                    "Full-text search across Arabic and downloadable translations",
                    "Ayah-by-ayah and 604-page Mushaf reading modes with bookmarks",
                ),
            )
        }
    }
}
