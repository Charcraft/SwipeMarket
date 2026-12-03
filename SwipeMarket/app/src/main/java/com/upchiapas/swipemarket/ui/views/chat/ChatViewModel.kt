package com.upchiapas.swipemarket.ui.views.chat

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.data.repository.DealRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.chat.ChatMessage
import com.upchiapas.swipemarket.model.chat.Conversation
import com.upchiapas.swipemarket.model.sync.SyncStatus
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class ChatViewModel(
    private val chatRepository: ChatRepository,
    private val dealRepository: DealRepository,
    private val conversationId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val convs = chatRepository.refreshConversations()
            if (convs is ApiResult.Success) {
                val found = convs.data.firstOrNull { it.id == conversationId }
                _uiState.update { it.copy(conversation = found) }
            }
        }
        viewModelScope.launch {
            chatRepository.observeMessagesLocal(conversationId).collect { list ->
                val hasPending = list.any { it.syncStatus == com.upchiapas.swipemarket.model.sync.SyncStatus.PENDING }
                _uiState.update { cur ->
                    cur.copy(
                        messages = list,
                        isLoading = false,
                        // Limpia automáticamente el aviso offline en cuanto el mensaje se sincroniza en la nube
                        infoBanner = if (!hasPending) null else cur.infoBanner,
                    )
                }
            }
        }
        viewModelScope.launch {
            chatRepository.startMessagesPolling(conversationId, 4_000L).collect { }
        }
    }

    fun onDraftChange(v: String) = _uiState.update { it.copy(draft = v, error = null) }
    fun setShowStartDealSheet(show: Boolean) = _uiState.update { it.copy(showStartDealSheet = show) }
    fun onMeetingNoteChange(v: String) = _uiState.update { it.copy(meetingNote = v) }

    fun sendMessage() {
        val text = _uiState.value.draft.trim()
        if (text.isEmpty()) return
        _uiState.update { it.copy(draft = "", isSending = true, infoBanner = null) }
        viewModelScope.launch {
            when (val res = chatRepository.sendMessage(conversationId, text)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isSending = false,
                        infoBanner = if (res.pendingSync) "Mensaje guardado localmente · se enviará al volver internet" else null,
                    )
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSending = false, error = res.error.message)
                }
            }
        }
    }

    fun startDeal(onDealCreated: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isStartingDeal = true, error = null) }
            when (val res = dealRepository.startDeal(conversationId, _uiState.value.meetingNote)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isStartingDeal = false,
                            showStartDealSheet = false,
                            conversation = it.conversation?.copy(dealId = res.data.id, dealStatus = res.data.status),
                        )
                    }
                    onDealCreated(res.data.id)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isStartingDeal = false, error = res.error.message)
                }
            }
        }
    }
}
