package com.hingoli.hub.ui.sellold

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.SellOldCategoryItem
import com.hingoli.hub.data.model.SellOldItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SellOldUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val totalAll: Int = 0,
    val filteredTotal: Int = 0,
    val categories: List<SellOldCategoryItem> = emptyList(),
    val selectedCategoryId: Int? = null,
    val searchQuery: String = "",
    val items: List<SellOldItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class SellOldViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(SellOldUiState())
    val uiState: StateFlow<SellOldUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var fetchJob: Job? = null

    init {
        loadCategories()
        loadPage(1, reset = true)
    }

    private fun loadCategories() {
        viewModelScope.launch {
            runCatching {
                val res = apiService.getSellOldCategories()
                val d = res.body()?.data
                if (res.isSuccessful && d != null) {
                    _uiState.update {
                        it.copy(
                            totalAll = d.totalItems,
                            categories = d.categories.filter { c -> c.count > 0 }
                        )
                    }
                }
            }
        }
    }

    fun selectCategory(catId: Int?) {
        if (_uiState.value.selectedCategoryId == catId) return
        _uiState.update { it.copy(selectedCategoryId = catId) }
        loadPage(1, reset = true)
    }

    fun onSearchQueryChanged(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300L)
            loadPage(1, reset = true)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "") }
        loadPage(1, reset = true)
    }

    fun retry() {
        if (_uiState.value.categories.isEmpty()) loadCategories()
        loadPage(1, reset = true)
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        loadPage(s.page + 1, reset = false)
    }

    private fun loadPage(page: Int, reset: Boolean) {
        fetchJob?.cancel()
        val snap = _uiState.value
        fetchJob = viewModelScope.launch {
            _uiState.update {
                if (reset) it.copy(isLoading = true, error = null)
                else it.copy(isLoadingMore = true, error = null)
            }
            try {
                val loc = com.hingoli.hub.ui.components.HingoliLiveLocationStore.currentLocation.value
                val res = apiService.getSellOldListings(
                    query = snap.searchQuery.trim().ifBlank { null },
                    categoryId = snap.selectedCategoryId,
                    lat = loc?.lat,
                    lng = loc?.lng,
                    page = page,
                    perPage = 20
                )
                val d = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && d != null) {
                    _uiState.update { cur ->
                        val merged = if (reset) d.items else {
                            val seen = cur.items.map { it.productId }.toSet()
                            cur.items + d.items.filterNot { it.productId in seen }
                        }
                        cur.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = merged,
                            filteredTotal = d.total,
                            page = d.page,
                            hasMore = d.hasMore,
                            error = null
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false, isLoadingMore = false, error = res.body()?.message ?: "Failed to load items") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, isLoadingMore = false, error = e.message ?: "Network error") }
            }
        }
    }
}
