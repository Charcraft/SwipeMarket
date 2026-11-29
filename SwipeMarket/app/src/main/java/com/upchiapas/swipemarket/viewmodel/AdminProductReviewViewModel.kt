package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminProductReviewUiState(
    val product: Product? = null,
    val rejectReason: String = "",
    val showRejectDialog: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

class AdminProductReviewViewModel(
    private val adminRepository: AdminRepository,
    private val productId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminProductReviewUiState())
    val uiState: StateFlow<AdminProductReviewUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = adminRepository.getProducts("all")) {
                is ApiResult.Success -> {
                    val found = res.data.firstOrNull { it.id == productId }
                    _uiState.update {
                        it.copy(
                            product = found,
                            isLoading = false,
                            error = if (found == null) "Producto no encontrado" else null,
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun setShowReject(show: Boolean) = _uiState.update { it.copy(showRejectDialog = show, error = null) }
    fun onRejectReasonChange(v: String) = _uiState.update { it.copy(rejectReason = v.take(300)) }

    fun approve(onDone: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = adminRepository.reviewProduct(productId, approve = true)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }

    fun reject(onDone: () -> Unit) {
        val reason = _uiState.value.rejectReason.trim()
        if (reason.length < 5) {
            _uiState.update { it.copy(error = "Indica el motivo del rechazo (mínimo 5 caracteres)") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = adminRepository.reviewProduct(productId, approve = false, reason = reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, showRejectDialog = false) }
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }
}
