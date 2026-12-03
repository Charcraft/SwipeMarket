package com.upchiapas.swipemarket.ui.views.swipe

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.model.product.SwipeDirection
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
