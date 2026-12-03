package com.upchiapas.swipemarket.ui.views.seller

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.seller.SellerProfileStatus
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerValidationUiState(
    val status: SellerProfileStatus = SellerProfileStatus(),
    val step: Int = 0, // 0 = resumen/estado, 1 = datos vendedor, 2 = identificación oficial
    val displayName: String = "",
    val phone: String = "",
    val bio: String = "",
    val docType: String = "INE",
    val frontBase64: String? = null,
    val frontName: String? = null,
    val backBase64: String? = null,
    val backName: String? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)
