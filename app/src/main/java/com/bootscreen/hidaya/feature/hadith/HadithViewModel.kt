package com.bootscreen.hidaya.feature.hadith

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.downloads.HadithCollectionDownloadWorker
import com.bootscreen.hidaya.data.downloads.OfflinePackScheduler
import com.bootscreen.hidaya.domain.model.HadithChapterInfo
import com.bootscreen.hidaya.domain.model.HadithCollectionInfo
import com.bootscreen.hidaya.domain.model.HadithItem
import com.bootscreen.hidaya.domain.model.HadithReadingHistory
import com.bootscreen.hidaya.domain.model.PackDownloadProgress
import com.bootscreen.hidaya.domain.repository.HadithRepository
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

/** Tabs on the Books (Hadith library) screen. */
enum class BooksTab(val label: String) {
    COLLECTIONS("Collections"),
    BOOKMARKS("Bookmarks"),
}

/** Immutable UI state for [BooksScreen]. */
data class BooksUiState(
    val selectedTab: BooksTab = BooksTab.COLLECTIONS,
    val selectedCategory: String = ALL_CATEGORIES,
    val selectedCategories: Set<String> = emptySet(),
    val categories: List<String> = listOf(ALL_CATEGORIES),
    val collections: List<HadithCollectionInfo> = emptyList(),
    val bookmarks: List<HadithItem> = emptyList(),
    val readingHistory: HadithReadingHistory? = null,
    val activeDownloads: Map<String, PackDownloadProgress> = emptyMap(),
) {
    val activeFilterCount: Int get() = selectedCategories.size

    companion object {
        const val ALL_CATEGORIES = "All"
    }
}

/**
 * ViewModel backing the Books (Hadith library) tab.
 */
@HiltViewModel
class BooksViewModel @Inject constructor(
    private val hadithRepository: HadithRepository,
    private val packScheduler: OfflinePackScheduler,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(BooksTab.COLLECTIONS)
    private val selectedCategories = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<BooksUiState> = combine(
        selectedTab,
        selectedCategories,
        hadithRepository.observeCollections(),
        hadithRepository.observeBookmarks(),
        hadithRepository.observeReadingHistory(),
        packScheduler.observeDownloads(),
    ) { values ->
        val tab = values[0] as BooksTab
        @Suppress("UNCHECKED_CAST")
        val activeFilters = values[1] as Set<String>
        @Suppress("UNCHECKED_CAST")
        val collections = values[2] as List<HadithCollectionInfo>
        @Suppress("UNCHECKED_CAST")
        val bookmarks = values[3] as List<HadithItem>
        val history = values[4] as HadithReadingHistory?
        @Suppress("UNCHECKED_CAST")
        val downloads = values[5] as Map<String, PackDownloadProgress>

        val availableCategories = listOf(BooksUiState.ALL_CATEGORIES) +
            collections.map { it.category }.distinct().sorted()
        val visibleCollections = if (activeFilters.isEmpty()) {
            collections
        } else {
            collections.filter { it.category in activeFilters }
        }

        BooksUiState(
            selectedTab = tab,
            selectedCategory = activeFilters.singleOrNull() ?: BooksUiState.ALL_CATEGORIES,
            selectedCategories = activeFilters,
            categories = availableCategories,
            collections = visibleCollections,
            bookmarks = bookmarks,
            readingHistory = history,
            activeDownloads = downloads,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BooksUiState(),
    )

    init {
        viewModelScope.launch {
            hadithRepository.ensureInitialized()
        }
    }

    fun selectTab(tab: BooksTab) {
        selectedTab.value = tab
    }

    fun selectCategory(category: String) {
        selectedCategories.value = if (category == BooksUiState.ALL_CATEGORIES) {
            emptySet()
        } else {
            setOf(category)
        }
    }

    fun applyCategories(categories: Set<String>) {
        selectedCategories.value = categories
    }

    fun clearCategoryFilters() {
        selectedCategories.value = emptySet()
    }

    fun downloadCollection(collectionId: String) {
        packScheduler.enqueueHadithCollectionDownload(collectionId)
    }

    fun cancelDownload(collectionId: String) {
        packScheduler.cancelDownload(HadithCollectionDownloadWorker.packKey(collectionId))
    }

    fun deleteOfflineCollection(collectionId: String) {
        viewModelScope.launch {
            hadithRepository.deleteOfflineCollection(collectionId)
        }
    }

    fun toggleBookmark(hadith: HadithItem) {
        viewModelScope.launch {
            hadithRepository.toggleBookmark(hadith)
        }
    }
}

/** Immutable UI state for [HadithChaptersScreen]. */
data class HadithChaptersUiState(
    val collection: HadithCollectionInfo? = null,
    val chapterQuery: String = "",
    val chapters: List<HadithChapterInfo> = emptyList(),
    val jumpNumberQuery: String = "",
    val isJumping: Boolean = false,
    val jumpError: String? = null,
    val downloadProgress: PackDownloadProgress? = null,
)

/**
 * ViewModel for browsing chapters and jumping directly by hadith number within a collection.
 */
@HiltViewModel
class HadithChaptersViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val hadithRepository: HadithRepository,
    private val packScheduler: OfflinePackScheduler,
) : ViewModel() {

    private val collectionId: String = savedStateHandle.get<String>("collectionId") ?: "bukhari"
    private val chapterQuery = MutableStateFlow("")
    private val jumpNumberQuery = MutableStateFlow("")
    private val isJumping = MutableStateFlow(false)
    private val jumpError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HadithChaptersUiState> = combine(
        hadithRepository.observeCollection(collectionId),
        hadithRepository.observeChapters(collectionId),
        chapterQuery,
        jumpNumberQuery,
        isJumping,
        jumpError,
        packScheduler.observeDownloads(),
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val collection = values[0] as HadithCollectionInfo?
        @Suppress("UNCHECKED_CAST")
        val allChapters = values[1] as List<HadithChapterInfo>
        val chQuery = values[2] as String
        val jumpQuery = values[3] as String
        val jumping = values[4] as Boolean
        val error = values[5] as String?
        @Suppress("UNCHECKED_CAST")
        val downloads = values[6] as Map<String, PackDownloadProgress>

        val trimmed = chQuery.trim()
        val filtered = if (trimmed.isEmpty()) {
            allChapters
        } else {
            allChapters.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.chapterNumber.toString() == trimmed
            }
        }

        HadithChaptersUiState(
            collection = collection,
            chapterQuery = chQuery,
            chapters = filtered,
            jumpNumberQuery = jumpQuery,
            isJumping = jumping,
            jumpError = error,
            downloadProgress = downloads[HadithCollectionDownloadWorker.packKey(collectionId)],
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HadithChaptersUiState(),
    )

    init {
        viewModelScope.launch {
            hadithRepository.ensureInitialized()
        }
    }

    fun onChapterQueryChanged(query: String) {
        chapterQuery.value = query
    }

    fun onJumpNumberChanged(query: String) {
        jumpNumberQuery.value = query.filter { it.isDigit() || it == '.' }
        jumpError.value = null
    }

    fun jumpToHadith(onResolved: (chapterNumber: Int, hadithNumber: String) -> Unit) {
        val number = jumpNumberQuery.value.trim()
        if (number.isEmpty()) {
            jumpError.value = "Enter a hadith number"
            return
        }
        viewModelScope.launch {
            isJumping.value = true
            jumpError.value = null
            hadithRepository.jumpToHadith(collectionId, number)
                .onSuccess { hadith ->
                    isJumping.value = false
                    onResolved(hadith.chapterNumber, hadith.hadithNumber)
                }
                .onFailure { error ->
                    isJumping.value = false
                    jumpError.value = error.message ?: "Could not load hadith #$number"
                }
        }
    }

    fun downloadOffline() {
        packScheduler.enqueueHadithCollectionDownload(collectionId)
    }

    fun cancelDownload() {
        packScheduler.cancelDownload(HadithCollectionDownloadWorker.packKey(collectionId))
    }

    fun deleteOffline() {
        viewModelScope.launch {
            hadithRepository.deleteOfflineCollection(collectionId)
        }
    }
}

/** Immutable UI state for [HadithChapterReaderScreen]. */
data class HadithReaderUiState(
    val collectionName: String = "Hadith",
    val chapterTitle: String = "",
    val chapterNumber: Int = 1,
    val targetHadithNumber: String? = null,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val hadiths: List<HadithItem> = emptyList(),
)

/**
 * ViewModel loading and displaying all Hadiths for a chapter (with bookmark toggling).
 */
@HiltViewModel
class HadithChapterReaderViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val hadithRepository: HadithRepository,
) : ViewModel() {

    private val collectionId: String = savedStateHandle.get<String>("collectionId") ?: "bukhari"
    private val chapterNumber: Int = savedStateHandle.get<Int>("chapterNumber") ?: 1
    private val targetHadithNumber: String? =
        savedStateHandle.get<String>("targetHadith")?.takeIf { it.isNotBlank() && it != "0" }

    private val isLoading = MutableStateFlow(true)
    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HadithReaderUiState> = combine(
        hadithRepository.observeCollection(collectionId),
        hadithRepository.observeChapters(collectionId),
        hadithRepository.observeChapterHadiths(collectionId, chapterNumber),
        isLoading,
        errorMessage,
    ) { collection, chapters, hadiths, loading, error ->
        val chapter = chapters.firstOrNull { it.chapterNumber == chapterNumber }
        HadithReaderUiState(
            collectionName = collection?.name ?: collectionId,
            chapterTitle = chapter?.title ?: "Book $chapterNumber",
            chapterNumber = chapterNumber,
            targetHadithNumber = targetHadithNumber,
            isLoading = loading && hadiths.isEmpty(),
            errorMessage = if (hadiths.isEmpty()) error else null,
            hadiths = hadiths,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HadithReaderUiState(),
    )

    init {
        loadChapter()
    }

    fun loadChapter() {
        viewModelScope.launch {
            isLoading.value = true
            errorMessage.value = null
            hadithRepository.ensureChapterLoaded(collectionId, chapterNumber)
                .onSuccess {
                    isLoading.value = false
                    val snapshot = uiState.value
                    val firstNum = snapshot.targetHadithNumber
                        ?: snapshot.hadiths.firstOrNull()?.hadithNumber
                        ?: "1"
                    hadithRepository.recordReadingHistory(
                        collectionId = collectionId,
                        collectionName = snapshot.collectionName,
                        chapterNumber = chapterNumber,
                        chapterTitle = snapshot.chapterTitle,
                        hadithNumber = firstNum,
                    )
                }
                .onFailure { error ->
                    isLoading.value = false
                    errorMessage.value = error.message ?: "Unable to load chapter offline."
                }
        }
    }

    fun toggleBookmark(hadith: HadithItem) {
        viewModelScope.launch {
            hadithRepository.toggleBookmark(hadith)
        }
    }
}

/** Immutable state for [HadithSearchScreen]. */
data class HadithSearchUiState(
    val query: String = "",
    val selectedCollectionId: String? = null,
    val collections: List<HadithCollectionInfo> = emptyList(),
    val isSearching: Boolean = false,
    val results: List<HadithItem> = emptyList(),
)

/**
 * ViewModel powering indexed offline search across Hadith text, narrators, chapters, and numbers.
 */
@HiltViewModel
class HadithSearchViewModel @Inject constructor(
    private val hadithRepository: HadithRepository,
) : ViewModel() {

    private val queryFlow = MutableStateFlow("")
    private val collectionFilterFlow = MutableStateFlow<String?>(null)
    private val isSearchingFlow = MutableStateFlow(false)
    private val resultsFlow = MutableStateFlow<List<HadithItem>>(emptyList())
    private var searchJob: Job? = null

    val uiState: StateFlow<HadithSearchUiState> = combine(
        queryFlow,
        collectionFilterFlow,
        hadithRepository.observeCollections(),
        isSearchingFlow,
        resultsFlow,
    ) { query, filterId, collections, searching, results ->
        HadithSearchUiState(
            query = query,
            selectedCollectionId = filterId,
            collections = collections,
            isSearching = searching,
            results = results,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HadithSearchUiState(),
    )

    init {
        viewModelScope.launch {
            hadithRepository.ensureInitialized()
        }
    }

    fun onQueryChanged(query: String) {
        queryFlow.value = query
        triggerSearch()
    }

    fun selectCollectionFilter(collectionId: String?) {
        collectionFilterFlow.value = collectionId
        triggerSearch()
    }

    private fun triggerSearch() {
        searchJob?.cancel()
        val currentQuery = queryFlow.value
        val filter = collectionFilterFlow.value
        if (currentQuery.trim().isEmpty()) {
            isSearchingFlow.value = false
            resultsFlow.value = emptyList()
            return
        }
        searchJob = viewModelScope.launch {
            delay(180L)
            isSearchingFlow.value = true
            val found = hadithRepository.searchHadiths(currentQuery, filter)
            resultsFlow.value = found
            isSearchingFlow.value = false
        }
    }
}
