package com.upchiapas.swipemarket.ui.views.admin

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.admin.PendingSellerItem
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
