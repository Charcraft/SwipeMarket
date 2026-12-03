package com.upchiapas.swipemarket.ui.views.chat

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.chat.Conversation
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ConversationsViewModel(
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ConversationsUiState())
    val uiState: StateFlow<ConversationsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            chatRepository.observeConversationsPolling(20_000L).collect { list ->
                _uiState.update { it.copy(conversations = list, isLoading = false) }
            }
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = chatRepository.refreshConversations()) {
                is ApiResult.Success -> _uiState.update { it.copy(conversations = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun onQueryChange(v: String) = _uiState.update { it.copy(query = v) }
    fun setDealsOnly(v: Boolean) = _uiState.update { it.copy(filterDealsOnly = v) }
}
