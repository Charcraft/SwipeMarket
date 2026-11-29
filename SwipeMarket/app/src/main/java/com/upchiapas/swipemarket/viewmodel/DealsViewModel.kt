package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Deal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DealsUiState(
    val deals: List<Deal> = emptyList(),
    val selectedTab: Int = 0, // 0 = En proceso, 1 = Confirmados
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val error: String? = null,
) {
    val inProgress: List<Deal> get() = deals.filter { it.status == "in_progress" }
    val confirmed: List<Deal> get() = deals.filter { it.status == "confirmed" }
    val visibleDeals: List<Deal> get() = if (selectedTab == 0) inProgress else confirmed
}

class DealsViewModel(
    private val dealRepository: DealRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DealsUiState())
    val uiState: StateFlow<DealsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = dealRepository.getDeals()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(deals = res.data, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }

    fun selectTab(tab: Int) = _uiState.update { it.copy(selectedTab = tab) }
}
