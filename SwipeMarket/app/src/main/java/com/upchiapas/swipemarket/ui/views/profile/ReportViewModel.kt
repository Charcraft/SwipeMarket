package com.upchiapas.swipemarket.ui.views.profile

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.ReportRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ReportViewModel(
    private val reportRepository: ReportRepository,
    private val targetType: String,
    private val targetId: String,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReportUiState())
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun selectReason(r: String) = _uiState.update { it.copy(selectedReason = r, error = null) }
    fun onDetailsChange(v: String) = _uiState.update { it.copy(details = v.take(300), error = null) }

    fun submit() {
        val s = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, error = null) }
            when (val res = reportRepository.submitReport(targetType, targetId, s.selectedReason, s.details)) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(isSubmitting = false, submitted = true, pendingSync = res.pendingSync)
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSubmitting = false, error = res.error.message)
                }
            }
        }
    }
}
