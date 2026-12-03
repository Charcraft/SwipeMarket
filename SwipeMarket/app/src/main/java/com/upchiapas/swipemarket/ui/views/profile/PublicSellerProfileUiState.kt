package com.upchiapas.swipemarket.ui.views.profile

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.seller.PublicSellerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PublicSellerProfileUiState(
    val profile: PublicSellerProfile? = null,
    val selectedTab: Int = 0, // 0 = Productos, 1 = Calificaciones
    val isLoading: Boolean = true,
    val error: String? = null,
)
