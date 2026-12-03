package com.upchiapas.swipemarket.ui.views.feed

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.common.appViewModel
import com.upchiapas.swipemarket.ui.views.common.rememberAppContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    role: UserRole,
    onProductClick: (String) -> Unit,
    onFavoritesClick: () -> Unit,
    onPublishClick: () -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: MarketplaceViewModel = appViewModel {
        MarketplaceViewModel(it.productRepository, it.catalogRepository, it.swipeRepository, it.authRepository)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = { AppLogo(style = MaterialTheme.typography.titleLarge) },
                    actions = {
                        IconButton(onClick = onFavoritesClick) {
                            Icon(Icons.Filled.FavoriteBorder, contentDescription = "Ver mis favoritos", tint = NavyPrimary)
                        }
                        IconButton(onClick = { viewModel.setShowFilters(true) }) {
                            BadgedBox(
                                badge = {
                                    if (state.activeFilterCount > 0) {
                                        Badge(containerColor = AccentBlue, contentColor = SurfaceWhite) {
                                            Text("${state.activeFilterCount}")
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    Icons.Filled.Tune,
                                    contentDescription = if (state.activeFilterCount > 0) "Filtros (${state.activeFilterCount} activos)" else "Abrir filtros",
                                    tint = AccentBlue,
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
            }
        },
        floatingActionButton = {
            if (role == UserRole.SELLER) {
                ExtendedFloatingActionButton(
                    onClick = onPublishClick,
                    containerColor = NavyPrimary,
                    contentColor = SurfaceWhite,
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Publicar") },
                )
            }
        },
        bottomBar = {
            RoleBottomBar(role = role, currentRoute = "marketplace", onNavigate = onBottomNav)
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })

            // Buscador
            Box(modifier = Modifier.background(SurfaceWhite).padding(horizontal = 16.dp, vertical = 10.dp)) {
                AppTextField(
                    value = state.filter.query,
                    onValueChange = viewModel::onQueryChange,
                    placeholder = "Buscar ropa, trastes, comida...",
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                    trailingIcon = {
                        if (state.filter.query.isNotEmpty()) {
                            IconButton(onClick = { viewModel.onQueryChange(""); viewModel.submitSearch("") }) {
                                Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda", tint = TextSecondary)
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.submitSearch() }),
                )
            }

            // Chips de categoría fija (Ropa, Trastes, Comida casera)
            LazyRow(
                modifier = Modifier.fillMaxWidth().background(SurfaceWhite).padding(bottom = 10.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    val isAll = state.filter.categorySlug == null
                    FilterChip(
                        selected = isAll,
                        onClick = { viewModel.selectCategory(null) },
                        label = { Text("Todos", maxLines = 1) },
                        modifier = Modifier.semantics { stateDescription = if (isAll) "Seleccionado" else "No seleccionado" },
                    )
                }
                items(state.categories, key = { it.id }) { cat ->
                    val isSelected = state.filter.categorySlug == cat.slug
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.selectCategory(cat.slug) },
                        label = { Text(cat.name, maxLines = 1) },
                        leadingIcon = { Icon(categoryIcon(cat.slug), contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.semantics { stateDescription = if (isSelected) "Seleccionado" else "No seleccionado" },
                    )
                }
            }

            // Búsquedas recientes cuando existen y la caja está vacía
            if (state.searchHistory.isNotEmpty() && state.filter.query.isBlank()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth().background(SurfaceWhite).padding(bottom = 8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    item {
                        Text("Recientes:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    items(state.searchHistory.take(5)) { term ->
                        AssistChip(
                            onClick = { viewModel.submitSearch(term) },
                            label = { Text(term, style = MaterialTheme.typography.labelSmall) },
                            leadingIcon = { Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(14.dp)) },
                        )
                    }
                    item {
                        TextButton(
                            onClick = viewModel::clearSearchHistory,
                            contentPadding = PaddingValues(horizontal = 6.dp),
                        ) {
                            Text("Borrar", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }

            // Resumen de filtros activos con botón rápido para limpiar
            if (state.activeFilterCount > 0) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceWhite)
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${state.activeFilterCount} filtro(s) activo(s) · ${state.products.size} resultado(s)",
                        style = MaterialTheme.typography.bodySmall,
                        color = AccentBlue,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = viewModel::clearFilters,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Limpiar todo", color = ErrorRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            HorizontalDivider(color = BorderLight, thickness = 1.dp)

            if (state.fromCache && syncState.isOnline) {
                Surface(color = AmberSoft, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Mostrando productos guardados en caché local.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AmberText,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            }

            when {
                state.isLoading -> LoadingProductGridSkeleton()
                state.error != null && state.products.isEmpty() -> ErrorStateView(
                    message = state.error!!,
                    onRetry = viewModel::loadInitial,
                )
                state.products.isEmpty() -> EmptyStateView(
                    icon = Icons.Filled.SearchOff,
                    title = "No encontramos productos",
                    subtitle = "Prueba con otra búsqueda o limpia los filtros activos.",
                    actionLabel = "Limpiar filtros",
                    onAction = viewModel::clearFilters,
                )
                else -> {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 156.dp),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(state.products, key = { it.id }) { product ->
                                ProductCard(
                                    product = product,
                                    onClick = { onProductClick(product.id) },
                                    onFavoriteClick = { viewModel.toggleFavorite(product) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                            if (state.hasMore) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    AppButton(
                                        text = "Cargar más productos",
                                        onClick = viewModel::loadMore,
                                        variant = AppButtonVariant.Secondary,
                                        isLoading = state.isLoadingMore,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.showFiltersSheet) {
        FiltersBottomSheet(
            current = state.filter,
            onDismiss = { viewModel.setShowFilters(false) },
            onApply = viewModel::applyFilter,
            onClear = viewModel::clearFilters,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltersBottomSheet(
    current: ProductFilter,
    onDismiss: () -> Unit,
    onApply: (ProductFilter) -> Unit,
    onClear: () -> Unit,
) {
    var sort by remember { mutableStateOf(current.sort) }
    var maxKm by remember { mutableStateOf(current.maxKm) }
    var minPrice by remember { mutableStateOf(current.minPrice?.toInt()?.toString().orEmpty()) }
    var maxPrice by remember { mutableStateOf(current.maxPrice?.toInt()?.toString().orEmpty()) }
    var verifiedOnly by remember { mutableStateOf(current.verifiedOnly) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceWhite) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            Text(
                "Filtros del mercado",
                style = MaterialTheme.typography.titleLarge,
                color = NavyPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Spacer(Modifier.height(14.dp))

            Text("Ordenar por", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductSort.entries) { s ->
                    FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(s.label, maxLines = 1) })
                }
            }

            Spacer(Modifier.height(14.dp))
            Text("Cercanía aproximada (por zona)", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(null to "Cualquiera", 10.0 to "≤ 10 km", 25.0 to "≤ 25 km").forEach { (km, lbl) ->
                    FilterChip(selected = maxKm == km, onClick = { maxKm = km }, label = { Text(lbl, maxLines = 1) })
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppTextField(
                    value = minPrice,
                    onValueChange = { minPrice = it.filter(Char::isDigit) },
                    label = "Mínimo MXN",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
                AppTextField(
                    value = maxPrice,
                    onValueChange = { maxPrice = it.filter(Char::isDigit) },
                    label = "Máximo MXN",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))
            Surface(
                color = BackgroundLight,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .toggleable(
                        value = verifiedOnly,
                        role = Role.Switch,
                        onValueChange = { verifiedOnly = it },
                    ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Solo vendedores validados",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NavyPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = verifiedOnly, onCheckedChange = null)
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AppButton(text = "Limpiar", onClick = onClear, variant = AppButtonVariant.Secondary, modifier = Modifier.weight(1f))
                AppButton(
                    text = "Ver resultados",
                    onClick = {
                        onApply(
                            current.copy(
                                sort = sort,
                                maxKm = maxKm,
                                minPrice = minPrice.toDoubleOrNull(),
                                maxPrice = maxPrice.toDoubleOrNull(),
                                verifiedOnly = verifiedOnly,
                            )
                        )
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
