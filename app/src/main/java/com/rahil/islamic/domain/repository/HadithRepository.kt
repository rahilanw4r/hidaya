package com.rahil.islamic.domain.repository

import com.rahil.islamic.domain.model.HadithChapterInfo
import com.rahil.islamic.domain.model.HadithCollectionInfo
import com.rahil.islamic.domain.model.HadithItem
import kotlinx.coroutines.flow.Flow

/**
 * Offline-first repository providing Hadith collections, chapters, jump-by-number,
 * bookmarks, and collection pack cleanup.
 */
interface HadithRepository {
    /** Ensures bundled Hadith index and 40 Nawawi collection are imported into Room. */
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

    /** Fetches and caches a single chapter from hadith-api if not yet in Room. */
    suspend fun ensureChapterLoaded(collectionId: String, chapterNumber: Int): Result<Unit>

    /** Looks up a Hadith by collection and number in Room, fetching from hadith-api if absent. */
    suspend fun jumpToHadith(collectionId: String, hadithNumber: String): Result<HadithItem>

    /** Toggles bookmark status for [hadith]. */
    suspend fun toggleBookmark(hadith: HadithItem)

    /** Deletes downloaded Hadiths for a non-bundled collection. */
    suspend fun deleteOfflineCollection(collectionId: String)
}
