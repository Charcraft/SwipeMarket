package com.upchiapas.swipemarket.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.upchiapas.swipemarket.model.sync.SyncStateSummary
import com.upchiapas.swipemarket.ui.theme.*

/** Logotipo oficial con emblema vectorial + tipografía bicolor ("Swipe" #1F4E8C + "Market" #16213E). */
@Composable
fun AppLogo(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    showMark: Boolean = true,
) {
    val markDp = when {
        style.fontSize.value >= 25f -> 36.dp
        style.fontSize.value >= 20f -> 30.dp
        else -> 26.dp
    }
    AppBrandLogo(modifier = modifier, style = style, showMark = showMark, markSize = markDp)
}

enum class AppButtonVariant { Primary, Secondary, Danger }

/** Botón único del sistema de diseño: 12 dp de radio, >= 48 dp táctil, micro-animación de presión y háptica. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: AppButtonVariant = AppButtonVariant.Primary,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    fullWidth: Boolean = true,
    leadingIcon: (@Composable () -> Unit)? = null,
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh),
        label = "btn_press_scale",
    )
    val active = enabled && !isLoading
    val container = when (variant) {
        AppButtonVariant.Primary -> NavyPrimary
        AppButtonVariant.Secondary -> SurfaceWhite
        AppButtonVariant.Danger -> ErrorRed
    }
    val content = when (variant) {
        AppButtonVariant.Primary -> SurfaceWhite
        AppButtonVariant.Secondary -> AccentBlue
        AppButtonVariant.Danger -> SurfaceWhite
    }
    val border = if (variant == AppButtonVariant.Secondary) {
        BorderStroke(1.25.dp, if (active) AccentBlue else BorderLight)
    } else null

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = active,
        interactionSource = interactionSource,
        modifier = modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .heightIn(min = 48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                if (isLoading) stateDescription = "Cargando, espera un momento"
            },
        shape = RoundedCornerShape(12.dp),
        border = border,
        colors = ButtonDefaults.buttonColors(
            containerColor = container,
            contentColor = content,
            disabledContainerColor = SkeletonGray,
            disabledContentColor = TextSecondary,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = content,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(10.dp))
        } else if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(8.dp))
        }
        Text(text = text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Campo de texto estándar con validación accesible (color + ícono + error semántico para TalkBack). */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    errorMessage: String? = null,
    supportingText: String? = null,
    isPassword: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 6,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    var showPassword by remember { mutableStateOf(false) }

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (errorMessage != null) error(errorMessage)
            },
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        label = label?.let { { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
        placeholder = placeholder?.let {
            {
                Text(
                    it,
                    color = TextSecondary,
                    maxLines = if (singleLine) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
        isError = errorMessage != null,
        leadingIcon = leadingIcon,
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                        contentDescription = if (showPassword) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = TextSecondary,
                    )
                }
            }
        } else trailingIcon,
        visualTransformation = if (isPassword && !showPassword) PasswordVisualTransformation() else VisualTransformation.None,
        supportingText = when {
            errorMessage != null -> {
                {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = ErrorRed,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(errorMessage, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            supportingText != null -> {
                { Text(supportingText, color = TextSecondary, style = MaterialTheme.typography.bodySmall) }
            }
            else -> null
        },
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = SurfaceWhite,
            unfocusedContainerColor = SurfaceWhite,
            focusedBorderColor = AccentBlue,
            unfocusedBorderColor = BorderLight,
            errorBorderColor = ErrorRed,
            focusedLabelColor = AccentBlue,
            unfocusedLabelColor = TextSecondary,
        ),
    )
}

private data class BadgeSpec(
    val label: String,
    val bg: Color,
    val fg: Color,
    val icon: ImageVector?,
)

/**
 * Insignia de estado accesible (WCAG 1.4.1 y 1.4.3):
 * Combina color con contraste AA (>= 4.5:1) + ícono semántico para no depender solo del color.
 */
@Composable
fun StatusBadge(
    status: String,
    modifier: Modifier = Modifier,
) {
    val spec = when (status.lowercase()) {
        "vendedor validado" -> BadgeSpec("Vendedor validado", ValidGreenSoft, ValidGreenText, Icons.Filled.Verified)
        "approved", "activo", "active", "confirmed", "confirmado", "resolved", "resuelto" ->
            BadgeSpec(
                label = when (status.lowercase()) {
                    "confirmed", "confirmado" -> "Confirmado"
                    "resolved", "resuelto" -> "Resuelto"
                    else -> "Activo"
                },
                bg = ValidGreenSoft,
                fg = ValidGreenText,
                icon = Icons.Filled.CheckCircle,
            )
        "pending", "en revisión", "en_revision", "in_progress", "in_review", "open" ->
            BadgeSpec(
                label = when (status.lowercase()) {
                    "in_progress" -> "En proceso"
                    "open" -> "Abierto"
                    "in_review" -> "En análisis"
                    else -> "En revisión"
                },
                bg = AmberSoft,
                fg = AmberText,
                icon = Icons.Filled.Schedule,
            )
        "rejected", "rechazado", "suspended", "suspendido", "cancelled" ->
            BadgeSpec(
                label = when (status.lowercase()) {
                    "suspended", "suspendido" -> "Suspendido"
                    "cancelled" -> "Cancelado"
                    else -> "Rechazado"
                },
                bg = ErrorRedSoft,
                fg = ErrorRed,
                icon = Icons.Filled.Cancel,
            )
        "sync_pending" -> BadgeSpec("Pendiente de subir", AmberSoft, AmberText, Icons.Filled.CloudUpload)
        else -> BadgeSpec(status, Color(0xFFE8EEF6), AccentBlue, null)
    }

    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "Estado: ${spec.label}"
        },
        color = spec.bg,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (spec.icon != null) {
                Icon(spec.icon, contentDescription = null, tint = spec.fg, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = spec.label,
                color = spec.fg,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Banner informativo/error accesible con LiveRegion para TalkBack y contraste WCAG AA. */
@Composable
fun AccessibleBanner(
    message: String,
    isError: Boolean = false,
    isWarning: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        isError -> ErrorRedSoft
        isWarning -> AmberSoft
        else -> ValidGreenSoft
    }
    val fg = when {
        isError -> ErrorRed
        isWarning -> AmberText
        else -> ValidGreenText
    }
    val icon = when {
        isError -> Icons.Filled.ErrorOutline
        isWarning -> Icons.Filled.Info
        else -> Icons.Filled.CheckCircle
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(message, color = fg, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            if (onDismiss != null) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                ) {
                    Text("Cerrar", color = fg, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** Banner compacto reactivo del motor Offline-First con animación suave y LiveRegion TalkBack. */
@Composable
fun OfflineSyncBanner(
    syncState: SyncStateSummary,
    onSyncNow: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val visible = !syncState.isOnline || syncState.pendingCount > 0 || syncState.isSyncing

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val (bg, fg, icon, text) = when {
            !syncState.isOnline -> Quad(
                AmberSoft,
                AmberText,
                Icons.Filled.CloudOff,
                if (syncState.pendingCount > 0)
                    "Sin conexión · ${syncState.pendingCount} cambio(s) guardados localmente; se subirán al volver internet."
                else
                    "Sin conexión · Mostrando contenido guardado localmente.",
            )
            syncState.isSyncing -> Quad(
                Color(0xFFE3ECFA),
                AccentBlue,
                Icons.Filled.CloudSync,
                "Sincronizando ${syncState.pendingCount} cambio(s) con la nube...",
            )
            else -> Quad(
                ValidGreenSoft,
                ValidGreenText,
                Icons.Filled.CloudDone,
                "${syncState.pendingCount} cambio(s) listo(s) para subir a la nube.",
            )
        }

        Row(
            modifier = modifier
                .fillMaxWidth()
                .background(bg)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, color = fg, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            if (syncState.isOnline && syncState.pendingCount > 0 && !syncState.isSyncing) {
                TextButton(
                    onClick = onSyncNow,
                    modifier = Modifier.heightIn(min = 48.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                ) {
                    Text("Subir ahora", color = fg, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun StarRatingRow(
    rating: Int,
    onRatingChange: ((Int) -> Unit)? = null,
    starSizeDp: Int = 28,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.semantics {
            stateDescription = "$rating de 5 estrellas"
        },
    ) {
        for (i in 1..5) {
            val filled = i <= rating
            if (onRatingChange != null) {
                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRatingChange(i)
                    },
                    modifier = Modifier.size(maxOf(48, starSizeDp + 14).dp),
                ) {
                    Icon(
                        imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                        contentDescription = "Calificar con $i ${if (i == 1) "estrella" else "estrellas"}",
                        tint = if (filled) HighlightAmber else BorderLight,
                        modifier = Modifier.size(starSizeDp.dp),
                    )
                }
            } else {
                Icon(
                    imageVector = if (filled) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = null,
                    tint = if (filled) HighlightAmber else BorderLight,
                    modifier = Modifier.size(starSizeDp.dp),
                )
            }
        }
    }
}
