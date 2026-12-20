package com.hingoli.hub.ui.business

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.BusinessCategoryItem
import com.hingoli.hub.data.model.BusinessDirectoryItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BusinessDirectoryUiState(
    val isLoadingInitial: Boolean = true,
    val isLoadingMore: Boolean = false,
    val isLoadingCategories: Boolean = true,
    val totalAllBusinesses: Int = 0,
    val filteredTotal: Int = 0,
    val categories: List<BusinessCategoryItem> = emptyList(),
    val selectedCategoryId: Int? = null,
    val selectedSubcategoryId: Int? = null,
    val searchQuery: String = "",
    val items: List<BusinessDirectoryItem> = emptyList(),
    val page: Int = 1,
    val hasMore: Boolean = false,
    val error: String? = null
) {
    val selectedCategory: BusinessCategoryItem?
        get() = categories.firstOrNull { it.categoryId == selectedCategoryId }
}

@HiltViewModel
class BusinessDirectoryViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(BusinessDirectoryUiState())
    val uiState: StateFlow<BusinessDirectoryUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var fetchJob: Job? = null
    private val perPage = 20

    init {
        loadCategories()
        loadPage(page = 1, reset = true)
    }

    private fun loadCategories() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCategories = true) }
            try {
                val res = apiService.getBusinessCategories()
                val data = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && data != null) {
                    _uiState.update {
                        it.copy(
                            isLoadingCategories = false,
                            totalAllBusinesses = data.totalBusinesses,
                            categories = data.categories.filter { c -> c.count > 0 }
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoadingCategories = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingCategories = false) }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(300L)
            loadPage(page = 1, reset = true)
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        _uiState.update { it.copy(searchQuery = "") }
        loadPage(page = 1, reset = true)
    }

    fun onCategorySelected(categoryId: Int?) {
        val current = _uiState.value
        if (current.selectedCategoryId == categoryId && current.selectedSubcategoryId == null) return
        _uiState.update {
            it.copy(
                selectedCategoryId = categoryId,
                selectedSubcategoryId = null
            )
        }
        loadPage(page = 1, reset = true)
    }

    fun onSubcategorySelected(subcategoryId: Int?) {
        if (_uiState.value.selectedSubcategoryId == subcategoryId) return
        _uiState.update { it.copy(selectedSubcategoryId = subcategoryId) }
        loadPage(page = 1, reset = true)
    }

    fun retry() {
        if (_uiState.value.categories.isEmpty()) loadCategories()
        loadPage(page = 1, reset = true)
    }

    fun loadNextPage() {
        val s = _uiState.value
        if (s.isLoadingInitial || s.isLoadingMore || !s.hasMore) return
        loadPage(page = s.page + 1, reset = false)
    }

    private fun loadPage(page: Int, reset: Boolean) {
        fetchJob?.cancel()
        val snap = _uiState.value
        fetchJob = viewModelScope.launch {
            _uiState.update {
                if (reset) it.copy(isLoadingInitial = true, error = null)
                else it.copy(isLoadingMore = true, error = null)
            }
            try {
                val res = apiService.getBusinessDirectory(
                    query = snap.searchQuery.trim().ifBlank { null },
                    categoryId = snap.selectedCategoryId,
                    subcategoryId = snap.selectedSubcategoryId,
                    page = page,
                    perPage = perPage
                )
                val data = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && data != null) {
                    _uiState.update { cur ->
                        val merged = if (reset) {
                            data.items
                        } else {
                            val existingIds = cur.items.map { it.listingId }.toSet()
                            cur.items + data.items.filterNot { it.listingId in existingIds }
                        }
                        cur.copy(
                            isLoadingInitial = false,
                            isLoadingMore = false,
                            items = merged,
                            filteredTotal = data.total,
                            page = data.page,
                            hasMore = data.hasMore,
                            error = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoadingInitial = false,
                            isLoadingMore = false,
                            error = res.body()?.message ?: "Failed to load businesses"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingInitial = false,
                        isLoadingMore = false,
                        error = e.message ?: "Network error"
                    )
                }
            }
        }
    }
}
