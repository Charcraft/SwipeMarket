package com.upchiapas.swipemarket.ui.views.deal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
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
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.seller.*
import com.upchiapas.swipemarket.ui.views.admin.*

/** Vista 7.4: Mis tratos con pestañas En proceso / Confirmados (DealsViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealsScreen(
    role: UserRole,
    onOpenDeal: (String) -> Unit,
    onReviewDeal: (String) -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: DealsViewModel = appViewModel { DealsViewModel(it.dealRepository) },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            TopAppBar(
                title = { Text("Mis tratos", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                actions = {
                    IconButton(onClick = viewModel::load) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Actualizar", tint = NavyPrimary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
        bottomBar = {
            RoleBottomBar(role = role, currentRoute = "deals", onNavigate = onBottomNav)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })
            PrimaryTabRow(selectedTabIndex = state.selectedTab, containerColor = SurfaceWhite, contentColor = AccentBlue) {
                Tab(selected = state.selectedTab == 0, onClick = { viewModel.selectTab(0) }, text = { Text("En proceso (${state.inProgress.size})") })
                Tab(selected = state.selectedTab == 1, onClick = { viewModel.selectTab(1) }, text = { Text("Confirmados (${state.confirmed.size})") })
            }

            when {
                state.isLoading -> LoadingSkeletonList(3)
                state.error != null && state.deals.isEmpty() -> ErrorStateView(state.error!!, onRetry = viewModel::load)
                state.visibleDeals.isEmpty() -> EmptyStateView(
                    icon = Icons.Filled.Handshake,
                    title = if (state.selectedTab == 0) "Sin tratos en proceso" else "Aún no tienes tratos confirmados",
                    subtitle = "Inicia un trato desde una conversación en el chat. Al confirmar ambas partes podrán calificarse.",
                )
                else -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.visibleDeals, key = { it.id }) { deal ->
                            Surface(
                                onClick = { onOpenDeal(deal.id) },
                                shape = RoundedCornerShape(14.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth().animateItem(),
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        ProductImage(
                                            url = deal.productImage,
                                            categorySlug = "trastes",
                                            contentDescription = null,
                                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(SkeletonGray),
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(deal.productTitle, style = MaterialTheme.typography.titleSmall, color = NavyPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            Text(Formatters.formatMxn(deal.productPrice), style = MaterialTheme.typography.labelLarge, color = AccentBlue, fontWeight = FontWeight.Bold)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadge(status = deal.status)
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Comprador: ${deal.buyerName} · Vendedor: ${deal.sellerName}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                    if (deal.status == "confirmed" && !deal.myReviewSubmitted) {
                                        Spacer(Modifier.height(12.dp))
                                        AppButton(
                                            text = "Calificar experiencia",
                                            onClick = { onReviewDeal(deal.id) },
                                            variant = AppButtonVariant.Secondary,
                                            leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null, tint = HighlightAmber, modifier = Modifier.size(18.dp)) },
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

/** Vista 7.2: Detalle del trato con seguimiento de doble confirmación (DealDetailViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealDetailScreen(
    dealId: String,
    onBack: () -> Unit,
    onReviewClick: (String) -> Unit,
    viewModel: DealDetailViewModel = appViewModel(key = "deal_$dealId") {
        DealDetailViewModel(it.dealRepository, it.authRepository, dealId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = NavyPrimary)
                        }
                    },
                    title = { Text("Detalle del trato", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.error != null && state.deal == null -> ErrorStateView(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.deal != null -> {
                val d = state.deal!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                ) {
                    if (d.status == "confirmed") {
                        Surface(color = ValidGreenSoft, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = ValidGreen, modifier = Modifier.size(28.dp))
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Trato confirmado por ambas partes", style = MaterialTheme.typography.titleMedium, color = ValidGreenText)
                                    Text("Entrega y pago realizados fuera de la app.", style = MaterialTheme.typography.bodySmall, color = NavyPrimary)
                                }
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                    }

                    if (state.statusBanner != null) {
                        Surface(color = AmberSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Text(state.statusBanner!!, color = NavyPrimary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(12.dp))
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(d.productTitle, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                                    Text(Formatters.formatMxn(d.productPrice), style = MaterialTheme.typography.titleMedium, color = AccentBlue, fontWeight = FontWeight.Bold)
                                }
                                StatusBadge(status = d.status)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text("Punto de encuentro: ${d.meetingNote.ifBlank { "Acordado en chat" }}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }

                    Spacer(Modifier.height(16.dp))
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Confirmación mutua (2 pasos)", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                            ConfirmationStepRow("Confirmación del vendedor (${d.sellerName})", d.sellerConfirmed)
                            ConfirmationStepRow("Confirmación del comprador (${d.buyerName})", d.buyerConfirmed)
                        }
                    }

                    if (state.error != null) {
                        Spacer(Modifier.height(12.dp))
                        Text(state.error!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                    }

                    Spacer(Modifier.height(22.dp))
                    when {
                        d.status == "confirmed" && !d.myReviewSubmitted -> {
                            AppButton(text = "Calificar experiencia", onClick = { onReviewClick(d.id) })
                        }
                        d.status == "confirmed" && d.myReviewSubmitted -> {
                            Surface(color = ValidGreenSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text("Ya enviaste tu calificación para este trato.", color = ValidGreenText, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(14.dp))
                            }
                        }
                        d.status == "in_progress" && !state.iAlreadyConfirmed -> {
                            AppButton(text = "Confirmar trato", onClick = viewModel::confirmDeal, isLoading = state.isSubmitting)
                            Spacer(Modifier.height(10.dp))
                            AppButton(
                                text = "Cancelar trato",
                                onClick = { viewModel.cancelDeal(onBack) },
                                variant = AppButtonVariant.Secondary,
                            )
                        }
                        d.status == "in_progress" && state.iAlreadyConfirmed -> {
                            Surface(color = AmberSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "Ya confirmaste tu parte. Esperando confirmación de la otra persona.",
                                    color = NavyPrimary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmationStepRow(label: String, confirmed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (confirmed) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (confirmed) ValidGreen else TextSecondary,
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
            Text(
                if (confirmed) "Confirmado" else "Pendiente",
                style = MaterialTheme.typography.bodySmall,
                color = if (confirmed) ValidGreenText else TextSecondary,
                fontWeight = if (confirmed) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
    }
}

/** Vista 7.3: Calificar experiencia (ReviewViewModel dedicado). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    dealId: String,
    onBack: () -> Unit,
    onDone: () -> Unit,
    viewModel: ReviewViewModel = appViewModel(key = "review_$dealId") {
        ReviewViewModel(it.dealRepository, dealId)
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
                title = { Text("Calificar experiencia", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
            )
        },
    ) { padding ->
        if (state.submitted) {
            EmptyStateView(
                icon = Icons.Filled.Star,
                title = "¡Gracias por tu calificación!",
                subtitle = if (state.pendingSync) "Se guardó localmente y se subirá automáticamente al volver internet."
                else "Tu opinión ayuda a construir reputación en SwipeMarket.",
                actionLabel = "Volver",
                onAction = onDone,
                modifier = Modifier.padding(padding),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
            ) {
                Surface(color = SurfaceWhite, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Califica a la persona", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        Spacer(Modifier.height(6.dp))
                        StarRatingRow(rating = state.userRating, onRatingChange = viewModel::setUserRating, starSizeDp = 34)
                        Spacer(Modifier.height(14.dp))
                        Text("Califica el producto", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        Spacer(Modifier.height(6.dp))
                        StarRatingRow(rating = state.productRating, onRatingChange = viewModel::setProductRating, starSizeDp = 34)
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text("Aspectos destacados", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                Spacer(Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.availableTags.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { tag ->
                                FilterChip(
                                    selected = tag in state.selectedTags,
                                    onClick = { viewModel.toggleTag(tag) },
                                    label = { Text(tag) },
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                AppTextField(
                    value = state.comment,
                    onValueChange = viewModel::onCommentChange,
                    label = "Comentario (opcional)",
                    placeholder = "Comparte cómo fue la entrega y el estado del producto...",
                    singleLine = false,
                    minLines = 3,
                    supportingText = "${state.comment.length} / 250 · Solo puedes calificar una vez por trato.",
                )

                if (state.error != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(state.error!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(22.dp))
                AppButton(text = "Enviar calificación", onClick = viewModel::submit, isLoading = state.isSubmitting)
            }
        }
    }
}
