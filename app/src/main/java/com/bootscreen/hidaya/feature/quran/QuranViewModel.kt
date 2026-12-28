package com.bootscreen.hidaya.feature.quran

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.domain.QuranSearchParser
import com.bootscreen.hidaya.domain.QuranSearchQuery
import com.bootscreen.hidaya.domain.repository.QuranRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel backing the Quran index screen (Surahs, Juz, Favourites, Bookmarks, and Khatam goal).
 */
@HiltViewModel
class QuranViewModel @Inject constructor(
    private val quranRepository: QuranRepository,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(QuranTab.SURAHS)
    private val isImporting = MutableStateFlow(true)

    /** Observable state for [QuranScreen]. */
    val uiState: StateFlow<QuranUiState> = combine(
        isImporting,
        selectedTab,
        quranRepository.observeSurahs(),
        quranRepository.observeJuzSummaries(),
        quranRepository.observeFavouriteSurahs(),
        quranRepository.observeBookmarks(),
        quranRepository.observeReadingProgress(),
        quranRepository.observeKhatamGoal(),
        quranRepository.observeTranslationPacks(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        QuranUiState(
            isImporting = values[0] as Boolean,
            selectedTab = values[1] as QuranTab,
            surahs = values[2] as List<com.bootscreen.hidaya.domain.model.SurahInfo>,
            juzList = values[3] as List<com.bootscreen.hidaya.domain.model.JuzSummary>,
            favouriteSurahs = values[4] as List<com.bootscreen.hidaya.domain.model.SurahInfo>,
            bookmarks = values[5] as List<com.bootscreen.hidaya.domain.model.BookmarkItem>,
            readingProgress = values[6] as com.bootscreen.hidaya.domain.model.ReadingProgress?,
            khatamGoal = values[7] as com.bootscreen.hidaya.domain.model.KhatamGoal,
            translationPacks = values[8] as List<com.bootscreen.hidaya.domain.model.TranslationPack>,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = QuranUiState(),
    )

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            isImporting.value = false
        }
    }

    fun selectTab(tab: QuranTab) {
        selectedTab.value = tab
    }

    fun toggleSurahFavourite(surahId: Int) {
        viewModelScope.launch {
            quranRepository.toggleSurahFavourite(surahId)
        }
    }

    fun removeBookmark(ayahKey: String, surahId: Int, ayahNumber: Int) {
        viewModelScope.launch {
            quranRepository.toggleAyahBookmark(ayahKey, surahId, ayahNumber)
        }
    }

    fun setDailyKhatamTarget(pages: Int) {
        viewModelScope.launch {
            quranRepository.setDailyKhatamTarget(pages)
        }
    }
}

/**
 * ViewModel handling Quran reference jumps (`2:255`, `juz 30`, `page 604`)
 * and full-text Arabic/English search.
 */
@HiltViewModel
class QuranSearchViewModel @Inject constructor(
    savedStateHandle: androidx.lifecycle.SavedStateHandle,
    private val quranRepository: QuranRepository,
) : ViewModel() {

    private val initialQuery: String = savedStateHandle.get<String>("query").orEmpty()
    private val _uiState = MutableStateFlow(QuranSearchUiState(query = initialQuery))
    val uiState: StateFlow<QuranSearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            quranRepository.ensureInitialized()
            if (initialQuery.isNotBlank()) {
                executeSearch(initialQuery)
            }
        }
    }

    fun onQueryChanged(query: String) {
        _uiState.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(180L)
            executeSearch(query)
        }
    }

    private suspend fun executeSearch(rawQuery: String) {
        when (val parsed = QuranSearchParser.parse(rawQuery)) {
            QuranSearchQuery.Empty -> {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        directAyahJump = null,
                        directJuzJump = null,
                        directPageJump = null,
                        matchingSurahs = emptyList(),
                        matchingAyahs = emptyList(),
                    )
                }
            }

            is QuranSearchQuery.AyahReference -> {
                _uiState.update { it.copy(isSearching = true) }
                val hit = quranRepository.findAyahReference(parsed.surahId, parsed.ayahNumber)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        directAyahJump = hit,
                        directJuzJump = null,
                        directPageJump = null,
                        matchingSurahs = emptyList(),
                        matchingAyahs = emptyList(),
                    )
                }
            }

            is QuranSearchQuery.Juz -> {
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        directAyahJump = null,
                        directJuzJump = parsed.juzNumber,
                        directPageJump = null,
                        matchingSurahs = emptyList(),
                        matchingAyahs = emptyList(),
                    )
                }
            }

            is QuranSearchQuery.Page -> {
                _uiState.update { it.copy(isSearching = true) }
                val pageHit = quranRepository.findFirstAyahOnPage(parsed.pageNumber)
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        directAyahJump = null,
                        directJuzJump = null,
                        directPageJump = pageHit,
                        matchingSurahs = emptyList(),
                        matchingAyahs = emptyList(),
                    )
                }
            }

            is QuranSearchQuery.Text -> {
                _uiState.update { it.copy(isSearching = true) }
                val surahs = quranRepository.searchSurahs(parsed.raw)
                val ayahs = if (parsed.raw.length >= 2) {
                    quranRepository.searchAyahs(parsed.raw, parsed.normalizedArabic)
                } else {
                    emptyList()
                }
                val pageFallback = parsed.raw.toIntOrNull()?.takeIf { it in 1..604 }?.let {
                    quranRepository.findFirstAyahOnPage(it)
                }
                _uiState.update {
                    it.copy(
                        isSearching = false,
                        directAyahJump = null,
                        directJuzJump = null,
                        directPageJump = pageFallback,
                        matchingSurahs = surahs,
                        matchingAyahs = ayahs,
                    )
                }
            }
        }
    }
}
