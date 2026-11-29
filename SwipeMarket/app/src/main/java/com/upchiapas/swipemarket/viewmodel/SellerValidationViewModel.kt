package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.SellerRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.SellerProfileStatus
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SellerValidationUiState(
    val status: SellerProfileStatus = SellerProfileStatus(),
    val step: Int = 0, // 0 = resumen/estado, 1 = datos vendedor, 2 = identificación oficial
    val displayName: String = "",
    val phone: String = "",
    val bio: String = "",
    val docType: String = "INE",
    val frontBase64: String? = null,
    val frontName: String? = null,
    val backBase64: String? = null,
    val backName: String? = null,
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val error: String? = null,
)

class SellerValidationViewModel(
    private val sellerRepository: SellerRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SellerValidationUiState())
    val uiState: StateFlow<SellerValidationUiState> = _uiState.asStateFlow()

    init {
        loadStatus()
    }

    fun loadStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            authRepository.refreshProfile()
            when (val res = sellerRepository.getStatus()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        status = res.data,
                        displayName = it.displayName.ifBlank { res.data.displayName },
                        bio = it.bio.ifBlank { res.data.bio },
                        docType = res.data.docType.ifBlank { "INE" },
                        step = 0,
                        isLoading = false,
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun startForm() = _uiState.update { it.copy(step = 1, error = null) }
    fun backStep() = _uiState.update { it.copy(step = (it.step - 1).coerceAtLeast(0), error = null) }
    fun onDisplayNameChange(v: String) = _uiState.update { it.copy(displayName = v, error = null) }
    fun onPhoneChange(v: String) = _uiState.update { it.copy(phone = v, error = null) }
    fun onBioChange(v: String) = _uiState.update { it.copy(bio = v.take(150), error = null) }
    fun onDocTypeChange(v: String) = _uiState.update { it.copy(docType = v) }
    fun onFrontImagePicked(base64: String, name: String) = _uiState.update { it.copy(frontBase64 = base64, frontName = name, error = null) }
    fun onBackImagePicked(base64: String, name: String) = _uiState.update { it.copy(backBase64 = base64, backName = name, error = null) }

    fun goToStep2() {
        val s = _uiState.value
        if (!Validators.isValidFullName(s.displayName)) {
            _uiState.update { it.copy(error = "Ingresa tu nombre público o de tienda") }
            return
        }
        if (!Validators.isValidPhone(s.phone)) {
            _uiState.update { it.copy(error = "Ingresa un teléfono válido (solo visible para el administrador)") }
            return
        }
        _uiState.update { it.copy(step = 2, error = null) }
    }

    fun submit() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = sellerRepository.applyVerification(
                displayName = s.displayName,
                phone = s.phone,
                bio = s.bio,
                docType = s.docType,
                frontBase64 = s.frontBase64,
                backBase64 = s.backBase64,
            )) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(status = res.data, step = 0, isSubmitting = false)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, error = res.error.message)
                }
            }
        }
    }
}
