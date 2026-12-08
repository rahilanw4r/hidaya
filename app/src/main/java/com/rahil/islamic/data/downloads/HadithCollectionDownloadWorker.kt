package com.rahil.islamic.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.rahil.islamic.data.hadith.HadithApiResponse
import com.rahil.islamic.data.hadith.HadithAssetImporter
import com.rahil.islamic.data.room.HadithDao
import com.rahil.islamic.data.room.HadithEntity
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

            val entities = engParsed.hadiths.map { item ->
                val num = HadithAssetImporter.normalizeHadithNumber(item.hadithnumber)
                HadithEntity(
                    hadithKey = "${collectionId}_$num",
                    collectionId = collectionId,
                    chapterNumber = item.reference?.book?.takeIf { it > 0 } ?: 1,
                    hadithNumber = num,
                    hadithSort = num.toDoubleOrNull() ?: 0.0,
                    textArabic = araMap[num].orEmpty(),
                    textEnglish = item.text,
                    grading = HadithAssetImporter.formatGrade(item.grades, collection.defaultGrade),
                )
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
