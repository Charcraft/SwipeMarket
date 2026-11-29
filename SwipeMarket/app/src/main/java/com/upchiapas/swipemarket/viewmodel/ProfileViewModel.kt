package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.*
import com.upchiapas.swipemarket.data.sync.SyncManager
import com.upchiapas.swipemarket.model.*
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

class ProfileViewModel(
    private val authRepository: AuthRepository,
    private val swipeRepository: SwipeRepository,
    private val dealRepository: DealRepository,
    private val sellerRepository: SellerRepository,
    private val catalogRepository: CatalogRepository,
    private val syncManager: SyncManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            syncManager.syncState.collect { st ->
                _uiState.update { it.copy(syncState = st) }
            }
        }
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val (zonesRes, profRes) = coroutineScope {
                val zDef = async { catalogRepository.getZones() }
                val pDef = async { authRepository.refreshProfile() }
                zDef.await() to pDef.await()
            }
            if (zonesRes is ApiResult.Success) {
                _uiState.update { it.copy(zones = zonesRes.data) }
            }
            val user = when (profRes) {
                is ApiResult.Success -> profRes.data
                is ApiResult.Error -> authRepository.getCachedUser()
            }
            if (user == null) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        error = (profRes as? ApiResult.Error)?.error?.message ?: "No pudimos cargar tu perfil",
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    user = user,
                    editName = user.fullName,
                    editBio = user.sellerBio,
                    editZoneId = user.zoneId,
                    isLoading = false,
                )
            }

            // Carga en paralelo de tratos, reseñas y favoritos/catálogo (3x más rápido)
            coroutineScope {
                val dealsDef = async { dealRepository.getDeals() }
                val revDef = async { dealRepository.getUserReviews(user.id) }
                val extraDef = async {
                    if (user.role == UserRole.SELLER) sellerRepository.getMyProducts()
                    else swipeRepository.getFavorites()
                }
                val dealsRes = dealsDef.await()
                val revRes = revDef.await()
                val extraRes = extraDef.await()

                _uiState.update { cur ->
                    cur.copy(
                        deals = (dealsRes as? ApiResult.Success)?.data ?: cur.deals,
                        reviews = (revRes as? ApiResult.Success)?.data ?: cur.reviews,
                        sellerProducts = if (user.role == UserRole.SELLER) (extraRes as? ApiResult.Success)?.data ?: cur.sellerProducts else cur.sellerProducts,
                        favorites = if (user.role != UserRole.SELLER) (extraRes as? ApiResult.Success)?.data ?: cur.favorites else cur.favorites,
                    )
                }
            }
        }
    }

    fun selectTab(tab: Int) = _uiState.update { it.copy(selectedTab = tab) }
    fun setShowEdit(show: Boolean) = _uiState.update { it.copy(showEditDialog = show, error = null) }
    fun onEditNameChange(v: String) = _uiState.update { it.copy(editName = v) }
    fun onEditBioChange(v: String) = _uiState.update { it.copy(editBio = v.take(150)) }
    fun onEditZoneSelect(zoneId: Int) = _uiState.update { it.copy(editZoneId = zoneId) }
    fun dismissBanner() = _uiState.update { it.copy(banner = null) }

    fun saveProfileEdit() {
        val s = _uiState.value
        if (s.editName.trim().length < 2) {
            _uiState.update { it.copy(error = "Ingresa un nombre válido") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSavingEdit = true, error = null) }
            when (val res = authRepository.updateProfile(s.editName.trim(), s.editZoneId, s.editBio.trim())) {
                is ApiResult.Success -> _uiState.update {
                    it.copy(user = res.data, isSavingEdit = false, showEditDialog = false, banner = "Perfil actualizado")
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(isSavingEdit = false, error = res.error.message)
                }
            }
        }
    }

    fun forceSyncNow() {
        viewModelScope.launch {
            val count = syncManager.syncPendingNow()
            _uiState.update {
                it.copy(banner = if (count > 0) "Se sincronizaron $count registro(s) con la nube" else "Todo está al día con la nube")
            }
            load()
        }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            onDone()
        }
    }
}
