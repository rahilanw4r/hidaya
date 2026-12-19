package com.bootscreen.hidaya.feature.quran

import androidx.annotation.StringRes
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.domain.model.AyahSearchHit
import com.bootscreen.hidaya.domain.model.BookmarkItem
import com.bootscreen.hidaya.domain.model.JuzSummary
import com.bootscreen.hidaya.domain.model.KhatamGoal
import com.bootscreen.hidaya.domain.model.ReadingProgress
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.model.TranslationPack

/** Tabs displayed on the main Quran screen. */
enum class QuranTab(val label: String, @param:StringRes val labelRes: Int) {
    SURAHS("Surahs", R.string.quran_tab_surahs),
    JUZ("Juz", R.string.quran_tab_juz),
    FAVOURITES("Favourites", R.string.quran_tab_favourites),
    BOOKMARKS("Bookmarks", R.string.quran_tab_bookmarks),
}

/** Immutable UI state for [QuranScreen]. */
data class QuranUiState(
    val isImporting: Boolean = true,
    val selectedTab: QuranTab = QuranTab.SURAHS,
    val surahs: List<SurahInfo> = emptyList(),
    val juzList: List<JuzSummary> = emptyList(),
    val favouriteSurahs: List<SurahInfo> = emptyList(),
    val bookmarks: List<BookmarkItem> = emptyList(),
    val readingProgress: ReadingProgress? = null,
    val khatamGoal: KhatamGoal = KhatamGoal(dailyPagesTarget = 4, pagesReadToday = 0),
    val translationPacks: List<TranslationPack> = emptyList(),
)

/** Immutable UI state for [QuranSearchScreen]. */
data class QuranSearchUiState(
    val query: String = "",
    val isSearching: Boolean = false,
    val directAyahJump: AyahSearchHit? = null,
    val directJuzJump: Int? = null,
    val directPageJump: AyahSearchHit? = null,
    val matchingSurahs: List<SurahInfo> = emptyList(),
    val matchingAyahs: List<AyahSearchHit> = emptyList(),
)
