package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Product
import com.upchiapas.swipemarket.model.SellerProfileStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerCatalogUiState(
    val sellerStatus: SellerProfileStatus = SellerProfileStatus(),
    val products: List<Product> = emptyList(),
    val selectedFilter: String = "all", // all | approved | pending | rejected
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val error: String? = null,
) {
    val isApproved: Boolean get() = sellerStatus.status == "approved"
    val filtered: List<Product>
        get() = if (selectedFilter == "all") products else products.filter { it.status == selectedFilter }
}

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
