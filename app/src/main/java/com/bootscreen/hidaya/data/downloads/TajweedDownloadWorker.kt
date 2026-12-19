package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.data.room.AyahTajweedEntity
import com.bootscreen.hidaya.data.room.QuranDao
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class QuranComTajweedResponse(
    val verses: List<QuranComTajweedVerse>,
)

@Serializable
private data class QuranComTajweedVerse(
    @SerialName("verse_key") val verseKey: String,
    @SerialName("text_uthmani_tajweed") val textUthmaniTajweed: String,
)

/**
 * WorkManager worker downloading Uthmani Tajweed markup for all 6,236 Ayahs into Room.
 */
@HiltWorker
class TajweedDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val quranDao: QuranDao,
    private val importer: QuranAssetImporter,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val packId = QuranAssetImporter.PACK_TAJWEED
        runCatching {
            importer.ensureImported()
            setProgress(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_PROGRESS to 10,
                ),
            )

            val body = TranslationDownloadWorker.fetchUrl(
                "https://api.quran.com/api/v4/quran/verses/uthmani_tajweed",
            )
            setProgress(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_PROGRESS to 45,
                ),
            )

            val parsed = json.decodeFromString<QuranComTajweedResponse>(body)
            require(parsed.verses.size == 6236) {
                "Unexpected tajweed verse count: ${parsed.verses.size}"
            }

            quranDao.deleteAllTajweedAyahs()
            val entities = parsed.verses.map { verse ->
                AyahTajweedEntity(
                    ayahKey = verse.verseKey,
                    textUthmaniTajweed = verse.textUthmaniTajweed,
                )
            }

            var inserted = 0
            entities.chunked(500).forEach { chunk ->
                quranDao.insertTajweedAyahs(chunk)
                inserted += chunk.size
                val pct = 45 + ((inserted * 50) / entities.size)
                setProgress(
                    workDataOf(
                        TranslationDownloadWorker.KEY_PACK_ID to packId,
                        TranslationDownloadWorker.KEY_PROGRESS to pct.coerceAtMost(95),
                    ),
                )
            }

            quranDao.updateOfflinePackStatus(packId, downloaded = true, enabled = true)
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
}
