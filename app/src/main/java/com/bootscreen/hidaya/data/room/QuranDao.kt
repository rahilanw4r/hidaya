package com.bootscreen.hidaya.data.room

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class SurahWithFavouriteRow(
    val id: Int,
    @ColumnInfo(name = "name_arabic") val nameArabic: String,
    @ColumnInfo(name = "name_english") val nameEnglish: String,
    val meaning: String,
    @ColumnInfo(name = "revelation_place") val revelationPlace: String,
    @ColumnInfo(name = "bismillah_pre") val bismillahPre: Boolean,
    @ColumnInfo(name = "start_page") val startPage: Int,
    @ColumnInfo(name = "end_page") val endPage: Int,
    @ColumnInfo(name = "ayah_count") val ayahCount: Int,
    val isFavourite: Boolean,
)

data class AyahWithBookmarkRow(
    @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "juz_number") val juzNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "text_tajweed") val textTajweed: String?,
    @ColumnInfo(name = "translation_text") val translationText: String,
    val isBookmarked: Boolean,
)

data class JuzSummaryRow(
    val juzNumber: Int,
    val startSurahId: Int,
    val startSurahName: String,
    val startAyahNumber: Int,
    val ayahCount: Int,
)

data class BookmarkWithAyahRow(
    @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    val surahNameEnglish: String,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "translation_en") val translationEn: String,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

data class AyahSearchRow(
    @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    val surahNameEnglish: String,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "juz_number") val juzNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "translation_en") val translationEn: String,
)

data class DailyAyahRow(
    @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "translation_en") val translationEn: String,
    val isBookmarked: Boolean,
)

data class ReadingProgressRow(
    @ColumnInfo(name = "surah_id") val surahId: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    val totalAyahsInSurah: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
)

@Dao
interface QuranDao {

    @Query("SELECT COUNT(*) FROM surahs")
    suspend fun getSurahCount(): Int

    @Query("SELECT COUNT(*) FROM ayahs")
    suspend fun getAyahCount(): Int

    @Query("SELECT COUNT(*) FROM offline_content_packs")
    suspend fun getOfflinePackCount(): Int

    @Query("SELECT COUNT(*) FROM translation_packs WHERE resource_id > 0")
    suspend fun getPopulatedTranslationCatalogCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTranslationPacks(packs: List<TranslationPackEntity>)

    @Query("UPDATE translation_packs SET resource_id = :resourceId, name = :name, language = :language, author = :author WHERE id = :id")
    suspend fun updateTranslationPackMetadata(
        id: String,
        resourceId: Int,
        name: String,
        language: String,
        author: String,
    )

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertOfflineContentPacks(packs: List<OfflineContentPackEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKhatamGoalIfMissing(goal: KhatamGoalEntity)

    @Transaction
    suspend fun importBundle(
        surahs: List<SurahEntity>,
        ayahs: List<AyahEntity>,
        packs: List<TranslationPackEntity>,
        offlinePacks: List<OfflineContentPackEntity>,
        defaultGoal: KhatamGoalEntity,
    ) {
        insertSurahs(surahs)
        insertAyahs(ayahs)
        insertTranslationPacks(packs)
        insertOfflineContentPacks(offlinePacks)
        insertKhatamGoalIfMissing(defaultGoal)
    }

    @Transaction
    suspend fun syncPackCatalogs(
        packs: List<TranslationPackEntity>,
        offlinePacks: List<OfflineContentPackEntity>,
    ) {
        insertTranslationPacks(packs)
        packs.forEach { pack ->
            updateTranslationPackMetadata(
                id = pack.id,
                resourceId = pack.resourceId,
                name = pack.name,
                language = pack.language,
                author = pack.author,
            )
        }
        insertOfflineContentPacks(offlinePacks)
    }

    @Query("SELECT ayah_key FROM ayahs ORDER BY surah_id ASC, ayah_number ASC")
    suspend fun getAllAyahKeysOrdered(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahTranslations(rows: List<AyahTranslationEntity>)

    @Query("DELETE FROM ayah_translations WHERE pack_id = :packId")
    suspend fun deleteTranslationsForPack(packId: String)

    @Query("UPDATE translation_packs SET is_downloaded = :downloaded, is_enabled = :enabled WHERE id = :packId")
    suspend fun updateTranslationPackStatus(packId: String, downloaded: Boolean, enabled: Boolean)

    @Query("UPDATE translation_packs SET is_enabled = (id = :packId)")
    suspend fun setActiveTranslationPack(packId: String)

    @Query("SELECT * FROM translation_packs WHERE id = :packId LIMIT 1")
    suspend fun getTranslationPack(packId: String): TranslationPackEntity?

    @Query("SELECT * FROM translation_packs WHERE is_enabled = 1 AND is_downloaded = 1 AND is_bundled = 0 LIMIT 1")
    suspend fun getEnabledCustomTranslationPack(): TranslationPackEntity?

    @Query("SELECT * FROM translation_packs WHERE language = :language AND is_downloaded = 1 LIMIT 1")
    suspend fun getDownloadedPackForLanguage(language: String): TranslationPackEntity?

    @Query("SELECT text FROM ayah_translations WHERE pack_id = :packId AND ayah_key = :ayahKey LIMIT 1")
    suspend fun getTranslationTextForPack(packId: String, ayahKey: String): String?

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               a.ayah_number,
               s.name_english AS surahNameEnglish,
               s.name_arabic AS surahNameArabic,
               a.text_uthmani,
               a.translation_en,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        WHERE a.ayah_key = :ayahKey
        LIMIT 1
        """,
    )
    suspend fun getDailyAyahRow(ayahKey: String): DailyAyahRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTajweedAyahs(rows: List<AyahTajweedEntity>)

    @Query("DELETE FROM ayah_tajweed")
    suspend fun deleteAllTajweedAyahs()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMushafLines(rows: List<MushafLineEntity>)

    @Query("DELETE FROM mushaf_lines")
    suspend fun deleteAllMushafLines()

    @Query("UPDATE offline_content_packs SET is_downloaded = :downloaded, is_enabled = :enabled WHERE id = :packId")
    suspend fun updateOfflinePackStatus(packId: String, downloaded: Boolean, enabled: Boolean)

    @Query("UPDATE offline_content_packs SET is_enabled = :enabled WHERE id = :packId")
    suspend fun setOfflinePackEnabled(packId: String, enabled: Boolean)

    @Query("SELECT * FROM offline_content_packs ORDER BY id ASC")
    fun observeOfflineContentPacks(): Flow<List<OfflineContentPackEntity>>

    @Query(
        """
        SELECT s.*,
               CASE WHEN f.surah_id IS NOT NULL THEN 1 ELSE 0 END AS isFavourite
        FROM surahs s
        LEFT JOIN favourite_surahs f ON s.id = f.surah_id
        ORDER BY s.id ASC
        """,
    )
    fun observeSurahs(): Flow<List<SurahWithFavouriteRow>>

    @Query(
        """
        SELECT s.*,
               CASE WHEN f.surah_id IS NOT NULL THEN 1 ELSE 0 END AS isFavourite
        FROM surahs s
        LEFT JOIN favourite_surahs f ON s.id = f.surah_id
        WHERE s.id = :surahId
        LIMIT 1
        """,
    )
    fun observeSurah(surahId: Int): Flow<SurahWithFavouriteRow?>

    @Query(
        """
        SELECT s.*, 1 AS isFavourite
        FROM surahs s
        INNER JOIN favourite_surahs f ON s.id = f.surah_id
        ORDER BY s.id ASC
        """,
    )
    fun observeFavouriteSurahs(): Flow<List<SurahWithFavouriteRow>>

    @Query(
        """
        SELECT a.juz_number AS juzNumber,
               a.surah_id AS startSurahId,
               s.name_english AS startSurahName,
               a.ayah_number AS startAyahNumber,
               counts.ayahCount AS ayahCount
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        INNER JOIN (
            SELECT juz_number,
                   MIN(surah_id * 1000 + ayah_number) AS first_pos,
                   COUNT(*) AS ayahCount
            FROM ayahs
            GROUP BY juz_number
        ) counts ON a.juz_number = counts.juz_number
            AND (a.surah_id * 1000 + a.ayah_number) = counts.first_pos
        ORDER BY a.juz_number ASC
        """,
    )
    fun observeJuzSummaries(): Flow<List<JuzSummaryRow>>

    @Query(
        """
        SELECT b.ayah_key,
               b.surah_id,
               s.name_english AS surahNameEnglish,
               b.ayah_number,
               a.page_number,
               a.text_uthmani,
               a.translation_en,
               b.added_at
        FROM bookmarks b
        INNER JOIN ayahs a ON b.ayah_key = a.ayah_key
        INNER JOIN surahs s ON b.surah_id = s.id
        ORDER BY b.added_at DESC
        """,
    )
    fun observeBookmarks(): Flow<List<BookmarkWithAyahRow>>

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               a.ayah_number,
               a.juz_number,
               a.page_number,
               a.text_uthmani,
               t.text_uthmani_tajweed AS text_tajweed,
               COALESCE(tr.text, a.translation_en) AS translation_text,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        LEFT JOIN ayah_tajweed t ON a.ayah_key = t.ayah_key
        LEFT JOIN translation_packs tp ON tp.is_enabled = 1 AND tp.is_downloaded = 1 AND tp.is_bundled = 0
        LEFT JOIN ayah_translations tr ON tr.pack_id = tp.id AND tr.ayah_key = a.ayah_key
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        """,
    )
    fun observeAllAyahs(): Flow<List<AyahWithBookmarkRow>>

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               a.ayah_number,
               a.juz_number,
               a.page_number,
               a.text_uthmani,
               t.text_uthmani_tajweed AS text_tajweed,
               COALESCE(tr.text, a.translation_en) AS translation_text,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        LEFT JOIN ayah_tajweed t ON a.ayah_key = t.ayah_key
        LEFT JOIN translation_packs tp ON tp.is_enabled = 1 AND tp.is_downloaded = 1 AND tp.is_bundled = 0
        LEFT JOIN ayah_translations tr ON tr.pack_id = tp.id AND tr.ayah_key = a.ayah_key
        WHERE a.surah_id = :surahId
        ORDER BY a.ayah_number ASC
        """,
    )
    fun observeAyahsForSurah(surahId: Int): Flow<List<AyahWithBookmarkRow>>

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               a.ayah_number,
               a.juz_number,
               a.page_number,
               a.text_uthmani,
               t.text_uthmani_tajweed AS text_tajweed,
               COALESCE(tr.text, a.translation_en) AS translation_text,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        LEFT JOIN ayah_tajweed t ON a.ayah_key = t.ayah_key
        LEFT JOIN translation_packs tp ON tp.is_enabled = 1 AND tp.is_downloaded = 1 AND tp.is_bundled = 0
        LEFT JOIN ayah_translations tr ON tr.pack_id = tp.id AND tr.ayah_key = a.ayah_key
        WHERE a.juz_number = :juzNumber
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        """,
    )
    fun observeAyahsForJuz(juzNumber: Int): Flow<List<AyahWithBookmarkRow>>

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               a.ayah_number,
               a.juz_number,
               a.page_number,
               a.text_uthmani,
               t.text_uthmani_tajweed AS text_tajweed,
               COALESCE(tr.text, a.translation_en) AS translation_text,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        LEFT JOIN ayah_tajweed t ON a.ayah_key = t.ayah_key
        LEFT JOIN translation_packs tp ON tp.is_enabled = 1 AND tp.is_downloaded = 1 AND tp.is_bundled = 0
        LEFT JOIN ayah_translations tr ON tr.pack_id = tp.id AND tr.ayah_key = a.ayah_key
        WHERE a.page_number = :pageNumber
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        """,
    )
    fun observeAyahsForPage(pageNumber: Int): Flow<List<AyahWithBookmarkRow>>

    @Query(
        """
        SELECT * FROM mushaf_lines
        WHERE page_number = :pageNumber
        ORDER BY line_number ASC
        """,
    )
    fun observeMushafLinesForPage(pageNumber: Int): Flow<List<MushafLineEntity>>

    @Query(
        """
        SELECT rp.surah_id,
               s.name_english AS surahNameEnglish,
               s.name_arabic AS surahNameArabic,
               rp.ayah_number,
               s.ayah_count AS totalAyahsInSurah,
               rp.page_number
        FROM reading_progress rp
        INNER JOIN surahs s ON rp.surah_id = s.id
        WHERE rp.id = 1
        LIMIT 1
        """,
    )
    fun observeReadingProgress(): Flow<ReadingProgressRow?>

    @Query("SELECT * FROM khatam_goal WHERE id = 1 LIMIT 1")
    fun observeKhatamGoal(): Flow<KhatamGoalEntity?>

    @Query("SELECT * FROM translation_packs ORDER BY is_bundled DESC, language ASC, id ASC")
    fun observeTranslationPacks(): Flow<List<TranslationPackEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM favourite_surahs WHERE surah_id = :surahId)")
    suspend fun isSurahFavourite(surahId: Int): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavouriteSurah(entity: FavouriteSurahEntity)

    @Query("DELETE FROM favourite_surahs WHERE surah_id = :surahId")
    suspend fun deleteFavouriteSurah(surahId: Int)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE ayah_key = :ayahKey)")
    suspend fun isAyahBookmarked(ayahKey: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookmark(entity: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE ayah_key = :ayahKey")
    suspend fun deleteBookmark(ayahKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReadingProgress(entity: ReadingProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertReadPage(entity: ReadPageLogEntity)

    @Query("SELECT COUNT(*) FROM read_pages_log WHERE read_date = :date")
    suspend fun countPagesReadOnDate(date: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertKhatamGoal(entity: KhatamGoalEntity)

    @Query("SELECT * FROM khatam_goal WHERE id = 1 LIMIT 1")
    suspend fun getKhatamGoal(): KhatamGoalEntity?

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               s.name_english AS surahNameEnglish,
               a.ayah_number,
               a.page_number,
               a.juz_number,
               a.text_uthmani,
               a.translation_en
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        WHERE a.surah_id = :surahId AND a.ayah_number = :ayahNumber
        LIMIT 1
        """,
    )
    suspend fun getAyahReference(surahId: Int, ayahNumber: Int): AyahSearchRow?

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               s.name_english AS surahNameEnglish,
               a.ayah_number,
               a.page_number,
               a.juz_number,
               a.text_uthmani,
               a.translation_en
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        WHERE a.page_number = :pageNumber
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        LIMIT 1
        """,
    )
    suspend fun getFirstAyahOnPage(pageNumber: Int): AyahSearchRow?

    @Query(
        """
        SELECT s.*,
               CASE WHEN f.surah_id IS NOT NULL THEN 1 ELSE 0 END AS isFavourite
        FROM surahs s
        LEFT JOIN favourite_surahs f ON s.id = f.surah_id
        WHERE s.name_english LIKE '%' || :query || '%'
           OR s.meaning LIKE '%' || :query || '%'
           OR s.name_arabic LIKE '%' || :query || '%'
           OR CAST(s.id AS TEXT) = :query
        ORDER BY s.id ASC
        LIMIT 25
        """,
    )
    suspend fun searchSurahs(query: String): List<SurahWithFavouriteRow>

    @Query(
        """
        SELECT a.ayah_key,
               a.surah_id,
               s.name_english AS surahNameEnglish,
               a.ayah_number,
               a.page_number,
               a.juz_number,
               a.text_uthmani,
               COALESCE(tr.text, a.translation_en) AS translation_en
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        LEFT JOIN translation_packs tp ON tp.is_enabled = 1 AND tp.is_downloaded = 1 AND tp.is_bundled = 0
        LEFT JOIN ayah_translations tr ON tr.pack_id = tp.id AND tr.ayah_key = a.ayah_key
        WHERE a.translation_en LIKE '%' || :rawQuery || '%'
           OR tr.text LIKE '%' || :rawQuery || '%'
           OR a.text_uthmani LIKE '%' || :rawQuery || '%'
           OR (:normalizedArabic != '' AND a.text_arabic_plain LIKE '%' || :normalizedArabic || '%')
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        LIMIT 60
        """,
    )
    suspend fun searchAyahs(rawQuery: String, normalizedArabic: String): List<AyahSearchRow>
}
