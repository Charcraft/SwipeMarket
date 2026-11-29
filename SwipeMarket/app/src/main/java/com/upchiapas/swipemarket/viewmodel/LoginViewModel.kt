package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.UserRole
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: String? = null,
    val passwordError: String? = null,
    val bannerError: String? = null,
    val sessionExpiredBanner: Boolean = false,
    val isLoading: Boolean = false,
)

class LoginViewModel(
    private val authRepository: AuthRepository,
    sessionExpired: Boolean = false,
) : ViewModel() {

    private val _uiState = MutableStateFlow(LoginUiState(sessionExpiredBanner = sessionExpired))
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    fun onEmailChange(value: String) {
        val err = if (value.isNotBlank() && !Validators.isValidEmail(value)) "Revisa el formato del correo" else null
        _uiState.update { it.copy(email = value, emailError = err, bannerError = null) }
    }

    fun onPasswordChange(value: String) {
        val err = if (value.isNotBlank() && value.length < 6) "Ingresa tu contraseña" else null
        _uiState.update { it.copy(password = value, passwordError = err, bannerError = null) }
    }

    fun fillDemoAccount(email: String, password: String) {
        _uiState.update { it.copy(email = email, password = password, emailError = null, passwordError = null, bannerError = null) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerError = null, sessionExpiredBanner = false) }
    }

    fun login(onSuccess: (UserRole) -> Unit) {
        val s = _uiState.value
        if (!Validators.isValidEmail(s.email)) {
            _uiState.update { it.copy(emailError = "Revisa el formato del correo") }
            return
        }
        if (s.password.isBlank()) {
            _uiState.update { it.copy(passwordError = "Ingresa tu contraseña") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, bannerError = null) }
            when (val res = authRepository.login(s.email, s.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    onSuccess(res.data.user.role)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            bannerError = res.error.message,
                            emailError = res.error.fields["email"] ?: it.emailError,
                            passwordError = res.error.fields["password"] ?: it.passwordError,
                        )
                    }
                }
            }
        }
    }
}
