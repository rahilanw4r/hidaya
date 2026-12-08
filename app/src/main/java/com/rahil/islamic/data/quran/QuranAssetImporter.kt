package com.rahil.islamic.data.quran

import android.content.Context
import com.rahil.islamic.data.room.AyahEntity
import com.rahil.islamic.data.room.KhatamGoalEntity
import com.rahil.islamic.data.room.QuranDao
import com.rahil.islamic.data.room.SurahEntity
import com.rahil.islamic.data.room.TranslationPackEntity
import com.rahil.islamic.domain.QuranSearchParser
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
 * One-time offline importer loading verified Quran Uthmani text and English translation
 * from `assets/quran/quran_bundle.json` into Room.
 */
@Singleton
class QuranAssetImporter @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val quranDao: QuranDao,
) {
    private val mutex = Mutex()
    private val json = Json { ignoreUnknownKeys = true }

    /** Ensures all 114 surahs and 6,236 ayahs are populated in Room. */
    suspend fun ensureImported() {
        if (isAlreadyImported()) return
        mutex.withLock {
            if (isAlreadyImported()) return
            withContext(Dispatchers.IO) {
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

                val defaultPacks = listOf(
                    TranslationPackEntity(
                        id = "en_saheeh",
                        name = "Saheeh International",
                        language = "English",
                        author = "Saheeh International",
                        isBundled = true,
                        isDownloaded = true,
                        isEnabled = true,
                    ),
                    TranslationPackEntity(
                        id = "ur_jalandhari",
                        name = "Fateh Muhammad Jalandhari",
                        language = "Urdu",
                        author = "Jalandhari",
                        isBundled = false,
                        isDownloaded = false,
                        isEnabled = false,
                    ),
                    TranslationPackEntity(
                        id = "hi_farooq",
                        name = "Muhammad Farooq Khan",
                        language = "Hindi",
                        author = "Suhel Farooq Khan",
                        isBundled = false,
                        isDownloaded = false,
                        isEnabled = false,
                    ),
                    TranslationPackEntity(
                        id = "ur_roman",
                        name = "Roman Urdu",
                        language = "Roman Urdu",
                        author = "Abul A'la Maududi",
                        isBundled = false,
                        isDownloaded = false,
                        isEnabled = false,
                    ),
                )

                val defaultGoal = KhatamGoalEntity(
                    id = 1,
                    dailyPagesTarget = 4,
                    pagesReadToday = 0,
                    lastReadDate = LocalDate.now().toString(),
                )

                quranDao.importBundle(
                    surahs = surahEntities,
                    ayahs = ayahEntities,
                    packs = defaultPacks,
                    defaultGoal = defaultGoal,
                )
            }
        }
    }

    private suspend fun isAlreadyImported(): Boolean =
        quranDao.getSurahCount() >= 114 && quranDao.getAyahCount() >= 6236

    private companion object {
        const val ASSET_PATH = "quran/quran_bundle.json"
    }
}
