package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.model.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReviewUiState(
    val userRating: Int = 5,
    val productRating: Int = 5,
    val selectedTags: Set<String> = setOf("Puntual"),
    val comment: String = "",
    val isSubmitting: Boolean = false,
    val submitted: Boolean = false,
    val pendingSync: Boolean = false,
    val error: String? = null,
) {
    val availableTags: List<String>
        get() = listOf("Puntual", "Buena comunicación", "Producto como se describe", "Trato amable")
}

class ReviewViewModel(
    private val dealRepository: DealRepository,
    private val dealId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewUiState())
    val uiState: StateFlow<ReviewUiState> = _uiState.asStateFlow()

    fun setUserRating(r: Int) = _uiState.update { it.copy(userRating = r.coerceIn(1, 5), error = null) }
    fun setProductRating(r: Int) = _uiState.update { it.copy(productRating = r.coerceIn(1, 5), error = null) }
    fun onCommentChange(v: String) = _uiState.update { it.copy(comment = v.take(250), error = null) }

    fun toggleTag(tag: String) {
        _uiState.update { s ->
            val next = if (tag in s.selectedTags) s.selectedTags - tag else s.selectedTags + tag
            s.copy(selectedTags = next)
        }
    }

    fun submit() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = dealRepository.submitReview(
                dealId = dealId,
                userRating = s.userRating,
                productRating = s.productRating,
                tags = s.selectedTags.toList(),
                comment = s.comment,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSubmitting = false, submitted = true, pendingSync = res.pendingSync)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, error = res.error.message)
                }
            }
        }
    }
}
