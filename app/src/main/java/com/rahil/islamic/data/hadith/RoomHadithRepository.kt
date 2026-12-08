package com.rahil.islamic.data.hadith

import com.rahil.islamic.data.downloads.TranslationDownloadWorker
import com.rahil.islamic.data.room.HadithBookmarkEntity
import com.rahil.islamic.data.room.HadithCollectionEntity
import com.rahil.islamic.data.room.HadithDao
import com.rahil.islamic.data.room.HadithEntity
import com.rahil.islamic.data.room.HadithWithMetaRow
import com.rahil.islamic.domain.model.HadithChapterInfo
import com.rahil.islamic.domain.model.HadithCollectionInfo
import com.rahil.islamic.domain.model.HadithItem
import com.rahil.islamic.domain.repository.HadithRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Room-backed repository with on-demand section/hadith fetching from `fawazahmed0/hadith-api`.
 */
@Singleton
class RoomHadithRepository @Inject constructor(
    private val hadithDao: HadithDao,
    private val importer: HadithAssetImporter,
) : HadithRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun ensureInitialized() {
        importer.ensureImported()
    }

    override fun observeCollections(): Flow<List<HadithCollectionInfo>> =
        hadithDao.observeCollections().map { rows -> rows.map { it.toDomain() } }

    override fun observeCollection(collectionId: String): Flow<HadithCollectionInfo?> =
        hadithDao.observeCollection(collectionId).map { it?.toDomain() }

    override fun observeChapters(collectionId: String): Flow<List<HadithChapterInfo>> =
        hadithDao.observeChapters(collectionId).map { rows ->
            rows.map { row ->
                HadithChapterInfo(
                    collectionId = row.collectionId,
                    chapterNumber = row.chapterNumber,
                    title = row.title,
                    firstHadith = row.firstHadith,
                    lastHadith = row.lastHadith,
                )
            }
        }

    override fun observeChapterHadiths(
        collectionId: String,
        chapterNumber: Int,
    ): Flow<List<HadithItem>> =
        hadithDao.observeChapterHadiths(collectionId, chapterNumber).map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeHadithByKey(hadithKey: String): Flow<HadithItem?> =
        hadithDao.observeHadithByKey(hadithKey).map { it?.toDomain() }

    override fun observeBookmarks(): Flow<List<HadithItem>> =
        hadithDao.observeBookmarks().map { rows -> rows.map { it.toDomain() } }

    override suspend fun ensureChapterLoaded(
        collectionId: String,
        chapterNumber: Int,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        importer.ensureImported()
        if (hadithDao.countHadithsInChapter(collectionId, chapterNumber) > 0) {
            return@withContext Result.success(Unit)
        }

        val collection = hadithDao.getCollection(collectionId)
        val defaultGrade = collection?.defaultGrade ?: "Verified"

        runCatching {
            val engBody = TranslationDownloadWorker.fetchUrl(
                "$CDN_BASE/eng-$collectionId/sections/$chapterNumber.min.json",
            )
            val engParsed = json.decodeFromString<HadithApiResponse>(engBody)

            val araMap = runCatching {
                val araBody = TranslationDownloadWorker.fetchUrl(
                    "$CDN_BASE/ara-$collectionId/sections/$chapterNumber.min.json",
                )
                json.decodeFromString<HadithApiResponse>(araBody).hadiths.associate { item ->
                    HadithAssetImporter.normalizeHadithNumber(item.hadithnumber) to item.text
                }
            }.getOrDefault(emptyMap())

            val entities = engParsed.hadiths.map { item ->
                val num = HadithAssetImporter.normalizeHadithNumber(item.hadithnumber)
                HadithEntity(
                    hadithKey = "${collectionId}_$num",
                    collectionId = collectionId,
                    chapterNumber = item.reference?.book?.takeIf { it > 0 } ?: chapterNumber,
                    hadithNumber = num,
                    hadithSort = num.toDoubleOrNull() ?: 0.0,
                    textArabic = araMap[num].orEmpty(),
                    textEnglish = item.text,
                    grading = HadithAssetImporter.formatGrade(item.grades, defaultGrade),
                )
            }
            if (entities.isNotEmpty()) {
                hadithDao.insertHadiths(entities)
            }
        }
    }

    override suspend fun jumpToHadith(
        collectionId: String,
        hadithNumber: String,
    ): Result<HadithItem> = withContext(Dispatchers.IO) {
        importer.ensureImported()
        val normalized = hadithNumber.trim()
        hadithDao.findHadithByNumber(collectionId, normalized)?.let { existing ->
            return@withContext Result.success(existing.toDomain())
        }

        val collection = hadithDao.getCollection(collectionId)
        val defaultGrade = collection?.defaultGrade ?: "Verified"

        runCatching {
            val engBody = TranslationDownloadWorker.fetchUrl(
                "$CDN_BASE/eng-$collectionId/$normalized.min.json",
            )
            val engParsed = json.decodeFromString<HadithApiResponse>(engBody)
            val first = engParsed.hadiths.firstOrNull()
                ?: error("Hadith #$normalized not found in ${collection?.name ?: collectionId}.")

            val araText = runCatching {
                val araBody = TranslationDownloadWorker.fetchUrl(
                    "$CDN_BASE/ara-$collectionId/$normalized.min.json",
                )
                json.decodeFromString<HadithApiResponse>(araBody).hadiths.firstOrNull()?.text.orEmpty()
            }.getOrDefault("")

            val num = HadithAssetImporter.normalizeHadithNumber(first.hadithnumber)
            val entity = HadithEntity(
                hadithKey = "${collectionId}_$num",
                collectionId = collectionId,
                chapterNumber = first.reference?.book?.takeIf { it > 0 } ?: 1,
                hadithNumber = num,
                hadithSort = num.toDoubleOrNull() ?: 0.0,
                textArabic = araText,
                textEnglish = first.text,
                grading = HadithAssetImporter.formatGrade(first.grades, defaultGrade),
            )
            hadithDao.insertHadiths(listOf(entity))
            requireNotNull(hadithDao.findHadithByNumber(collectionId, num)).toDomain()
        }
    }

    override suspend fun toggleBookmark(hadith: HadithItem) {
        if (hadithDao.isBookmarked(hadith.hadithKey)) {
            hadithDao.deleteBookmark(hadith.hadithKey)
        } else {
            hadithDao.insertBookmark(
                HadithBookmarkEntity(
                    hadithKey = hadith.hadithKey,
                    collectionId = hadith.collectionId,
                    hadithNumber = hadith.hadithNumber,
                    addedAt = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun deleteOfflineCollection(collectionId: String) {
        val collection = hadithDao.getCollection(collectionId) ?: return
        if (collection.isBundled) return
        hadithDao.deleteHadithsForCollection(collectionId)
        hadithDao.updateCollectionDownloaded(collectionId, downloaded = false)
    }

    private fun HadithCollectionEntity.toDomain() = HadithCollectionInfo(
        id = id,
        name = name,
        nameArabic = nameArabic,
        author = author,
        defaultGrade = defaultGrade,
        accentHex = accentHex,
        totalHadiths = hadithCount,
        chapterCount = chapterCount,
        isBundled = isBundled,
        isDownloaded = isDownloaded,
    )

    private fun HadithWithMetaRow.toDomain() = HadithItem(
        hadithKey = hadithKey,
        collectionId = collectionId,
        collectionName = collectionName,
        chapterNumber = chapterNumber,
        chapterTitle = chapterTitle,
        hadithNumber = hadithNumber,
        textArabic = textArabic,
        textEnglish = textEnglish,
        grading = grading,
        isBookmarked = isBookmarked,
    )

    private companion object {
        const val CDN_BASE = "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions"
    }
}
