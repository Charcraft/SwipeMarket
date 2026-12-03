package com.upchiapas.swipemarket.ui.views.chat

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.chat.Conversation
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
