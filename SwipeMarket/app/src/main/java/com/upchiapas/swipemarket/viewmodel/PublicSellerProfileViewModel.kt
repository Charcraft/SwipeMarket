package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.PublicSellerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PublicSellerProfileUiState(
    val profile: PublicSellerProfile? = null,
    val selectedTab: Int = 0, // 0 = Productos, 1 = Calificaciones
    val isLoading: Boolean = true,
    val error: String? = null,
)

class PublicSellerProfileViewModel(
    private val sellerRepository: SellerRepository,
    private val sellerId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublicSellerProfileUiState())
    val uiState: StateFlow<PublicSellerProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = sellerRepository.getPublicSeller(sellerId)) {
                is ApiResult.Success -> _uiState.update { it.copy(profile = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun selectTab(tab: Int) = _uiState.update { it.copy(selectedTab = tab) }
}
