package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecoverPasswordUiState(
    val step: Int = 1, // 1 = correo, 2 = OTP + nueva contraseña, 3 = éxito
    val email: String = "",
    val otp: String = "",
    val newPassword: String = "",
    val infoMessage: String? = null,
    val demoOtpHint: String? = null,
    val error: String? = null,
    val isLoading: Boolean = false,
)

class RecoverPasswordViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecoverPasswordUiState())
    val uiState: StateFlow<RecoverPasswordUiState> = _uiState.asStateFlow()

    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, error = null) }
    fun onOtpChange(v: String) = _uiState.update { it.copy(otp = v.filter { c -> c.isDigit() }.take(6), error = null) }
    fun onNewPasswordChange(v: String) = _uiState.update { it.copy(newPassword = v, error = null) }

    fun sendCode() {
        val email = _uiState.value.email
        if (!Validators.isValidEmail(email)) {
            _uiState.update { it.copy(error = "Ingresa un correo electrónico válido") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = authRepository.requestPasswordRecovery(email)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        step = 2,
                        infoMessage = res.data.message,
                        demoOtpHint = res.data.demoOtp,
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun confirmReset() {
        val s = _uiState.value
        if (s.otp.length != 6) {
            _uiState.update { it.copy(error = "Ingresa el código de 6 dígitos") }
            return
        }
        if (!Validators.isValidPassword(s.newPassword)) {
            _uiState.update { it.copy(error = "La nueva contraseña debe tener al menos 8 caracteres") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            when (val res = authRepository.resetPassword(s.email, s.otp, s.newPassword)) {
                is ApiResult.Success -> _uiState.update { it.copy(isLoading = false, step = 3, infoMessage = res.data) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }
}
