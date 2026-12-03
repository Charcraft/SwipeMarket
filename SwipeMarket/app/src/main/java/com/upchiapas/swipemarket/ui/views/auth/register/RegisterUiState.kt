package com.upchiapas.swipemarket.ui.views.auth.register

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.model.auth.Zone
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
