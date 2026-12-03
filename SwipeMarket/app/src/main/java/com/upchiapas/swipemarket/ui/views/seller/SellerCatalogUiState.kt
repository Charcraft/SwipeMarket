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
