package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.upchiapas.swipemarket.data.repository.AuthRepository
import com.upchiapas.swipemarket.data.repository.CatalogRepository
import com.upchiapas.swipemarket.data.repository.ProductRepository
import com.upchiapas.swipemarket.data.repository.SwipeRepository
import com.upchiapas.swipemarket.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class MarketplaceUiState(
    val products: List<Product> = emptyList(),
    val categories: List<Category> = emptyList(),
    val filter: ProductFilter = ProductFilter(),
    val searchHistory: List<String> = emptyList(),
    val currentUser: UserProfile? = null,
    val page: Int = 1,
    val hasMore: Boolean = false,
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val fromCache: Boolean = false,
    val error: String? = null,
    val showFiltersSheet: Boolean = false,
) {
    val activeFilterCount: Int
        get() = listOf(
            filter.sort != ProductSort.RECOMMENDED,
            filter.maxKm != null,
            filter.minPrice != null,
            filter.maxPrice != null,
            filter.verifiedOnly,
        ).count { it }
}

class MarketplaceViewModel(
    private val productRepository: ProductRepository,
    private val catalogRepository: CatalogRepository,
    private val swipeRepository: SwipeRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MarketplaceUiState())
    val uiState: StateFlow<MarketplaceUiState> = _uiState.asStateFlow()
    private var searchDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            authRepository.observeCurrentUser().collect { user ->
                _uiState.update { it.copy(currentUser = user) }
            }
        }
        viewModelScope.launch {
            catalogRepository.observeSearchHistory().collect { hist ->
                _uiState.update { it.copy(searchHistory = hist) }
            }
        }
        loadInitial()
    }

    fun loadInitial() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            val cats = catalogRepository.getCategories()
            if (cats is ApiResult.Success) {
                _uiState.update { it.copy(categories = cats.data) }
            }
            fetchPage(page = 1, reset = true)
        }
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, error = null) }
            val cats = catalogRepository.getCategories()
            if (cats is ApiResult.Success) {
                _uiState.update { it.copy(categories = cats.data) }
            }
            fetchPage(page = 1, reset = true, silent = true)
            _uiState.update { it.copy(isRefreshing = false) }
        }
    }

    fun onQueryChange(q: String) {
        _uiState.update { it.copy(filter = it.filter.copy(query = q)) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(350)
            fetchPage(page = 1, reset = true)
        }
    }

    fun submitSearch(explicitQuery: String? = null) {
        searchDebounceJob?.cancel()
        if (explicitQuery != null) {
            _uiState.update { it.copy(filter = it.filter.copy(query = explicitQuery)) }
        }
        val q = _uiState.value.filter.query
        viewModelScope.launch {
            if (q.isNotBlank()) catalogRepository.saveSearchQuery(q)
            fetchPage(page = 1, reset = true)
        }
    }

    fun selectCategory(slug: String?) {
        _uiState.update { it.copy(filter = it.filter.copy(categorySlug = slug)) }
        viewModelScope.launch { fetchPage(page = 1, reset = true) }
    }

    fun applyFilter(newFilter: ProductFilter) {
        _uiState.update { it.copy(filter = newFilter, showFiltersSheet = false) }
        viewModelScope.launch { fetchPage(page = 1, reset = true) }
    }

    fun clearFilters() {
        searchDebounceJob?.cancel()
        _uiState.update { it.copy(filter = ProductFilter(), showFiltersSheet = false) }
        viewModelScope.launch { fetchPage(page = 1, reset = true) }
    }

    fun setShowFilters(show: Boolean) {
        _uiState.update { it.copy(showFiltersSheet = show) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch { catalogRepository.clearSearchHistory() }
    }

    fun loadMore() {
        val s = _uiState.value
        if (s.isLoading || s.isLoadingMore || !s.hasMore) return
        viewModelScope.launch { fetchPage(page = s.page + 1, reset = false) }
    }

    fun toggleFavorite(product: Product) {
        viewModelScope.launch {
            val nextFav = !product.isFavorite
            _uiState.update { s ->
                s.copy(products = s.products.map { if (it.id == product.id) it.copy(isFavorite = nextFav) else it })
            }
            swipeRepository.toggleFavorite(product)
        }
    }

    private suspend fun fetchPage(page: Int, reset: Boolean, silent: Boolean = false) {
        if (reset && !silent) _uiState.update { it.copy(isLoading = true, error = null) }
        else if (!reset) _uiState.update { it.copy(isLoadingMore = true) }

        when (val res = productRepository.getFeed(_uiState.value.filter, page = page, limit = 20)) {
            is ApiResult.Success -> {
                _uiState.update { s ->
                    val merged = if (reset) res.data.items
                    else (s.products + res.data.items).distinctBy { it.id }
                    s.copy(
                        products = merged,
                        page = res.data.page,
                        hasMore = res.data.hasMore,
                        isLoading = false,
                        isLoadingMore = false,
                        fromCache = res.fromCache,
                        error = null,
                    )
                }
            }
            is ApiResult.Error -> {
                _uiState.update {
                    it.copy(isLoading = false, isLoadingMore = false, error = res.error.message)
                }
            }
        }
    }
}
