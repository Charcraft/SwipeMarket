package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.data.repository.ProductRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Category
import com.upchiapas.swipemarket.model.Product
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

class PublishProductViewModel(
    private val productRepository: ProductRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublishProductUiState())
    val uiState: StateFlow<PublishProductUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val res = catalogRepository.getCategories()
            if (res is ApiResult.Success) {
                _uiState.update {
                    it.copy(
                        categories = res.data,
                        selectedCategorySlug = res.data.firstOrNull()?.slug ?: "ropa",
                    )
                }
            }
        }
    }

    fun onCategorySelect(slug: String) = _uiState.update { it.copy(selectedCategorySlug = slug, error = null) }
    fun onTitleChange(v: String) = _uiState.update { it.copy(title = v.take(70), error = null) }
    fun onDescriptionChange(v: String) = _uiState.update { it.copy(description = v.take(400), error = null) }
    fun onPriceChange(v: String) = _uiState.update { it.copy(priceText = v.filter { c -> c.isDigit() || c == '.' }, error = null) }
    fun onTagsChange(v: String) = _uiState.update { it.copy(tagsText = v, error = null) }

    fun addImageBase64(b64: String) {
        _uiState.update { s ->
            if (s.imagesBase64.size >= 5) s else s.copy(imagesBase64 = s.imagesBase64 + b64)
        }
    }

    fun removeImageAt(idx: Int) {
        _uiState.update { s ->
            s.copy(imagesBase64 = s.imagesBase64.filterIndexed { i, _ -> i != idx })
        }
    }

    fun resetForm() {
        _uiState.update {
            PublishProductUiState(
                categories = it.categories,
                selectedCategorySlug = it.categories.firstOrNull()?.slug ?: "ropa",
            )
        }
    }

    fun publish() {
        val s = _uiState.value
        if (s.title.trim().length < 3) {
            _uiState.update { it.copy(error = "Escribe un título descriptivo (mínimo 3 caracteres)") }
            return
        }
        if (s.description.trim().length < 10) {
            _uiState.update { it.copy(error = "Describe tu artículo con al menos 10 caracteres") }
            return
        }
        if (!Validators.isValidPrice(s.priceText)) {
            _uiState.update { it.copy(error = "Ingresa un precio de referencia válido en MXN") }
            return
        }
        val price = s.priceText.toDouble()
        val tags = s.tagsText.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() }.take(8)
        val catName = s.categories.firstOrNull { it.slug == s.selectedCategorySlug }?.name ?: s.selectedCategorySlug

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = productRepository.createProduct(
                title = s.title,
                description = s.description,
                priceMxn = price,
                categorySlug = s.selectedCategorySlug,
                categoryName = catName,
                tags = tags,
                imagesBase64 = s.imagesBase64,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSubmitting = false, publishedProduct = res.data, pendingSync = res.pendingSync)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, error = res.error.message)
                }
            }
        }
    }
}
