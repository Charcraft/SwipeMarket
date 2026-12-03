package com.upchiapas.swipemarket.ui.views.admin

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AdminRepository
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.admin.ModerationReport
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
