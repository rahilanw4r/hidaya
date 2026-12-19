package com.bootscreen.hidaya.data.room

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "hadith_collections")
data class HadithCollectionEntity(
    @PrimaryKey val id: String,
    val name: String,
    @ColumnInfo(name = "name_arabic") val nameArabic: String,
    val author: String,
    @ColumnInfo(name = "default_grade") val defaultGrade: String,
    @ColumnInfo(name = "accent_hex") val accentHex: String,
    @ColumnInfo(name = "hadith_count") val hadithCount: Int,
    @ColumnInfo(name = "chapter_count") val chapterCount: Int,
    @ColumnInfo(name = "is_bundled") val isBundled: Boolean,
    @ColumnInfo(name = "is_downloaded") val isDownloaded: Boolean,
    val category: String = "Primary",
    @ColumnInfo(name = "size_label") val sizeLabel: String = "~2.0 MB",
    @ColumnInfo(name = "source_label") val sourceLabel: String = "fawazahmed0/hadith-api (Unlicense)",
    @ColumnInfo(name = "source_type") val sourceType: String = "fawaz",
    @ColumnInfo(name = "source_path") val sourcePath: String = "",
)

@Entity(
    tableName = "hadith_chapters",
    indices = [Index(value = ["collection_id", "chapter_number"], unique = true)],
)
data class HadithChapterEntity(
    @PrimaryKey @ColumnInfo(name = "chapter_key") val chapterKey: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "chapter_number") val chapterNumber: Int,
    val title: String,
    @ColumnInfo(name = "first_hadith") val firstHadith: Int,
    @ColumnInfo(name = "last_hadith") val lastHadith: Int,
)

@Entity(
    tableName = "hadiths",
    indices = [
        Index(value = ["collection_id", "chapter_number"]),
        Index(value = ["collection_id", "hadith_number"]),
        Index(value = ["collection_id", "hadith_sort"]),
    ],
)
data class HadithEntity(
    @PrimaryKey @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "chapter_number") val chapterNumber: Int,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "hadith_sort") val hadithSort: Double,
    @ColumnInfo(name = "text_arabic") val textArabic: String,
    @ColumnInfo(name = "text_english") val textEnglish: String,
    val grading: String,
    val narrator: String = "",
    @ColumnInfo(name = "reference_text") val referenceText: String = "",
    @ColumnInfo(name = "translation_source") val translationSource: String = "",
)

@Entity(tableName = "hadith_bookmarks")
data class HadithBookmarkEntity(
    @PrimaryKey @ColumnInfo(name = "hadith_key") val hadithKey: String,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "added_at") val addedAt: Long,
)

@Entity(tableName = "hadith_history")
data class HadithHistoryEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "collection_id") val collectionId: String,
    @ColumnInfo(name = "collection_name") val collectionName: String,
    @ColumnInfo(name = "chapter_number") val chapterNumber: Int,
    @ColumnInfo(name = "chapter_title") val chapterTitle: String,
    @ColumnInfo(name = "hadith_number") val hadithNumber: String,
    @ColumnInfo(name = "opened_at") val openedAt: Long,
)
