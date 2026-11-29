package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.UserRole
import com.upchiapas.swipemarket.model.Zone
import com.upchiapas.swipemarket.util.Validators
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val step: Int = 1, // 1 = datos, 2 = zona, 3 = rol
    val fullName: String = "",
    val email: String = "",
    val password: String = "",
    val nameError: String? = null,
    val emailError: String? = null,
    val passwordError: String? = null,
    val zones: List<Zone> = emptyList(),
    val zoneSearch: String = "",
    val selectedZoneId: Int? = null,
    val selectedRole: UserRole = UserRole.CLIENT,
    val isLoadingZones: Boolean = false,
    val isSubmitting: Boolean = false,
    val error: String? = null,
) {
    val filteredZones: List<Zone>
        get() = if (zoneSearch.isBlank()) zones else zones.filter {
            it.name.contains(zoneSearch, ignoreCase = true) ||
                it.state.contains(zoneSearch, ignoreCase = true)
        }
}

class RegisterViewModel(
    private val authRepository: AuthRepository,
    private val catalogRepository: CatalogRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    init {
        loadZones()
    }

    fun loadZones() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingZones = true) }
            when (val res = catalogRepository.getZones()) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(
                        zones = res.data,
                        selectedZoneId = it.selectedZoneId ?: res.data.firstOrNull()?.id,
                        isLoadingZones = false,
                    )
                }
                is ApiResult.Error -> _uiState.update { it.copy(isLoadingZones = false, error = res.error.message) }
            }
        }
    }

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v, nameError = null, error = null) }
    fun onEmailChange(v: String) = _uiState.update { it.copy(email = v, emailError = null, error = null) }
    fun onPasswordChange(v: String) = _uiState.update { it.copy(password = v, passwordError = null, error = null) }
    fun onZoneSearchChange(v: String) = _uiState.update { it.copy(zoneSearch = v) }
    fun onSelectZone(id: Int) = _uiState.update { it.copy(selectedZoneId = id, error = null) }
    fun onSelectRole(role: UserRole) {
        if (role == UserRole.ADMIN) return // Regla 3.1: rol administrador nunca se elige al registrarse
        _uiState.update { it.copy(selectedRole = role, error = null) }
    }

    fun nextStep() {
        val s = _uiState.value
        if (s.step == 1) {
            val nErr = if (!Validators.isValidFullName(s.fullName)) "Ingresa tu nombre completo" else null
            val eErr = if (!Validators.isValidEmail(s.email)) "Revisa el formato del correo" else null
            val pErr = if (!Validators.isValidPassword(s.password)) "Mínimo 8 caracteres" else null
            if (nErr != null || eErr != null || pErr != null) {
                _uiState.update { it.copy(nameError = nErr, emailError = eErr, passwordError = pErr) }
                return
            }
            _uiState.update { it.copy(step = 2, error = null) }
        } else if (s.step == 2) {
            if (s.selectedZoneId == null) {
                _uiState.update { it.copy(error = "Elige tu zona o municipio para continuar") }
                return
            }
            _uiState.update { it.copy(step = 3, error = null) }
        }
    }

    fun previousStep(): Boolean {
        val s = _uiState.value
        return if (s.step > 1) {
            _uiState.update { it.copy(step = it.step - 1, error = null) }
            true
        } else false
    }

    fun submit(onSuccess: (UserRole) -> Unit) {
        val s = _uiState.value
        val zoneId = s.selectedZoneId ?: 1
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = authRepository.register(s.fullName, s.email, s.password, zoneId, s.selectedRole)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    onSuccess(res.data.user.role)
                }
                is ApiResult.Error -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            error = res.error.message,
                            step = if (res.error.code == "EMAIL_TAKEN") 1 else it.step,
                            emailError = res.error.fields["email"],
                        )
                    }
                }
            }
        }
    }
}
