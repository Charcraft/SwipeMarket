package com.upchiapas.swipemarket.ui.views.chat

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.chat.ChatMessage
import com.upchiapas.swipemarket.model.chat.Conversation
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatUiState(
    val conversation: Conversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    val showStartDealSheet: Boolean = false,
    val meetingNote: String = "Punto de encuentro público acordado en chat",
    val isStartingDeal: Boolean = false,
    val infoBanner: String? = null,
    val error: String? = null,
)
