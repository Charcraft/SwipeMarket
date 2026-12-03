package com.upchiapas.swipemarket.ui.views.seller

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.model.seller.SellerProfileStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SellerCatalogViewModel(
    private val sellerRepository: SellerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SellerCatalogUiState())
    val uiState: StateFlow<SellerCatalogUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val st = sellerRepository.getStatus()
            if (st is ApiResult.Success) {
                _uiState.update { it.copy(sellerStatus = st.data) }
            }
            when (val res = sellerRepository.getMyProducts()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(products = res.data, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }

    fun selectFilter(status: String) = _uiState.update { it.copy(selectedFilter = status) }
}
