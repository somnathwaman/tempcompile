package com.hingoli.hub.ui.pulse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.CityPulseResponse
import com.hingoli.hub.data.repository.SharedDataRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CityPulseUiState(
    val data: CityPulseResponse? = null,
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class CityPulseViewModel @Inject constructor(
    private val apiService: ApiService,
    private val sharedDataRepository: SharedDataRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CityPulseUiState(isLoading = true))
    val uiState: StateFlow<CityPulseUiState> = _uiState.asStateFlow()

    init {
        // Hydrate cached backend snapshot immediately (zero hardcoded stats, instant open!)
        val cached = sharedDataRepository.loadCityPulseCache()
        if (cached != null) {
            _uiState.value = CityPulseUiState(data = cached, isLoading = false, isRefreshing = true)
        }
        refresh(silent = cached != null)
    }

    fun refresh(silent: Boolean = false) {
        viewModelScope.launch {
            val hasData = _uiState.value.data != null
            _uiState.update {
                it.copy(
                    isLoading = !silent && !hasData,
                    isRefreshing = hasData,
                    error = if (hasData) null else it.error
                )
            }
            try {
                val res = apiService.getCityPulse()
                if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                    val payload = res.body()!!.data!!
                    sharedDataRepository.saveCityPulseCache(payload)
                    _uiState.update {
                        it.copy(data = payload, isLoading = false, isRefreshing = false, error = null)
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isRefreshing = false,
                            error = if (hasData) null else "डेटा लोड करता आला नाही"
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        error = if (hasData) null else (e.message ?: "नेटवर्क त्रुटी")
                    )
                }
            }
        }
    }
}
