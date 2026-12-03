package com.upchiapas.swipemarket.ui.views.feed

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.data.repository.ProductRepository
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MarketplaceUiState(
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val filter: ProductFilter = ProductFilter(),
    val searchHistory: List<String> = emptyList(),
    val currentUser: UserProfile? = null,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val fromCache: Boolean = false,
    val error: String? = null,
    val showFiltersSheet: Boolean = false,
) {
    val activeFilterCount: Int
        get() = listOf(
            filter.sort != ProductSort.RECOMMENDED,
            filter.maxKm != null,
            filter.minPrice != null,
            filter.maxPrice != null,
            filter.verifiedOnly,
        ).count { it }
}
