package com.upchiapas.swipemarket.ui.views.seller

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.data.repository.ProductRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Category
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PublishProductUiState(
    val categories: List<Category> = emptyList(),
    val selectedCategorySlug: String = "ropa",
    val title: String = "",
    val description: String = "",
    val priceText: String = "",
    val tagsText: String = "",
    val imagesBase64: List<String> = emptyList(),
    val isSubmitting: Boolean = false,
    val publishedProduct: Product? = null,
    val pendingSync: Boolean = false,
    val error: String? = null,
)
