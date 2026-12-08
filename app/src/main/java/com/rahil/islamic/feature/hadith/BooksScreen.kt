package com.rahil.islamic.feature.hadith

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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MilestonePreviewCard(
                badge = "7",
                title = "Verified Hadith library",
                subtitle = "Major collections arriving in Milestone 7",
                capabilities = listOf(
                    "Sahih al-Bukhari, Sahih Muslim, Abu Dawud, Tirmidhi, Nasa'i, Ibn Majah",
                    "Chapter browsing, grading metadata, and jump-to-hadith number",
                    "Saved bookmarks and offline collection packs",
                ),
            )
        }
    }
}
