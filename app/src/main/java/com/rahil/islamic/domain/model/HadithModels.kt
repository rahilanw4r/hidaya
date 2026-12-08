package com.rahil.islamic.domain.model

/** Metadata for a Hadith collection rendered as a book cover on the Books tab. */
data class HadithCollectionInfo(
    val id: String,
    val name: String,
    val nameArabic: String,
    val author: String,
    val defaultGrade: String,
    val accentHex: String,
    val totalHadiths: Int,
    val chapterCount: Int,
    val isBundled: Boolean,
    val isDownloaded: Boolean,
)

/** Chapter / Book inside a Hadith collection. */
data class HadithChapterInfo(
    val collectionId: String,
    val chapterNumber: Int,
    val title: String,
    val firstHadith: Int,
    val lastHadith: Int,
)

/** Single Hadith entry with collection, chapter, number, grading, and text. */
data class HadithItem(
    val hadithKey: String,
    val collectionId: String,
    val collectionName: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val hadithNumber: String,
    val textArabic: String,
    val textEnglish: String,
    val grading: String,
    val isBookmarked: Boolean,
)
