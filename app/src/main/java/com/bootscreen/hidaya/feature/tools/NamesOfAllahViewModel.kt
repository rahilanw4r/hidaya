package com.bootscreen.hidaya.feature.tools

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bootscreen.hidaya.data.tools.ToolsRepository
import com.bootscreen.hidaya.domain.model.AsmaUlHusnaEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NamesOfAllahUiState(
    val isLoading: Boolean = true,
    val entries: List<AsmaUlHusnaEntry> = emptyList(),
    val searchQuery: String = "",
) {
    val filteredEntries: List<AsmaUlHusnaEntry>
        get() {
            val q = searchQuery.trim().lowercase()
            if (q.isEmpty()) return entries
            return entries.filter { entry ->
                entry.number.toString() == q ||
                    entry.transliteration.lowercase().contains(q) ||
                    entry.meaning.lowercase().contains(q) ||
                    entry.arabic.contains(searchQuery.trim())
            }
        }
}

@HiltViewModel
class NamesOfAllahViewModel @Inject constructor(
    private val toolsRepository: ToolsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NamesOfAllahUiState())
    val uiState: StateFlow<NamesOfAllahUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val loaded = toolsRepository.loadNamesOfAllah()
            _uiState.update { it.copy(isLoading = false, entries = loaded) }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }
}
