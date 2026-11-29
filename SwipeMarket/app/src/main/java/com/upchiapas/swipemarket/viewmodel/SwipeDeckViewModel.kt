package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Product
import com.upchiapas.swipemarket.model.SwipeDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SwipeDeckUiState(
    val categorySlug: String? = null,
    val cards: List<Product> = emptyList(),
    val seenCount: Int = 0,
    val likedCount: Int = 0,
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val feedbackBanner: String? = null,
    val error: String? = null,
)

class SwipeDeckViewModel(
    private val swipeRepository: SwipeRepository,
    categorySlug: String?,
) : ViewModel() {

    private val normalizedCat = categorySlug?.takeIf { it.isNotBlank() && it != "all" }
    private val _uiState = MutableStateFlow(SwipeDeckUiState(categorySlug = normalizedCat))
    val uiState: StateFlow<SwipeDeckUiState> = _uiState.asStateFlow()

    private var isPreloading = false

    init {
        loadDeck()
    }

    fun loadDeck() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = swipeRepository.getSwipeDeck(normalizedCat, limit = 10)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(cards = res.data.distinctBy { p -> p.id }, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }

    fun onSwipe(product: Product, direction: SwipeDirection) {
        _uiState.update { s ->
            val remaining = s.cards.filterNot { it.id == product.id }
            s.copy(
                cards = remaining,
                seenCount = s.seenCount + 1,
                likedCount = if (direction == SwipeDirection.LIKE) s.likedCount + 1 else s.likedCount,
                feedbackBanner = if (direction == SwipeDirection.LIKE) "Guardado en favoritos" else null,
            )
        }

        viewModelScope.launch {
            val res = swipeRepository.recordSwipe(product, direction)
            if (res is ApiResult.Success && res.pendingSync) {
                _uiState.update { it.copy(feedbackBanner = "Guardado sin conexión · se subirá al volver internet") }
            }
            // Regla sección 8: precargar cuando quedan 3 tarjetas y deduplicar por id
            if (_uiState.value.cards.size <= 3 && !isPreloading) {
                preloadMore()
            }
        }
    }

    private suspend fun preloadMore() {
        isPreloading = true
        try {
            val res = swipeRepository.getSwipeDeck(normalizedCat, limit = 10)
            if (res is ApiResult.Success && res.data.isNotEmpty()) {
                _uiState.update { s ->
                    val merged = (s.cards + res.data).distinctBy { it.id }
                    s.copy(cards = merged)
                }
            }
        } finally {
            isPreloading = false
        }
    }

    fun revisitDislikes() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, feedbackBanner = null) }
            swipeRepository.revisitDislikes(normalizedCat)
            loadDeck()
        }
    }

    fun clearFeedback() = _uiState.update { it.copy(feedbackBanner = null) }
}
