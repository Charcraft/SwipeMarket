package com.upchiapas.swipemarket.ui.views.swipe

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritesUiState(
    val products: List<Product> = emptyList(),
    val selectedCategory: String? = null,
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val error: String? = null,
) {
    val filtered: List<Product>
        get() = if (selectedCategory.isNullOrBlank()) products
        else products.filter { it.categorySlug.equals(selectedCategory, ignoreCase = true) }
}
