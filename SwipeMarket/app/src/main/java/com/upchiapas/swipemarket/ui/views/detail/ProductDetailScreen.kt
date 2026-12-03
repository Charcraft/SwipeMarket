package com.upchiapas.swipemarket.ui.views.detail

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.ui.components.*
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.ui.views.profile.ReportModalSheet
import com.upchiapas.swipemarket.util.Formatters
import com.upchiapas.swipemarket.ui.views.common.appViewModel
import com.upchiapas.swipemarket.ui.views.common.rememberAppContainer

/** Vista 6.1: Detalle de producto con galería multi-foto parallax, accesibilidad AA y protección de precio. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: String,
    onBack: () -> Unit,
    onSellerClick: (String) -> Unit,
    onOpenConversation: (String) -> Unit,
    viewModel: ProductDetailViewModel = appViewModel(key = "detail_$productId") {
        ProductDetailViewModel(it.productRepository, it.swipeRepository, it.chatRepository, productId)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val currentUser by container.authRepository.observeCurrentUser().collectAsStateWithLifecycle(initialValue = null)
    val scrollState = rememberScrollState()
    val haptic = LocalHapticFeedback.current
    var showReportSheet by remember { mutableStateOf(false) }

    val isOwnProduct = currentUser != null && state.product?.sellerId == currentUser?.id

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
                    title = { Text("Detalle del producto", style = MaterialTheme.typography.titleMedium, color = NavyPrimary) },
                    actions = {
                        state.product?.let { p ->
                            val heartScale = remember { Animatable(1f) }
                            LaunchedEffect(p.isFavorite) {
                                if (p.isFavorite) {
                                    heartScale.snapTo(0.75f)
                                    heartScale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium))
                                }
                            }
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.toggleFavorite()
                                },
                                modifier = Modifier.semantics {
                                    stateDescription = if (p.isFavorite) "En favoritos" else "No está en favoritos"
                                },
                            ) {
                                Icon(
                                    imageVector = if (p.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (p.isFavorite) "Quitar de favoritos" else "Guardar en favoritos",
                                    tint = if (p.isFavorite) AccentBlue else NavyPrimary,
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = heartScale.value
                                        scaleY = heartScale.value
                                    },
                                )
                            }
                            if (!isOwnProduct) {
                                IconButton(onClick = { showReportSheet = true }) {
                                    Icon(Icons.Filled.Flag, contentDescription = "Reportar producto", tint = TextSecondary)
                                }
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            state.product?.let {
                Surface(color = SurfaceWhite, shadowElevation = 8.dp) {
                    Box(modifier = Modifier.navigationBarsPadding().padding(16.dp)) {
                        if (isOwnProduct) {
                            Surface(
                                color = BackgroundLight,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderLight),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Esta es una de tus publicaciones", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                                }
                            }
                        } else {
                            AppButton(
                                text = "Contactar vendedor",
                                onClick = { viewModel.contactSeller(onOpenConversation) },
                                isLoading = state.isContacting,
                                leadingIcon = { Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
            }
        },
    ) { padding ->
        when {
            state.isLoading -> LoadingSkeletonList(3, modifier = Modifier.padding(padding))
            state.error != null && state.product == null -> ErrorStateView(state.error!!, onRetry = viewModel::load, modifier = Modifier.padding(padding))
            state.product != null -> {
                val p = state.product!!
                val gallery = p.images.ifEmpty { listOf("") }
                val pagerState = rememberPagerState(pageCount = { gallery.size })

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(scrollState),
                ) {
                    // Galería multi-foto con parallax moderado (graphicsLayer)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .background(SkeletonGray),
                    ) {
                        HorizontalPager(
                            state = pagerState,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { translationY = scrollState.value * 0.30f },
                        ) { idx ->
                            ProductImage(
                                url = gallery[idx].ifBlank { null },
                                categorySlug = p.categorySlug,
                                contentDescription = "Fotografía ${idx + 1} de ${gallery.size} de ${p.title}",
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        // Gradiente inferior sutil para lectura limpia de indicadores y transición suave
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, NavyPrimary.copy(alpha = 0.35f))
                                    )
                                ),
                        )

                        if (gallery.size > 1) {
                            Surface(
                                color = NavyPrimary.copy(alpha = 0.80f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = 14.dp, vertical = 22.dp),
                            ) {
                                Text(
                                    "${pagerState.currentPage + 1} / ${gallery.size}",
                                    color = SurfaceWhite,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Row(
                                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 26.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                repeat(gallery.size) { dot ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (dot == pagerState.currentPage) 8.dp else 6.dp)
                                            .clip(CircleShape)
                                            .background(if (dot == pagerState.currentPage) SurfaceWhite else SurfaceWhite.copy(alpha = 0.45f)),
                                    )
                                }
                            }
                        }
                    }

                    // Hoja editorial redondeada que abraza la galería hero
                    Surface(
                        color = BackgroundLight,
                        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .offset(y = (-16).dp),
                    ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                    ) {
                        if (state.error != null) {
                            AccessibleBanner(message = state.error!!, isError = true)
                            Spacer(Modifier.height(12.dp))
                        }

                        StatusBadge(status = p.categoryName.ifBlank { p.categorySlug })
                        Spacer(Modifier.height(10.dp))
                        Text(
                            p.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = NavyPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Referencia: ${Formatters.formatMxn(p.priceMxn)}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue,
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${p.distanceLabel} · ${p.zoneName}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }

                        Spacer(Modifier.height(16.dp))
                        Surface(
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ValidGreen)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Precio y disponibilidad al contactar", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text(
                                        "El monto final, la entrega y el pago se acuerdan directo con el vendedor en el chat. Trato confirmado por ambas partes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Surface(
                            onClick = { onSellerClick(p.sellerId) },
                            color = SurfaceWhite,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, BorderLight),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Vendedor ${p.sellerName}, ${if (p.isSellerVerified) "vendedor validado," else ""} calificación ${p.sellerRating} estrellas. Toca para ver perfil."
                                },
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier.size(46.dp).background(NavyPrimary, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(Formatters.initials(p.sellerName), color = SurfaceWhite, style = MaterialTheme.typography.titleSmall)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.sellerName, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (p.isSellerVerified) {
                                            Icon(Icons.Filled.Verified, contentDescription = null, tint = ValidGreen, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Vendedor validado", style = MaterialTheme.typography.labelSmall, color = ValidGreenText)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Icon(Icons.Filled.Star, contentDescription = null, tint = HighlightAmber, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(2.dp))
                                        Text("${p.sellerRating}", style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                                    }
                                }
                                Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = TextSecondary)
                            }
                        }

                        Spacer(Modifier.height(18.dp))
                        Text(
                            "Descripción",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyPrimary,
                            modifier = Modifier.semantics { heading() },
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(p.description, style = MaterialTheme.typography.bodyLarge, color = TextSecondary)

                        if (p.tags.isNotEmpty()) {
                            Spacer(Modifier.height(16.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(p.tags) { tag ->
                                    Surface(
                                        color = SurfaceWhite,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, BorderLight),
                                    ) {
                                        Text(
                                            "#$tag",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AccentBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                    }
                }

                if (showReportSheet) {
                    ReportModalSheet(
                        targetType = "product",
                        targetId = p.id,
                        targetLabel = p.title,
                        onDismiss = { showReportSheet = false },
                    )
                }
            }
        }
    }
}
