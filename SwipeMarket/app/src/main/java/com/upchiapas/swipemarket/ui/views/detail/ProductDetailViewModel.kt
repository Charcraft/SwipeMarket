package com.upchiapas.swipemarket.ui.views.detail

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.repository.ProductRepository
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ProductDetailViewModel(
    private val productRepository: ProductRepository,
    private val swipeRepository: SwipeRepository,
    private val chatRepository: ChatRepository,
    private val productId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProductDetailUiState())
    val uiState: StateFlow<ProductDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = productRepository.getProductDetail(productId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(product = res.data, isLoading = false, fromCache = res.fromCache)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isLoading = false, error = res.error.message)
                }
            }
        }
    }

    fun toggleFavorite() {
        val p = _uiState.value.product ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(product = p.copy(isFavorite = !p.isFavorite)) }
            swipeRepository.toggleFavorite(p)
        }
    }

    fun contactSeller(onConversationReady: (conversationId: String) -> Unit) {
        val p = _uiState.value.product ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isContacting = true, error = null) }
            when (val res = chatRepository.openOrCreateConversation(
                productId = p.id,
                initialMessage = "Hola, me interesa \"${p.title}\". ¿Sigue disponible?",
            )) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isContacting = false) }
                    onConversationReady(res.data.id)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isContacting = false, error = res.error.message)
                }
            }
        }
    }
}
