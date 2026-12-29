package com.bootscreen.hidaya.feature.guide

import androidx.lifecycle.ViewModel
import com.bootscreen.hidaya.domain.HidayaAiEngine
import com.bootscreen.hidaya.domain.HidayaAiReply
import com.bootscreen.hidaya.domain.HidayaConversationContext
import com.bootscreen.hidaya.domain.HidayaGuideCategory
import com.bootscreen.hidaya.domain.HidayaResponseMode
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.repository.HadithRepository
import com.bootscreen.hidaya.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * ViewModel powering Hidaya AI by combining direct offline Room lookups for Quran verses
 * and Hadith citations with the 6-layer [HidayaAiEngine] for natural Islamic Q&A.
 */
@HiltViewModel
class HidayaGuideViewModel @Inject constructor(
    private val quranRepository: QuranRepository,
    private val hadithRepository: HadithRepository,
) : ViewModel() {

    suspend fun getSurahInfo(surahId: Int): SurahInfo? = withContext(Dispatchers.IO) {
        quranRepository.ensureInitialized()
        quranRepository.observeSurah(surahId).first()
    }

    suspend fun ask(
        rawQuery: String,
        mode: HidayaResponseMode = HidayaResponseMode.SIMPLE,
        context: HidayaConversationContext,
    ): HidayaAiReply = withContext(Dispatchers.IO) {
        val trimmed = HidayaAiEngine.normalizeVoiceQuery(rawQuery.trim())
        if (trimmed.isBlank()) {
            return@withContext HidayaAiEngine.respond(
                rawQuery = trimmed,
                selectedCategory = HidayaGuideCategory.ALL,
                mode = mode,
                context = context,
            )
        }

        // 1. Direct Hadith citation lookup (e.g., "Sahih Muslim 726", "Sunan Abu Dawud 112", "Bukhari 1")
        HidayaAiEngine.parseHadithCitation(trimmed)?.let { citation ->
            hadithRepository.ensureInitialized()
            val result = hadithRepository.jumpToHadith(citation.collectionId, citation.hadithNumber)
            val hadith = result.getOrNull()
            if (hadith != null) {
                val gradeText = hadith.grading.takeIf { it.isNotBlank() }?.let { "Grade: $it" }
                val cleanEnglish = HidayaAiEngine.cleanDisplayText(hadith.textEnglish)
                val body = buildString {
                    if (cleanEnglish.isNotBlank()) {
                        append(cleanEnglish)
                    } else {
                        append("Arabic text is shown above.")
                    }
                    if (hadith.narrator.isNotBlank()) {
                        append("\n\nNarrator: ${HidayaAiEngine.cleanDisplayText(hadith.narrator)}")
                    }
                }
                return@withContext HidayaAiReply(
                    title = "${citation.displayName} ${hadith.hadithNumber}",
                    body = body,
                    category = HidayaGuideCategory.ALL,
                    mode = mode,
                    arabic = hadith.textArabic,
                    sourceNote = listOfNotNull(
                        "${citation.displayName} #${hadith.hadithNumber}",
                        hadith.chapterTitle.takeIf { it.isNotBlank() },
                        gradeText,
                    ).joinToString(" · "),
                    hadithCollectionId = hadith.collectionId,
                    hadithChapterNumber = hadith.chapterNumber,
                    hadithNumber = hadith.hadithNumber,
                    updatedContext = HidayaConversationContext(
                        lastCategory = HidayaGuideCategory.ALL,
                        lastTitle = "${citation.displayName} ${hadith.hadithNumber}",
                        lastIntro = hadith.textEnglish.trim(),
                        lastArabic = hadith.textArabic,
                        lastSource = "${citation.displayName} #${hadith.hadithNumber}",
                        lastSimpleSummary = hadith.textEnglish.trim().take(280),
                    ),
                )
            } else {
                val col = hadithRepository.observeCollection(citation.collectionId).first()
                val note = if (col != null && !col.isDownloaded) {
                    "${citation.displayName} isn't downloaded yet. Open Books → ${citation.displayName} to download it, then ask again."
                } else {
                    "I couldn't find Hadith #${citation.hadithNumber} in ${citation.displayName}. Check the number or open Books."
                }
                return@withContext HidayaAiReply(
                    title = "${citation.displayName} ${citation.hadithNumber}",
                    body = note,
                    category = HidayaGuideCategory.ALL,
                    mode = mode,
                    isNoMatch = true,
                    hadithCollectionId = citation.collectionId,
                    updatedContext = context,
                )
            }
        }

        // 2. Direct Quran citation lookup (e.g., "2:255", "Ayatul Kursi", "Surah 18", "Surah Al-Kahf")
        HidayaAiEngine.parseQuranCitation(trimmed)?.let { qRef ->
            quranRepository.ensureInitialized()
            if (qRef.surahId != null && qRef.ayahNumber != null) {
                val hit = quranRepository.findAyahReference(qRef.surahId, qRef.ayahNumber)
                if (hit != null) {
                    return@withContext HidayaAiReply(
                        title = "${hit.surahNameEnglish} ${hit.surahId}:${hit.ayahNumber}",
                        body = hit.translationText,
                        category = HidayaGuideCategory.QURAN,
                        mode = mode,
                        arabic = hit.textUthmani,
                        sourceNote = "Quran ${hit.surahId}:${hit.ayahNumber} · Juz ${hit.juzNumber} · Page ${hit.pageNumber}",
                        quranSurahId = hit.surahId,
                        quranAyahNumber = hit.ayahNumber,
                        quranSurahName = hit.surahNameEnglish,
                        updatedContext = HidayaConversationContext(
                            lastCategory = HidayaGuideCategory.QURAN,
                            lastTitle = "${hit.surahNameEnglish} ${hit.surahId}:${hit.ayahNumber}",
                            lastIntro = hit.translationText,
                            lastArabic = hit.textUthmani,
                            lastSource = "Quran ${hit.surahId}:${hit.ayahNumber}",
                            lastSimpleSummary = hit.translationText,
                        ),
                    )
                }
            }
            if (qRef.surahId != null) {
                val surah = quranRepository.observeSurah(qRef.surahId).first()
                if (surah != null) {
                    val firstAyah = quranRepository.findAyahReference(surah.id, 1)
                    return@withContext HidayaAiReply(
                        title = "Surah ${surah.nameEnglish} (${surah.id})",
                        body = "${surah.meaning} · ${surah.revelationPlace} · ${surah.ayahCount} ayahs (${HidayaAiEngine.formatPageRange(surah.startPage, surah.endPage)})." +
                            (firstAyah?.translationText?.let { "\n\nOpening verse: ${HidayaAiEngine.cleanDisplayText(it)}" } ?: ""),
                        category = HidayaGuideCategory.QURAN,
                        mode = mode,
                        arabic = firstAyah?.textUthmani ?: surah.nameArabic,
                        sourceNote = "Quran · Surah ${surah.id} (${surah.nameEnglish})",
                        quranSurahId = surah.id,
                        quranAyahNumber = 1,
                        quranSurahName = surah.nameEnglish,
                        updatedContext = HidayaConversationContext(
                            lastCategory = HidayaGuideCategory.QURAN,
                            lastTitle = "Surah ${surah.nameEnglish}",
                            lastIntro = "${surah.meaning} · ${surah.ayahCount} ayahs",
                            lastArabic = surah.nameArabic,
                            lastSource = "Quran · Surah ${surah.id}",
                            lastSimpleSummary = "${surah.nameEnglish} has ${surah.ayahCount} ayahs.",
                        ),
                    )
                }
            }
            if (!qRef.searchTerm.isNullOrBlank()) {
                val surahMatch = quranRepository.searchSurahs(qRef.searchTerm).firstOrNull()
                if (surahMatch != null) {
                    val firstAyah = quranRepository.findAyahReference(surahMatch.id, 1)
                    return@withContext HidayaAiReply(
                        title = "Surah ${surahMatch.nameEnglish} (${surahMatch.id})",
                        body = "${surahMatch.meaning} · ${surahMatch.revelationPlace} · ${surahMatch.ayahCount} ayahs (${HidayaAiEngine.formatPageRange(surahMatch.startPage, surahMatch.endPage)})." +
                            (firstAyah?.translationText?.let { "\n\nOpening verse: ${HidayaAiEngine.cleanDisplayText(it)}" } ?: ""),
                        category = HidayaGuideCategory.QURAN,
                        mode = mode,
                        arabic = firstAyah?.textUthmani ?: surahMatch.nameArabic,
                        sourceNote = "Quran · Surah ${surahMatch.id} (${surahMatch.nameEnglish})",
                        quranSurahId = surahMatch.id,
                        quranAyahNumber = 1,
                        quranSurahName = surahMatch.nameEnglish,
                        updatedContext = HidayaConversationContext(
                            lastCategory = HidayaGuideCategory.QURAN,
                            lastTitle = "Surah ${surahMatch.nameEnglish}",
                            lastIntro = "${surahMatch.meaning} · ${surahMatch.ayahCount} ayahs",
                            lastArabic = surahMatch.nameArabic,
                            lastSource = "Quran · Surah ${surahMatch.id}",
                            lastSimpleSummary = "${surahMatch.nameEnglish} has ${surahMatch.ayahCount} ayahs.",
                        ),
                    )
                }
            }
        }

        // 3. Verified Islamic knowledge base & conversational follow-up engine
        val engineReply = HidayaAiEngine.respond(
            rawQuery = trimmed,
            selectedCategory = HidayaGuideCategory.ALL,
            mode = mode,
            context = context,
        )
        if (!engineReply.isNoMatch) {
            // Attach direct Surah action when well-known Surahs are discussed (e.g., Al-Kahf, Al-Fatihah)
            val inferredSurah = when {
                engineReply.title.contains("Kahf", ignoreCase = true) -> 18 to "Al-Kahf"
                engineReply.title.contains("Fatihah", ignoreCase = true) ||
                    engineReply.title.contains("Fatiha", ignoreCase = true) -> 1 to "Al-Fatihah"
                engineReply.title.contains("Yasin", ignoreCase = true) -> 36 to "Ya-Sin"
                engineReply.title.contains("Mulk", ignoreCase = true) -> 67 to "Al-Mulk"
                else -> null
            }
            return@withContext if (inferredSurah != null) {
                engineReply.copy(
                    quranSurahId = inferredSurah.first,
                    quranAyahNumber = 1,
                    quranSurahName = inferredSurah.second,
                )
            } else {
                engineReply
            }
        }

        // 4. Fallback: search real Quran verses and downloaded Hadiths before saying no match
        quranRepository.ensureInitialized()
        val ayahHit = quranRepository.searchAyahs(trimmed, "").firstOrNull()
        if (ayahHit != null) {
            return@withContext HidayaAiReply(
                title = "Quran · ${ayahHit.surahNameEnglish} ${ayahHit.surahId}:${ayahHit.ayahNumber}",
                body = ayahHit.translationText,
                category = HidayaGuideCategory.QURAN,
                mode = mode,
                arabic = ayahHit.textUthmani,
                sourceNote = "Quran ${ayahHit.surahId}:${ayahHit.ayahNumber} · Page ${ayahHit.pageNumber}",
                quranSurahId = ayahHit.surahId,
                quranAyahNumber = ayahHit.ayahNumber,
                quranSurahName = ayahHit.surahNameEnglish,
                updatedContext = HidayaConversationContext(
                    lastCategory = HidayaGuideCategory.QURAN,
                    lastTitle = "${ayahHit.surahNameEnglish} ${ayahHit.surahId}:${ayahHit.ayahNumber}",
                    lastIntro = ayahHit.translationText,
                    lastArabic = ayahHit.textUthmani,
                    lastSource = "Quran ${ayahHit.surahId}:${ayahHit.ayahNumber}",
                    lastSimpleSummary = ayahHit.translationText,
                ),
            )
        }

        hadithRepository.ensureInitialized()
        val hadithHit = hadithRepository.searchHadiths(trimmed).firstOrNull()
        if (hadithHit != null) {
            return@withContext HidayaAiReply(
                title = "${hadithHit.collectionName} ${hadithHit.hadithNumber}",
                body = hadithHit.textEnglish.trim().take(650),
                category = HidayaGuideCategory.ALL,
                mode = mode,
                arabic = hadithHit.textArabic,
                sourceNote = "${hadithHit.collectionName} #${hadithHit.hadithNumber}",
                hadithCollectionId = hadithHit.collectionId,
                hadithChapterNumber = hadithHit.chapterNumber,
                hadithNumber = hadithHit.hadithNumber,
                updatedContext = HidayaConversationContext(
                    lastCategory = HidayaGuideCategory.ALL,
                    lastTitle = "${hadithHit.collectionName} ${hadithHit.hadithNumber}",
                    lastIntro = hadithHit.textEnglish.trim(),
                    lastArabic = hadithHit.textArabic,
                    lastSource = "${hadithHit.collectionName} #${hadithHit.hadithNumber}",
                    lastSimpleSummary = hadithHit.textEnglish.trim().take(280),
                ),
            )
        }

        engineReply
    }
}
