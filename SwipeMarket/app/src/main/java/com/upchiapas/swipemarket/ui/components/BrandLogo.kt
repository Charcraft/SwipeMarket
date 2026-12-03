package com.upchiapas.swipemarket.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.upchiapas.swipemarket.ui.theme.*

/**
 * Emblema vectorial oficial de SwipeMarket:
 * Dos tarjetas en mazo (AccentBlue + SurfaceWhite sobre NavyPrimary), bolsa local con acento
 * HighlightAmber y sello circular de verificación ValidGreen.
 */
@Composable
fun SwipeMarketLogoMark(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Logotipo de SwipeMarket" },
    ) {
        val w = this.size.width
        val h = this.size.height
        val cr = CornerRadius(w * 0.24f, h * 0.24f)

        // Base redondeada en NavyPrimary (#16213E)
        drawRoundRect(color = NavyPrimary, cornerRadius = cr)

        // Tarjeta trasera inclinada (-12°) en AccentBlue (#1F4E8C)
        rotate(degrees = -12f, pivot = Offset(w * 0.50f, h * 0.54f)) {
            drawRoundRect(
                color = AccentBlue,
                topLeft = Offset(w * 0.22f, h * 0.25f),
                size = Size(w * 0.48f, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
            )
        }

        // Tarjeta frontal blanca inclinada (+7°) con ícono de mercado local
        rotate(degrees = 7f, pivot = Offset(w * 0.52f, h * 0.53f)) {
            drawRoundRect(
                color = SurfaceWhite,
                topLeft = Offset(w * 0.28f, h * 0.23f),
                size = Size(w * 0.48f, h * 0.54f),
                cornerRadius = CornerRadius(w * 0.08f, h * 0.08f),
            )
            // Asa superior de la bolsa
            val handlePath = Path().apply {
                moveTo(w * 0.44f, h * 0.45f)
                cubicTo(w * 0.44f, h * 0.35f, w * 0.60f, h * 0.35f, w * 0.60f, h * 0.45f)
            }
            drawPath(
                path = handlePath,
                color = AccentBlue,
                style = Stroke(width = w * 0.042f, cap = StrokeCap.Round),
            )
            // Cuerpo trapezoidal de bolsa de compras en NavyPrimary
            val bagPath = Path().apply {
                moveTo(w * 0.40f, h * 0.43f)
                lineTo(w * 0.64f, h * 0.43f)
                lineTo(w * 0.67f, h * 0.67f)
                lineTo(w * 0.37f, h * 0.67f)
                close()
            }
            drawPath(path = bagPath, color = NavyPrimary)
            // Ojales del asa
            drawCircle(color = SurfaceWhite, radius = w * 0.022f, center = Offset(w * 0.45f, h * 0.485f))
            drawCircle(color = SurfaceWhite, radius = w * 0.022f, center = Offset(w * 0.59f, h * 0.485f))
            // Curva de sonrisa / swipe en HighlightAmber (#F4B400)
            val smilePath = Path().apply {
                moveTo(w * 0.45f, h * 0.56f)
                quadraticTo(w * 0.52f, h * 0.63f, w * 0.59f, h * 0.56f)
            }
            drawPath(
                path = smilePath,
                color = HighlightAmber,
                style = Stroke(width = w * 0.036f, cap = StrokeCap.Round),
            )
        }

        // Insignia circular de verificación ValidGreen (#1FAE59) con anillo blanco
        val badgeCenter = Offset(w * 0.77f, h * 0.24f)
        val badgeRadius = w * 0.165f
        drawCircle(color = SurfaceWhite, radius = badgeRadius + w * 0.032f, center = badgeCenter)
        drawCircle(color = ValidGreen, radius = badgeRadius, center = badgeCenter)

        // Palomita blanca dentro del sello
        val checkPath = Path().apply {
            moveTo(badgeCenter.x - badgeRadius * 0.42f, badgeCenter.y + badgeRadius * 0.04f)
            lineTo(badgeCenter.x - badgeRadius * 0.10f, badgeCenter.y + badgeRadius * 0.36f)
            lineTo(badgeCenter.x + badgeRadius * 0.46f, badgeCenter.y - badgeRadius * 0.30f)
        }
        drawPath(
            path = checkPath,
            color = SurfaceWhite,
            style = Stroke(width = w * 0.042f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Logotipo oficial compuesto: Emblema vectorial + tipografía "Swipe" (#1F4E8C) + "Market" (#16213E).
 */
@Composable
fun AppBrandLogo(
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.headlineMedium,
    showMark: Boolean = true,
    markSize: Dp = 30.dp,
) {
    val wordmark = buildAnnotatedString {
        withStyle(SpanStyle(color = AccentBlue, fontWeight = FontWeight.ExtraBold)) { append("Swipe") }
        withStyle(SpanStyle(color = NavyPrimary, fontWeight = FontWeight.ExtraBold)) { append("Market") }
    }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = "SwipeMarket" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showMark) {
            SwipeMarketLogoMark(size = markSize)
            Spacer(Modifier.width(8.dp))
        }
        Text(text = wordmark, style = style, maxLines = 1)
    }
}

/**
 * Contenedor responsive para formularios y pantallas editoriales:
 * Ocupa 100% del ancho en teléfonos y se centra con ancho máximo de 560 dp en landscape/tablets.
 */
@Composable
fun ResponsiveCenteredColumn(
    modifier: Modifier = Modifier,
    maxWidth: Dp = 560.dp,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = modifier.fillMaxWidth().widthIn(max = maxWidth),
            verticalArrangement = verticalArrangement,
            horizontalAlignment = horizontalAlignment,
            content = content,
        )
    }
}
