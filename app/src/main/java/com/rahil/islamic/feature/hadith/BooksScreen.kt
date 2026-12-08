package com.rahil.islamic.feature.hadith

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
 * Books (Hadith library) tab screen.
 * Collections, chapter browsing, and jump-to-number arrive in Milestone 7.
 */
@Composable
fun BooksScreen(modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxSize()) {
        IslamicScreenHeader(
            title = "Books",
            subtitle = "Hadith collections and chapters",
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestoneScaffoldCard(
                badge = "7",
                title = "Hadith library",
                description = "Verified Hadith collections with grading, chapter index, and offline storage arrive in Milestone 7.",
            )
        }
    }
}
