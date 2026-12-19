package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.audio.RoomRecitersRepository
import com.bootscreen.hidaya.data.room.AudioDao
import com.bootscreen.hidaya.data.room.DownloadedSurahAudioEntity
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * WorkManager worker downloading a Surah MP3 file into app-internal storage for offline playback.
 */
@HiltWorker
class SurahAudioDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val audioDao: AudioDao,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val reciterId = inputData.getInt(KEY_RECITER_ID, 0)
        val surahId = inputData.getInt(KEY_SURAH_ID, 0)
        val audioUrl = inputData.getString(KEY_AUDIO_URL)
        if (reciterId <= 0 || surahId !in 1..114 || audioUrl.isNullOrBlank()) {
            return@withContext Result.failure()
        }

        val trackKey = RoomRecitersRepository.trackKey(reciterId, surahId)
        val audioDir = File(applicationContext.filesDir, "audio/$reciterId").apply { mkdirs() }
        val targetFile = File(audioDir, "$surahId.mp3")
        val tempFile = File(audioDir, "$surahId.mp3.part")

        runCatching {
            val connection = (URL(audioUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 30_000
                requestMethod = "GET"
                setRequestProperty("User-Agent", "HidayaApp/1.0")
            }
            try {
                val code = connection.responseCode
                if (code !in 200..299) {
                    error("HTTP $code while downloading audio")
                }

                val totalBytes = connection.contentLengthLong
                var downloadedBytes = 0L
                var lastReportedPct = -1

                connection.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloadedBytes += read
                            if (totalBytes > 0L) {
                                val pct = ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 99)
                                if (pct != lastReportedPct && pct % 5 == 0) {
                                    lastReportedPct = pct
                                    setProgress(
                                        workDataOf(
                                            TranslationDownloadWorker.KEY_PACK_ID to trackKey,
                                            TranslationDownloadWorker.KEY_PROGRESS to pct,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            } finally {
                connection.disconnect()
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }

            audioDao.insertDownloadedAudio(
                DownloadedSurahAudioEntity(
                    trackKey = trackKey,
                    reciterId = reciterId,
                    surahId = surahId,
                    localPath = targetFile.absolutePath,
                    fileSizeBytes = targetFile.length(),
                    downloadedAt = System.currentTimeMillis(),
                ),
            )
            Result.success()
        }.getOrElse { error ->
            tempFile.delete()
            Result.failure(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to trackKey,
                    TranslationDownloadWorker.KEY_ERROR to (error.message ?: "Download failed"),
                ),
            )
        }
    }

    companion object {
        const val KEY_RECITER_ID = "reciter_id"
        const val KEY_SURAH_ID = "surah_id"
        const val KEY_AUDIO_URL = "audio_url"
    }
}
