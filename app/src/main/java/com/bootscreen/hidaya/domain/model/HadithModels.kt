package com.bootscreen.hidaya.domain.model

/** Metadata for a Hadith collection rendered in the Hadith library. */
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
    val category: String = "Primary",
    val sizeLabel: String = "~2.0 MB",
    val sourceLabel: String = "",
    val sourceType: String = "fawaz",
    val sourcePath: String = "",
)

/** Chapter / Book inside a Hadith collection. */
data class HadithChapterInfo(
    val collectionId: String,
    val chapterNumber: Int,
    val title: String,
    val firstHadith: Int,
    val lastHadith: Int,
)

/** Single Hadith entry with collection, chapter, narrator, reference, grading, and text. */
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
    val narrator: String = "",
    val referenceText: String = "",
    val translationSource: String = "",
)

/** Latest Hadith reading session persisted in Room for one-tap resume. */
data class HadithReadingHistory(
    val collectionId: String,
    val collectionName: String,
    val chapterNumber: Int,
    val chapterTitle: String,
    val hadithNumber: String,
    val openedAt: Long,
)

/**
 * Primary classical collections documented with licensing/source status for future
 * verified integration without inventing or scraping unverified text.
 */
data class FutureHadithSourceEntry(
    val name: String,
    val nameArabic: String,
    val compiler: String,
    val statusNote: String,
)

object HadithCatalogAttribution {
    val FUTURE_PRIMARY_SOURCES: List<FutureHadithSourceEntry> = listOf(
        FutureHadithSourceEntry(
            name = "Sahih Ibn Khuzayma",
            nameArabic = "صحيح ابن خزيمة",
            compiler = "Imam Ibn Khuzaymah",
            statusNote = "Awaiting a verified open-licensed bilingual Arabic + English dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Sahih Ibn Hibban",
            nameArabic = "صحيح ابن حبان",
            compiler = "Imam Ibn Hibban al-Busti",
            statusNote = "Awaiting a verified open-licensed bilingual Arabic + English dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Al-Mustadrak ala as-Sahihayn",
            nameArabic = "المستدرك على الصحيحين",
            compiler = "Imam al-Hakim an-Naysaburi",
            statusNote = "Awaiting a verified open-licensed bilingual dataset with scholar notes.",
        ),
        FutureHadithSourceEntry(
            name = "Musannaf Abd ar-Razzaq",
            nameArabic = "مصنف عبد الرزاق",
            compiler = "Imam Abd ar-Razzaq as-San'ani",
            statusNote = "Awaiting a verified open-licensed structured translation dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Musannaf Ibn Abi Shayba",
            nameArabic = "مصنف ابن أبي شيبة",
            compiler = "Imam Abu Bakr ibn Abi Shaybah",
            statusNote = "Awaiting a verified open-licensed structured translation dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Sunan ad-Daraqutni",
            nameArabic = "سنن الدارقطني",
            compiler = "Imam Ali ibn Umar ad-Daraqutni",
            statusNote = "Awaiting a verified open-licensed bilingual dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Al-Sunan al-Kubra",
            nameArabic = "السنن الكبرى للبيهقي",
            compiler = "Imam Abu Bakr al-Bayhaqi",
            statusNote = "Awaiting a verified open-licensed bilingual dataset.",
        ),
        FutureHadithSourceEntry(
            name = "Sunan an-Nasa'i al-Kubra",
            nameArabic = "السنن الكبرى للنسائي",
            compiler = "Imam Ahmad an-Nasa'i",
            statusNote = "Awaiting a verified open-licensed bilingual dataset (Al-Mujtaba / as-Sughra is included).",
        ),
    )
}
