package com.rahil.islamic.domain.model

/** Metadata for a Surah (chapter) of the Quran. */
data class SurahInfo(
    val id: Int,
    val nameArabic: String,
    val nameEnglish: String,
    val meaning: String,
    val revelationPlace: String,
    val bismillahPre: Boolean,
    val startPage: Int,
    val endPage: Int,
    val ayahCount: Int,
    val isFavourite: Boolean,
)

/** Single Ayah with verified Uthmani Arabic text and active translation. */
data class AyahInfo(
    val ayahKey: String,
    val surahId: Int,
    val ayahNumber: Int,
    val juzNumber: Int,
    val pageNumber: Int,
    val textUthmani: String,
    val translationText: String,
    val isBookmarked: Boolean,
)

/** Summary row for a Juz (1..30). */
data class JuzSummary(
    val juzNumber: Int,
    val startSurahId: Int,
    val startSurahName: String,
    val startAyahNumber: Int,
    val ayahCount: Int,
)

/** Saved Ayah bookmark with Surah context. */
data class BookmarkItem(
    val ayahKey: String,
    val surahId: Int,
    val surahNameEnglish: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val textUthmani: String,
    val translationText: String,
    val addedAt: Long,
)

/** Search hit returned from full-text or reference search. */
data class AyahSearchHit(
    val ayahKey: String,
    val surahId: Int,
    val surahNameEnglish: String,
    val ayahNumber: Int,
    val pageNumber: Int,
    val juzNumber: Int,
    val textUthmani: String,
    val translationText: String,
)

/** User's most recent reading position. */
data class ReadingProgress(
    val surahId: Int,
    val surahNameEnglish: String,
    val surahNameArabic: String,
    val ayahNumber: Int,
    val totalAyahsInSurah: Int,
    val pageNumber: Int,
)

/** Daily Khatam reading goal and today's completed pages. */
data class KhatamGoal(
    val dailyPagesTarget: Int,
    val pagesReadToday: Int,
)

/** Data-driven translation pack descriptor (bundled or downloadable in Milestone 5). */
data class TranslationPack(
    val id: String,
    val name: String,
    val language: String,
    val author: String,
    val isBundled: Boolean,
    val isDownloaded: Boolean,
    val isEnabled: Boolean,
)
