package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.PendingSellerItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminSellerReviewUiState(
    val seller: PendingSellerItem? = null,
    val frontDocUrl: String = "",
    val backDocUrl: String = "",
    val rejectReason: String = "",
    val showRejectDialog: Boolean = false,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val doneMessage: String? = null,
    val error: String? = null,
)

class AdminSellerReviewViewModel(
    private val adminRepository: AdminRepository,
    private val sellerId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminSellerReviewUiState())
    val uiState: StateFlow<AdminSellerReviewUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = adminRepository.getSellers("all")) {
                is ApiResult.Success -> {
                    val found = res.data.firstOrNull { it.userId == sellerId }
                    _uiState.update {
                        it.copy(
                            seller = found,
                            frontDocUrl = adminRepository.documentUrl(sellerId, "front"),
                            backDocUrl = adminRepository.documentUrl(sellerId, "back"),
                            isLoading = false,
                            error = if (found == null) "No se encontró la solicitud de vendedor" else null,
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
            when (val res = adminRepository.reviewSeller(sellerId, approve = true)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, doneMessage = "Vendedor aprobado") }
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
            when (val res = adminRepository.reviewSeller(sellerId, approve = false, reason = reason)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, showRejectDialog = false, doneMessage = "Vendedor rechazado") }
                    onDone()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }
}
