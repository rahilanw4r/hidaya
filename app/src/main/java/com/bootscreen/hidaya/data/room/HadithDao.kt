package com.bootscreen.hidaya.data.room

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class HadithWithMetaRow(
    @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    val collectionName: String,
    @ColumnInfo(name = "chapter_number") val chapterNumber: Int,
    val chapterTitle: String,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "text_arabic") val textArabic: String,
    @ColumnInfo(name = "text_english") val textEnglish: String,
    val grading: String,
    val isBookmarked: Boolean,
    val narrator: String,
    @ColumnInfo(name = "reference_text") val referenceText: String,
    @ColumnInfo(name = "translation_source") val translationSource: String,
)

@Dao
interface HadithDao {

    @Query("SELECT COUNT(*) FROM hadith_collections")
    suspend fun getCollectionCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCollections(collections: List<HadithCollectionEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertChapters(chapters: List<HadithChapterEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHadiths(hadiths: List<HadithEntity>)

    @Transaction
    suspend fun importInitialCatalog(
        collections: List<HadithCollectionEntity>,
        chapters: List<HadithChapterEntity>,
        nawawiHadiths: List<HadithEntity>,
    ) {
        insertCollections(collections)
        insertChapters(chapters)
        insertHadiths(nawawiHadiths)
    }

    @Query(
        """
        SELECT * FROM hadith_collections
        ORDER BY is_bundled DESC,
                 CASE id
                     WHEN 'nawawi' THEN 1
                     WHEN 'riyad_assalihin' THEN 2
                     WHEN 'bukhari' THEN 3
                     WHEN 'muslim' THEN 4
                     WHEN 'abudawud' THEN 5
                     WHEN 'tirmidhi' THEN 6
                     WHEN 'nasai' THEN 7
                     WHEN 'ibnmajah' THEN 8
                     WHEN 'malik' THEN 9
                     WHEN 'ahmed' THEN 10
                     WHEN 'darimi' THEN 11
                     WHEN 'aladab_almufrad' THEN 12
                     WHEN 'shamail_muhammadiyah' THEN 13
                     WHEN 'mishkat_almasabih' THEN 14
                     WHEN 'bulugh_almaram' THEN 15
                     WHEN 'qudsi' THEN 16
                     WHEN 'dehlawi' THEN 17
                     ELSE 99
                 END ASC,
                 name ASC
        """,
    )
    fun observeCollections(): Flow<List<HadithCollectionEntity>>

    @Query("SELECT * FROM hadith_collections WHERE id = :collectionId LIMIT 1")
    fun observeCollection(collectionId: String): Flow<HadithCollectionEntity?>

    @Query("SELECT * FROM hadith_collections WHERE id = :collectionId LIMIT 1")
    suspend fun getCollection(collectionId: String): HadithCollectionEntity?

    @Query("UPDATE hadith_collections SET is_downloaded = :downloaded WHERE id = :collectionId")
    suspend fun updateCollectionDownloaded(collectionId: String, downloaded: Boolean)

    @Query("SELECT * FROM hadith_chapters WHERE collection_id = :collectionId ORDER BY chapter_number ASC")
    fun observeChapters(collectionId: String): Flow<List<HadithChapterEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM hadiths
        WHERE collection_id = :collectionId AND chapter_number = :chapterNumber
        """,
    )
    suspend fun countHadithsInChapter(collectionId: String, chapterNumber: Int): Int

    @Query(
        """
        SELECT h.hadith_key,
               h.collection_id,
               c.name AS collectionName,
               h.chapter_number,
               COALESCE(ch.title, 'Book ' || h.chapter_number) AS chapterTitle,
               h.hadith_number,
               h.text_arabic,
               h.text_english,
               h.grading,
               CASE WHEN b.hadith_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked,
               h.narrator,
               h.reference_text,
               h.translation_source
        FROM hadiths h
        INNER JOIN hadith_collections c ON h.collection_id = c.id
        LEFT JOIN hadith_chapters ch ON h.collection_id = ch.collection_id AND h.chapter_number = ch.chapter_number
        LEFT JOIN hadith_bookmarks b ON h.hadith_key = b.hadith_key
        WHERE h.collection_id = :collectionId AND h.chapter_number = :chapterNumber
        ORDER BY h.hadith_sort ASC
        """,
    )
    fun observeChapterHadiths(collectionId: String, chapterNumber: Int): Flow<List<HadithWithMetaRow>>

    @Query(
        """
        SELECT h.hadith_key,
               h.collection_id,
               c.name AS collectionName,
               h.chapter_number,
               COALESCE(ch.title, 'Book ' || h.chapter_number) AS chapterTitle,
               h.hadith_number,
               h.text_arabic,
               h.text_english,
               h.grading,
               CASE WHEN b.hadith_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked,
               h.narrator,
               h.reference_text,
               h.translation_source
        FROM hadiths h
        INNER JOIN hadith_collections c ON h.collection_id = c.id
        LEFT JOIN hadith_chapters ch ON h.collection_id = ch.collection_id AND h.chapter_number = ch.chapter_number
        LEFT JOIN hadith_bookmarks b ON h.hadith_key = b.hadith_key
        WHERE h.hadith_key = :hadithKey
        LIMIT 1
        """,
    )
    fun observeHadithByKey(hadithKey: String): Flow<HadithWithMetaRow?>

    @Query(
        """
        SELECT h.hadith_key,
               h.collection_id,
               c.name AS collectionName,
               h.chapter_number,
               COALESCE(ch.title, 'Book ' || h.chapter_number) AS chapterTitle,
               h.hadith_number,
               h.text_arabic,
               h.text_english,
               h.grading,
               CASE WHEN b.hadith_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked,
               h.narrator,
               h.reference_text,
               h.translation_source
        FROM hadiths h
        INNER JOIN hadith_collections c ON h.collection_id = c.id
        LEFT JOIN hadith_chapters ch ON h.collection_id = ch.collection_id AND h.chapter_number = ch.chapter_number
        LEFT JOIN hadith_bookmarks b ON h.hadith_key = b.hadith_key
        WHERE h.collection_id = :collectionId AND h.hadith_number = :hadithNumber
        LIMIT 1
        """,
    )
    suspend fun findHadithByNumber(collectionId: String, hadithNumber: String): HadithWithMetaRow?

    @Query(
        """
        SELECT h.hadith_key,
               h.collection_id,
               c.name AS collectionName,
               h.chapter_number,
               COALESCE(ch.title, 'Book ' || h.chapter_number) AS chapterTitle,
               h.hadith_number,
               h.text_arabic,
               h.text_english,
               h.grading,
               CASE WHEN b.hadith_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked,
               h.narrator,
               h.reference_text,
               h.translation_source
        FROM hadiths h
        INNER JOIN hadith_collections c ON h.collection_id = c.id
        LEFT JOIN hadith_chapters ch ON h.collection_id = ch.collection_id AND h.chapter_number = ch.chapter_number
        LEFT JOIN hadith_bookmarks b ON h.hadith_key = b.hadith_key
        WHERE (:collectionId IS NULL OR h.collection_id = :collectionId)
          AND (
              h.text_english LIKE '%' || :query || '%'
              OR h.text_arabic LIKE '%' || :query || '%'
              OR h.narrator LIKE '%' || :query || '%'
              OR h.hadith_number = :query
              OR COALESCE(ch.title, '') LIKE '%' || :query || '%'
          )
        ORDER BY h.collection_id ASC, h.hadith_sort ASC
        LIMIT 80
        """,
    )
    suspend fun searchHadiths(query: String, collectionId: String?): List<HadithWithMetaRow>

    @Query(
        """
        SELECT h.hadith_key,
               h.collection_id,
               c.name AS collectionName,
               h.chapter_number,
               COALESCE(ch.title, 'Book ' || h.chapter_number) AS chapterTitle,
               h.hadith_number,
               h.text_arabic,
               h.text_english,
               h.grading,
               1 AS isBookmarked,
               h.narrator,
               h.reference_text,
               h.translation_source
        FROM hadith_bookmarks b
        INNER JOIN hadiths h ON b.hadith_key = h.hadith_key
        INNER JOIN hadith_collections c ON h.collection_id = c.id
        LEFT JOIN hadith_chapters ch ON h.collection_id = ch.collection_id AND h.chapter_number = ch.chapter_number
        ORDER BY b.added_at DESC
        """,
    )
    fun observeBookmarks(): Flow<List<HadithWithMetaRow>>

    @Query("SELECT EXISTS(SELECT 1 FROM hadith_bookmarks WHERE hadith_key = :hadithKey)")
    suspend fun isBookmarked(hadithKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: HadithBookmarkEntity)

    @Query("DELETE FROM hadith_bookmarks WHERE hadith_key = :hadithKey")
    suspend fun deleteBookmark(hadithKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingHistory(entity: HadithHistoryEntity)

    @Query("SELECT * FROM hadith_history WHERE id = 1 LIMIT 1")
    fun observeReadingHistory(): Flow<HadithHistoryEntity?>

    @Query("DELETE FROM hadiths WHERE collection_id = :collectionId")
    suspend fun deleteHadithsForCollection(collectionId: String)
}
