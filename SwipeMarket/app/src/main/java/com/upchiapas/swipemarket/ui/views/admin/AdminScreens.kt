package com.upchiapas.swipemarket.ui.views.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.SubcomposeAsyncImage
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.util.Formatters
import com.upchiapas.swipemarket.ui.views.common.*
import com.upchiapas.swipemarket.ui.views.auth.splash.*
import com.upchiapas.swipemarket.ui.views.auth.welcome.*
import com.upchiapas.swipemarket.ui.views.auth.login.*
import com.upchiapas.swipemarket.ui.views.auth.register.*
import com.upchiapas.swipemarket.ui.views.auth.recover.*
import com.upchiapas.swipemarket.ui.views.swipe.*
import com.upchiapas.swipemarket.ui.views.feed.*
import com.upchiapas.swipemarket.ui.views.detail.*
import com.upchiapas.swipemarket.ui.views.chat.*
import com.upchiapas.swipemarket.ui.views.deal.*
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.seller.*

/** Vista 3.4: Panel de administrador (AdminDashboardViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    onReviewSeller: (String) -> Unit,
    onReviewProduct: (String) -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: AdminDashboardViewModel = appViewModel { AdminDashboardViewModel(it.adminRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    // Recarga silenciosamente al volver de revisar un vendedor o producto para mantener KPIs al día
    LifecycleResumeEffect(Unit) {
        viewModel.load(silent = true)
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Panel Administrador", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    actions = {
                        IconButton(onClick = { viewModel.load(silent = false) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar panel", tint = NavyPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            RoleBottomBar(role = UserRole.ADMIN, currentRoute = "admin_dashboard", onNavigate = onBottomNav)
        },
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { viewModel.load(silent = true) },
            modifier = Modifier.fillMaxSize().padding(padding),
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AdminKpiCard(
                    label = "Vendedores",
                    value = "${state.summary.pendingSellers}",
                    icon = Icons.Filled.Badge,
                    tint = AccentBlue,
                    badgeBg = Color(0xFFE3ECFA),
                    selected = state.selectedTab == 0,
                    onClick = { viewModel.selectTab(0) },
                    modifier = Modifier.weight(1f),
                )
                AdminKpiCard(
                    label = "Productos",
                    value = "${state.summary.pendingProducts}",
                    icon = Icons.Filled.Inventory2,
                    tint = AmberText,
                    badgeBg = AmberSoft,
                    selected = state.selectedTab == 1,
                    onClick = { viewModel.selectTab(1) },
                    modifier = Modifier.weight(1f),
                )
                AdminKpiCard(
                    label = "Reportes",
                    value = "${state.summary.openReports}",
                    icon = Icons.Filled.Flag,
                    tint = ErrorRed,
                    badgeBg = ErrorRedSoft,
                    selected = false,
                    onClick = { onBottomNav("admin_reports") },
                    modifier = Modifier.weight(1f),
                )
            }

            PrimaryTabRow(selectedTabIndex = state.selectedTab, containerColor = SurfaceWhite, contentColor = AccentBlue) {
                Tab(selected = state.selectedTab == 0, onClick = { viewModel.selectTab(0) }, text = { Text("Vendedores (${state.pendingSellers.size})") })
                Tab(selected = state.selectedTab == 1, onClick = { viewModel.selectTab(1) }, text = { Text("Productos (${state.pendingProducts.size})") })
            }

            when {
                state.isLoading -> LoadingSkeletonList(3)
                state.error != null -> ErrorStateView(state.error!!, onRetry = { viewModel.load(silent = false) })
                state.selectedTab == 0 -> {
                    if (state.pendingSellers.isEmpty()) {
                        EmptyStateView(Icons.Filled.CheckCircle, "Sin vendedores pendientes", "Todas las solicitudes de identidad han sido revisadas.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.pendingSellers, key = { it.userId }) { s ->
                                Surface(
                                    onClick = { onReviewSeller(s.userId) },
                                    color = SurfaceWhite,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                ) {
                                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(s.displayName, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                            Text("${s.fullName} · ${s.zoneName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                            Text("Doc: ${s.docType} · Tel: ${s.phone}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                        }
                                        StatusBadge(status = s.status)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.pendingProducts.isEmpty()) {
                        EmptyStateView(Icons.Filled.CheckCircle, "Sin productos pendientes", "Todas las publicaciones han sido revisadas.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.pendingProducts, key = { it.id }) { p ->
                                Surface(
                                    onClick = { onReviewProduct(p.id) },
                                    color = SurfaceWhite,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, BorderLight),
                                    modifier = Modifier.fillMaxWidth().animateItem(),
                                ) {
                                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                        ProductImage(
                                            url = p.images.firstOrNull(),
                                            categorySlug = p.categorySlug,
                                            contentDescription = p.title,
                                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(SkeletonGray),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                            Text("${p.sellerName} · ${Formatters.formatMxn(p.priceMxn)}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                        }
                                        StatusBadge(status = p.status)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun AdminKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    badgeBg: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        onClick = onClick,
        color = SurfaceWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) AccentBlue else BorderLight),
        shadowElevation = 1.dp,
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label pendientes: $value"
        },
    ) {
        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(32.dp).background(badgeBg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = NavyPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** Vista 3.5: Revisar vendedor (AdminSellerReviewViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSellerReviewScreen(
    sellerId: String,
    onBack: () -> Unit,
    viewModel: AdminSellerReviewViewModel = appViewModel(key = "adm_sel_$sellerId") {
        AdminSellerReviewViewModel(it.adminRepository, sellerId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                    }
                },
                title = { Text("Revisar vendedor", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.seller == null -> ErrorStateView(state.error ?: "No encontrado", onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> {
                val s = state.seller!!
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(s.displayName, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                            Text("Titular: ${s.fullName} (${s.email})", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("Teléfono privado: ${s.phone}", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                            Text("Zona: ${s.zoneName} · Documento: ${s.docType}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            if (s.bio.isNotBlank()) Text("Bio: ${s.bio}", style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
                        }
                    }

                    if (s.hasFront) {
                        Text("Identificación · Frente (acceso exclusivo admin)", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        SubcomposeAsyncImage(
                            model = state.frontDocUrl,
                            contentDescription = "Frente de identificación",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(180.dp).background(SkeletonGray, RoundedCornerShape(12.dp)),
                        )
                    }
                    if (s.hasBack) {
                        Text("Identificación · Reverso", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        SubcomposeAsyncImage(
                            model = state.backDocUrl,
                            contentDescription = "Reverso de identificación",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(180.dp).background(SkeletonGray, RoundedCornerShape(12.dp)),
                        )
                    }

                    if (state.error != null) Text(state.error!!, color = ErrorRed)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppButton(
                            text = "Rechazar",
                            onClick = { viewModel.setShowReject(true) },
                            variant = AppButtonVariant.Danger,
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = "Aprobar",
                            onClick = { viewModel.approve(onBack) },
                            isLoading = state.isSubmitting,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.showRejectDialog) {
                    RejectReasonDialog(
                        title = "Motivo de rechazo",
                        quickReasons = listOf("Foto ilegible", "Datos incompletos", "Documento no válido"),
                        reason = state.rejectReason,
                        errorMessage = state.error,
                        onReasonChange = viewModel::onRejectReasonChange,
                        isLoading = state.isSubmitting,
                        onDismiss = { viewModel.setShowReject(false) },
                        onConfirm = { viewModel.reject(onBack) },
                    )
                }
            }
        }
    }
}

/** Vista 3.6: Revisar producto (AdminProductReviewViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductReviewScreen(
    productId: String,
    onBack: () -> Unit,
    viewModel: AdminProductReviewViewModel = appViewModel(key = "adm_prod_$productId") {
        AdminProductReviewViewModel(it.adminRepository, productId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                    }
                },
                title = { Text("Revisar producto", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.product == null -> ErrorStateView(state.error ?: "No encontrado", onRetry = viewModel::load, modifier = Modifier.padding(padding))
            else -> {
                val p = state.product!!
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    ProductImage(
                        url = p.images.firstOrNull(),
                        categorySlug = p.categorySlug,
                        contentDescription = p.title,
                        modifier = Modifier.fillMaxWidth().height(220.dp).background(SkeletonGray, RoundedCornerShape(14.dp)),
                    )
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusBadge(status = p.categoryName)
                            Text(p.title, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                            Text(Formatters.formatMxn(p.priceMxn), style = MaterialTheme.typography.titleMedium, color = AccentBlue, fontWeight = FontWeight.Bold)
                            Text("Vendedor: ${p.sellerName}", style = MaterialTheme.typography.bodySmall, color = ValidGreenText, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(p.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }

                    if (state.error != null) Text(state.error!!, color = ErrorRed)

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AppButton(
                            text = "Rechazar",
                            onClick = { viewModel.setShowReject(true) },
                            variant = AppButtonVariant.Danger,
                            modifier = Modifier.weight(1f),
                        )
                        AppButton(
                            text = "Aprobar producto",
                            onClick = { viewModel.approve(onBack) },
                            isLoading = state.isSubmitting,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                if (state.showRejectDialog) {
                    RejectReasonDialog(
                        title = "Rechazar publicación",
                        quickReasons = listOf("Fotos poco claras", "Descripción incompleta", "Producto no permitido"),
                        reason = state.rejectReason,
                        errorMessage = state.error,
                        onReasonChange = viewModel::onRejectReasonChange,
                        isLoading = state.isSubmitting,
                        onDismiss = { viewModel.setShowReject(false) },
                        onConfirm = { viewModel.reject(onBack) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RejectReasonDialog(
    title: String,
    quickReasons: List<String>,
    reason: String,
    errorMessage: String? = null,
    onReasonChange: (String) -> Unit,
    isLoading: Boolean,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                quickReasons.forEach { qr ->
                    AssistChip(onClick = { onReasonChange(qr) }, label = { Text(qr) })
                }
                AppTextField(
                    value = reason,
                    onValueChange = onReasonChange,
                    label = "Indica el motivo exacto",
                    errorMessage = errorMessage,
                    singleLine = false,
                    minLines = 2,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !isLoading) {
                Text("Confirmar rechazo", color = ErrorRed)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}

/** Vistas 8.5 y 8.6: Bandeja y detalle de reportes (AdminReportsViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminReportsScreen(
    onBottomNav: (String) -> Unit,
    viewModel: AdminReportsViewModel = appViewModel { AdminReportsViewModel(it.adminRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Reportes", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    actions = {
                        IconButton(onClick = viewModel::load) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = NavyPrimary)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = { RoleBottomBar(role = UserRole.ADMIN, currentRoute = "admin_reports", onNavigate = onBottomNav) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().background(SurfaceWhite).padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(listOf("open" to "Abiertos", "resolved" to "Resueltos", "all" to "Todos")) { (st, lbl) ->
                    FilterChip(selected = state.statusFilter == st, onClick = { viewModel.setStatusFilter(st) }, label = { Text(lbl, maxLines = 1) })
                }
            }
            HorizontalDivider(color = BorderLight, thickness = 1.dp)

            if (state.banner != null) {
                AccessibleBanner(message = state.banner!!, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }

            when {
                state.isLoading -> LoadingSkeletonList(3)
                state.reports.isEmpty() -> EmptyStateView(Icons.Filled.Flag, "Sin reportes en esta bandeja", "No hay incidencias pendientes con este filtro.")
                else -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.reports, key = { it.id }) { rep ->
                            Surface(
                                onClick = { viewModel.selectReport(rep) },
                                color = SurfaceWhite,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth().animateItem(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(rep.reason, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, modifier = Modifier.weight(1f))
                                        StatusBadge(status = rep.status)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    val targetLabelEs = when (rep.targetType.lowercase()) {
                                        "product" -> "Producto"
                                        "seller" -> "Vendedor"
                                        "user" -> "Usuario"
                                        else -> rep.targetType
                                    }
                                    Text("Objetivo ($targetLabelEs): ${rep.targetLabel}", style = MaterialTheme.typography.bodySmall, color = AccentBlue)
                                    Text("Reportado por: ${rep.reporterName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (rep.details.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(rep.details, style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    state.selectedReport?.let { rep ->
        ModalBottomSheet(onDismissRequest = { viewModel.selectReport(null) }, containerColor = SurfaceWhite) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Detalle de reporte", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                Text("${rep.reason} · ${rep.targetLabel}", style = MaterialTheme.typography.titleSmall, color = AccentBlue)
                if (rep.details.isNotBlank()) Text(rep.details, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                AppTextField(value = state.resolutionNote, onValueChange = viewModel::onNoteChange, label = "Nota de resolución")
                AppButton(text = "Marcar como resuelto", onClick = { viewModel.resolve(rep.id, "resolved", false) }, isLoading = state.isSubmitting)
                AppButton(text = "Descartar reporte", onClick = { viewModel.resolve(rep.id, "dismissed", false) }, variant = AppButtonVariant.Secondary)
                AppButton(text = "Suspender cuenta y resolver", onClick = { viewModel.resolve(rep.id, "resolved", true) }, variant = AppButtonVariant.Danger)
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/** Vista 8.7: Gestión de cuentas (AdminUsersViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminUsersScreen(
    onBottomNav: (String) -> Unit,
    viewModel: AdminUsersViewModel = appViewModel { AdminUsersViewModel(it.adminRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Gestión de cuentas", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = { RoleBottomBar(role = UserRole.ADMIN, currentRoute = "admin_users", onNavigate = onBottomNav) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.background(SurfaceWhite).padding(top = 8.dp, bottom = 10.dp)) {
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    AppTextField(
                        value = state.query,
                        onValueChange = viewModel::onQueryChange,
                        placeholder = "Buscar por nombre o correo...",
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = TextSecondary) },
                        trailingIcon = if (state.query.isNotEmpty()) {
                            {
                                IconButton(onClick = { viewModel.onQueryChange(""); viewModel.load() }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda", tint = TextSecondary)
                                }
                            }
                        } else null,
                    )
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(listOf("all" to "Todos", "client" to "Clientes", "seller" to "Vendedores", "suspended" to "Suspendidos")) { (k, lbl) ->
                        FilterChip(
                            selected = state.filter == k,
                            onClick = { viewModel.setFilter(k) },
                            label = { Text(lbl, maxLines = 1) },
                        )
                    }
                }
            }
            HorizontalDivider(color = BorderLight, thickness = 1.dp)

            if (state.banner != null) {
                AccessibleBanner(message = state.banner!!, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            }

            when {
                state.isLoading -> LoadingSkeletonList(4)
                state.users.isEmpty() -> EmptyStateView(Icons.Filled.PeopleOutline, "Sin cuentas encontradas", "Prueba con otro filtro.")
                else -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.users, key = { it.id }) { u ->
                            Surface(
                                color = SurfaceWhite,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth().animateItem(),
                            ) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .background(
                                                if (u.role == UserRole.ADMIN) NavyPrimary
                                                else if (u.role == UserRole.SELLER) AccentBlue
                                                else Color(0xFFE3ECFA),
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            Formatters.initials(u.fullName),
                                            color = if (u.role == UserRole.CLIENT) AccentBlue else SurfaceWhite,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.fullName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(u.email, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(5.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            StatusBadge(status = if (u.isSuspended) "suspended" else "active")
                                            Text(u.role.displayLabel, style = MaterialTheme.typography.labelSmall, color = AccentBlue, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                    if (u.role != UserRole.ADMIN) {
                                        TextButton(
                                            onClick = { viewModel.toggleSuspend(u) },
                                            modifier = Modifier.heightIn(min = 48.dp),
                                        ) {
                                            Text(
                                                if (u.isSuspended) "Reactivar" else "Suspender",
                                                color = if (u.isSuspended) ValidGreenText else ErrorRed,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
