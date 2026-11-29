package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.model.ApiResult
import com.upchiapas.swipemarket.model.ModerationReport
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminReportsUiState(
    val reports: List<ModerationReport> = emptyList(),
    val statusFilter: String = "open", // open | in_review | resolved | all
    val typeFilter: String? = null, // null | user | product
    val selectedReport: ModerationReport? = null,
    val resolutionNote: String = "",
    val isLoading: Boolean = true,
    val isSubmitting: Boolean = false,
    val banner: String? = null,
    val error: String? = null,
)

class AdminReportsViewModel(
    private val adminRepository: AdminRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminReportsUiState())
    val uiState: StateFlow<AdminReportsUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val st = s.statusFilter.takeIf { it != "all" }
            when (val res = adminRepository.getReports(status = st, targetType = s.typeFilter)) {
                is ApiResult.Success -> _uiState.update { it.copy(reports = res.data, isLoading = false) }
                is ApiResult.Error -> _uiState.update { it.copy(isLoading = false, error = res.error.message) }
            }
        }
    }

    fun setStatusFilter(st: String) {
        _uiState.update { it.copy(statusFilter = st) }
        load()
    }

    fun setTypeFilter(type: String?) {
        _uiState.update { it.copy(typeFilter = type) }
        load()
    }

    fun selectReport(report: ModerationReport?) = _uiState.update { it.copy(selectedReport = report, resolutionNote = "") }
    fun onNoteChange(v: String) = _uiState.update { it.copy(resolutionNote = v.take(300)) }

    fun resolve(reportId: String, status: String, suspendUser: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = adminRepository.resolveReport(reportId, status, _uiState.value.resolutionNote, suspendUser)) {
                is ApiResult.Success -> {
                    _uiState.update {
                        it.copy(
                            isSubmitting = false,
                            selectedReport = null,
                            banner = if (suspendUser) "Reporte resuelto y cuenta suspendida" else "Reporte actualizado",
                        )
                    }
                    load()
                }
                is ApiResult.Error -> _uiState.update { it.copy(isSubmitting = false, error = res.error.message) }
            }
        }
    }
}
