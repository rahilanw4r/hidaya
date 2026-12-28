package com.bootscreen.hidaya.core.navigation

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.bootscreen.hidaya.R
import com.bootscreen.hidaya.core.designsystem.icons.IslamicIcons

/**
 * Top-level destinations rendered in the floating bottom navigation pill.
 */
enum class BottomNavDestination(
    val route: String,
    @param:StringRes val labelRes: Int,
    val icon: ImageVector,
) {
    HOME(route = "home", labelRes = R.string.nav_home, icon = IslamicIcons.Home),
    QURAN(route = "quran", labelRes = R.string.nav_quran, icon = IslamicIcons.Quran),
    QIBLA(route = "qibla", labelRes = R.string.nav_qibla, icon = IslamicIcons.Compass),
    RECITERS(route = "reciters", labelRes = R.string.nav_reciters, icon = IslamicIcons.Reciters),
    BOOKS(route = "books", labelRes = R.string.nav_books, icon = IslamicIcons.Books),
}

/** Secondary navigation routes outside the primary bottom navigation bar. */
object AppRoutes {
    const val SETTINGS = "settings"
    const val HIDAYA_GUIDE = "guide"
    const val FIQH_PREFERENCE = "settings/fiqh"
    const val SALAH_GUIDE = "tools/salah_guide"
    const val PRO_UPGRADE = "pro/upgrade"
    const val PRIVACY_POLICY = "settings/privacy"
    const val QURAN_REMINDERS = "quran/reminders"
    const val TASBIH = "tasbih"
    const val TOOLS_HUB = "tools"
    const val ADHKAR = "tools/adhkar"
    const val HISNUL_MUSLIM = "tools/hisnul_muslim"
    const val SUKOON = "tools/sukoon"
    const val SUNNI_SCHOOLS = "tools/sunni_schools"
    const val NEARBY_MOSQUES = "tools/nearby_mosques"
    const val NAMES_OF_ALLAH = "tools/names"
    const val ZAKAT = "tools/zakat"
    const val HIJRI_CALENDAR = "tools/calendar?tab={tab}"
    const val QURAN_SEARCH = "quran/search?q={query}"
    const val QURAN_DOWNLOADS = "quran/downloads"
    const val QURAN_READER_SURAH = "quran/reader/surah/{surahId}?ayah={ayahNumber}"
    const val QURAN_READER_JUZ = "quran/reader/juz/{juzNumber}"
    const val RECITER_DETAIL = "reciters/{reciterId}"
    const val HADITH_CHAPTERS = "hadith/{collectionId}"
    const val HADITH_READER = "hadith/{collectionId}/chapter/{chapterNumber}?hadith={targetHadith}"
    const val HADITH_SEARCH = "hadith/search"

    fun hijriCalendar(ramadanTab: Boolean = false): String =
        if (ramadanTab) "tools/calendar?tab=ramadan" else "tools/calendar?tab=hijri"

    fun quranReaderSurah(surahId: Int, ayahNumber: Int? = null): String =
        if (ayahNumber != null) {
            "quran/reader/surah/$surahId?ayah=$ayahNumber"
        } else {
            "quran/reader/surah/$surahId?ayah=0"
        }

    fun quranSearch(query: String? = null): String =
        if (!query.isNullOrBlank()) {
            "quran/search?q=${android.net.Uri.encode(query)}"
        } else {
            "quran/search?q="
        }

    fun quranReaderJuz(juzNumber: Int): String = "quran/reader/juz/$juzNumber"
    fun reciterDetail(reciterId: Int): String = "reciters/$reciterId"
    fun hadithChapters(collectionId: String): String = "hadith/$collectionId"
    fun hadithReader(
        collectionId: String,
        chapterNumber: Int,
        targetHadith: String? = null,
    ): String = "hadith/$collectionId/chapter/$chapterNumber?hadith=${targetHadith ?: "0"}"
}
