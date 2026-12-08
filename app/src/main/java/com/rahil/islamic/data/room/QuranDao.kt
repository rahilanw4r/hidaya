package com.rahil.islamic.data.room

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
    @ColumnInfo(name = "translation_en") val translationEn: String,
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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSurahs(surahs: List<SurahEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAyahs(ayahs: List<AyahEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTranslationPacks(packs: List<TranslationPackEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertKhatamGoalIfMissing(goal: KhatamGoalEntity)

    @Transaction
    suspend fun importBundle(
        surahs: List<SurahEntity>,
        ayahs: List<AyahEntity>,
        packs: List<TranslationPackEntity>,
        defaultGoal: KhatamGoalEntity,
    ) {
        insertSurahs(surahs)
        insertAyahs(ayahs)
        insertTranslationPacks(packs)
        insertKhatamGoalIfMissing(defaultGoal)
    }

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
               a.translation_en,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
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
               a.translation_en,
               CASE WHEN b.ayah_key IS NOT NULL THEN 1 ELSE 0 END AS isBookmarked
        FROM ayahs a
        LEFT JOIN bookmarks b ON a.ayah_key = b.ayah_key
        WHERE a.juz_number = :juzNumber
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        """,
    )
    fun observeAyahsForJuz(juzNumber: Int): Flow<List<AyahWithBookmarkRow>>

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

    @Query("SELECT * FROM translation_packs ORDER BY is_bundled DESC, id ASC")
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
               a.translation_en
        FROM ayahs a
        INNER JOIN surahs s ON a.surah_id = s.id
        WHERE a.translation_en LIKE '%' || :rawQuery || '%'
           OR a.text_uthmani LIKE '%' || :rawQuery || '%'
           OR (:normalizedArabic != '' AND a.text_arabic_plain LIKE '%' || :normalizedArabic || '%')
        ORDER BY a.surah_id ASC, a.ayah_number ASC
        LIMIT 60
        """,
    )
    suspend fun searchAyahs(rawQuery: String, normalizedArabic: String): List<AyahSearchRow>
}
