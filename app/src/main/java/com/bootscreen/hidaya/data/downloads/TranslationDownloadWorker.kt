package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.data.room.AyahTranslationEntity
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.domain.QuranTextParser
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class QuranComTranslationsResponse(
    val translations: List<QuranComTranslationItem>,
)

@Serializable
private data class QuranComTranslationItem(
    val text: String = "",
)

/**
 * WorkManager worker downloading a Quran translation pack from Quran.com API v4 into Room.
 */
@HiltWorker
class TranslationDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val quranDao: QuranDao,
    private val importer: QuranAssetImporter,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val packId = inputData.getString(KEY_PACK_ID) ?: return@withContext Result.failure()
        val resourceId = inputData.getInt(KEY_RESOURCE_ID, 0)
        if (resourceId <= 0) return@withContext Result.failure()

        runCatching {
            importer.ensureImported()
            setProgress(workDataOf(KEY_PACK_ID to packId, KEY_PROGRESS to 10))

            val body = fetchUrl("https://api.quran.com/api/v4/quran/translations/$resourceId")
            setProgress(workDataOf(KEY_PACK_ID to packId, KEY_PROGRESS to 45))

            val parsed = json.decodeFromString<QuranComTranslationsResponse>(body)
            val ayahKeys = quranDao.getAllAyahKeysOrdered()
            require(parsed.translations.size == ayahKeys.size) {
                "Unexpected translation count: ${parsed.translations.size}"
            }

            quranDao.deleteTranslationsForPack(packId)
            val entities = ayahKeys.mapIndexed { index, ayahKey ->
                AyahTranslationEntity(
                    packId = packId,
                    ayahKey = ayahKey,
                    text = QuranTextParser.cleanTranslationText(parsed.translations[index].text),
                )
            }

            val total = entities.size
            var inserted = 0
            entities.chunked(500).forEach { chunk ->
                quranDao.insertAyahTranslations(chunk)
                inserted += chunk.size
                val pct = 45 + ((inserted * 50) / total)
                setProgress(workDataOf(KEY_PACK_ID to packId, KEY_PROGRESS to pct.coerceAtMost(95)))
            }

            quranDao.updateTranslationPackStatus(packId, downloaded = true, enabled = true)
            quranDao.setActiveTranslationPack(packId)
            setProgress(workDataOf(KEY_PACK_ID to packId, KEY_PROGRESS to 100))
            Result.success()
        }.getOrElse { error ->
            Result.failure(
                workDataOf(
                    KEY_PACK_ID to packId,
                    KEY_ERROR to (error.message ?: "Download failed"),
                ),
            )
        }
    }

    companion object {
        const val KEY_PACK_ID = "pack_id"
        const val KEY_RESOURCE_ID = "resource_id"
        const val KEY_PROGRESS = "progress"
        const val KEY_ERROR = "error"

        internal fun fetchUrl(urlString: String): String {
            val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "HidayaApp/1.0")
            }
            return try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code while fetching $urlString")
                }
                connection.inputStream.bufferedReader().use { it.readText() }
            } finally {
                connection.disconnect()
            }
        }
    }
}
