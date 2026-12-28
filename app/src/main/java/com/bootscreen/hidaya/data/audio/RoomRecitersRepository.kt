package com.bootscreen.hidaya.data.audio

import com.bootscreen.hidaya.data.downloads.TranslationDownloadWorker
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.data.room.AudioDao
import com.bootscreen.hidaya.data.room.FavouriteReciterEntity
import com.bootscreen.hidaya.data.room.QuranDao
import com.bootscreen.hidaya.data.room.ReciterTrackUrlEntity
import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import java.io.File
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class ChapterRecitationsResponse(
    @SerialName("audio_files") val audioFiles: List<ChapterAudioFile> = emptyList(),
)

@Serializable
private data class ChapterAudioFile(
    @SerialName("chapter_id") val chapterId: Int? = null,
    @SerialName("file_size") val fileSize: Double = 0.0,
    @SerialName("audio_url") val audioUrl: String = "",
)

/**
 * Room-backed repository providing Quran.com reciters, surah tracks, and offline MP3 cleanup.
 */
@Singleton
class RoomRecitersRepository @Inject constructor(
    private val audioDao: AudioDao,
    private val quranDao: QuranDao,
    private val importer: QuranAssetImporter,
) : RecitersRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override fun observeReciters(): Flow<List<ReciterInfo>> =
        audioDao.observeFavouriteReciterIds().map { favIds ->
            val favSet = favIds.toSet()
            ReciterCatalog.ENTRIES.map { entry ->
                entry.info.copy(isFavourite = entry.info.id in favSet)
            }
        }

    override fun observeReciter(reciterId: Int): Flow<ReciterInfo?> =
        observeReciters().map { list -> list.firstOrNull { it.id == reciterId } }

    override fun observeTracksForReciter(reciterId: Int): Flow<List<ReciterTrack>> =
        combine(
            quranDao.observeSurahs(),
            audioDao.observeTrackUrlsForReciter(reciterId),
            audioDao.observeDownloadedForReciter(reciterId),
        ) { surahs, cachedUrls, downloaded ->
            val catalogEntry = ReciterCatalog.byId(reciterId)
            val urlMap = cachedUrls.associateBy { it.surahId }
            val downloadMap = downloaded.associateBy { it.surahId }

            surahs.map { surah ->
                val dl = downloadMap[surah.id]
                val localFileExists = dl != null && File(dl.localPath).exists()
                val cachedUrl = urlMap[surah.id]?.audioUrl?.takeIf { url ->
                    url.isNotBlank() && !url.contains("siddiq_al-minshawi/mujawwad")
                }
                val audioUrl = cachedUrl
                    ?: catalogEntry?.fallbackUrl(surah.id)
                    ?: ""
                ReciterTrack(
                    trackKey = trackKey(reciterId, surah.id),
                    reciterId = reciterId,
                    surahId = surah.id,
                    surahNameEnglish = surah.nameEnglish,
                    surahNameArabic = surah.nameArabic,
                    ayahCount = surah.ayahCount,
                    audioUrl = audioUrl,
                    localFilePath = if (localFileExists) dl?.localPath else null,
                    isDownloaded = localFileExists,
                )
            }
        }

    override suspend fun toggleFavouriteReciter(reciterId: Int) {
        if (audioDao.isFavouriteReciter(reciterId)) {
            audioDao.deleteFavouriteReciter(reciterId)
        } else {
            audioDao.insertFavouriteReciter(
                FavouriteReciterEntity(reciterId = reciterId, addedAt = System.currentTimeMillis()),
            )
        }
    }

    override suspend fun refreshTracksFromNetwork(reciterId: Int) {
        withContext(Dispatchers.IO) {
            importer.ensureImported()
            // Skip reciters >= 1000 (external CDN) and reciter 8 (upstream API returns 404 mirror).
            if (reciterId >= 1000 || reciterId == 8) return@withContext
            runCatching {
                val body = TranslationDownloadWorker.fetchUrl(
                    "https://api.quran.com/api/v4/chapter_recitations/$reciterId",
                )
                val parsed = json.decodeFromString<ChapterRecitationsResponse>(body)
                val entities = parsed.audioFiles
                    .mapNotNull { file ->
                        val chapterId = file.chapterId ?: return@mapNotNull null
                        if (chapterId !in 1..114 || file.audioUrl.isBlank()) return@mapNotNull null
                        ReciterTrackUrlEntity(
                            reciterId = reciterId,
                            surahId = chapterId,
                            audioUrl = file.audioUrl,
                            fileSizeBytes = file.fileSize.toLong(),
                        )
                    }
                    .distinctBy { it.surahId }
                if (entities.isNotEmpty()) {
                    audioDao.insertTrackUrls(entities)
                }
            }
        }
    }

    override suspend fun deleteDownloadedTrack(reciterId: Int, surahId: Int) {
        withContext(Dispatchers.IO) {
            val key = trackKey(reciterId, surahId)
            val existing = audioDao.getDownloadedByKey(key)
            if (existing != null) {
                File(existing.localPath).delete()
                audioDao.deleteDownloadedByKey(key)
            }
        }
    }

    override fun reciterOfTheDay(reciters: List<ReciterInfo>): ReciterInfo? {
        if (reciters.isEmpty()) return null
        val index = (LocalDate.now().dayOfYear - 1).coerceAtLeast(0) % reciters.size
        return reciters[index]
    }

    companion object {
        fun trackKey(reciterId: Int, surahId: Int): String = "${reciterId}_$surahId"
    }
}
