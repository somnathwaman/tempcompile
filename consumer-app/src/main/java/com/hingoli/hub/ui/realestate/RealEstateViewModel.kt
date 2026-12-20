package com.hingoli.hub.ui.realestate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.RealEstateListingItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RealEstateUiState(
    val isLoading: Boolean = true,
    val isLoadingMore: Boolean = false,
    val propertyType: String = "",   // "" | plot | house | farm | shop
    val dealType: String = "",       // "" | sale | rent
    val searchQuery: String = "",
    val items: List<RealEstateListingItem> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class RealEstateViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(RealEstateUiState())
    val uiState: StateFlow<RealEstateUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var fetchJob: Job? = null

    init {
        loadPage(1, reset = true)
    }

    fun selectPropertyType(type: String) {
        if (_uiState.value.propertyType == type) return
        _uiState.update { it.copy(propertyType = type) }
        loadPage(1, reset = true)
    }

    fun selectDealType(deal: String) {
        if (_uiState.value.dealType == deal) return
        _uiState.update { it.copy(dealType = deal) }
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

    fun retry() = loadPage(1, reset = true)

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
                val res = apiService.getRealEstateListings(
                    propertyType = snap.propertyType.ifBlank { null },
                    dealType = snap.dealType.ifBlank { null },
                    query = snap.searchQuery.trim().ifBlank { null },
                    page = page,
                    perPage = 20
                )
                val data = res.body()?.data
                if (res.isSuccessful && res.body()?.success == true && data != null) {
                    _uiState.update { cur ->
                        val merged = if (reset) data.items else {
                            val seen = cur.items.map { it.propertyId }.toSet()
                            cur.items + data.items.filterNot { it.propertyId in seen }
                        }
                        cur.copy(
                            isLoading = false,
                            isLoadingMore = false,
                            items = merged,
                            total = data.total,
                            page = data.page,
                            hasMore = data.hasMore,
                            error = null
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, isLoadingMore = false, error = res.body()?.message ?: "Failed to load properties")
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, isLoadingMore = false, error = e.message ?: "Network error")
                }
            }
        }
    }
}
