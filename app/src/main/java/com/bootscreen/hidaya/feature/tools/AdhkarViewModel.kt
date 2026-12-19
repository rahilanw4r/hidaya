package com.bootscreen.hidaya.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.tools.ToolsRepository
import com.bootscreen.hidaya.domain.model.AdhkarCategory
import com.bootscreen.hidaya.domain.model.AdhkarItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdhkarUiState(
    val isLoading: Boolean = true,
    val categories: List<AdhkarCategory> = emptyList(),
    val selectedCategoryId: String = "morning",
    val searchQuery: String = "",
    val progressCounts: Map<String, Int> = emptyMap(),
) {
    val filteredItems: List<AdhkarItem>
        get() {
            val q = searchQuery.trim().lowercase()
            val pool = if (q.isEmpty()) {
                categories.firstOrNull { it.id == selectedCategoryId }?.items.orEmpty()
            } else {
                categories.flatMap { it.items }
            }
            if (q.isEmpty()) return pool
            return pool.filter { item ->
                item.title.lowercase().contains(q) ||
                    item.translation.lowercase().contains(q) ||
                    item.transliteration.lowercase().contains(q) ||
                    item.arabic.contains(searchQuery.trim())
            }
        }
}

@HiltViewModel
class AdhkarViewModel @Inject constructor(
    private val toolsRepository: ToolsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdhkarUiState())
    val uiState: StateFlow<AdhkarUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = toolsRepository.loadAdhkarCategories()
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    categories = loaded,
                    selectedCategoryId = loaded.firstOrNull()?.id ?: state.selectedCategoryId,
                )
            }
        }
    }

    fun selectCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun incrementCount(itemId: String, target: Int) {
        _uiState.update { state ->
            val current = state.progressCounts[itemId] ?: 0
            val next = if (current >= target) target else current + 1
            state.copy(progressCounts = state.progressCounts + (itemId to next))
        }
    }

    fun resetCount(itemId: String) {
        _uiState.update { state ->
            state.copy(progressCounts = state.progressCounts - itemId)
        }
    }
}
