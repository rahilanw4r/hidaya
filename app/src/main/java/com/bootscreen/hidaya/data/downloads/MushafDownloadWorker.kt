package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.data.room.MushafLineEntity
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.domain.QuranTextParser
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class MushafPageResponse(
    val verses: List<MushafVerse>,
)

@Serializable
private data class MushafVerse(
    @SerialName("verse_number") val verseNumber: Int,
    val words: List<MushafWord> = emptyList(),
)

@Serializable
private data class MushafWord(
    @SerialName("char_type_name") val charTypeName: String = "word",
    @SerialName("text_uthmani") val textUthmani: String = "",
    @SerialName("line_number") val lineNumber: Int = 1,
)

/**
 * WorkManager worker downloading the 15-line Madani Mushaf layout for all 604 pages into Room.
 */
@HiltWorker
class MushafDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val quranDao: QuranDao,
    private val importer: QuranAssetImporter,
) : CoroutineWorker(appContext, params) {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val packId = QuranAssetImporter.PACK_MUSHAF_LINES
        runCatching {
            importer.ensureImported()
            quranDao.deleteAllMushafLines()

            val batch = mutableListOf<MushafLineEntity>()
            for (page in 1..TOTAL_MUSHAF_PAGES) {
                val url =
                    "https://api.quran.com/api/v4/verses/by_page/$page?words=true&word_fields=text_uthmani,line_number"
                val body = TranslationDownloadWorker.fetchUrl(url)
                val parsed = json.decodeFromString<MushafPageResponse>(body)

                val linesMap = sortedMapOf<Int, MutableList<String>>()
                for (verse in parsed.verses) {
                    for (word in verse.words) {
                        val token = if (word.charTypeName == "end") {
                            "﴿${QuranTextParser.toArabicIndicDigits(verse.verseNumber)}﴾"
                        } else {
                            word.textUthmani
                        }
                        if (token.isNotBlank()) {
                            linesMap.getOrPut(word.lineNumber) { mutableListOf() }.add(token)
                        }
                    }
                }

                linesMap.forEach { (lineNumber, tokens) ->
                    batch.add(
                        MushafLineEntity(
                            pageNumber = page,
                            lineNumber = lineNumber,
                            textUthmani = tokens.joinToString(" "),
                        ),
                    )
                }

                if (batch.size >= 150 || page == TOTAL_MUSHAF_PAGES) {
                    quranDao.insertMushafLines(batch.toList())
                    batch.clear()
                    val pct = (page * 100) / TOTAL_MUSHAF_PAGES
                    setProgress(
                        workDataOf(
                            TranslationDownloadWorker.KEY_PACK_ID to packId,
                            TranslationDownloadWorker.KEY_PROGRESS to pct,
                        ),
                    )
                }
            }

            quranDao.updateOfflinePackStatus(packId, downloaded = true, enabled = true)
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

    private companion object {
        const val TOTAL_MUSHAF_PAGES = 604
    }
}
