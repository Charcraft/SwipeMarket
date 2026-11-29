package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.ManagedUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsersUiState(
    val users: List<ManagedUser> = emptyList(),
    val query: String = "",
    val filter: String = "all", // all | client | seller | suspended
    val isLoading: Boolean = true,
    val banner: String? = null,
    val error: String? = null,
)

class AdminUsersViewModel(
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsersUiState())
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val role = when (s.filter) { "client", "seller" -> s.filter; else -> null }
            val suspended = if (s.filter == "suspended") true else null
            when (val res = adminRepository.getUsers(query = s.query.takeIf { it.isNotBlank() }, role = role, suspended = suspended)) {
                is ApiResult.Success -> _uiState.update { it.copy(users = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun onQueryChange(v: String) = _uiState.update { it.copy(query = v) }

    fun setFilter(f: String) {
        _uiState.update { it.copy(filter = f) }
        load()
    }

    fun toggleSuspend(user: ManagedUser) {
        viewModelScope.launch {
            val next = !user.isSuspended
            when (val res = adminRepository.setUserSuspended(user.id, next, if (next) "Suspensión preventiva por administración" else null)) {
                is ApiResult.Success -> {
                    _uiState.update { s ->
                        s.copy(
                            users = s.users.map { if (it.id == user.id) res.data else it },
                            banner = if (next) "Cuenta suspendida" else "Cuenta reactivada",
                        )
                    }
                }
                is ApiResult.Error -> _uiState.update { it.copy(error = res.error.message) }
            }
        }
    }
}
