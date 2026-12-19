package com.bootscreen.hidaya.data.hadith

import com.bootscreen.hidaya.data.room.HadithEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class BasetBookPayload(
    val hadiths: List<BasetHadithRecord> = emptyList(),
)

@Serializable
private data class BasetHadithRecord(
    val idInBook: Int = 0,
    val chapterId: Int = 1,
    val arabic: String = "",
    val english: BasetEnglishText = BasetEnglishText(),
)

@Serializable
private data class BasetEnglishText(
    val narrator: String = "",
    val text: String = "",
)

/**
 * Pure Kotlin parser for `AhmedBaset/hadith-json` bilingual collection payloads (`Riyad as-Salihin`,
 * `Musnad Ahmad`, `Sunan ad-Darimi`, `Al-Adab al-Mufrad`, `Shama'il Muhammadiyah`,
 * `Mishkat al-Masabih`, and `Bulugh al-Maram`).
 */
object BasetHadithParser {
    private val json = Json { ignoreUnknownKeys = true }

    const val BASET_CDN_ROOT = "https://cdn.jsdelivr.net/gh/AhmedBaset/hadith-json@main/db/by_book"

    fun buildBookUrl(relativePath: String): String = "$BASET_CDN_ROOT/$relativePath"

    fun parseBookHadiths(
        collectionId: String,
        collectionName: String,
        defaultGrade: String,
        sourceLabel: String,
        jsonText: String,
    ): List<HadithEntity> {
        val parsed = json.decodeFromString<BasetBookPayload>(jsonText)
        return parsed.hadiths.mapIndexed { idx, record ->
            val numValue = if (record.idInBook > 0) record.idInBook else idx + 1
            val numStr = numValue.toString()
            val chNum = record.chapterId.coerceAtLeast(1)
            HadithEntity(
                hadithKey = "${collectionId}_$numStr",
                collectionId = collectionId,
                chapterNumber = chNum,
                hadithNumber = numStr,
                hadithSort = numValue.toDouble(),
                textArabic = record.arabic.trim(),
                textEnglish = record.english.text.trim(),
                grading = defaultGrade,
                narrator = record.english.narrator.trim(),
                referenceText = "$collectionName · Book $chNum, Hadith $numStr",
                translationSource = sourceLabel,
            )
        }
    }
}
