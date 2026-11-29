package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ChatRepository
import com.upchiapas.swipemarket.model.ApiResult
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

class AutoReplyViewModel(
    private val chatRepository: ChatRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AutoReplyUiState())
    val uiState: StateFlow<AutoReplyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            when (val res = chatRepository.getAutoReply()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(enabled = res.data.enabled, message = res.data.message, isLoading = false)
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun onToggle(v: Boolean) = _uiState.update { it.copy(enabled = v, savedBanner = null, error = null) }
    fun onMessageChange(v: String) = _uiState.update { it.copy(message = v.take(200), savedBanner = null, error = null) }

    fun save() {
        val s = _uiState.value
        if (s.enabled && s.message.trim().length < 5) {
            _uiState.update { it.copy(error = "Escribe al menos 5 caracteres para activar la respuesta automática") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true, error = null, savedBanner = null) }
            when (val res = chatRepository.saveAutoReply(s.message, s.enabled)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isSaving = false,
                        savedBanner = if (res.pendingSync) "Guardado localmente · se sincronizará al reconectar"
                        else "Respuesta automática guardada",
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSaving = false, error = res.error.message) }
            }
        }
    }
}
