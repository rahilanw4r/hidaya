package com.bootscreen.hidaya.data.quran

import com.bootscreen.hidaya.data.room.AyahSearchRow
import com.bootscreen.hidaya.data.room.AyahWithBookmarkRow
import com.bootscreen.hidaya.data.room.BookmarkEntity
import com.bootscreen.hidaya.data.room.FavouriteSurahEntity
import com.bootscreen.hidaya.data.room.KhatamGoalEntity
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.data.room.ReadPageLogEntity
import com.bootscreen.hidaya.data.room.ReadingProgressEntity
import com.bootscreen.hidaya.data.room.SurahWithFavouriteRow
import com.bootscreen.hidaya.domain.DailyAyahCatalog
import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.AyahSearchHit
import com.bootscreen.hidaya.domain.model.BookmarkItem
import com.bootscreen.hidaya.domain.model.DailyAyah
import com.bootscreen.hidaya.domain.model.JuzSummary
import com.bootscreen.hidaya.domain.model.KhatamGoal
import com.bootscreen.hidaya.domain.model.MushafLine
import com.bootscreen.hidaya.domain.model.OfflineContentPack
import com.bootscreen.hidaya.domain.model.ReadingProgress
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.model.TranslationPack
import com.bootscreen.hidaya.domain.repository.QuranRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed implementation of [QuranRepository].
 */
@Singleton
class RoomQuranRepository @Inject constructor(
    private val quranDao: QuranDao,
    private val importer: QuranAssetImporter,
) : QuranRepository {

    override suspend fun ensureInitialized() {
        importer.ensureImported()
    }

    override fun observeSurahs(): Flow<List<SurahInfo>> =
        quranDao.observeSurahs().map { rows -> rows.map { it.toDomain() } }

    override fun observeSurah(surahId: Int): Flow<SurahInfo?> =
        quranDao.observeSurah(surahId).map { it?.toDomain() }

    override fun observeJuzSummaries(): Flow<List<JuzSummary>> =
        quranDao.observeJuzSummaries().map { rows ->
            rows.map { row ->
                JuzSummary(
                    juzNumber = row.juzNumber,
                    startSurahId = row.startSurahId,
                    startSurahName = row.startSurahName,
                    startAyahNumber = row.startAyahNumber,
                    ayahCount = row.ayahCount,
                )
            }
        }

    override fun observeFavouriteSurahs(): Flow<List<SurahInfo>> =
        quranDao.observeFavouriteSurahs().map { rows -> rows.map { it.toDomain() } }

    override fun observeBookmarks(): Flow<List<BookmarkItem>> =
        quranDao.observeBookmarks().map { rows ->
            rows.map { row ->
                BookmarkItem(
                    ayahKey = row.ayahKey,
                    surahId = row.surahId,
                    surahNameEnglish = row.surahNameEnglish,
                    ayahNumber = row.ayahNumber,
                    pageNumber = row.pageNumber,
                    textUthmani = row.textUthmani,
                    translationText = row.translationEn,
                    addedAt = row.addedAt,
                )
            }
        }

    override fun observeAllAyahs(): Flow<List<AyahInfo>> =
        quranDao.observeAllAyahs().map { rows -> rows.map { it.toDomain() } }

    override fun observeAyahsForSurah(surahId: Int): Flow<List<AyahInfo>> =
        quranDao.observeAyahsForSurah(surahId).map { rows -> rows.map { it.toDomain() } }

    override fun observeAyahsForJuz(juzNumber: Int): Flow<List<AyahInfo>> =
        quranDao.observeAyahsForJuz(juzNumber).map { rows -> rows.map { it.toDomain() } }

    override fun observeAyahsForPage(pageNumber: Int): Flow<List<AyahInfo>> =
        quranDao.observeAyahsForPage(pageNumber).map { rows -> rows.map { it.toDomain() } }

    override fun observeMushafLinesForPage(pageNumber: Int): Flow<List<MushafLine>> =
        quranDao.observeMushafLinesForPage(pageNumber).map { rows ->
            rows.map { row ->
                MushafLine(
                    pageNumber = row.pageNumber,
                    lineNumber = row.lineNumber,
                    textUthmani = row.textUthmani,
                )
            }
        }

    override fun observeReadingProgress(): Flow<ReadingProgress?> =
        quranDao.observeReadingProgress().map { row ->
            row?.let {
                ReadingProgress(
                    surahId = it.surahId,
                    surahNameEnglish = it.surahNameEnglish,
                    surahNameArabic = it.surahNameArabic,
                    ayahNumber = it.ayahNumber,
                    totalAyahsInSurah = it.totalAyahsInSurah,
                    pageNumber = it.pageNumber,
                )
            }
        }

    override fun observeKhatamGoal(): Flow<KhatamGoal> {
        val today = LocalDate.now().toString()
        return quranDao.observeKhatamGoal().map { entity ->
            if (entity == null) {
                KhatamGoal(dailyPagesTarget = 4, pagesReadToday = 0)
            } else {
                val pagesToday = if (entity.lastReadDate == today) entity.pagesReadToday else 0
                KhatamGoal(
                    dailyPagesTarget = entity.dailyPagesTarget,
                    pagesReadToday = pagesToday,
                )
            }
        }
    }

    override fun observeTranslationPacks(): Flow<List<TranslationPack>> =
        quranDao.observeTranslationPacks().map { rows ->
            rows.map { row ->
                TranslationPack(
                    id = row.id,
                    resourceId = row.resourceId,
                    name = row.name,
                    language = row.language,
                    author = row.author,
                    isBundled = row.isBundled,
                    isDownloaded = row.isDownloaded,
                    isEnabled = row.isEnabled,
                )
            }
        }

    override fun observeOfflineContentPacks(): Flow<List<OfflineContentPack>> =
        quranDao.observeOfflineContentPacks().map { rows ->
            rows.map { row ->
                OfflineContentPack(
                    id = row.id,
                    title = row.title,
                    subtitle = row.subtitle,
                    sizeLabel = row.sizeLabel,
                    isDownloaded = row.isDownloaded,
                    isEnabled = row.isEnabled,
                )
            }
        }

    override suspend fun selectTranslationPack(packId: String) {
        val pack = quranDao.getTranslationPack(packId) ?: return
        if (pack.isDownloaded) {
            quranDao.setActiveTranslationPack(packId)
        }
    }

    override suspend fun deleteTranslationPack(packId: String) {
        val pack = quranDao.getTranslationPack(packId) ?: return
        if (pack.isBundled) return
        quranDao.deleteTranslationsForPack(packId)
        quranDao.updateTranslationPackStatus(packId, downloaded = false, enabled = false)
        if (pack.isEnabled) {
            quranDao.setActiveTranslationPack("en_saheeh")
        }
    }

    override suspend fun setOfflinePackEnabled(packId: String, enabled: Boolean) {
        quranDao.setOfflinePackEnabled(packId, enabled)
    }

    override suspend fun deleteOfflineContentPack(packId: String) {
        when (packId) {
            QuranAssetImporter.PACK_TAJWEED -> quranDao.deleteAllTajweedAyahs()
            QuranAssetImporter.PACK_MUSHAF_LINES -> quranDao.deleteAllMushafLines()
        }
        quranDao.updateOfflinePackStatus(packId, downloaded = false, enabled = false)
    }

    override suspend fun toggleSurahFavourite(surahId: Int) {
        if (quranDao.isSurahFavourite(surahId)) {
            quranDao.deleteFavouriteSurah(surahId)
        } else {
            quranDao.insertFavouriteSurah(
                FavouriteSurahEntity(surahId = surahId, addedAt = System.currentTimeMillis()),
            )
        }
    }

    override suspend fun toggleAyahBookmark(ayahKey: String, surahId: Int, ayahNumber: Int) {
        if (quranDao.isAyahBookmarked(ayahKey)) {
            quranDao.deleteBookmark(ayahKey)
        } else {
            quranDao.insertBookmark(
                BookmarkEntity(
                    ayahKey = ayahKey,
                    surahId = surahId,
                    ayahNumber = ayahNumber,
                    addedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun updateReadingProgress(surahId: Int, ayahNumber: Int, pageNumber: Int) {
        val now = System.currentTimeMillis()
        quranDao.upsertReadingProgress(
            ReadingProgressEntity(
                id = 1,
                surahId = surahId,
                ayahNumber = ayahNumber,
                pageNumber = pageNumber,
                updatedAt = now,
            ),
        )
        val today = LocalDate.now().toString()
        quranDao.insertReadPage(ReadPageLogEntity(readDate = today, pageNumber = pageNumber))
        val pagesCount = quranDao.countPagesReadOnDate(today)
        val existingGoal = quranDao.getKhatamGoal()
        quranDao.upsertKhatamGoal(
            KhatamGoalEntity(
                id = 1,
                dailyPagesTarget = existingGoal?.dailyPagesTarget ?: 4,
                pagesReadToday = pagesCount,
                lastReadDate = today,
            ),
        )
    }

    override suspend fun setDailyKhatamTarget(pages: Int) {
        val clamped = pages.coerceIn(1, 30)
        val today = LocalDate.now().toString()
        val existing = quranDao.getKhatamGoal()
        val readToday = if (existing?.lastReadDate == today) existing.pagesReadToday else 0
        quranDao.upsertKhatamGoal(
            KhatamGoalEntity(
                id = 1,
                dailyPagesTarget = clamped,
                pagesReadToday = readToday,
                lastReadDate = today,
            ),
        )
    }

    override suspend fun findAyahReference(surahId: Int, ayahNumber: Int): AyahSearchHit? =
        quranDao.getAyahReference(surahId, ayahNumber)?.toDomain()

    override suspend fun findFirstAyahOnPage(pageNumber: Int): AyahSearchHit? =
        quranDao.getFirstAyahOnPage(pageNumber)?.toDomain()

    override suspend fun searchSurahs(query: String): List<SurahInfo> =
        quranDao.searchSurahs(query).map { it.toDomain() }

    override suspend fun searchAyahs(
        rawQuery: String,
        normalizedArabicQuery: String,
    ): List<AyahSearchHit> =
        quranDao.searchAyahs(rawQuery, normalizedArabicQuery).map { it.toDomain() }

    override suspend fun getAllAyahKeysOrdered(): List<String> =
        quranDao.getAllAyahKeysOrdered()

    override suspend fun getDailyAyahByKey(
        ayahKey: String,
        preferredPackId: String?,
        fallbackLanguageName: String?,
    ): DailyAyah? {
        val row = quranDao.getDailyAyahRow(ayahKey) ?: return null

        val explicitPack = preferredPackId
            ?.takeIf { it.isNotBlank() && it != "active" }
            ?.let { id -> quranDao.getTranslationPack(id)?.takeIf { it.isDownloaded } }

        val appLangPack = if (explicitPack == null && !fallbackLanguageName.isNullOrBlank()) {
            quranDao.getDownloadedPackForLanguage(fallbackLanguageName)
        } else null

        val activePack = explicitPack ?: appLangPack ?: quranDao.getEnabledCustomTranslationPack()

        val (localizedText, localizedSource) = if (activePack != null && !activePack.isBundled) {
            val text = quranDao.getTranslationTextForPack(activePack.id, ayahKey)
            if (!text.isNullOrBlank()) text to activePack.author else null to null
        } else if (activePack != null && activePack.id == "en_haleem") {
            val text = quranDao.getTranslationTextForPack(activePack.id, ayahKey)
            if (!text.isNullOrBlank()) text to activePack.author else null to null
        } else {
            null to null
        }

        return DailyAyah(
            ayahKey = row.ayahKey,
            surahId = row.surahId,
            ayahNumber = row.ayahNumber,
            surahNameEnglish = row.surahNameEnglish,
            surahNameArabic = row.surahNameArabic,
            textArabic = row.textUthmani,
            translationEnglish = row.translationEn,
            localizedTranslation = localizedText,
            localizedTranslationSource = localizedSource,
            themeLabel = DailyAyahCatalog.themeForKey(row.ayahKey),
            isBookmarked = row.isBookmarked,
        )
    }

    private fun SurahWithFavouriteRow.toDomain() = SurahInfo(
        id = id,
        nameArabic = nameArabic,
        nameEnglish = nameEnglish,
        meaning = meaning,
        revelationPlace = revelationPlace,
        bismillahPre = bismillahPre,
        startPage = startPage,
        endPage = endPage,
        ayahCount = ayahCount,
        isFavourite = isFavourite,
    )

    private fun AyahWithBookmarkRow.toDomain() = AyahInfo(
        ayahKey = ayahKey,
        surahId = surahId,
        ayahNumber = ayahNumber,
        juzNumber = juzNumber,
        pageNumber = pageNumber,
        textUthmani = textUthmani,
        textTajweed = textTajweed,
        translationText = translationText,
        isBookmarked = isBookmarked,
    )

    private fun AyahSearchRow.toDomain() = AyahSearchHit(
        ayahKey = ayahKey,
        surahId = surahId,
        surahNameEnglish = surahNameEnglish,
        ayahNumber = ayahNumber,
        pageNumber = pageNumber,
        juzNumber = juzNumber,
        textUthmani = textUthmani,
        translationText = translationEn,
    )
}
