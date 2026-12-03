package com.upchiapas.swipemarket.ui.views.deal

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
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
