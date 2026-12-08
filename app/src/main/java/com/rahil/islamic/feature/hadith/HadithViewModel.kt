package com.rahil.islamic.feature.hadith

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rahil.islamic.data.downloads.HadithCollectionDownloadWorker
import com.rahil.islamic.data.downloads.OfflinePackScheduler
import com.rahil.islamic.domain.model.HadithChapterInfo
import com.rahil.islamic.domain.model.HadithCollectionInfo
import com.rahil.islamic.domain.model.HadithItem
import com.rahil.islamic.domain.model.PackDownloadProgress
import com.rahil.islamic.domain.repository.HadithRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Tabs on the Books (Hadith library) screen. */
enum class BooksTab(val label: String) {
    COLLECTIONS("Collections"),
    BOOKMARKS("Bookmarks"),
}

/** Immutable UI state for [BooksScreen]. */
data class BooksUiState(
    val selectedTab: BooksTab = BooksTab.COLLECTIONS,
    val collections: List<HadithCollectionInfo> = emptyList(),
    val bookmarks: List<HadithItem> = emptyList(),
    val activeDownloads: Map<String, PackDownloadProgress> = emptyMap(),
)

/**
 * ViewModel backing the Books (Hadith library) tab.
 */
@HiltViewModel
class BooksViewModel @Inject constructor(
    private val hadithRepository: HadithRepository,
    private val packScheduler: OfflinePackScheduler,
) : ViewModel() {

    private val selectedTab = MutableStateFlow(BooksTab.COLLECTIONS)

    val uiState: StateFlow<BooksUiState> = combine(
        selectedTab,
        hadithRepository.observeCollections(),
        hadithRepository.observeBookmarks(),
        packScheduler.observeDownloads(),
    ) { tab, collections, bookmarks, downloads ->
        BooksUiState(
            selectedTab = tab,
            collections = collections,
            bookmarks = bookmarks,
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
                .onSuccess { isLoading.value = false }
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
