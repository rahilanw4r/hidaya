package com.rahil.islamic.feature.quran

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.audio.QuranAudioController
import com.rahil.islamic.data.audio.ReciterCatalog
import com.rahil.islamic.data.quran.QiraatRepository
import com.rahil.islamic.data.quran.QuranAssetImporter
import com.rahil.islamic.data.quran.QuranRiwayah
import com.rahil.islamic.domain.AudioLyricsSync
import com.rahil.islamic.domain.model.AyahInfo
import com.rahil.islamic.domain.model.MushafLine
import com.rahil.islamic.domain.model.ReciterInfo
import com.rahil.islamic.domain.model.SurahInfo
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.QuranRepository
import com.rahil.islamic.domain.repository.RecitersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Reading layout modes supported in [QuranReaderScreen]. */
enum class QuranReaderMode(val label: String) {
    AYAH("Ayah"),
    BOOK("Book"),
    MUSHAF("Mushaf"),
}

/**
 * Immutable UI state for [QuranReaderScreen].
 */
data class QuranReaderUiState(
    val title: String = "Quran",
    val subtitle: String = "",
    val mode: QuranReaderMode = QuranReaderMode.AYAH,
    val surah: SurahInfo? = null,
    val juzNumber: Int? = null,
    val initialAyahNumber: Int? = null,
    val currentMushafPage: Int = 1,
    val ayahs: List<AyahInfo> = emptyList(),
    val mushafPageAyahs: List<AyahInfo> = emptyList(),
    val mushafPageLines: List<MushafLine> = emptyList(),
    val showTranslation: Boolean = true,
    val isTajweedDownloaded: Boolean = false,
    val showTajweedColors: Boolean = false,
    val activeTranslationLanguage: String = "English",
    val arabicFontSizeSp: Int = 28,
    val selectedRiwayah: QuranRiwayah = QuranRiwayah.HAFS,
    val isLoadingRiwayah: Boolean = false,
    val riwayahError: String? = null,
    val selectedReciter: ReciterInfo = ReciterCatalog.ENTRIES.first().info,
    val allReciters: List<ReciterInfo> = emptyList(),
    val isRecitingCurrentSurah: Boolean = false,
    val isAudioPlaying: Boolean = false,
    val activeRecitedAyahNumber: Int? = null,
)

private data class RiwayahAudioOverlay(
    val riwayah: QuranRiwayah,
    val overridesBySurah: Map<Int, Map<Int, String>>,
    val isLoadingRiwayah: Boolean,
    val riwayahError: String?,
    val selectedReciterId: Int,
    val reciters: List<ReciterInfo>,
    val activeSurahId: Int?,
    val playbackReciterId: Int?,
    val isAudioPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
)

/**
 * ViewModel backing both Ayah-mode and 604-page Mushaf-mode reading.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class QuranReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val quranRepository: QuranRepository,
    private val appPreferencesRepository: AppPreferencesRepository,
    private val qiraatRepository: QiraatRepository,
    private val recitersRepository: RecitersRepository,
    private val audioController: QuranAudioController,
) : ViewModel() {

    private val surahId: Int? = savedStateHandle.get<Int>("surahId")?.takeIf { it > 0 }
    private val initialAyah: Int? = savedStateHandle.get<Int>("ayahNumber")?.takeIf { it > 0 }
    private val juzNumber: Int? = savedStateHandle.get<Int>("juzNumber")?.takeIf { it > 0 }
    private val initialPageArg: Int? = savedStateHandle.get<Int>("pageNumber")?.takeIf { it in 1..604 }

    private val readerMode = MutableStateFlow(
        if (initialPageArg != null) QuranReaderMode.MUSHAF else QuranReaderMode.AYAH,
    )
    private val currentMushafPage = MutableStateFlow(initialPageArg ?: 1)
    private val showTranslation = MutableStateFlow(true)
    private val arabicFontSizeSp = MutableStateFlow(28)
    private val selectedRiwayah = MutableStateFlow(QuranRiwayah.HAFS)
    private val riwayahOverrides = MutableStateFlow<Map<Int, Map<Int, String>>>(emptyMap())
    private val isLoadingRiwayah = MutableStateFlow(false)
    private val riwayahError = MutableStateFlow<String?>(null)
    private val selectedReciterId = MutableStateFlow(
        audioController.playbackState.value.reciter?.id ?: ReciterCatalog.ENTRIES.first().info.id,
    )

    init {
        viewModelScope.launch {
            val prefs = appPreferencesRepository.preferences.first()
            showTranslation.value = prefs.showQuranTranslationByDefault
            arabicFontSizeSp.value = prefs.quranArabicFontSizeSp
        }
    }

    private val surahFlow = if (surahId != null) {
        quranRepository.observeSurah(surahId)
    } else {
        flowOf(null)
    }

    private val ayahsFlow = when {
        surahId != null -> quranRepository.observeAyahsForSurah(surahId)
        juzNumber != null -> quranRepository.observeAyahsForJuz(juzNumber)
        else -> flowOf(emptyList())
    }

    private val mushafAyahsFlow = currentMushafPage.flatMapLatest { page ->
        quranRepository.observeAyahsForPage(page)
    }

    private val mushafLinesFlow = currentMushafPage.flatMapLatest { page ->
        quranRepository.observeMushafLinesForPage(page)
    }

    private val overlayFlow = combine(
        selectedRiwayah,
        riwayahOverrides,
        isLoadingRiwayah,
        riwayahError,
        selectedReciterId,
        recitersRepository.observeReciters(),
        audioController.playbackState,
    ) { vals ->
        val playback = vals[6] as com.rahil.islamic.domain.model.AudioPlaybackState
        @Suppress("UNCHECKED_CAST")
        RiwayahAudioOverlay(
            riwayah = vals[0] as QuranRiwayah,
            overridesBySurah = vals[1] as Map<Int, Map<Int, String>>,
            isLoadingRiwayah = vals[2] as Boolean,
            riwayahError = vals[3] as String?,
            selectedReciterId = vals[4] as Int,
            reciters = vals[5] as List<ReciterInfo>,
            activeSurahId = playback.currentSurahId,
            playbackReciterId = playback.reciter?.id,
            isAudioPlaying = playback.isPlaying,
            positionMs = playback.positionMs,
            durationMs = playback.durationMs,
        )
    }

    /** Observable state for [QuranReaderScreen]. */
    val uiState: StateFlow<QuranReaderUiState> = combine(
        surahFlow,
        ayahsFlow,
        readerMode,
        currentMushafPage,
        mushafAyahsFlow,
        mushafLinesFlow,
        showTranslation,
        arabicFontSizeSp,
        quranRepository.observeOfflineContentPacks(),
        quranRepository.observeTranslationPacks(),
        overlayFlow,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val surah = values[0] as SurahInfo?
        @Suppress("UNCHECKED_CAST")
        val rawAyahs = values[1] as List<AyahInfo>
        val mode = values[2] as QuranReaderMode
        val page = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val rawPageAyahs = values[4] as List<AyahInfo>
        @Suppress("UNCHECKED_CAST")
        val pageLines = values[5] as List<MushafLine>
        val translationVisible = values[6] as Boolean
        val fontSize = values[7] as Int
        @Suppress("UNCHECKED_CAST")
        val studyPacks = values[8] as List<com.rahil.islamic.domain.model.OfflineContentPack>
        @Suppress("UNCHECKED_CAST")
        val translations = values[9] as List<com.rahil.islamic.domain.model.TranslationPack>
        val overlay = values[10] as RiwayahAudioOverlay

        val applyOverride = overlay.riwayah != QuranRiwayah.HAFS && overlay.overridesBySurah.isNotEmpty()
        val ayahs = if (applyOverride) {
            rawAyahs.map { ayah ->
                val txt = overlay.overridesBySurah[ayah.surahId]?.get(ayah.ayahNumber)
                if (txt != null) ayah.copy(textUthmani = txt, textTajweed = null) else ayah
            }
        } else {
            rawAyahs
        }
        val pageAyahs = if (applyOverride) {
            rawPageAyahs.map { ayah ->
                val txt = overlay.overridesBySurah[ayah.surahId]?.get(ayah.ayahNumber)
                if (txt != null) ayah.copy(textUthmani = txt, textTajweed = null) else ayah
            }
        } else {
            rawPageAyahs
        }

        val tajweedPack = studyPacks.firstOrNull { it.id == QuranAssetImporter.PACK_TAJWEED }
        val activeTranslation = translations.firstOrNull { it.isEnabled }?.language ?: "English"

        val targetSurahId = surahId ?: ayahs.firstOrNull()?.surahId
        val isRecitingCurrent = targetSurahId != null &&
            overlay.activeSurahId == targetSurahId &&
            overlay.playbackReciterId != null
        val activeRecitedAyah = if (isRecitingCurrent && overlay.durationMs > 0L) {
            val surahAyahs = ayahs.filter { it.surahId == targetSurahId }
            val timings = AudioLyricsSync.estimateTimings(surahAyahs, overlay.durationMs)
            AudioLyricsSync.activeAyahNumber(timings, overlay.positionMs)
        } else {
            null
        }
        val activeReciter = overlay.reciters.firstOrNull { it.id == overlay.selectedReciterId }
            ?: ReciterCatalog.byId(overlay.selectedReciterId)?.info
            ?: ReciterCatalog.ENTRIES.first().info

        val title = when {
            mode == QuranReaderMode.MUSHAF -> "Mushaf  •  Page $page"
            surah != null -> surah.nameEnglish
            juzNumber != null -> "Juz $juzNumber"
            else -> "Quran"
        }
        val subtitle = when {
            mode == QuranReaderMode.MUSHAF -> {
                val juz = pageAyahs.firstOrNull()?.juzNumber
                val qLabel = overlay.riwayah.label
                if (juz != null) "Juz $juz  •  $qLabel" else qLabel
            }
            surah != null -> "${overlay.riwayah.label}  •  ${surah.ayahCount} ayahs  •  Pages ${surah.startPage}-${surah.endPage}"
            juzNumber != null -> "${overlay.riwayah.label}  •  ${ayahs.size} ayahs"
            else -> ""
        }

        QuranReaderUiState(
            title = title,
            subtitle = subtitle,
            mode = mode,
            surah = surah,
            juzNumber = juzNumber,
            initialAyahNumber = initialAyah,
            currentMushafPage = page,
            ayahs = ayahs,
            mushafPageAyahs = pageAyahs,
            mushafPageLines = pageLines,
            showTranslation = translationVisible,
            isTajweedDownloaded = tajweedPack?.isDownloaded == true,
            showTajweedColors = overlay.riwayah == QuranRiwayah.HAFS &&
                tajweedPack?.isDownloaded == true &&
                tajweedPack.isEnabled,
            activeTranslationLanguage = activeTranslation,
            arabicFontSizeSp = fontSize,
            selectedRiwayah = overlay.riwayah,
            isLoadingRiwayah = overlay.isLoadingRiwayah,
            riwayahError = overlay.riwayahError,
            selectedReciter = activeReciter,
            allReciters = overlay.reciters,
            isRecitingCurrentSurah = isRecitingCurrent,
            isAudioPlaying = overlay.isAudioPlaying && isRecitingCurrent,
            activeRecitedAyahNumber = activeRecitedAyah,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranReaderUiState(),
    )

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            if (initialPageArg == null && surahId != null) {
                val targetPage = if (initialAyah != null) {
                    quranRepository.findAyahReference(surahId, initialAyah)?.pageNumber
                } else {
                    null
                }
                if (targetPage != null) {
                    currentMushafPage.value = targetPage
                } else {
                    quranRepository.observeSurah(surahId).collect { surah ->
                        if (surah != null && currentMushafPage.value == 1 && surah.startPage > 1) {
                            currentMushafPage.value = surah.startPage
                        }
                        return@collect
                    }
                }
            }
        }
    }

    fun setMode(mode: QuranReaderMode) {
        if (mode == QuranReaderMode.MUSHAF && readerMode.value != QuranReaderMode.MUSHAF) {
            val fallbackPage = uiState.value.ayahs.firstOrNull()?.pageNumber
                ?: uiState.value.surah?.startPage
                ?: currentMushafPage.value
            if (currentMushafPage.value == 1 && fallbackPage > 1) {
                currentMushafPage.value = fallbackPage
            }
        }
        readerMode.value = mode
    }

    fun onMushafPageChanged(page: Int) {
        val clamped = page.coerceIn(1, 604)
        currentMushafPage.value = clamped
        val firstAyah = uiState.value.mushafPageAyahs.firstOrNull()
        if (firstAyah != null && firstAyah.pageNumber == clamped) {
            markAyahRead(firstAyah)
        }
    }

    fun toggleTranslation() {
        showTranslation.value = !showTranslation.value
    }

    fun toggleTajweedColors() {
        val current = uiState.value
        if (!current.isTajweedDownloaded) return
        viewModelScope.launch {
            quranRepository.setOfflinePackEnabled(
                packId = QuranAssetImporter.PACK_TAJWEED,
                enabled = !current.showTajweedColors,
            )
        }
    }

    fun cycleFontSize() {
        arabicFontSizeSp.value = when (arabicFontSizeSp.value) {
            24 -> 28
            28 -> 32
            32 -> 36
            else -> 24
        }
    }

    fun toggleBookmark(ayah: AyahInfo) {
        viewModelScope.launch {
            quranRepository.toggleAyahBookmark(
                ayahKey = ayah.ayahKey,
                surahId = ayah.surahId,
                ayahNumber = ayah.ayahNumber,
            )
        }
    }

    fun selectRiwayah(riwayah: QuranRiwayah) {
        selectedRiwayah.value = riwayah
        riwayahError.value = null
        if (riwayah == QuranRiwayah.HAFS) {
            riwayahOverrides.value = emptyMap()
            return
        }
        viewModelScope.launch {
            isLoadingRiwayah.value = true
            val surahIdsToLoad = buildList {
                if (surahId != null) {
                    add(surahId)
                } else {
                    addAll(uiState.value.ayahs.map { it.surahId }.distinct())
                }
            }.ifEmpty { listOf(1) }

            val loadedMap = coroutineScope {
                surahIdsToLoad.map { sid ->
                    async {
                        sid to qiraatRepository.loadSurahTextForRiwayah(sid, riwayah)
                    }
                }.awaitAll()
            }

            val successful = mutableMapOf<Int, Map<Int, String>>()
            var anyFailure: String? = null
            loadedMap.forEach { (sid, res) ->
                res.onSuccess { map -> successful[sid] = map }
                    .onFailure { anyFailure = it.message ?: "Unable to download ${riwayah.label}" }
            }
            if (successful.isNotEmpty()) {
                riwayahOverrides.value = successful
                riwayahError.value = null
            } else {
                riwayahError.value = anyFailure ?: "Offline or unavailable for ${riwayah.label}"
                selectedRiwayah.value = QuranRiwayah.HAFS
                riwayahOverrides.value = emptyMap()
            }
            isLoadingRiwayah.value = false
        }
    }

    fun selectReciter(reciterId: Int) {
        selectedReciterId.value = reciterId
        if (uiState.value.isRecitingCurrentSurah) {
            playSurahById(surahId ?: uiState.value.ayahs.firstOrNull()?.surahId ?: 1, forceRestart = true)
        }
    }

    fun togglePlayRecitation() {
        val targetSurahId = surahId
            ?: uiState.value.mushafPageAyahs.firstOrNull()?.surahId
            ?: uiState.value.ayahs.firstOrNull()?.surahId
            ?: 1
        playSurahById(targetSurahId, forceRestart = false)
    }

    private fun playSurahById(targetSurahId: Int, forceRestart: Boolean) {
        val playback = audioController.playbackState.value
        val reciter = uiState.value.selectedReciter
        if (!forceRestart &&
            playback.reciter?.id == reciter.id &&
            playback.currentSurahId == targetSurahId
        ) {
            audioController.togglePlayPause()
            return
        }
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            val tracks = recitersRepository.observeTracksForReciter(reciter.id).first()
            if (tracks.isNotEmpty()) {
                audioController.playSurah(reciter, tracks, targetSurahId)
            }
        }
    }

    fun markAyahRead(ayah: AyahInfo) {
        viewModelScope.launch {
            quranRepository.updateReadingProgress(
                surahId = ayah.surahId,
                ayahNumber = ayah.ayahNumber,
                pageNumber = ayah.pageNumber,
            )
        }
    }
}
