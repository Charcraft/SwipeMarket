package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SwipeCategoryUiState(
    val categories: List<Category> = emptyList(),
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val error: String? = null,
)

class SwipeCategoryViewModel(
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SwipeCategoryUiState())
    val uiState: StateFlow<SwipeCategoryUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = catalogRepository.getCategories()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(categories = res.data, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }
}
