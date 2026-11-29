package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.Conversation
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ConversationsUiState(
    val conversations: List<Conversation> = emptyList(),
    val query: String = "",
    val filterDealsOnly: Boolean = false,
    val isLoading: Boolean = true,
    val error: String? = null,
) {
    val filtered: List<Conversation>
        get() = conversations.filter { c ->
            val matchText = query.isBlank() ||
                c.otherUserName.contains(query, ignoreCase = true) ||
                c.productTitle.contains(query, ignoreCase = true)
            val matchDeal = !filterDealsOnly || !c.dealId.isNullOrBlank()
            matchText && matchDeal
        }
}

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
