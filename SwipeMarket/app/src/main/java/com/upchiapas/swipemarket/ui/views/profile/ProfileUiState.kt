package com.upchiapas.swipemarket.ui.views.profile

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.*
import com.upchiapas.swipemarket.data.sync.SyncManager
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ProfileUiState(
    val user: UserProfile? = null,
    val zones: List<Zone> = emptyList(),
    val favorites: List<Product> = emptyList(),
    val deals: List<Deal> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val sellerProducts: List<Product> = emptyList(),
    val selectedTab: Int = 0,
    val syncState: SyncStateSummary = SyncStateSummary(),
    val isLoading: Boolean = true,
    val showEditDialog: Boolean = false,
    val editName: String = "",
    val editBio: String = "",
    val editZoneId: Int? = null,
    val isSavingEdit: Boolean = false,
    val banner: String? = null,
    val error: String? = null,
)
