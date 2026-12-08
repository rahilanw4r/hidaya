package com.rahil.islamic.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.data.downloads.OfflinePackScheduler
import com.rahil.islamic.data.quran.QuranAssetImporter
import com.rahil.islamic.domain.model.OfflineContentPack
import com.rahil.islamic.domain.model.PackDownloadProgress
import com.rahil.islamic.domain.model.TranslationPack
import com.rahil.islamic.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Immutable state for [OfflineDownloadsScreen]. */
data class OfflineDownloadsUiState(
    val translationPacks: List<TranslationPack> = emptyList(),
    val studyPacks: List<OfflineContentPack> = emptyList(),
    val activeDownloads: Map<String, PackDownloadProgress> = emptyMap(),
)

/**
 * ViewModel managing offline translation and Mushaf/Tajweed pack downloads via WorkManager.
 */
@HiltViewModel
class OfflineDownloadsViewModel @Inject constructor(
    private val quranRepository: QuranRepository,
    private val packScheduler: OfflinePackScheduler,
) : ViewModel() {

    /** Observable list of packs and live WorkManager progress. */
    val uiState: StateFlow<OfflineDownloadsUiState> = combine(
        quranRepository.observeTranslationPacks(),
        quranRepository.observeOfflineContentPacks(),
        packScheduler.observeDownloads(),
    ) { translations, studyPacks, downloads ->
        OfflineDownloadsUiState(
            translationPacks = translations,
            studyPacks = studyPacks,
            activeDownloads = downloads,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = OfflineDownloadsUiState(),
    )

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
        }
    }

    fun downloadTranslation(pack: TranslationPack) {
        if (pack.resourceId > 0) {
            packScheduler.enqueueTranslationDownload(pack.id, pack.resourceId)
        }
    }

    fun selectTranslation(packId: String) {
        viewModelScope.launch {
            quranRepository.selectTranslationPack(packId)
        }
    }

    fun deleteTranslation(packId: String) {
        viewModelScope.launch {
            quranRepository.deleteTranslationPack(packId)
        }
    }

    fun downloadStudyPack(packId: String) {
        when (packId) {
            QuranAssetImporter.PACK_TAJWEED -> packScheduler.enqueueTajweedDownload()
            QuranAssetImporter.PACK_MUSHAF_LINES -> packScheduler.enqueueMushafDownload()
        }
    }

    fun setStudyPackEnabled(packId: String, enabled: Boolean) {
        viewModelScope.launch {
            quranRepository.setOfflinePackEnabled(packId, enabled)
        }
    }

    fun deleteStudyPack(packId: String) {
        viewModelScope.launch {
            quranRepository.deleteOfflineContentPack(packId)
        }
    }

    fun cancelDownload(packId: String) {
        packScheduler.cancelDownload(packId)
    }
}
