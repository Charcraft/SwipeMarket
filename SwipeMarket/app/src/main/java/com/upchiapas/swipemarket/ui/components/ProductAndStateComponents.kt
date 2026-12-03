package com.upchiapas.swipemarket.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import com.upchiapas.swipemarket.R
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.model.sync.SyncStatus
import com.upchiapas.swipemarket.ui.theme.*
import com.upchiapas.swipemarket.util.Formatters

fun categoryFallbackDrawable(slug: String): Int = when (slug.lowercase()) {
    "ropa" -> R.drawable.img_textiles
    "trastes" -> R.drawable.img_ceramica
    "comida" -> R.drawable.img_cocina
    else -> R.drawable.img_ceramica
}

fun categoryIcon(slug: String): ImageVector = when (slug.lowercase()) {
    "ropa" -> Icons.Filled.Checkroom
    "trastes" -> Icons.Filled.SoupKitchen
    "comida" -> Icons.Filled.Restaurant
    else -> Icons.Filled.Category
}

@Composable
fun rememberShimmerColor(): Color {
    val transition = rememberInfiniteTransition(label = "skeleton_shimmer")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )
    return SkeletonGray.copy(alpha = alpha)
}

@Composable
fun ProductImage(
    url: String?,
    categorySlug: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    val fallback = categoryFallbackDrawable(categorySlug)
    if (url.isNullOrBlank()) {
        Image(
            painter = painterResource(fallback),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        SubcomposeAsyncImage(
            model = url,
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            loading = {
                Box(modifier = Modifier.fillMaxSize().background(rememberShimmerColor()))
            },
            error = {
                Image(
                    painter = painterResource(fallback),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            },
        )
    }
}

/**
 * Tarjeta de producto del sistema de diseño con borde fino, objetivo táctil >= 48 dp en favorito,
 * contraste AA (ValidGreenText) y semántica unificada para TalkBack.
 */
@Composable
fun ProductCard(
    product: Product,
    onClick: () -> Unit,
    onFavoriteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val cardDescription = buildString {
        append(product.title)
        append(", ")
        append(Formatters.formatMxn(product.priceMxn))
        append(", ")
        append(product.distanceLabel)
        if (product.isSellerVerified) append(", vendedor validado")
    }

    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = cardDescription
            },
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 1.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.05f)
                    .background(SkeletonGray),
            ) {
                ProductImage(
                    url = product.images.firstOrNull(),
                    categorySlug = product.categorySlug,
                    contentDescription = null, // Ya narrado en la tarjeta completa
                    modifier = Modifier.fillMaxSize(),
                )
                if (product.categoryName.isNotBlank()) {
                    Surface(
                        color = NavyPrimary.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    ) {
                        Text(
                            text = product.categoryName,
                            color = SurfaceWhite,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
                if (onFavoriteClick != null) {
                    val heartScale = remember { Animatable(1f) }
                    LaunchedEffect(product.isFavorite) {
                        if (product.isFavorite) {
                            heartScale.snapTo(0.75f)
                            heartScale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onFavoriteClick()
                        },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(48.dp) // Objetivo táctil WCAG / Material >= 48 dp
                            .semantics {
                                stateDescription = if (product.isFavorite) "En favoritos" else "No está en favoritos"
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(SurfaceWhite.copy(alpha = 0.94f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (product.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (product.isFavorite) "Quitar ${product.title} de favoritos" else "Guardar ${product.title} en favoritos",
                                tint = if (product.isFavorite) AccentBlue else NavyPrimary,
                                modifier = Modifier
                                    .size(19.dp)
                                    .graphicsLayer {
                                        scaleX = heartScale.value
                                        scaleY = heartScale.value
                                    },
                            )
                        }
                    }
                }
                if (product.syncStatus == SyncStatus.PENDING) {
                    StatusBadge(
                        status = "sync_pending",
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyPrimary,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = Formatters.formatMxn(product.priceMxn),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = AccentBlue,
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = product.distanceLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(6.dp))
                if (product.isSellerVerified) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Verified, contentDescription = null, tint = ValidGreen, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Vendedor validado",
                            style = MaterialTheme.typography.labelSmall,
                            color = ValidGreenText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Text(
                        text = product.sellerName,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Esqueleto de carga en cuadrícula de 2 columnas con shimmer animado para Marketplace/Favoritos. */
@Composable
fun LoadingProductGridSkeleton(modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerColor()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .semantics { contentDescription = "Cargando productos" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(2) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column {
                            Box(modifier = Modifier.fillMaxWidth().aspectRatio(1.05f).background(shimmer))
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(modifier = Modifier.fillMaxWidth(0.85f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                                Box(modifier = Modifier.fillMaxWidth(0.55f).height(16.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                                Box(modifier = Modifier.fillMaxWidth(0.65f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Estados transversales (Sprint 9): Esqueleto animado, Vacío con acción y Error con Reintentar. */
@Composable
fun LoadingSkeletonList(count: Int = 4, modifier: Modifier = Modifier) {
    val shimmer = rememberShimmerColor()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
            .semantics { contentDescription = "Cargando contenido" },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        repeat(count) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)).background(shimmer))
                    Spacer(Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        Box(modifier = Modifier.fillMaxWidth(0.75f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                        Box(modifier = Modifier.fillMaxWidth(0.45f).height(12.dp).clip(RoundedCornerShape(4.dp)).background(shimmer))
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.size(76.dp).background(Color(0xFFE3ECFA), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = NavyPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            AppButton(text = actionLabel, onClick = onAction)
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(10.dp))
            AppButton(text = secondaryLabel, onClick = onSecondary, variant = AppButtonVariant.Secondary)
        }
    }
}

@Composable
fun ErrorStateView(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    EmptyStateView(
        icon = Icons.Filled.ErrorOutline,
        title = "No pudimos cargar la información",
        subtitle = message,
        actionLabel = "Reintentar",
        onAction = onRetry,
        modifier = modifier,
    )
}
