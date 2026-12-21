package com.hingoli.hub.ui.pulse

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hingoli.hub.data.api.ApiService
import com.hingoli.hub.data.model.CityPulseResponse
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
    val error: String? = null
)

@HiltViewModel
class CityPulseViewModel @Inject constructor(
    private val apiService: ApiService
) : ViewModel() {

    private val _uiState = MutableStateFlow(CityPulseUiState(isLoading = true))
    val uiState: StateFlow<CityPulseUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val res = apiService.getCityPulse()
                if (res.isSuccessful && res.body()?.success == true && res.body()?.data != null) {
                    _uiState.update { it.copy(data = res.body()!!.data, isLoading = false, error = null) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "डेटा लोड करता आला नाही") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message ?: "नेटवर्क त्रुटी") }
            }
        }
    }
}
