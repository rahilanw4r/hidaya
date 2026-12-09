package com.rahil.islamic.feature.quran

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.data.quran.QuranAssetImporter
import com.rahil.islamic.domain.model.AyahInfo
import com.rahil.islamic.domain.model.MushafLine
import com.rahil.islamic.domain.model.SurahInfo
import com.rahil.islamic.domain.repository.AppPreferencesRepository
import com.rahil.islamic.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val surah = values[0] as SurahInfo?
        @Suppress("UNCHECKED_CAST")
        val ayahs = values[1] as List<AyahInfo>
        val mode = values[2] as QuranReaderMode
        val page = values[3] as Int
        @Suppress("UNCHECKED_CAST")
        val pageAyahs = values[4] as List<AyahInfo>
        @Suppress("UNCHECKED_CAST")
        val pageLines = values[5] as List<MushafLine>
        val translationVisible = values[6] as Boolean
        val fontSize = values[7] as Int
        @Suppress("UNCHECKED_CAST")
        val studyPacks = values[8] as List<com.rahil.islamic.domain.model.OfflineContentPack>
        @Suppress("UNCHECKED_CAST")
        val translations = values[9] as List<com.rahil.islamic.domain.model.TranslationPack>

        val tajweedPack = studyPacks.firstOrNull { it.id == QuranAssetImporter.PACK_TAJWEED }
        val activeTranslation = translations.firstOrNull { it.isEnabled }?.language ?: "English"

        val title = when {
            mode == QuranReaderMode.MUSHAF -> "Mushaf  •  Page $page"
            surah != null -> surah.nameEnglish
            juzNumber != null -> "Juz $juzNumber"
            else -> "Quran"
        }
        val subtitle = when {
            mode == QuranReaderMode.MUSHAF -> {
                val juz = pageAyahs.firstOrNull()?.juzNumber
                if (juz != null) "Juz $juz  •  Madani 604-page" else "Madani 604-page"
            }
            surah != null -> "${surah.revelationPlace}  •  ${surah.ayahCount} ayahs  •  Pages ${surah.startPage}-${surah.endPage}"
            juzNumber != null -> "${ayahs.size} ayahs"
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
            showTajweedColors = tajweedPack?.isDownloaded == true && tajweedPack.isEnabled,
            activeTranslationLanguage = activeTranslation,
            arabicFontSizeSp = fontSize,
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
