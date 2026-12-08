package com.rahil.islamic.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.rahil.islamic.core.designsystem.icons.IslamicIcons

/**
 * Top-level destinations rendered in the floating bottom navigation pill.
 */
enum class BottomNavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(route = "home", label = "Home", icon = IslamicIcons.Home),
    QURAN(route = "quran", label = "Quran", icon = IslamicIcons.Quran),
    RECITERS(route = "reciters", label = "Reciters", icon = IslamicIcons.Reciters),
    BOOKS(route = "books", label = "Books", icon = IslamicIcons.Books),
    QIBLA(route = "qibla", label = "Qibla", icon = IslamicIcons.Compass),
}

/** Secondary navigation routes outside the 5-tab bottom bar. */
object AppRoutes {
    const val SETTINGS = "settings"
    const val TASBIH = "tasbih"
    const val QURAN_SEARCH = "quran/search"
    const val QURAN_DOWNLOADS = "quran/downloads"
    const val QURAN_READER_SURAH = "quran/reader/surah/{surahId}?ayah={ayahNumber}"
    const val QURAN_READER_JUZ = "quran/reader/juz/{juzNumber}"
    const val RECITER_DETAIL = "reciters/{reciterId}"
    const val HADITH_CHAPTERS = "hadith/{collectionId}"
    const val HADITH_READER = "hadith/{collectionId}/chapter/{chapterNumber}?hadith={targetHadith}"

    fun reciterDetail(reciterId: Int): String = "reciters/$reciterId"
    fun hadithChapters(collectionId: String): String = "hadith/$collectionId"
    fun hadithReader(
        collectionId: String,
        chapterNumber: Int,
        targetHadith: String? = null,
    ): String = "hadith/$collectionId/chapter/$chapterNumber?hadith=${targetHadith ?: "0"}"

    fun quranReaderSurah(surahId: Int, ayahNumber: Int? = null): String =
        if (ayahNumber != null) {
            "quran/reader/surah/$surahId?ayah=$ayahNumber"
        } else {
            "quran/reader/surah/$surahId?ayah=0"
        }

    fun quranReaderJuz(juzNumber: Int): String = "quran/reader/juz/$juzNumber"
}
