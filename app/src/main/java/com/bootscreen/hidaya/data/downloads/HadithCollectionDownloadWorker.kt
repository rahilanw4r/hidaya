package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.hadith.BasetHadithParser
import com.bootscreen.hidaya.data.hadith.HadithApiResponse
import com.bootscreen.hidaya.data.hadith.HadithAssetImporter
import com.bootscreen.hidaya.data.room.HadithDao
import com.bootscreen.hidaya.data.room.HadithEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * WorkManager worker downloading a complete Hadith collection (English + Arabic) into Room.
 */
@HiltWorker
class HadithCollectionDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val hadithDao: HadithDao,
    private val importer: HadithAssetImporter,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val collectionId = inputData.getString(KEY_COLLECTION_ID) ?: return@withContext Result.failure()
        val packId = packKey(collectionId)

        runCatching {
            importer.ensureImported()
            val collection = hadithDao.getCollection(collectionId)
                ?: error("Unknown collection: $collectionId")
            setProgress(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_PROGRESS to 10,
                ),
            )

            val entities = if (collection.sourceType == "baset" && collection.sourcePath.isNotBlank()) {
                val bookBody = TranslationDownloadWorker.fetchUrl(
                    BasetHadithParser.buildBookUrl(collection.sourcePath),
                )
                setProgress(
                    workDataOf(
                        TranslationDownloadWorker.KEY_PACK_ID to packId,
                        TranslationDownloadWorker.KEY_PROGRESS to 55,
                    ),
                )
                BasetHadithParser.parseBookHadiths(
                    collectionId = collectionId,
                    collectionName = collection.name,
                    defaultGrade = collection.defaultGrade,
                    sourceLabel = collection.sourceLabel,
                    jsonText = bookBody,
                )
            } else {
                val engBody = TranslationDownloadWorker.fetchUrl(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/eng-$collectionId.min.json",
                )
                setProgress(
                    workDataOf(
                        TranslationDownloadWorker.KEY_PACK_ID to packId,
                        TranslationDownloadWorker.KEY_PROGRESS to 35,
                    ),
                )

                val araBody = TranslationDownloadWorker.fetchUrl(
                    "https://cdn.jsdelivr.net/gh/fawazahmed0/hadith-api@1/editions/ara-$collectionId.min.json",
                )
                setProgress(
                    workDataOf(
                        TranslationDownloadWorker.KEY_PACK_ID to packId,
                        TranslationDownloadWorker.KEY_PROGRESS to 60,
                    ),
                )

                val engParsed = json.decodeFromString<HadithApiResponse>(engBody)
                val araMap = json.decodeFromString<HadithApiResponse>(araBody).hadiths.associate { item ->
                    HadithAssetImporter.normalizeHadithNumber(item.hadithnumber) to item.text
                }

                engParsed.hadiths.map { item ->
                    val num = HadithAssetImporter.normalizeHadithNumber(item.hadithnumber)
                    val bookNum = item.reference?.book?.takeIf { it > 0 } ?: 1
                    HadithEntity(
                        hadithKey = "${collectionId}_$num",
                        collectionId = collectionId,
                        chapterNumber = bookNum,
                        hadithNumber = num,
                        hadithSort = num.toDoubleOrNull() ?: 0.0,
                        textArabic = araMap[num].orEmpty(),
                        textEnglish = item.text,
                        grading = HadithAssetImporter.formatGrade(item.grades, collection.defaultGrade),
                        referenceText = "${collection.name} · Book $bookNum, Hadith $num",
                        translationSource = collection.sourceLabel,
                    )
                }
            }

            var inserted = 0
            entities.chunked(500).forEach { chunk ->
                hadithDao.insertHadiths(chunk)
                inserted += chunk.size
                val pct = 60 + ((inserted * 38) / entities.size.coerceAtLeast(1))
                setProgress(
                    workDataOf(
                        TranslationDownloadWorker.KEY_PACK_ID to packId,
                        TranslationDownloadWorker.KEY_PROGRESS to pct.coerceAtMost(98),
                    ),
                )
            }

            hadithDao.updateCollectionDownloaded(collectionId, downloaded = true)
            setProgress(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_PROGRESS to 100,
                ),
            )
            Result.success()
        }.getOrElse { error ->
            Result.failure(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_ERROR to (error.message ?: "Download failed"),
                ),
            )
        }
    }

    companion object {
        const val KEY_COLLECTION_ID = "collection_id"
        fun packKey(collectionId: String): String = "hadith_$collectionId"
    }
}
