package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Product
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

class FavoritesViewModel(
    private val swipeRepository: SwipeRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(FavoritesUiState())
    val uiState: StateFlow<FavoritesUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = swipeRepository.getFavorites()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(products = res.data, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }

    fun selectCategory(slug: String?) = _uiState.update { it.copy(selectedCategory = slug) }

    fun removeFavorite(product: Product) {
        viewModelScope.launch {
            _uiState.update { s -> s.copy(products = s.products.filterNot { it.id == product.id }) }
            swipeRepository.toggleFavorite(product.copy(isFavorite = true))
        }
    }
}
