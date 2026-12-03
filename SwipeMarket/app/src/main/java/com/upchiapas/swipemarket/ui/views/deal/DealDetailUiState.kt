package com.upchiapas.swipemarket.ui.views.deal

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.deal.Deal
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
