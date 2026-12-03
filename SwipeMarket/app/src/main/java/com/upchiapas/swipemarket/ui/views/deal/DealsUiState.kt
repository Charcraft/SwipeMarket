package com.upchiapas.swipemarket.ui.views.deal

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.deal.Deal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DealsUiState(
    val deals: List<Deal> = emptyList(),
    val selectedTab: Int = 0, // 0 = En proceso, 1 = Confirmados
    val isLoading: Boolean = true,
    val fromCache: Boolean = false,
    val error: String? = null,
) {
    val inProgress: List<Deal> get() = deals.filter { it.status == "in_progress" }
    val confirmed: List<Deal> get() = deals.filter { it.status == "confirmed" }
    val visibleDeals: List<Deal> get() = if (selectedTab == 0) inProgress else confirmed
}
