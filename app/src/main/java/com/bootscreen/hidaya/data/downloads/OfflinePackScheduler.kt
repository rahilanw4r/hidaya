package com.bootscreen.hidaya.data.downloads

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.workDataOf
import com.bootscreen.hidaya.data.audio.RoomRecitersRepository
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Schedules and observes WorkManager downloads for Quran translations, Tajweed, and Mushaf packs.
 */
@Singleton
class OfflinePackScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val workManager = WorkManager.getInstance(context)

    /** Enqueues a background download for a Quran translation pack. */
    fun enqueueTranslationDownload(packId: String, resourceId: Int) {
        val request = OneTimeWorkRequestBuilder<TranslationDownloadWorker>()
            .setConstraints(networkConstraints())
            .setInputData(
                workDataOf(
                    TranslationDownloadWorker.KEY_PACK_ID to packId,
                    TranslationDownloadWorker.KEY_RESOURCE_ID to resourceId,
                ),
            )
            .addTag(TAG_OFFLINE_PACK)
            .addTag(packTag(packId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(packId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Enqueues a background download for the Tajweed colour script pack. */
    fun enqueueTajweedDownload() {
        val packId = QuranAssetImporter.PACK_TAJWEED
        val request = OneTimeWorkRequestBuilder<TajweedDownloadWorker>()
            .setConstraints(networkConstraints())
            .addTag(TAG_OFFLINE_PACK)
            .addTag(packTag(packId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(packId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Enqueues a background download for the 604-page 15-line Madani Mushaf pack. */
    fun enqueueMushafDownload() {
        val packId = QuranAssetImporter.PACK_MUSHAF_LINES
        val request = OneTimeWorkRequestBuilder<MushafDownloadWorker>()
            .setConstraints(networkConstraints())
            .addTag(TAG_OFFLINE_PACK)
            .addTag(packTag(packId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(packId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Enqueues a background MP3 download for a reciter's surah recitation. */
    fun enqueueSurahAudioDownload(reciterId: Int, surahId: Int, audioUrl: String) {
        val trackKey = RoomRecitersRepository.trackKey(reciterId, surahId)
        val request = OneTimeWorkRequestBuilder<SurahAudioDownloadWorker>()
            .setConstraints(networkConstraints())
            .setInputData(
                workDataOf(
                    SurahAudioDownloadWorker.KEY_RECITER_ID to reciterId,
                    SurahAudioDownloadWorker.KEY_SURAH_ID to surahId,
                    SurahAudioDownloadWorker.KEY_AUDIO_URL to audioUrl,
                ),
            )
            .addTag(TAG_OFFLINE_PACK)
            .addTag(packTag(trackKey))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(trackKey),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Enqueues a background download for a full Hadith collection into Room. */
    fun enqueueHadithCollectionDownload(collectionId: String) {
        val packId = HadithCollectionDownloadWorker.packKey(collectionId)
        val request = OneTimeWorkRequestBuilder<HadithCollectionDownloadWorker>()
            .setConstraints(networkConstraints())
            .setInputData(
                workDataOf(HadithCollectionDownloadWorker.KEY_COLLECTION_ID to collectionId),
            )
            .addTag(TAG_OFFLINE_PACK)
            .addTag(packTag(packId))
            .build()

        workManager.enqueueUniqueWork(
            uniqueWorkName(packId),
            ExistingWorkPolicy.KEEP,
            request,
        )
    }

    /** Cancels an active download for [packId]. */
    fun cancelDownload(packId: String) {
        workManager.cancelUniqueWork(uniqueWorkName(packId))
    }

    /** Observes active and recently failed download jobs keyed by pack id. */
    fun observeDownloads(): Flow<Map<String, PackDownloadProgress>> =
        workManager.getWorkInfosByTagFlow(TAG_OFFLINE_PACK).map { infos ->
            val result = mutableMapOf<String, PackDownloadProgress>()
            infos.forEach { info ->
                val packId = info.tags.firstOrNull { it.startsWith(PACK_TAG_PREFIX) }
                    ?.removePrefix(PACK_TAG_PREFIX)
                    ?: info.progress.getString(TranslationDownloadWorker.KEY_PACK_ID)
                    ?: info.outputData.getString(TranslationDownloadWorker.KEY_PACK_ID)
                    ?: return@forEach

                val isRunning = info.state == WorkInfo.State.ENQUEUED ||
                    info.state == WorkInfo.State.RUNNING ||
                    info.state == WorkInfo.State.BLOCKED
                val progress = info.progress.getInt(TranslationDownloadWorker.KEY_PROGRESS, 0)
                val error = if (info.state == WorkInfo.State.FAILED) {
                    info.outputData.getString(TranslationDownloadWorker.KEY_ERROR) ?: "Download failed"
                } else {
                    null
                }

                if (isRunning || error != null) {
                    result[packId] = PackDownloadProgress(
                        packId = packId,
                        isRunning = isRunning,
                        progressPercent = progress,
                        errorMessage = error,
                    )
                }
            }
            result
        }

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    private fun uniqueWorkName(packId: String) = "offline_pack_$packId"
    private fun packTag(packId: String) = "$PACK_TAG_PREFIX$packId"

    private companion object {
        const val TAG_OFFLINE_PACK = "offline_pack"
        const val PACK_TAG_PREFIX = "pack_id:"
    }
}
