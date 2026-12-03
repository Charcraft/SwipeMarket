package com.upchiapas.swipemarket.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = NavyPrimary,
    onPrimary = SurfaceWhite,
    primaryContainer = Color(0xFFDCE6F7),
    onPrimaryContainer = NavyPrimary,
    secondary = AccentBlue,
    onSecondary = SurfaceWhite,
    secondaryContainer = Color(0xFFE3ECFA),
    onSecondaryContainer = AccentBlue,
    tertiary = ValidGreen,
    onTertiary = SurfaceWhite,
    background = BackgroundLight,
    onBackground = NavyPrimary,
    surface = SurfaceWhite,
    onSurface = NavyPrimary,
    surfaceVariant = Color(0xFFE8EEF6),
    onSurfaceVariant = TextSecondary,
    outline = BorderLight,
    error = ErrorRed,
    onError = SurfaceWhite,
    errorContainer = ErrorRedSoft,
    onErrorContainer = ErrorRed,
)

@Composable
fun SwipeMarketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColorScheme,
        typography = SwipeMarketTypography,
        content = content,
    )
}
