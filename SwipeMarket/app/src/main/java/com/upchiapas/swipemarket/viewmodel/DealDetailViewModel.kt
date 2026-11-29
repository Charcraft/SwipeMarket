package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Deal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DealDetailUiState(
    val deal: Deal? = null,
    val currentUserId: String = "",
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val statusBanner: String? = null,
    val error: String? = null,
) {
    val isBuyer: Boolean get() = deal != null && deal.buyerId == currentUserId
    val iAlreadyConfirmed: Boolean
        get() = deal != null && ((isBuyer && deal.buyerConfirmed) || (!isBuyer && deal.sellerConfirmed))
}

class DealDetailViewModel(
    private val dealRepository: DealRepository,
    private val authRepository: AuthRepository,
    private val dealId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DealDetailUiState())
    val uiState: StateFlow<DealDetailUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val uid = authRepository.getCachedUser()?.id.orEmpty()
            _uiState.update { it.copy(currentUserId = uid, isLoading = true, error = null) }
            when (val res = dealRepository.getDealDetail(dealId)) {
                is ApiResult.Success -> _uiState.update { it.copy(deal = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun confirmDeal() {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null, statusBanner = null) }
            when (val res = dealRepository.confirmDeal(dealId)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        deal = res.data,
                        isSubmitting = false,
                        statusBanner = when {
                            res.pendingSync -> "Confirmación guardada localmente · se sincronizará al volver internet"
                            res.data.status == "confirmed" -> "Trato confirmado por ambas partes. Ya puedes calificar tu experiencia."
                            else -> "Tu confirmación quedó registrada. Esperando a la otra parte."
                        },
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }

    fun cancelDeal(onCancelled: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = dealRepository.cancelDeal(dealId)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(deal = res.data, isSubmitting = false) }
                    onCancelled()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }
}
