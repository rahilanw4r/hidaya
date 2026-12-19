package com.bootscreen.hidaya.data.quran

import android.content.Context
import com.bootscreen.hidaya.data.room.AyahEntity
import com.bootscreen.hidaya.data.room.KhatamGoalEntity
import com.bootscreen.hidaya.data.room.OfflineContentPackEntity
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.data.room.SurahEntity
import com.bootscreen.hidaya.data.room.TranslationPackEntity
import com.bootscreen.hidaya.domain.QuranSearchParser
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class BundledQuranPayload(
    val surahs: List<BundledSurah>,
)

@Serializable
private data class BundledSurah(
    val id: Int,
    val nameAr: String,
    val nameEn: String,
    val meaning: String,
    val place: String,
    val bismillahPre: Boolean,
    val startPage: Int,
    val endPage: Int,
    val ayahCount: Int,
    val ayahs: List<BundledAyah>,
)

@Serializable
private data class BundledAyah(
    val n: Int,
    val j: Int,
    val p: Int,
    val ar: String,
    val en: String,
)

/**
 * One-time offline importer loading verified Quran Uthmani text, English translation,
 * and data-driven offline pack catalog metadata into Room.
 */
@Singleton
class QuranAssetImporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val quranDao: QuranDao,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Ensures all 114 surahs, 6,236 ayahs, and pack catalogs are populated in Room. */
    suspend fun ensureImported() {
        val coreReady = isCoreImported()
        val catalogReady = isCatalogSynced()
        if (coreReady && catalogReady) return

        mutex.withLock {
            withContext(Dispatchers.IO) {
                if (!isCoreImported()) {
                    val raw = context.assets.open(ASSET_PATH).bufferedReader().use { it.readText() }
                    val payload = json.decodeFromString<BundledQuranPayload>(raw)

                    val surahEntities = ArrayList<SurahEntity>(payload.surahs.size)
                    val ayahEntities = ArrayList<AyahEntity>(6236)

                    payload.surahs.forEach { surah ->
                        surahEntities.add(
                            SurahEntity(
                                id = surah.id,
                                nameArabic = surah.nameAr,
                                nameEnglish = surah.nameEn,
                                meaning = surah.meaning,
                                revelationPlace = surah.place,
                                bismillahPre = surah.bismillahPre,
                                startPage = surah.startPage,
                                endPage = surah.endPage,
                                ayahCount = surah.ayahCount,
                            ),
                        )
                        surah.ayahs.forEach { ayah ->
                            ayahEntities.add(
                                AyahEntity(
                                    ayahKey = "${surah.id}:${ayah.n}",
                                    surahId = surah.id,
                                    ayahNumber = ayah.n,
                                    juzNumber = ayah.j,
                                    pageNumber = ayah.p,
                                    textUthmani = ayah.ar,
                                    textArabicPlain = QuranSearchParser.normalizeArabic(ayah.ar),
                                    translationEn = ayah.en,
                                ),
                            )
                        }
                    }

                    val defaultGoal = KhatamGoalEntity(
                        id = 1,
                        dailyPagesTarget = 4,
                        pagesReadToday = 0,
                        lastReadDate = LocalDate.now().toString(),
                    )

                    quranDao.importBundle(
                        surahs = surahEntities,
                        ayahs = ayahEntities,
                        packs = defaultTranslationPacks(),
                        offlinePacks = defaultOfflinePacks(),
                        defaultGoal = defaultGoal,
                    )
                } else if (!isCatalogSynced()) {
                    quranDao.syncPackCatalogs(
                        packs = defaultTranslationPacks(),
                        offlinePacks = defaultOfflinePacks(),
                    )
                }
            }
        }
    }

    private suspend fun isCoreImported(): Boolean =
        quranDao.getSurahCount() >= 114 && quranDao.getAyahCount() >= 6236

    private suspend fun isCatalogSynced(): Boolean =
        quranDao.getOfflinePackCount() >= 2 && quranDao.getPopulatedTranslationCatalogCount() >= 10

    private fun defaultTranslationPacks(): List<TranslationPackEntity> = listOf(
        TranslationPackEntity(
            id = "en_saheeh",
            resourceId = 20,
            name = "Saheeh International",
            language = "English",
            author = "Saheeh International",
            isBundled = true,
            isDownloaded = true,
            isEnabled = true,
        ),
        TranslationPackEntity(
            id = "en_haleem",
            resourceId = 85,
            name = "M.A.S. Abdel Haleem",
            language = "English",
            author = "Abdul Haleem",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "ur_jalandhari",
            resourceId = 234,
            name = "Fateh Muhammad Jalandhari",
            language = "Urdu",
            author = "Fatah Muhammad Jalandhari",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "hi_farooq",
            resourceId = 122,
            name = "Maulana Azizul Haque al-Umari",
            language = "Hindi",
            author = "Maulana Azizul Haque al-Umari",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "ur_roman",
            resourceId = 831,
            name = "Abul A'la Maududi (Roman Urdu)",
            language = "Roman Urdu",
            author = "Abul Ala Maududi",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "id_kfgqpc",
            resourceId = 134,
            name = "King Fahad Quran Complex",
            language = "Indonesian",
            author = "King Fahad Quran Complex",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "tr_diyanet",
            resourceId = 77,
            name = "Diyanet Isleri",
            language = "Turkish",
            author = "Diyanet Isleri",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "fa_kaldari",
            resourceId = 29,
            name = "Hussein Taji Kal Dari",
            language = "Persian",
            author = "Hussein Taji Kal Dari",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "bn_taisirul",
            resourceId = 161,
            name = "Taisirul Quran",
            language = "Bengali",
            author = "Tawheed Publication",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
        TranslationPackEntity(
            id = "bn_zakaria",
            resourceId = 213,
            name = "Dr. Abu Bakr Muhammad Zakaria",
            language = "Bengali",
            author = "Dr. Abu Bakr Muhammad Zakaria",
            isBundled = false,
            isDownloaded = false,
            isEnabled = false,
        ),
    )

    private fun defaultOfflinePacks(): List<OfflineContentPackEntity> = listOf(
        OfflineContentPackEntity(
            id = PACK_TAJWEED,
            title = "Tajweed colour script",
            subtitle = "Colour-coded Uthmani script highlighting Maddah, Ghunnah, Ikhfa, and Qalqalah",
            sizeLabel = "~1.9 MB",
            isDownloaded = false,
            isEnabled = false,
        ),
        OfflineContentPackEntity(
            id = PACK_MUSHAF_LINES,
            title = "15-line Madani Mushaf",
            subtitle = "Exact 604-page KFGQPC line-by-line Madani Mushaf layout for offline reading",
            sizeLabel = "~4.8 MB",
            isDownloaded = false,
            isEnabled = false,
        ),
    )

    companion object {
        const val ASSET_PATH = "quran/quran_bundle.json"
        const val PACK_TAJWEED = "tajweed_uthmani"
        const val PACK_MUSHAF_LINES = "mushaf_madani_lines"
    }
}
