package com.bootscreen.hidaya.domain.repository

import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.AyahSearchHit
import com.bootscreen.hidaya.domain.model.BookmarkItem
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.JuzSummary
import com.bootscreen.hidaya.domain.model.KhatamGoal
import com.bootscreen.hidaya.domain.model.MushafLine
import com.bootscreen.hidaya.domain.model.OfflineContentPack
import com.bootscreen.hidaya.domain.model.ReadingProgress
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.model.TranslationPack
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first repository providing Quran surahs, ayahs, Mushaf pages, search,
 * bookmarks, reading progress, and downloaded packs.
 */
interface QuranRepository {
    /** Ensures the bundled verified Quran dataset has been imported into Room. */
    suspend fun ensureInitialized()

    /** Streams all 114 Surahs with favourite state. */
    fun observeSurahs(): Flow<List<SurahInfo>>

    /** Streams a single Surah's metadata. */
    fun observeSurah(surahId: Int): Flow<SurahInfo?>

    /** Streams the 30 Juz summaries. */
    fun observeJuzSummaries(): Flow<List<JuzSummary>>

    /** Streams user-favourited Surahs. */
    fun observeFavouriteSurahs(): Flow<List<SurahInfo>>

    /** Streams bookmarked Ayahs. */
    fun observeBookmarks(): Flow<List<BookmarkItem>>

    /** Streams all 6,236 Ayahs across Surahs 1..114 in canonical order for continuous reading. */
    fun observeAllAyahs(): Flow<List<AyahInfo>>

    /** Streams all Ayahs for [surahId] with bookmark status and active translation. */
    fun observeAyahsForSurah(surahId: Int): Flow<List<AyahInfo>>

    /** Streams all Ayahs belonging to [juzNumber]. */
    fun observeAyahsForJuz(juzNumber: Int): Flow<List<AyahInfo>>

    /** Streams all Ayahs appearing on Madani Mushaf [pageNumber] (`1..604`). */
    fun observeAyahsForPage(pageNumber: Int): Flow<List<AyahInfo>>

    /** Streams downloaded 15-line Madani Mushaf layout lines for [pageNumber], if downloaded. */
    fun observeMushafLinesForPage(pageNumber: Int): Flow<List<MushafLine>>

    /** Streams the latest reading progress entry. */
    fun observeReadingProgress(): Flow<ReadingProgress?>

    /** Streams today's Khatam goal and pages read. */
    fun observeKhatamGoal(): Flow<KhatamGoal>

    /** Streams available translation packs (bundled and WorkManager-downloadable). */
    fun observeTranslationPacks(): Flow<List<TranslationPack>>

    /** Streams study packs (Tajweed script, 15-line Madani Mushaf). */
    fun observeOfflineContentPacks(): Flow<List<OfflineContentPack>>

    /** Activates a downloaded translation pack for the reader and search. */
    suspend fun selectTranslationPack(packId: String)

    /** Removes a downloaded translation pack and reverts to English if it was active. */
    suspend fun deleteTranslationPack(packId: String)

    /** Toggles whether a downloaded study pack (e.g. Tajweed colours) is active. */
    suspend fun setOfflinePackEnabled(packId: String, enabled: Boolean)

    /** Removes downloaded data for [packId]. */
    suspend fun deleteOfflineContentPack(packId: String)

    /** Toggles whether [surahId] is marked as favourite. */
    suspend fun toggleSurahFavourite(surahId: Int)

    /** Toggles bookmark state for an Ayah. */
    suspend fun toggleAyahBookmark(ayahKey: String, surahId: Int, ayahNumber: Int)

    /** Persists the user's current reading position and updates daily page progress. */
    suspend fun updateReadingProgress(surahId: Int, ayahNumber: Int, pageNumber: Int)

    /** Updates the daily Khatam page target. */
    suspend fun setDailyKhatamTarget(pages: Int)

    /** Looks up a single Ayah by Surah and Ayah number (`2:255`). */
    suspend fun findAyahReference(surahId: Int, ayahNumber: Int): AyahSearchHit?

    /** Finds the first Ayah appearing on Madani Mushaf [pageNumber] (`1..604`). */
    suspend fun findFirstAyahOnPage(pageNumber: Int): AyahSearchHit?

    /** Searches Surahs by English name, meaning, or number. */
    suspend fun searchSurahs(query: String): List<SurahInfo>

    /** Searches Ayah text across Arabic (diacritic-normalized) and translations. */
    suspend fun searchAyahs(rawQuery: String, normalizedArabicQuery: String): List<AyahSearchHit>

    /** Returns all 6,236 canonical Ayah keys (`"surah:ayah"`). */
    suspend fun getAllAyahKeysOrdered(): List<String>

    /**
     * Loads a single verified Ayah with its English translation, optional localized/pack translation,
     * source attribution, and bookmark state.
     */
    suspend fun getDailyAyahByKey(
        ayahKey: String,
        preferredPackId: String? = null,
        fallbackLanguageName: String? = null,
    ): DailyAyah?
}
