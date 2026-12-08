package com.rahil.islamic.feature.reciters

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.audio.QuranAudioController
import com.rahil.islamic.data.downloads.OfflinePackScheduler
import com.rahil.islamic.domain.model.AudioPlaybackState
import com.rahil.islamic.domain.model.PackDownloadProgress
import com.rahil.islamic.domain.model.ReciterInfo
import com.rahil.islamic.domain.model.ReciterTrack
import com.rahil.islamic.domain.repository.QuranRepository
import com.rahil.islamic.domain.repository.RecitersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Immutable UI state for [RecitersScreen]. */
data class RecitersUiState(
    val searchQuery: String = "",
    val selectedCountry: String = ALL_COUNTRIES,
    val countries: List<String> = listOf(ALL_COUNTRIES),
    val reciterOfTheDay: ReciterInfo? = null,
    val popularReciters: List<ReciterInfo> = emptyList(),
    val favouriteReciters: List<ReciterInfo> = emptyList(),
    val groupedByCountry: Map<String, List<ReciterInfo>> = emptyMap(),
    val filteredReciters: List<ReciterInfo> = emptyList(),
) {
    val isFiltering: Boolean
        get() = searchQuery.isNotBlank() || selectedCountry != ALL_COUNTRIES

    companion object {
        const val ALL_COUNTRIES = "All"
    }
}

/**
 * ViewModel backing the Reciters directory with search, country chips, and favourites.
 */
@HiltViewModel
class RecitersViewModel @Inject constructor(
    private val recitersRepository: RecitersRepository,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCountry = MutableStateFlow(RecitersUiState.ALL_COUNTRIES)

    /** Observable directory state for [RecitersScreen]. */
    val uiState: StateFlow<RecitersUiState> = combine(
        recitersRepository.observeReciters(),
        searchQuery,
        selectedCountry,
    ) { reciters, query, country ->
        val countries = listOf(RecitersUiState.ALL_COUNTRIES) +
            reciters.map { it.country }.distinct().sorted()
        val trimmed = query.trim()

        val filtered = reciters.filter { reciter ->
            val matchesCountry = country == RecitersUiState.ALL_COUNTRIES || reciter.country == country
            val matchesQuery = trimmed.isEmpty() ||
                reciter.name.contains(trimmed, ignoreCase = true) ||
                reciter.country.contains(trimmed, ignoreCase = true) ||
                reciter.style.contains(trimmed, ignoreCase = true)
            matchesCountry && matchesQuery
        }

        RecitersUiState(
            searchQuery = query,
            selectedCountry = country,
            countries = countries,
            reciterOfTheDay = recitersRepository.reciterOfTheDay(reciters),
            popularReciters = reciters.filter { it.isPopular },
            favouriteReciters = reciters.filter { it.isFavourite },
            groupedByCountry = reciters.groupBy { it.country },
            filteredReciters = filtered,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecitersUiState(),
    )

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun selectCountry(country: String) {
        selectedCountry.value = country
    }

    fun toggleFavourite(reciterId: Int) {
        viewModelScope.launch {
            recitersRepository.toggleFavouriteReciter(reciterId)
        }
    }
}

/** Immutable UI state for [ReciterDetailScreen]. */
data class ReciterDetailUiState(
    val reciter: ReciterInfo? = null,
    val surahQuery: String = "",
    val tracks: List<ReciterTrack> = emptyList(),
    val activeDownloads: Map<String, PackDownloadProgress> = emptyMap(),
    val playbackState: AudioPlaybackState = AudioPlaybackState(),
)

/**
 * ViewModel driving a single reciter's 114-surah playlist, streaming playback, and MP3 downloads.
 */
@HiltViewModel
class ReciterDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val recitersRepository: RecitersRepository,
    private val quranRepository: QuranRepository,
    private val packScheduler: OfflinePackScheduler,
    private val audioController: QuranAudioController,
) : ViewModel() {

    private val reciterId: Int = savedStateHandle.get<Int>("reciterId") ?: 7
    private val surahQuery = MutableStateFlow("")
    private var allTracksCache: List<ReciterTrack> = emptyList()

    /** Observable state for [ReciterDetailScreen]. */
    val uiState: StateFlow<ReciterDetailUiState> = combine(
        recitersRepository.observeReciter(reciterId),
        recitersRepository.observeTracksForReciter(reciterId),
        surahQuery,
        packScheduler.observeDownloads(),
        audioController.playbackState,
    ) { reciter, tracks, query, downloads, playback ->
        allTracksCache = tracks
        val trimmed = query.trim()
        val visibleTracks = if (trimmed.isEmpty()) {
            tracks
        } else {
            tracks.filter { track ->
                track.surahNameEnglish.contains(trimmed, ignoreCase = true) ||
                    track.surahNameArabic.contains(trimmed) ||
                    track.surahId.toString() == trimmed
            }
        }
        ReciterDetailUiState(
            reciter = reciter,
            surahQuery = query,
            tracks = visibleTracks,
            activeDownloads = downloads,
            playbackState = playback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ReciterDetailUiState(),
    )

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            recitersRepository.refreshTracksFromNetwork(reciterId)
        }
    }

    fun onSurahQueryChanged(query: String) {
        surahQuery.value = query
    }

    fun toggleFavourite() {
        viewModelScope.launch {
            recitersRepository.toggleFavouriteReciter(reciterId)
        }
    }

    fun playSurah(surahId: Int) {
        val reciter = uiState.value.reciter ?: return
        val current = uiState.value.playbackState
        if (current.reciter?.id == reciter.id && current.currentSurahId == surahId) {
            audioController.togglePlayPause()
        } else {
            val playlist = allTracksCache.ifEmpty { uiState.value.tracks }
            audioController.playSurah(reciter, playlist, surahId)
        }
    }

    fun downloadSurah(track: ReciterTrack) {
        packScheduler.enqueueSurahAudioDownload(track.reciterId, track.surahId, track.audioUrl)
    }

    fun cancelDownload(track: ReciterTrack) {
        packScheduler.cancelDownload(track.trackKey)
    }

    fun deleteDownload(track: ReciterTrack) {
        viewModelScope.launch {
            recitersRepository.deleteDownloadedTrack(track.reciterId, track.surahId)
        }
    }

    fun cycleSpeed() = audioController.cyclePlaybackSpeed()

    fun cycleRepeat() = audioController.cycleRepeatMode()
}

/**
 * Shared ViewModel exposing Media3 playback controls to the persistent mini player and full player.
 */
@HiltViewModel
class AudioPlayerViewModel @Inject constructor(
    private val audioController: QuranAudioController,
) : ViewModel() {

    val playbackState: StateFlow<AudioPlaybackState> = audioController.playbackState

    fun togglePlayPause() = audioController.togglePlayPause()
    fun seekTo(positionMs: Long) = audioController.seekTo(positionMs)
    fun skipNext() = audioController.skipNext()
    fun skipPrevious() = audioController.skipPrevious()
    fun cycleSpeed() = audioController.cyclePlaybackSpeed()
    fun cycleRepeat() = audioController.cycleRepeatMode()
    fun setSleepTimerMinutes(minutes: Int?) = audioController.setSleepTimerMinutes(minutes)
}
