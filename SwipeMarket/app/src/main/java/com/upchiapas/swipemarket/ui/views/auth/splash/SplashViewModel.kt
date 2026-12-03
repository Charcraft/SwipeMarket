package com.upchiapas.swipemarket.ui.views.auth.splash

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.model.auth.UserRole
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SplashViewModel(
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SplashUiState())
    val uiState: StateFlow<SplashUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            delay(1100)
            val hasSession = authRepository.hasSavedSession()
            if (hasSession) {
                val role = authRepository.getSavedRole()
                val dest = when (role) {
                    UserRole.ADMIN -> "admin_dashboard"
                    UserRole.SELLER -> "seller_catalog"
                    UserRole.CLIENT -> "marketplace"
                }
                _uiState.value = SplashUiState(destination = dest)
            } else {
                _uiState.value = SplashUiState(destination = "welcome")
            }
        }
    }
}
