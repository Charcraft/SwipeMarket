package com.upchiapas.swipemarket.ui.views.auth.welcome

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WelcomeUiState(
    val tagline: String = "Descubre lo que te gusta, deslizando.",
    val subtitle: String = "Ropa, trastes y comida casera de vendedores validados en tu zona, sin intermediarios.",
    val showcase: List<WelcomeShowcaseItem> = listOf(
        WelcomeShowcaseItem("Cazuelas", "$380 MXN", "trastes"),
        WelcomeShowcaseItem("Blusa bordada", "$260 MXN", "ropa"),
        WelcomeShowcaseItem("Enchiladas", "$130 MXN", "comida"),
    ),
)
