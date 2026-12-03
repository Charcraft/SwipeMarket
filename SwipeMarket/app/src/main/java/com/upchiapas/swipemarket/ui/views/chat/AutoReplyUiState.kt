package com.upchiapas.swipemarket.ui.views.chat

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AutoReplyUiState(
    val enabled: Boolean = false,
    val message: String = "Hola, gracias por escribir. Te confirmo precio y disponibilidad en un momento.",
    val isLoading: Boolean = true,
    val isSaving: Boolean = false,
    val savedBanner: String? = null,
    val error: String? = null,
)
