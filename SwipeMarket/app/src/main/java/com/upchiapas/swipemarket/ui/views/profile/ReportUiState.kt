package com.upchiapas.swipemarket.ui.views.profile

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ReportRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportUiState(
    val selectedReason: String = "Producto inapropiado",
    val details: String = "",
    val isSubmitting: Boolean = false,
    val submitted: Boolean = false,
    val pendingSync: Boolean = false,
    val error: String? = null,
) {
    val reasons: List<String>
        get() = listOf(
            "Producto inapropiado",
            "Posible estafa",
            "Comportamiento ofensivo",
            "Información falsa",
            "Otro",
        )
}
