package com.rahil.islamic.domain.repository

import com.rahil.islamic.domain.model.AyahInfo
import com.rahil.islamic.domain.model.AyahSearchHit
import com.rahil.islamic.domain.model.BookmarkItem
import com.rahil.islamic.domain.model.JuzSummary
import com.rahil.islamic.domain.model.KhatamGoal
import com.rahil.islamic.domain.model.ReadingProgress
import com.rahil.islamic.domain.model.SurahInfo
import com.rahil.islamic.domain.model.TranslationPack
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first repository providing Quran surahs, ayahs, search, bookmarks, and reading progress.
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

    /** Streams all Ayahs for [surahId] with bookmark status. */
    fun observeAyahsForSurah(surahId: Int): Flow<List<AyahInfo>>

    /** Streams all Ayahs belonging to [juzNumber]. */
    fun observeAyahsForJuz(juzNumber: Int): Flow<List<AyahInfo>>

    /** Streams the latest reading progress entry. */
    fun observeReadingProgress(): Flow<ReadingProgress?>

    /** Streams today's Khatam goal and pages read. */
    fun observeKhatamGoal(): Flow<KhatamGoal>

    /** Streams available translation packs (bundled and planned downloadable packs). */
    fun observeTranslationPacks(): Flow<List<TranslationPack>>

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

    /** Searches Ayah text across Arabic (diacritic-normalized) and English translation. */
    suspend fun searchAyahs(rawQuery: String, normalizedArabicQuery: String): List<AyahSearchHit>
}
