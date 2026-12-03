package com.upchiapas.swipemarket.ui.views.auth.recover

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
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
