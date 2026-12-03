package com.upchiapas.swipemarket.ui.views.swipe

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.model.product.SwipeDirection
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
import com.upchiapas.swipemarket.ui.views.feed.*
import com.upchiapas.swipemarket.ui.views.detail.*
import com.upchiapas.swipemarket.ui.views.chat.*
import com.upchiapas.swipemarket.ui.views.deal.*
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.seller.*
import com.upchiapas.swipemarket.ui.views.admin.*
import kotlinx.coroutines.launch
import kotlin.math.abs

/** Vista 5.1: Elegir categoría para deslizar (usa su propio SwipeCategoryViewModel). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeCategoryScreen(
    role: UserRole,
    onSelectCategory: (String) -> Unit,
    onBottomNav: (String) -> Unit,
    viewModel: SwipeCategoryViewModel = appViewModel { SwipeCategoryViewModel(it.catalogRepository) },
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
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
        bottomBar = {
            RoleBottomBar(role = role, currentRoute = "swipe_categories", onNavigate = onBottomNav)
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })
            when {
                state.isLoading -> LoadingSkeletonList(3)
                state.error != null -> ErrorStateView(state.error!!, onRetry = viewModel::load)
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        item {
                            Text(
                                "¿Qué quieres descubrir hoy?",
                                style = MaterialTheme.typography.headlineMedium,
                                color = NavyPrimary,
                                modifier = Modifier.semantics { heading() },
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Desliza a la derecha lo que te guste o usa los botones inferiores. El sistema aprende tus gustos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                        }
                        items(state.categories, key = { it.id }) { cat ->
                            Surface(
                                onClick = { onSelectCategory(cat.slug) },
                                shape = RoundedCornerShape(16.dp),
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 1.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "${cat.name}, ${cat.description}, ${cat.productCount} productos disponibles"
                                    },
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    ProductImage(
                                        url = null,
                                        categorySlug = cat.slug,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(SkeletonGray),
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(cat.name, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                                        Spacer(Modifier.height(4.dp))
                                        Text(cat.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            if (cat.productCount > 0) "${cat.productCount} productos disponibles" else "Explorar categoría",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AccentBlue,
                                        )
                                    }
                                    Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = AccentBlue)
                                }
                            }
                        }
                        item {
                            AppButton(
                                text = "Descubrir todo mezclado",
                                onClick = { onSelectCategory("all") },
                                variant = AppButtonVariant.Secondary,
                                leadingIcon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Vistas 5.2 y 5.3: Pila de tarjetas con profundidad real (tarjeta siguiente visible detrás),
 * háptica, acciones de accesibilidad WCAG 2.5.7 (CustomAccessibilityAction) y botones 64 dp.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeDeckScreen(
    categorySlug: String,
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onFavoritesClick: () -> Unit,
    viewModel: SwipeDeckViewModel = appViewModel(key = "swipe_$categorySlug") {
        SwipeDeckViewModel(it.swipeRepository, categorySlug)
    },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val container = rememberAppContainer()
    val syncState by container.syncManager.syncState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val offsetX = remember { Animatable(0f) }
    val offsetY = remember { Animatable(0f) }
    var animating by remember { mutableStateOf(false) }

    val topCard = state.cards.firstOrNull()
    val nextCard = state.cards.getOrNull(1)

    fun commitSwipe(direction: SwipeDirection) {
        val card = topCard ?: return
        if (animating) return
        animating = true
        haptic.performHapticFeedback(
            if (direction == SwipeDirection.LIKE) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove
        )
        val target = if (direction == SwipeDirection.LIKE) 1100f else -1100f
        scope.launch {
            offsetX.animateTo(target, tween(260, easing = FastOutSlowInEasing))
            viewModel.onSwipe(card, direction)
            offsetX.snapTo(0f)
            offsetY.snapTo(0f)
            animating = false
        }
    }

    fun resetPosition() {
        scope.launch {
            launch { offsetX.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
            launch { offsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) }
        }
    }

    Scaffold(
        containerColor = BackgroundLight,
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cambiar categoría", tint = NavyPrimary)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = when (categorySlug) {
                                    "ropa" -> "Swipe · Ropa"
                                    "trastes" -> "Swipe · Trastes"
                                    "comida" -> "Swipe · Comida casera"
                                    else -> "Swipe · Explorar"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyPrimary,
                            )
                            if (state.cards.isNotEmpty()) {
                                Text(
                                    "${state.cards.size} por descubrir · ${state.likedCount} me gusta",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = onFavoritesClick) {
                            Icon(Icons.Filled.Favorite, contentDescription = "Ver favoritos", tint = AccentBlue)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OfflineSyncBanner(syncState = syncState, onSyncNow = { container.syncManager.scheduleOneTimeSync() })

            AnimatedVisibility(visible = state.feedbackBanner != null, enter = fadeIn(), exit = fadeOut()) {
                state.feedbackBanner?.let { msg ->
                    Surface(
                        color = ValidGreenSoft,
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Text(
                            msg,
                            color = ValidGreenText,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                        )
                    }
                }
            }

            when {
                state.isLoading -> LoadingSkeletonList(2)
                state.error != null && state.cards.isEmpty() -> ErrorStateView(state.error!!, onRetry = viewModel::loadDeck)
                topCard == null -> EmptyStateView(
                    icon = Icons.Filled.DoneAll,
                    title = "Ya viste todo por ahora",
                    subtitle = "Vistos: ${state.seenCount} · Me gusta: ${state.likedCount}. Tus preferencias siguen guardadas.",
                    actionLabel = "Repasar descartados",
                    onAction = viewModel::revisitDislikes,
                    secondaryLabel = "Cambiar categoría",
                    onSecondary = onBack,
                )
                else -> {
                    val dragFraction = (abs(offsetX.value) / 360f).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            // Tarjeta siguiente detrás con interpolación suave de escala/opacidad
                            if (nextCard != null) {
                                SwipeProductCardContent(
                                    card = nextCard,
                                    dragOffsetX = 0f,
                                    onClick = {},
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            val s = 0.94f + 0.06f * dragFraction
                                            scaleX = s
                                            scaleY = s
                                            translationY = (1f - dragFraction) * 24f
                                            alpha = 0.65f + 0.35f * dragFraction
                                        },
                                )
                            }

                            // Tarjeta superior activa con gestos + acciones TalkBack WCAG 2.5.7
                            SwipeProductCardContent(
                                card = topCard,
                                dragOffsetX = offsetX.value,
                                onClick = { onProductClick(topCard.id) },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .semantics {
                                        contentDescription = "${topCard.title}, ${Formatters.formatMxn(topCard.priceMxn)}, ${topCard.distanceLabel}. Toca para ver detalle."
                                        customActions = listOf(
                                            CustomAccessibilityAction("Me gusta") { commitSwipe(SwipeDirection.LIKE); true },
                                            CustomAccessibilityAction("No me interesa") { commitSwipe(SwipeDirection.DISLIKE); true },
                                        )
                                    }
                                    .pointerInput(topCard.id) {
                                        detectDragGestures(
                                            onDrag = { change, drag ->
                                                change.consume()
                                                if (!animating) {
                                                    scope.launch {
                                                        offsetX.snapTo(offsetX.value + drag.x)
                                                        offsetY.snapTo(offsetY.value + drag.y * 0.35f)
                                                    }
                                                }
                                            },
                                            onDragEnd = {
                                                when {
                                                    offsetX.value > 220f -> commitSwipe(SwipeDirection.LIKE)
                                                    offsetX.value < -220f -> commitSwipe(SwipeDirection.DISLIKE)
                                                    else -> resetPosition()
                                                }
                                            },
                                            onDragCancel = { resetPosition() },
                                        )
                                    }
                                    .graphicsLayer {
                                        translationX = offsetX.value
                                        translationY = offsetY.value
                                        rotationZ = offsetX.value / 24f
                                    },
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        val likeScale = 1f + ((offsetX.value / 240f).coerceIn(0f, 1f) * 0.16f)
                        val dislikeScale = 1f + ((-offsetX.value / 240f).coerceIn(0f, 1f) * 0.16f)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                onClick = { commitSwipe(SwipeDirection.DISLIKE) },
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer { scaleX = dislikeScale; scaleY = dislikeScale },
                                shape = CircleShape,
                                color = SurfaceWhite,
                                border = BorderStroke(1.5.dp, if (offsetX.value < -40f) ErrorRed else BorderLight),
                                shadowElevation = 3.dp,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Close, contentDescription = "Descartar", tint = ErrorRed, modifier = Modifier.size(28.dp))
                                }
                            }
                            Surface(
                                onClick = { onProductClick(topCard.id) },
                                modifier = Modifier.size(50.dp),
                                shape = CircleShape,
                                color = SurfaceWhite,
                                border = BorderStroke(1.dp, BorderLight),
                                shadowElevation = 2.dp,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Visibility, contentDescription = "Ver detalle del producto", tint = AccentBlue, modifier = Modifier.size(22.dp))
                                }
                            }
                            Surface(
                                onClick = { commitSwipe(SwipeDirection.LIKE) },
                                modifier = Modifier
                                    .size(64.dp)
                                    .graphicsLayer { scaleX = likeScale; scaleY = likeScale },
                                shape = CircleShape,
                                color = ValidGreenSoft,
                                border = BorderStroke(1.5.dp, ValidGreen),
                                shadowElevation = 3.dp,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Favorite, contentDescription = "Me gusta", tint = ValidGreen, modifier = Modifier.size(28.dp))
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
private fun SwipeProductCardContent(
    card: Product,
    dragOffsetX: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 6.dp,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                ProductImage(
                    url = card.images.firstOrNull(),
                    categorySlug = card.categorySlug,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
                val likeStampAlpha = ((dragOffsetX - 30f) / 140f).coerceIn(0f, 1f)
                val dislikeStampAlpha = ((-dragOffsetX - 30f) / 140f).coerceIn(0f, 1f)
                if (likeStampAlpha > 0.02f) {
                    Surface(
                        color = ValidGreen,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .graphicsLayer {
                                alpha = likeStampAlpha
                                scaleX = 0.85f + 0.15f * likeStampAlpha
                                scaleY = 0.85f + 0.15f * likeStampAlpha
                                rotationZ = -10f
                            },
                    ) {
                        Text(
                            "ME GUSTA",
                            color = SurfaceWhite,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                } else if (dislikeStampAlpha > 0.02f) {
                    Surface(
                        color = ErrorRed,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .graphicsLayer {
                                alpha = dislikeStampAlpha
                                scaleX = 0.85f + 0.15f * dislikeStampAlpha
                                scaleY = 0.85f + 0.15f * dislikeStampAlpha
                                rotationZ = 10f
                            },
                    ) {
                        Text(
                            "NO ME INTERESA",
                            color = SurfaceWhite,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Column(modifier = Modifier.padding(18.dp)) {
                Text(card.categoryName, style = MaterialTheme.typography.labelMedium, color = AccentBlue)
                Spacer(Modifier.height(4.dp))
                Text(
                    card.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = NavyPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    Formatters.formatMxn(card.priceMxn),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = AccentBlue,
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(card.distanceLabel, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(Modifier.width(12.dp))
                    if (card.isSellerVerified) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = ValidGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Vendedor validado", style = MaterialTheme.typography.labelMedium, color = ValidGreenText)
                    }
                }
            }
        }
    }
}

/** Vista 5.4: Favoritos (usa FavoritesViewModel dedicado). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onProductClick: (String) -> Unit,
    onGoDiscover: () -> Unit,
    viewModel: FavoritesViewModel = appViewModel { FavoritesViewModel(it.swipeRepository) },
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
                    title = { Text("Mis favoritos (${state.products.size})", style = MaterialTheme.typography.titleLarge, color = NavyPrimary) },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite),
                )
                HorizontalDivider(color = BorderLight, thickness = 1.dp)
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            LazyRow(
                modifier = Modifier.fillMaxWidth().background(SurfaceWhite).padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(null to "Todos", "ropa" to "Ropa", "trastes" to "Trastes", "comida" to "Comida casera").forEach { (slug, lbl) ->
                    item {
                        FilterChip(
                            selected = state.selectedCategory == slug,
                            onClick = { viewModel.selectCategory(slug) },
                            label = { Text(lbl, maxLines = 1) },
                        )
                    }
                }
            }

            when {
                state.isLoading -> LoadingProductGridSkeleton()
                state.filtered.isEmpty() -> EmptyStateView(
                    icon = Icons.Filled.FavoriteBorder,
                    title = "Aún no tienes favoritos",
                    subtitle = "Desliza a la derecha en Swipe o toca el corazón en el Marketplace para guardar productos.",
                    actionLabel = "Ir a descubrir",
                    onAction = onGoDiscover,
                )
                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(state.filtered, key = { it.id }) { p ->
                            ProductCard(
                                product = p,
                                onClick = { onProductClick(p.id) },
                                onFavoriteClick = { viewModel.removeFavorite(p) },
                                modifier = Modifier.animateItem(),
                            )
                        }
                    }
                }
            }
        }
    }
}
