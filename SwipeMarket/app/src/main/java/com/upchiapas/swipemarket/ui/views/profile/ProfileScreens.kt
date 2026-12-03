package com.upchiapas.swipemarket.ui.views.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.upchiapas.swipemarket.ui.views.seller.*
import com.upchiapas.swipemarket.ui.views.admin.*

/** Vistas 8.1 y 8.2: Perfil propio (Cliente, Vendedor y Ajustes Admin) con parallax en encabezado. */
@Composable
fun ProfileScreen(
    role: UserRole,
    onProductClick: (String) -> Unit,
    onDealClick: (String) -> Unit,
    onValidationClick: () -> Unit,
    onAutoReplyClick: () -> Unit,
    onLogout: () -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: ProfileViewModel = appViewModel {
        ProfileViewModel(it.authRepository, it.swipeRepository, it.dealRepository, it.sellerRepository, it.catalogRepository, it.syncManager)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val scroll = rememberScrollState()

    // Mantiene favoritos, tratos y catálogo actualizados al volver a Perfil
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }

    Scaffold(
        containerColor = BackgroundLight,
        bottomBar = { RoleBottomBar(role = role, currentRoute = "profile", onNavigate = onBottomNav) },
    ) { padding ->
        when {
            state.isLoading && state.user == null -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.error != null && state.user == null -> ErrorStateView(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.user != null -> {
                val u = state.user!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(scroll),
                ) {
                    // Encabezado editorial con parallax azul marino sólido y curva inferior suave
                    Surface(
                        color = NavyPrimary,
                        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { translationY = scroll.value * 0.22f },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(76.dp),
                                shape = CircleShape,
                                color = AccentBlue,
                                border = BorderStroke(3.dp, SurfaceWhite.copy(alpha = 0.28f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(Formatters.initials(u.fullName), color = SurfaceWhite, style = MaterialTheme.typography.headlineSmall)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Text(
                                u.sellerDisplayName ?: u.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = SurfaceWhite,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(2.dp))
                            Text("${u.zoneName.ifBlank { "Chiapas" }} · ${u.role.displayLabel}", style = MaterialTheme.typography.bodySmall, color = SurfaceWhite.copy(alpha = 0.82f))
                            if (u.role == UserRole.SELLER && u.sellerStatus == "approved") {
                                Spacer(Modifier.height(8.dp))
                                StatusBadge(status = "Vendedor validado")
                            }
                        }
                    }

                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Estadísticas con borde fino y estrella dorada real
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                if (u.role == UserRole.SELLER) {
                                    StatCol("${u.activeProductsCount}", "Productos")
                                    StatCol("${u.confirmedDealsCount}", "Tratos")
                                    StatCol(if (u.reviewsCount > 0) "${u.ratingAvg}" else "Nuevo", "Reputación", showStar = u.reviewsCount > 0)
                                } else {
                                    StatCol("${state.favorites.size}", "Favoritos")
                                    StatCol("${u.confirmedDealsCount}", "Tratos")
                                    StatCol(if (u.reviewsCount > 0) "${u.ratingAvg}" else "5.0", "Calificación", showStar = true)
                                }
                            }
                        }

                        // Estado de base local + sincronización en la nube
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(if (state.syncState.isOnline) ValidGreenSoft else AmberSoft, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (state.syncState.isOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                        contentDescription = null,
                                        tint = if (state.syncState.isOnline) ValidGreenText else AmberText,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (state.syncState.isOnline) "Conectado · Base local + nube"
                                        else "Modo sin conexión · Room local",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = NavyPrimary,
                                    )
                                    Text(
                                        "Pendientes por subir: ${state.syncState.pendingCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                                TextButton(
                                    onClick = viewModel::forceSyncNow,
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Sincronizar", color = AccentBlue)
                                }
                            }
                        }

                        if (state.banner != null) {
                            AccessibleBanner(message = state.banner!!, onDismiss = viewModel::dismissBanner)
                        }

                        // Acciones rápidas según rol
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppButton(
                                text = "Editar perfil",
                                onClick = { viewModel.setShowEdit(true) },
                                variant = AppButtonVariant.Secondary,
                                modifier = Modifier.weight(1f),
                            )
                            if (u.role == UserRole.SELLER) {
                                AppButton(
                                    text = if (u.sellerStatus == "approved") "Auto-respuesta" else "Validar cuenta",
                                    onClick = if (u.sellerStatus == "approved") onAutoReplyClick else onValidationClick,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Pestañas según rol (8.1 / 8.2)
                        if (u.role != UserRole.ADMIN) {
                            val tabs = if (u.role == UserRole.SELLER) listOf("Catálogo", "Reseñas") else listOf("Favoritos", "Historial", "Reseñas")
                            PrimaryTabRow(selectedTabIndex = state.selectedTab.coerceIn(0, tabs.lastIndex), containerColor = SurfaceWhite) {
                                tabs.forEachIndexed { i, title ->
                                    Tab(selected = state.selectedTab == i, onClick = { viewModel.selectTab(i) }, text = { Text(title) })
                                }
                            }

                            when {
                                u.role == UserRole.SELLER && state.selectedTab == 0 -> {
                                    if (state.sellerProducts.isEmpty()) {
                                        Text("Aún no tienes productos registrados.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    } else {
                                        state.sellerProducts.forEach { p ->
                                            Surface(
                                                onClick = { onProductClick(p.id) },
                                                color = SurfaceWhite,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, BorderLight),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    ProductImage(
                                                        url = p.images.firstOrNull(),
                                                        categorySlug = p.categorySlug,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(SkeletonGray),
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(p.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text(Formatters.formatMxn(p.priceMxn), style = MaterialTheme.typography.bodySmall, color = AccentBlue, fontWeight = FontWeight.SemiBold)
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    StatusBadge(status = p.status)
                                                }
                                            }
                                        }
                                    }
                                }
                                u.role == UserRole.CLIENT && state.selectedTab == 0 -> {
                                    if (state.favorites.isEmpty()) {
                                        Text("Aún no tienes favoritos guardados.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    } else {
                                        state.favorites.forEach { p ->
                                            Surface(
                                                onClick = { onProductClick(p.id) },
                                                color = SurfaceWhite,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, BorderLight),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    ProductImage(
                                                        url = p.images.firstOrNull(),
                                                        categorySlug = p.categorySlug,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(SkeletonGray),
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(p.title, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${Formatters.formatMxn(p.priceMxn)} · ${p.sellerName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    Icon(Icons.Filled.Favorite, contentDescription = "Favorito", tint = AccentBlue, modifier = Modifier.size(20.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                                u.role == UserRole.CLIENT && state.selectedTab == 1 -> {
                                    if (state.deals.isEmpty()) {
                                        Text("Sin historial de tratos todavía.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    } else {
                                        state.deals.forEach { d ->
                                            Surface(
                                                onClick = { onDealClick(d.id) },
                                                color = SurfaceWhite,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, BorderLight),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(d.productTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                        Text("${d.sellerName} · ${Formatters.formatMxn(d.productPrice)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    StatusBadge(status = d.status)
                                                }
                                            }
                                        }
                                    }
                                }
                                else -> {
                                    if (state.reviews.isEmpty()) {
                                        Text("Aún no has recibido calificaciones.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    } else {
                                        state.reviews.forEach { r ->
                                            Surface(
                                                color = SurfaceWhite,
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(1.dp, BorderLight),
                                                modifier = Modifier.fillMaxWidth(),
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(r.authorName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, modifier = Modifier.weight(1f))
                                                        StarRatingRow(rating = r.userRating, starSizeDp = 16)
                                                    }
                                                    if (r.comment.isNotBlank()) {
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(r.comment, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        AppButton(
                            text = "Cerrar sesión",
                            onClick = { viewModel.logout(onLogout) },
                            variant = AppButtonVariant.Danger,
                        )
                    }
                }

                if (state.showEditDialog) {
                    AlertDialog(
                        onDismissRequest = { viewModel.setShowEdit(false) },
                        title = { Text("Editar perfil") },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppTextField(value = state.editName, onValueChange = viewModel::onEditNameChange, label = "Nombre")
                                if (state.zones.isNotEmpty()) {
                                    Text("Tu zona (sin GPS)", style = MaterialTheme.typography.labelMedium, color = NavyPrimary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(state.zones, key = { it.id }) { z ->
                                            FilterChip(
                                                selected = state.editZoneId == z.id,
                                                onClick = { viewModel.onEditZoneSelect(z.id) },
                                                label = { Text(z.name, maxLines = 1) },
                                            )
                                        }
                                    }
                                }
                                if (u.role == UserRole.SELLER) {
                                    AppTextField(value = state.editBio, onValueChange = viewModel::onEditBioChange, label = "Descripción corta", singleLine = false, minLines = 2)
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = viewModel::saveProfileEdit, enabled = !state.isSavingEdit) {
                                Text("Guardar", color = AccentBlue)
                            }
                        },
                        dismissButton = {
                            TextButton(onClick = { viewModel.setShowEdit(false) }) { Text("Cancelar") }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatCol(value: String, label: String, showStar: Boolean = false) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label: $value${if (showStar) " estrellas" else ""}"
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = NavyPrimary, fontWeight = FontWeight.Bold)
            if (showStar) {
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Filled.Star, contentDescription = null, tint = HighlightAmber, modifier = Modifier.size(18.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
    }
}

/** Vista 8.3: Perfil público del vendedor (PublicSellerProfileViewModel, jamás muestra teléfono). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicSellerProfileScreen(
    sellerId: String,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    viewModel: PublicSellerProfileViewModel = appViewModel(key = "pub_seller_$sellerId") {
        PublicSellerProfileViewModel(it.sellerRepository, sellerId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var showReport by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                    }
                },
                title = { Text("Perfil del vendedor", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) },
                actions = {
                    IconButton(onClick = { showReport = true }) {
                        Icon(Icons.Filled.Flag, contentDescription = "Reportar vendedor", tint = ErrorRed)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.error != null -> ErrorStateView(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.profile != null -> {
                val p = state.profile!!
                Column(
                    modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(54.dp).background(NavyPrimary, CircleShape), contentAlignment = Alignment.Center) {
                                    Text(Formatters.initials(p.displayName), color = SurfaceWhite, style = MaterialTheme.typography.titleMedium)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(p.displayName, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                                    Text(p.zoneName, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    if (p.isVerified) {
                                        Spacer(Modifier.height(4.dp))
                                        StatusBadge(status = "Vendedor validado")
                                    }
                                }
                            }
                            if (p.bio.isNotBlank()) {
                                Spacer(Modifier.height(10.dp))
                                Text(p.bio, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
                                StatCol("${p.ratingAvg} ★", "${p.reviewsCount} reseñas")
                                StatCol("${p.confirmedDeals}", "Tratos cerrados")
                                StatCol("${p.products.size}", "Productos")
                            }
                        }
                    }

                    PrimaryTabRow(selectedTabIndex = state.selectedTab, containerColor = SurfaceWhite) {
                        Tab(selected = state.selectedTab == 0, onClick = { viewModel.selectTab(0) }, text = { Text("Productos (${p.products.size})") })
                        Tab(selected = state.selectedTab == 1, onClick = { viewModel.selectTab(1) }, text = { Text("Calificaciones (${p.reviews.size})") })
                    }

                    if (state.selectedTab == 0) {
                        p.products.forEach { prod ->
                            ProductCard(product = prod, onClick = { onProductClick(prod.id) })
                        }
                    } else {
                        if (p.reviews.isEmpty()) {
                            Text("Este vendedor aún no tiene reseñas.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        } else {
                            p.reviews.forEach { r ->
                                Surface(color = SurfaceWhite, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(r.authorName, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, modifier = Modifier.weight(1f))
                                            StarRatingRow(rating = r.userRating, starSizeDp = 16)
                                        }
                                        if (r.comment.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(r.comment, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (showReport) {
                    ReportModalSheet(
                        targetType = "user",
                        targetId = p.id,
                        targetLabel = p.displayName,
                        onDismiss = { showReport = false },
                    )
                }
            }
        }
    }
}

/** Vista 8.4: Hoja modal de reporte (ReportViewModel dedicado, offline-first). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportModalSheet(
    targetType: String,
    targetId: String,
    targetLabel: String,
    onDismiss: () -> Unit,
    viewModel: ReportViewModel = appViewModel(key = "rep_${targetType}_$targetId") {
        ReportViewModel(it.reportRepository, targetType, targetId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = SurfaceWhite) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)) {
            if (state.submitted) {
                Text("Gracias, revisaremos tu reporte", style = MaterialTheme.typography.titleLarge, color = ValidGreen)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (state.pendingSync) "Se guardó localmente y se enviará al equipo en cuanto vuelva internet."
                    else "Tu reporte es confidencial y nos ayuda a mantener segura la comunidad.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(18.dp))
                AppButton(text = "Entendido", onClick = onDismiss)
            } else {
                Text(
                    "Reportar: $targetLabel",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(10.dp))
                state.reasons.forEach { reason ->
                    val isSel = state.selectedReason == reason
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .selectable(
                                selected = isSel,
                                role = Role.RadioButton,
                                onClick = { viewModel.selectReason(reason) },
                            )
                            .padding(horizontal = 4.dp),
                    ) {
                        RadioButton(selected = isSel, onClick = null)
                        Spacer(Modifier.width(8.dp))
                        Text(reason, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                AppTextField(
                    value = state.details,
                    onValueChange = viewModel::onDetailsChange,
                    label = "Detalle opcional",
                    placeholder = "Cuéntanos brevemente qué ocurrió...",
                    singleLine = false,
                    minLines = 2,
                )
                if (state.error != null) {
                    Spacer(Modifier.height(6.dp))
                    Text(state.error!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(16.dp))
                AppButton(text = "Enviar reporte", onClick = viewModel::submit, isLoading = state.isSubmitting)
            }
            Spacer(Modifier.height(22.dp))
        }
    }
}
