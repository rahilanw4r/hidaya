package com.bootscreen.hidaya.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val id: Int,
    @ColumnInfo(name = "name_arabic") val nameArabic: String,
    @ColumnInfo(name = "name_english") val nameEnglish: String,
    val meaning: String,
    @ColumnInfo(name = "revelation_place") val revelationPlace: String,
    @ColumnInfo(name = "bismillah_pre") val bismillahPre: Boolean,
    @ColumnInfo(name = "start_page") val startPage: Int,
    @ColumnInfo(name = "end_page") val endPage: Int,
    @ColumnInfo(name = "ayah_count") val ayahCount: Int,
)

@Entity(
    tableName = "ayahs",
    foreignKeys = [
        ForeignKey(
            entity = SurahEntity::class,
            parentColumns = ["id"],
            childColumns = ["surah_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["surah_id", "ayah_number"], unique = true),
        Index(value = ["juz_number"]),
        Index(value = ["page_number"]),
    ],
)
data class AyahEntity(
    @PrimaryKey @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "juz_number") val juzNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
    @ColumnInfo(name = "text_arabic_plain") val textArabicPlain: String,
    @ColumnInfo(name = "translation_en") val translationEn: String,
)

@Entity(tableName = "favourite_surahs")
data class FavouriteSurahEntity(
    @PrimaryKey @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(tableName = "reading_progress")
data class ReadingProgressEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "surah_id") val surahId: Int,
    @ColumnInfo(name = "ayah_number") val ayahNumber: Int,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "updated_at") val updatedAt: Long,
)

@Entity(tableName = "khatam_goal")
data class KhatamGoalEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "daily_pages_target") val dailyPagesTarget: Int,
    @ColumnInfo(name = "pages_read_today") val pagesReadToday: Int,
    @ColumnInfo(name = "last_read_date") val lastReadDate: String,
)

@Entity(tableName = "read_pages_log", primaryKeys = ["read_date", "page_number"])
data class ReadPageLogEntity(
    @ColumnInfo(name = "read_date") val readDate: String,
    @ColumnInfo(name = "page_number") val pageNumber: Int,
)

@Entity(tableName = "translation_packs")
data class TranslationPackEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "resource_id") val resourceId: Int = 0,
    val name: String,
    val language: String,
    val author: String,
    @ColumnInfo(name = "is_bundled") val isBundled: Boolean,
    @ColumnInfo(name = "is_downloaded") val isDownloaded: Boolean,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean,
)

@Entity(
    tableName = "ayah_translations",
    primaryKeys = ["pack_id", "ayah_key"],
    indices = [Index(value = ["ayah_key"])],
)
data class AyahTranslationEntity(
    @ColumnInfo(name = "pack_id") val packId: String,
    @ColumnInfo(name = "ayah_key") val ayahKey: String,
    val text: String,
)

@Entity(tableName = "ayah_tajweed")
data class AyahTajweedEntity(
    @PrimaryKey @ColumnInfo(name = "ayah_key") val ayahKey: String,
    @ColumnInfo(name = "text_uthmani_tajweed") val textUthmaniTajweed: String,
)

@Entity(
    tableName = "mushaf_lines",
    primaryKeys = ["page_number", "line_number"],
)
data class MushafLineEntity(
    @ColumnInfo(name = "page_number") val pageNumber: Int,
    @ColumnInfo(name = "line_number") val lineNumber: Int,
    @ColumnInfo(name = "text_uthmani") val textUthmani: String,
)

@Entity(tableName = "offline_content_packs")
data class OfflineContentPackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    @ColumnInfo(name = "size_label") val sizeLabel: String,
    @ColumnInfo(name = "is_downloaded") val isDownloaded: Boolean,
    @ColumnInfo(name = "is_enabled") val isEnabled: Boolean,
)
