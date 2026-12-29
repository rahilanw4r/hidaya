package com.bootscreen.hidaya.feature.quran

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.audio.QuranAudioController
import com.bootscreen.hidaya.data.audio.ReciterCatalog
import com.bootscreen.hidaya.data.downloads.OfflinePackScheduler
import com.bootscreen.hidaya.data.quran.QiraatRepository
import com.bootscreen.hidaya.data.quran.QuranAssetImporter
import com.bootscreen.hidaya.data.quran.QuranRiwayah
import com.bootscreen.hidaya.domain.AudioLyricsSync
import com.bootscreen.hidaya.domain.model.AudioPlaybackState
import com.bootscreen.hidaya.domain.model.AyahInfo
import com.bootscreen.hidaya.domain.model.AyahTimingWindow
import com.bootscreen.hidaya.domain.model.MushafLine
import com.bootscreen.hidaya.domain.model.OfflineContentPack
import com.bootscreen.hidaya.domain.model.ReciterInfo
import com.bootscreen.hidaya.domain.model.ReciterTrack
import com.bootscreen.hidaya.domain.model.SurahInfo
import com.bootscreen.hidaya.domain.model.TranslationPack
import com.bootscreen.hidaya.domain.repository.AppPreferencesRepository
import com.bootscreen.hidaya.domain.repository.QuranRepository
import com.bootscreen.hidaya.domain.repository.RecitersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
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
    val surahMap: Map<Int, SurahInfo> = emptyMap(),
    val activeSurahId: Int = 1,
    val juzNumber: Int? = null,
    val initialTargetSurahId: Int = 1,
    val initialTargetAyahNumber: Int = 1,
    val currentMushafPage: Int = 1,
    val ayahs: List<AyahInfo> = emptyList(),
    val mushafPageAyahs: List<AyahInfo> = emptyList(),
    val mushafPageLines: List<MushafLine> = emptyList(),
    val showTranslation: Boolean = true,
    val isTajweedDownloaded: Boolean = false,
    val showTajweedColors: Boolean = false,
    val activeTranslationLanguage: String = "English",
    val translationPacks: List<TranslationPack> = emptyList(),
    val arabicFontSizeSp: Int = 28,
    val elderFriendlyMode: Boolean = false,
    val selectedRiwayah: QuranRiwayah = QuranRiwayah.HAFS,
    val isLoadingRiwayah: Boolean = false,
    val riwayahError: String? = null,
    val selectedReciter: ReciterInfo = ReciterCatalog.ENTRIES.first().info,
    val allReciters: List<ReciterInfo> = emptyList(),
    val isRecitingCurrentSurah: Boolean = false,
    val activePlaybackSurahId: Int? = null,
    val isAudioPlaying: Boolean = false,
    val activeRecitedAyahNumber: Int? = null,
    val audioErrorMessage: String? = null,
)

private data class RiwayahAudioOverlay(
    val riwayah: QuranRiwayah,
    val overridesBySurah: Map<Int, Map<Int, String>>,
    val isLoadingRiwayah: Boolean,
    val riwayahError: String?,
    val selectedReciterId: Int,
    val reciters: List<ReciterInfo>,
    val activePlaybackSurahId: Int?,
    val playbackReciterId: Int?,
    val isAudioPlaying: Boolean,
    val positionMs: Long,
    val durationMs: Long,
    val audioErrorMessage: String?,
)

/**
 * Continuous 114-Surah Quran reader ViewModel supporting Ayah-by-Ayah, Book, and 604-page Mushaf modes,
 * Qira'at editions, and live recitation playback.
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
    private val packScheduler: OfflinePackScheduler,
) : ViewModel() {

    private val initialSurahArg: Int? = savedStateHandle.get<Int>("surahId")?.takeIf { it > 0 }
    private val initialAyahArg: Int? = savedStateHandle.get<Int>("ayahNumber")?.takeIf { it > 0 }
    private val juzNumberArg: Int? = savedStateHandle.get<Int>("juzNumber")?.takeIf { it > 0 }
    private val initialPageArg: Int? = savedStateHandle.get<Int>("pageNumber")?.takeIf { it in 1..604 }

    private val readerMode = MutableStateFlow(
        if (initialPageArg != null) QuranReaderMode.MUSHAF else QuranReaderMode.AYAH,
    )
    private val currentMushafPage = MutableStateFlow(initialPageArg ?: 1)
    private val activeSurahId = MutableStateFlow(initialSurahArg ?: 1)
    private val showTranslation = MutableStateFlow(true)
    private val arabicFontSizeSp = MutableStateFlow(28)
    private val elderFriendlyMode = MutableStateFlow(false)
    private val selectedRiwayah = MutableStateFlow(QuranRiwayah.HAFS)
    private val riwayahOverrides = MutableStateFlow<Map<Int, Map<Int, String>>>(emptyMap())
    private val isLoadingRiwayah = MutableStateFlow(false)
    private val riwayahError = MutableStateFlow<String?>(null)
    private val selectedReciterId = MutableStateFlow(
        audioController.playbackState.value.reciter?.id ?: ReciterCatalog.ENTRIES.first().info.id,
    )

    @Volatile
    private var cachedTimingsKey: Pair<Int, Long>? = null

    @Volatile
    private var cachedTimings: List<AyahTimingWindow> = emptyList()

    private val corpusFlow = combine(
        quranRepository.observeAllAyahs(),
        selectedRiwayah,
        riwayahOverrides,
    ) { rawAyahs, riwayah, overrides ->
        val applyOverride = riwayah != QuranRiwayah.HAFS && overrides.isNotEmpty()
        val ayahs = if (applyOverride) {
            rawAyahs.map { ayah ->
                val txt = overrides[ayah.surahId]?.get(ayah.ayahNumber)
                if (txt != null) ayah.copy(textUthmani = txt, textTajweed = null) else ayah
            }
        } else {
            rawAyahs
        }
        IndexedQuranCorpus(
            ayahs = ayahs,
            bySurah = ayahs.groupBy { it.surahId },
        )
    }.flowOn(Dispatchers.Default)

    private val mushafAyahsFlow = combine(
        currentMushafPage.flatMapLatest { page -> quranRepository.observeAyahsForPage(page) },
        selectedRiwayah,
        riwayahOverrides,
    ) { rawPageAyahs, riwayah, overrides ->
        if (riwayah != QuranRiwayah.HAFS && overrides.isNotEmpty()) {
            rawPageAyahs.map { ayah ->
                val txt = overrides[ayah.surahId]?.get(ayah.ayahNumber)
                if (txt != null) ayah.copy(textUthmani = txt, textTajweed = null) else ayah
            }
        } else {
            rawPageAyahs
        }
    }.flowOn(Dispatchers.Default)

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
        val playback = vals[6] as AudioPlaybackState
        @Suppress("UNCHECKED_CAST")
        RiwayahAudioOverlay(
            riwayah = vals[0] as QuranRiwayah,
            overridesBySurah = vals[1] as Map<Int, Map<Int, String>>,
            isLoadingRiwayah = vals[2] as Boolean,
            riwayahError = vals[3] as String?,
            selectedReciterId = vals[4] as Int,
            reciters = vals[5] as List<ReciterInfo>,
            activePlaybackSurahId = playback.currentSurahId,
            playbackReciterId = playback.reciter?.id,
            isAudioPlaying = playback.isPlaying,
            positionMs = playback.positionMs,
            durationMs = playback.durationMs,
            audioErrorMessage = playback.errorMessage,
        )
    }

    private val readerMetaFlow = combine(
        quranRepository.observeSurahs(),
        readerMode,
        currentMushafPage,
        activeSurahId,
        showTranslation,
        arabicFontSizeSp,
        elderFriendlyMode,
        quranRepository.observeOfflineContentPacks(),
        quranRepository.observeTranslationPacks(),
    ) { vals ->
        @Suppress("UNCHECKED_CAST")
        val surahs = vals[0] as List<SurahInfo>
        val mode = vals[1] as QuranReaderMode
        val page = vals[2] as Int
        val currentSurahId = vals[3] as Int
        val translationVisible = vals[4] as Boolean
        val fontSize = vals[5] as Int
        val elder = vals[6] as Boolean
        @Suppress("UNCHECKED_CAST")
        val studyPacks = vals[7] as List<OfflineContentPack>
        @Suppress("UNCHECKED_CAST")
        val translations = vals[8] as List<TranslationPack>

        ReaderMetaSnapshot(
            surahMap = surahs.associateBy { it.id },
            mode = mode,
            page = page,
            activeSurahId = currentSurahId,
            showTranslation = translationVisible,
            fontSizeSp = fontSize,
            elderFriendly = elder,
            studyPacks = studyPacks,
            translations = translations,
        )
    }

    /** Observable continuous state for [QuranReaderScreen]. */
    val uiState: StateFlow<QuranReaderUiState> = combine(
        corpusFlow,
        mushafAyahsFlow,
        mushafLinesFlow,
        readerMetaFlow,
        overlayFlow,
    ) { corpus, pageAyahs, pageLines, meta, overlay ->
        val ayahs = corpus.ayahs

        val (targetSurahId, targetAyahNumber) = resolveInitialTarget(ayahs)
        val activeSurah = meta.surahMap[meta.activeSurahId]
            ?: meta.surahMap[targetSurahId]
            ?: meta.surahMap[1]

        val tajweedPack = meta.studyPacks.firstOrNull { it.id == QuranAssetImporter.PACK_TAJWEED }
        val activeTranslation = meta.translations.firstOrNull { it.isEnabled }?.language ?: "English"

        val currentSurahForRecite = activeSurah?.id ?: targetSurahId
        val isRecitingActive = overlay.activePlaybackSurahId != null && overlay.playbackReciterId != null
        val activeRecitedAyah = if (isRecitingActive && overlay.durationMs > 0L) {
            val playingSurahId = overlay.activePlaybackSurahId!!
            val cacheKey = playingSurahId to overlay.durationMs
            val timings = if (cachedTimingsKey == cacheKey && cachedTimings.isNotEmpty()) {
                cachedTimings
            } else {
                val surahAyahs = corpus.bySurah[playingSurahId].orEmpty()
                AudioLyricsSync.estimateTimings(surahAyahs, overlay.durationMs).also {
                    cachedTimingsKey = cacheKey
                    cachedTimings = it
                }
            }
            AudioLyricsSync.activeAyahNumber(timings, overlay.positionMs)
        } else {
            null
        }
        val activeReciter = overlay.reciters.firstOrNull { it.id == overlay.selectedReciterId }
            ?: ReciterCatalog.byId(overlay.selectedReciterId)?.info
            ?: ReciterCatalog.ENTRIES.first().info

        val title = when (meta.mode) {
            QuranReaderMode.MUSHAF -> "Mushaf  •  Page ${meta.page}"
            else -> activeSurah?.nameEnglish ?: "Al-Fatihah"
        }
        val subtitle = when (meta.mode) {
            QuranReaderMode.MUSHAF -> {
                val firstAyah = pageAyahs.firstOrNull()
                val pageSurah = firstAyah?.let { meta.surahMap[it.surahId]?.nameEnglish }
                val juz = firstAyah?.juzNumber
                listOfNotNull(
                    pageSurah,
                    juz?.let { "Juz $it" },
                    overlay.riwayah.label,
                ).joinToString("  •  ")
            }
            else -> {
                val surahInfo = activeSurah
                if (surahInfo != null) {
                    if (meta.mode == QuranReaderMode.BOOK) {
                        "${surahInfo.ayahCount} ayahs  •  ${overlay.riwayah.label}"
                    } else {
                        val pageLabel = if (surahInfo.startPage == surahInfo.endPage) {
                            "Page ${surahInfo.startPage}"
                        } else {
                            "Pages ${surahInfo.startPage}–${surahInfo.endPage}"
                        }
                        "${surahInfo.ayahCount} ayahs  •  $pageLabel"
                    }
                } else {
                    overlay.riwayah.label
                }
            }
        }

        QuranReaderUiState(
            title = title,
            subtitle = subtitle,
            mode = meta.mode,
            surah = activeSurah,
            surahMap = meta.surahMap,
            activeSurahId = currentSurahForRecite,
            juzNumber = juzNumberArg,
            initialTargetSurahId = targetSurahId,
            initialTargetAyahNumber = targetAyahNumber,
            currentMushafPage = meta.page,
            ayahs = ayahs,
            mushafPageAyahs = pageAyahs,
            mushafPageLines = pageLines,
            showTranslation = meta.showTranslation,
            isTajweedDownloaded = tajweedPack?.isDownloaded == true,
            showTajweedColors = overlay.riwayah == QuranRiwayah.HAFS &&
                tajweedPack?.isDownloaded == true &&
                tajweedPack.isEnabled,
            activeTranslationLanguage = activeTranslation,
            translationPacks = meta.translations,
            arabicFontSizeSp = meta.fontSizeSp,
            elderFriendlyMode = meta.elderFriendly,
            selectedRiwayah = overlay.riwayah,
            isLoadingRiwayah = overlay.isLoadingRiwayah,
            riwayahError = overlay.riwayahError,
            selectedReciter = activeReciter,
            allReciters = overlay.reciters,
            isRecitingCurrentSurah = isRecitingActive && overlay.activePlaybackSurahId == currentSurahForRecite,
            activePlaybackSurahId = overlay.activePlaybackSurahId,
            isAudioPlaying = overlay.isAudioPlaying,
            activeRecitedAyahNumber = activeRecitedAyah,
            audioErrorMessage = overlay.audioErrorMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranReaderUiState(),
    )

    init {
        viewModelScope.launch {
            val prefs = appPreferencesRepository.preferences.first()
            showTranslation.value = prefs.showQuranTranslationByDefault
            elderFriendlyMode.value = prefs.elderFriendlyMode
            arabicFontSizeSp.value = if (prefs.elderFriendlyMode) {
                prefs.quranArabicFontSizeSp.coerceAtLeast(34)
            } else {
                prefs.quranArabicFontSizeSp
            }
            quranRepository.ensureInitialized()

            if (initialPageArg == null) {
                when {
                    initialSurahArg != null -> {
                        activeSurahId.value = initialSurahArg
                        val ref = quranRepository.findAyahReference(initialSurahArg, initialAyahArg ?: 1)
                        val startPage = ref?.pageNumber ?: quranRepository.observeSurah(initialSurahArg).first()?.startPage ?: 1
                        currentMushafPage.value = startPage.coerceIn(1, 604)
                    }
                    juzNumberArg != null -> {
                        val firstInJuz = quranRepository.observeAyahsForJuz(juzNumberArg).first().firstOrNull()
                        if (firstInJuz != null) {
                            activeSurahId.value = firstInJuz.surahId
                            currentMushafPage.value = firstInJuz.pageNumber.coerceIn(1, 604)
                        }
                    }
                }
            }
        }
    }

    private fun resolveInitialTarget(ayahs: List<AyahInfo>): Pair<Int, Int> {
        if (initialSurahArg != null) {
            return initialSurahArg to (initialAyahArg ?: 1)
        }
        if (juzNumberArg != null && ayahs.isNotEmpty()) {
            val firstInJuz = ayahs.firstOrNull { it.juzNumber == juzNumberArg }
            if (firstInJuz != null) {
                return firstInJuz.surahId to firstInJuz.ayahNumber
            }
        }
        return 1 to 1
    }

    fun onVisibleSurahChanged(surahId: Int) {
        if (surahId in 1..114 && activeSurahId.value != surahId) {
            activeSurahId.value = surahId
            val riwayah = selectedRiwayah.value
            if (riwayah != QuranRiwayah.HAFS) {
                preloadSurahsForRiwayah(listOf(surahId, (surahId + 1).coerceAtMost(114)), riwayah)
            }
        }
    }

    fun setMode(mode: QuranReaderMode) {
        if (mode == QuranReaderMode.MUSHAF && readerMode.value != QuranReaderMode.MUSHAF) {
            val active = uiState.value.activeSurahId
            val pageForSurah = uiState.value.ayahs.firstOrNull { it.surahId == active }?.pageNumber
                ?: uiState.value.surahMap[active]?.startPage
                ?: currentMushafPage.value
            currentMushafPage.value = pageForSurah.coerceIn(1, 604)
        }
        readerMode.value = mode
    }

    fun onMushafPageChanged(page: Int) {
        val clamped = page.coerceIn(1, 604)
        currentMushafPage.value = clamped
        val firstAyah = uiState.value.mushafPageAyahs.firstOrNull()
        if (firstAyah != null && firstAyah.pageNumber == clamped) {
            activeSurahId.value = firstAyah.surahId
            markAyahRead(firstAyah)
        }
    }

    fun toggleTranslation() {
        showTranslation.value = !showTranslation.value
    }

    fun selectArabicOnly() {
        showTranslation.value = false
    }

    fun selectTranslationPack(pack: TranslationPack) {
        viewModelScope.launch {
            if (pack.isDownloaded || pack.isBundled) {
                quranRepository.selectTranslationPack(pack.id)
                showTranslation.value = true
            } else {
                packScheduler.enqueueTranslationDownload(pack.id, pack.resourceId)
            }
        }
    }

    fun setArabicFontSize(sizeSp: Int) {
        arabicFontSizeSp.value = sizeSp.coerceIn(22, 42)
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
            36 -> 40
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
        val current = uiState.value.activeSurahId
        preloadSurahsForRiwayah(
            surahIds = listOf(current, (current + 1).coerceAtMost(114)).distinct(),
            riwayah = riwayah,
            revertOnFailure = true,
        )
    }

    private fun preloadSurahsForRiwayah(
        surahIds: List<Int>,
        riwayah: QuranRiwayah,
        revertOnFailure: Boolean = false,
    ) {
        val needed = surahIds.filter { sid ->
            riwayahOverrides.value[sid].isNullOrEmpty()
        }
        if (needed.isEmpty()) return

        viewModelScope.launch {
            if (revertOnFailure) isLoadingRiwayah.value = true
            val loadedMap = coroutineScope {
                needed.map { sid ->
                    async { sid to qiraatRepository.loadSurahTextForRiwayah(sid, riwayah) }
                }.awaitAll()
            }

            val updated = riwayahOverrides.value.toMutableMap()
            var anySuccess = false
            var anyFailure: String? = null
            loadedMap.forEach { (sid, res) ->
                res.onSuccess { map ->
                    updated[sid] = map
                    anySuccess = true
                }.onFailure {
                    anyFailure = it.message ?: "Unable to download ${riwayah.label}"
                }
            }
            if (anySuccess) {
                riwayahOverrides.value = updated
                riwayahError.value = null
            } else if (revertOnFailure) {
                riwayahError.value = anyFailure ?: "Offline or unavailable for ${riwayah.label}"
                selectedRiwayah.value = QuranRiwayah.HAFS
                riwayahOverrides.value = emptyMap()
            }
            isLoadingRiwayah.value = false
        }
    }

    fun selectReciter(reciterId: Int) {
        selectedReciterId.value = reciterId
        val target = uiState.value.activePlaybackSurahId ?: uiState.value.activeSurahId
        if (uiState.value.isAudioPlaying) {
            playSurahById(target, forceRestart = true)
        }
    }

    fun togglePlayRecitation(surahIdOverride: Int? = null) {
        val targetSurahId = surahIdOverride
            ?: uiState.value.activeSurahId.takeIf { it in 1..114 }
            ?: 1
        playSurahById(targetSurahId, forceRestart = false)
    }

    fun clearAudioError() {
        audioController.clearError()
    }

    private fun playSurahById(targetSurahId: Int, forceRestart: Boolean) {
        val playback = audioController.playbackState.value
        val reciter = uiState.value.selectedReciter
        if (!forceRestart &&
            playback.reciter?.id == reciter.id &&
            playback.currentSurahId == targetSurahId &&
            playback.errorMessage.isNullOrBlank()
        ) {
            audioController.togglePlayPause()
            return
        }
        val catalogEntry = ReciterCatalog.byId(reciter.id)
        val surahMapSnapshot = uiState.value.surahMap
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            val dbTracks = recitersRepository.observeTracksForReciter(reciter.id).first()
            val tracks = if (dbTracks.isNotEmpty() && dbTracks.any { it.surahId == targetSurahId }) {
                dbTracks
            } else if (catalogEntry != null) {
                val surahIds = if (surahMapSnapshot.isNotEmpty()) {
                    surahMapSnapshot.keys.sorted()
                } else {
                    (1..114).toList()
                }
                surahIds.map { id ->
                    val info = surahMapSnapshot[id]
                    ReciterTrack(
                        trackKey = "${reciter.id}_$id",
                        reciterId = reciter.id,
                        surahId = id,
                        surahNameEnglish = info?.nameEnglish ?: "Surah $id",
                        surahNameArabic = info?.nameArabic ?: "",
                        ayahCount = info?.ayahCount ?: 0,
                        audioUrl = catalogEntry.fallbackUrl(id),
                    )
                }
            } else {
                emptyList()
            }
            audioController.playSurah(reciter, tracks, targetSurahId)
            launch(Dispatchers.IO) {
                recitersRepository.refreshTracksFromNetwork(reciter.id)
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

private data class IndexedQuranCorpus(
    val ayahs: List<AyahInfo>,
    val bySurah: Map<Int, List<AyahInfo>>,
)

private data class ReaderMetaSnapshot(
    val surahMap: Map<Int, SurahInfo>,
    val mode: QuranReaderMode,
    val page: Int,
    val activeSurahId: Int,
    val showTranslation: Boolean,
    val fontSizeSp: Int,
    val elderFriendly: Boolean,
    val studyPacks: List<OfflineContentPack>,
    val translations: List<TranslationPack>,
)
