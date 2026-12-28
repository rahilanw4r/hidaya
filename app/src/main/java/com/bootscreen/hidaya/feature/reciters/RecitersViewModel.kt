package com.bootscreen.hidaya.feature.reciters

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.audio.QuranAudioController
import com.bootscreen.hidaya.data.downloads.OfflinePackScheduler
import com.bootscreen.hidaya.data.downloads.TranslationDownloadWorker
import com.bootscreen.hidaya.domain.AudioLyricsSync
import com.bootscreen.hidaya.domain.model.AudioPlaybackState
import com.bootscreen.hidaya.domain.model.AyahTimingWindow
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import com.bootscreen.hidaya.domain.model.RecitationLyricsState
import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import com.bootscreen.hidaya.data.audio.ReciterCatalog
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val matchedSurahs: List<SurahInfo> = emptyList(),
) {
    val isFiltering: Boolean
        get() = searchQuery.isNotBlank() || selectedCountry != ALL_COUNTRIES

    val isSurahSearch: Boolean
        get() = searchQuery.isNotBlank() && matchedSurahs.isNotEmpty()

    companion object {
        const val ALL_COUNTRIES = "All"
    }
}

/**
 * ViewModel backing the Reciters directory with search (by reciter, country, style,
 * or Surah/Ayah name), country chips, and favourites.
 */
@HiltViewModel
class RecitersViewModel @Inject constructor(
    private val recitersRepository: RecitersRepository,
    private val quranRepository: QuranRepository,
    private val audioController: QuranAudioController,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedCountry = MutableStateFlow(RecitersUiState.ALL_COUNTRIES)

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
        }
    }

    private data class ReciterDirectoryBase(
        val reciters: List<ReciterInfo>,
        val countries: List<String>,
        val reciterOfTheDay: ReciterInfo?,
        val popularReciters: List<ReciterInfo>,
        val favouriteReciters: List<ReciterInfo>,
        val groupedByCountry: Map<String, List<ReciterInfo>>,
    )

    private val directoryBaseFlow = recitersRepository.observeReciters().map { reciters ->
        ReciterDirectoryBase(
            reciters = reciters,
            countries = listOf(RecitersUiState.ALL_COUNTRIES) +
                reciters.map { it.country }.distinct().sorted(),
            reciterOfTheDay = recitersRepository.reciterOfTheDay(reciters),
            popularReciters = reciters.filter { it.isPopular },
            favouriteReciters = reciters.filter { it.isFavourite },
            groupedByCountry = reciters.groupBy { it.country },
        )
    }

    private fun normalizeSurahToken(text: String): String =
        text.lowercase()
            .replace(Regex("""^(surah|surat|al|an|ar|as|at|ad|ash|az|ayah|ayat)\s+"""), "")
            .replace("-", "")
            .replace("'", "")
            .replace(" ", "")
            .trim()

    /** Observable directory state for [RecitersScreen]. */
    val uiState: StateFlow<RecitersUiState> = combine(
        directoryBaseFlow,
        quranRepository.observeSurahs(),
        searchQuery,
        selectedCountry,
    ) { base, surahs, query, country ->
        val trimmed = query.trim()
        val refMatch = Regex("""^(\d{1,3})\s*:\s*\d{1,3}$""").matchEntire(trimmed)
        val matchedSurahs = if (trimmed.length >= 2 || trimmed.toIntOrNull() in 1..114) {
            val normQuery = normalizeSurahToken(trimmed)
            val targetId = refMatch?.groupValues?.get(1)?.toIntOrNull() ?: trimmed.toIntOrNull()
            surahs.filter { surah ->
                val normName = normalizeSurahToken(surah.nameEnglish)
                val normMeaning = normalizeSurahToken(surah.meaning)
                (targetId != null && surah.id == targetId) ||
                    (normQuery.length >= 2 && (normName.contains(normQuery) || normQuery.contains(normName))) ||
                    (normQuery.length >= 3 && normMeaning.contains(normQuery)) ||
                    surah.nameArabic.contains(trimmed)
            }.take(5)
        } else {
            emptyList()
        }

        val matchingReciters = base.reciters.filter { reciter ->
            val matchesCountry = country == RecitersUiState.ALL_COUNTRIES || reciter.country == country
            val matchesQuery = trimmed.isEmpty() ||
                reciter.name.contains(trimmed, ignoreCase = true) ||
                reciter.country.contains(trimmed, ignoreCase = true) ||
                reciter.style.contains(trimmed, ignoreCase = true)
            matchesCountry && matchesQuery
        }

        // If user searched a Surah/Ayah and no reciter name matched, show ALL reciters so they can pick any voice!
        val finalFiltered = if (matchedSurahs.isNotEmpty() && matchingReciters.isEmpty()) {
            base.reciters.filter { country == RecitersUiState.ALL_COUNTRIES || it.country == country }
        } else {
            matchingReciters
        }

        RecitersUiState(
            searchQuery = query,
            selectedCountry = country,
            countries = base.countries,
            reciterOfTheDay = base.reciterOfTheDay,
            popularReciters = base.popularReciters,
            favouriteReciters = base.favouriteReciters,
            groupedByCountry = base.groupedByCountry,
            filteredReciters = finalFiltered,
            matchedSurahs = matchedSurahs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecitersUiState(),
    )

    fun playSurahWithReciter(reciter: ReciterInfo, surah: SurahInfo) {
        val entry = ReciterCatalog.byId(reciter.id) ?: return
        val track = ReciterTrack(
            trackKey = "${reciter.id}_${surah.id}",
            reciterId = reciter.id,
            surahId = surah.id,
            surahNameEnglish = surah.nameEnglish,
            surahNameArabic = surah.nameArabic,
            ayahCount = surah.ayahCount,
            audioUrl = entry.fallbackUrl(surah.id),
        )
        audioController.playSurah(reciter, listOf(track), surah.id)
    }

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
        val sortedTracks = tracks.sortedBy { it.surahId }
        allTracksCache = sortedTracks
        val trimmed = query.trim()
        val visibleTracks = if (trimmed.isEmpty()) {
            sortedTracks
        } else {
            sortedTracks.filter { track ->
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
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AudioPlayerViewModel @Inject constructor(
    private val audioController: QuranAudioController,
    private val quranRepository: QuranRepository,
) : ViewModel() {

    val playbackState: StateFlow<AudioPlaybackState> = audioController.playbackState
    private val qdcTimingsCache = ConcurrentHashMap<String, List<AyahTimingWindow>>()

    private val activeSurahKey = playbackState
        .map { state ->
            val reciterId = state.reciter?.id
            val surahId = state.currentSurahId
            if (reciterId != null && surahId != null) reciterId to surahId else null
        }
        .distinctUntilChanged()

    private val exactTimingsFlow = activeSurahKey.flatMapLatest { key ->
        if (key == null) {
            flowOf<List<AyahTimingWindow>?>(null)
        } else {
            flow<List<AyahTimingWindow>?> {
                val (reciterId, surahId) = key
                if (reciterId >= 1000) {
                    emit(null)
                    return@flow
                }
                val cacheKey = "${reciterId}_$surahId"
                val cached = qdcTimingsCache[cacheKey]
                if (cached != null) {
                    emit(cached)
                    return@flow
                }
                emit(null)
                val fetched = withContext(Dispatchers.IO) {
                    runCatching {
                        val body = TranslationDownloadWorker.fetchUrl(
                            "https://api.quran.com/api/qdc/audio/reciters/$reciterId/audio_files?chapter=$surahId&segments=true",
                        )
                        AudioLyricsSync.parseQdcTimingsJson(body)
                    }.getOrNull()
                }
                if (!fetched.isNullOrEmpty()) {
                    qdcTimingsCache[cacheKey] = fetched
                    emit(fetched)
                }
            }
        }
    }

    private val ayahsForActiveSurah = activeSurahKey.flatMapLatest { key ->
        if (key == null) {
            flowOf(emptyList())
        } else {
            quranRepository.observeAyahsForSurah(key.second)
        }
    }

    /** Synced ayahs + timestamps (exact QDC timings when online, estimated fallback offline). */
    val lyricsState: StateFlow<RecitationLyricsState> = combine(
        activeSurahKey,
        ayahsForActiveSurah,
        exactTimingsFlow,
        playbackState.map { it.durationMs }.distinctUntilChanged(),
    ) { key, ayahs, exactTimings, durationMs ->
        if (key == null) {
            RecitationLyricsState()
        } else if (!exactTimings.isNullOrEmpty()) {
            RecitationLyricsState(
                surahId = key.second,
                ayahs = ayahs,
                timings = exactTimings,
                isExactSynced = true,
            )
        } else {
            RecitationLyricsState(
                surahId = key.second,
                ayahs = ayahs,
                timings = AudioLyricsSync.estimateTimings(ayahs, durationMs),
                isExactSynced = false,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecitationLyricsState(),
    )

    fun togglePlayPause() = audioController.togglePlayPause()
    fun seekTo(positionMs: Long) = audioController.seekTo(positionMs)
    fun skipNext() = audioController.skipNext()
    fun skipPrevious() = audioController.skipPrevious()
    fun cycleSpeed() = audioController.cyclePlaybackSpeed()
    fun cycleRepeat() = audioController.cycleRepeatMode()
    fun setSleepTimerMinutes(minutes: Int?) = audioController.setSleepTimerMinutes(minutes)
    fun closePlayer() = audioController.stopPlayback()
}
