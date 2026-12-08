package com.rahil.islamic.feature.quran

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.domain.model.AyahInfo
import com.rahil.islamic.domain.model.SurahInfo
import com.rahil.islamic.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Immutable UI state for [QuranReaderScreen].
 */
data class QuranReaderUiState(
    val title: String = "Quran",
    val subtitle: String = "",
    val surah: SurahInfo? = null,
    val juzNumber: Int? = null,
    val initialAyahNumber: Int? = null,
    val ayahs: List<AyahInfo> = emptyList(),
    val showTranslation: Boolean = true,
    val arabicFontSizeSp: Int = 28,
)

/**
 * ViewModel backing the Ayah-mode reader for a Surah or Juz.
 */
@HiltViewModel
class QuranReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val quranRepository: QuranRepository,
) : ViewModel() {

    private val surahId: Int? = savedStateHandle.get<Int>("surahId")?.takeIf { it > 0 }
    private val initialAyah: Int? = savedStateHandle.get<Int>("ayahNumber")?.takeIf { it > 0 }
    private val juzNumber: Int? = savedStateHandle.get<Int>("juzNumber")?.takeIf { it > 0 }

    private val showTranslation = MutableStateFlow(true)
    private val arabicFontSizeSp = MutableStateFlow(28)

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

    /** Observable state for [QuranReaderScreen]. */
    val uiState: StateFlow<QuranReaderUiState> = combine(
        surahFlow,
        ayahsFlow,
        showTranslation,
        arabicFontSizeSp,
    ) { surah, ayahs, translationVisible, fontSize ->
        val title = when {
            surah != null -> surah.nameEnglish
            juzNumber != null -> "Juz $juzNumber"
            else -> "Quran"
        }
        val subtitle = when {
            surah != null -> "${surah.revelationPlace}  •  ${surah.ayahCount} ayahs  •  Pages ${surah.startPage}-${surah.endPage}"
            juzNumber != null -> "${ayahs.size} ayahs"
            else -> ""
        }
        QuranReaderUiState(
            title = title,
            subtitle = subtitle,
            surah = surah,
            juzNumber = juzNumber,
            initialAyahNumber = initialAyah,
            ayahs = ayahs,
            showTranslation = translationVisible,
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
        }
    }

    fun toggleTranslation() {
        showTranslation.value = !showTranslation.value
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
