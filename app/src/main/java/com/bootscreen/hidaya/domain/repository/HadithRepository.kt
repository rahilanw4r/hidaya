package com.bootscreen.hidaya.domain.repository

import com.bootscreen.hidaya.domain.model.HadithChapterInfo
import com.bootscreen.hidaya.domain.model.HadithCollectionInfo
import com.bootscreen.hidaya.domain.model.HadithItem
import com.bootscreen.hidaya.domain.model.HadithReadingHistory
import kotlinx.coroutines.flow.Flow

/**
 * Extensible repository interface for multi-source verified Hadith collections,
 * chapter pagination, search, bookmarks, reading history, and offline management.
 */
interface HadithRepository {
    /** Ensures bundled Hadith catalogs (Kutub al-Sittah, Nine Books, Riyad as-Salihin, Forties) are imported. */
    suspend fun ensureInitialized()

    /** Streams all Hadith collections with offline download status. */
    fun observeCollections(): Flow<List<HadithCollectionInfo>>

    /** Streams a single collection's metadata. */
    fun observeCollection(collectionId: String): Flow<HadithCollectionInfo?>

    /** Streams chapters for [collectionId]. */
    fun observeChapters(collectionId: String): Flow<List<HadithChapterInfo>>

    /** Streams Hadiths belonging to [collectionId] and [chapterNumber]. */
    fun observeChapterHadiths(collectionId: String, chapterNumber: Int): Flow<List<HadithItem>>

    /** Streams a single Hadith by its [hadithKey]. */
    fun observeHadithByKey(hadithKey: String): Flow<HadithItem?>

    /** Streams all bookmarked Hadiths. */
    fun observeBookmarks(): Flow<List<HadithItem>>

    /** Streams the user's latest Hadith reading history item for quick resume. */
    fun observeReadingHistory(): Flow<HadithReadingHistory?>

    /** Records the latest opened chapter/hadith in Room reading history. */
    suspend fun recordReadingHistory(
        collectionId: String,
        collectionName: String,
        chapterNumber: Int,
        chapterTitle: String,
        hadithNumber: String,
    )

    /** Fetches and caches a single chapter (or full book for single-file sources) into Room. */
    suspend fun ensureChapterLoaded(collectionId: String, chapterNumber: Int): Result<Unit>

    /** Looks up a Hadith by collection and number in Room, fetching from network if absent. */
    suspend fun jumpToHadith(collectionId: String, hadithNumber: String): Result<HadithItem>

    /** Searches offline Room Hadiths across Arabic, English, Narrator, Chapter, and Number. */
    suspend fun searchHadiths(query: String, collectionIdFilter: String? = null): List<HadithItem>

    /** Toggles bookmark status for [hadith]. */
    suspend fun toggleBookmark(hadith: HadithItem)

    /** Deletes downloaded Hadiths for a non-bundled collection. */
    suspend fun deleteOfflineCollection(collectionId: String)
}
