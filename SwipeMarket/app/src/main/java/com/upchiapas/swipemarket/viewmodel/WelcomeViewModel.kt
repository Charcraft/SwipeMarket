package com.upchiapas.swipemarket.viewmodel

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WelcomeShowcaseItem(
    val title: String,
    val price: String,
    val category: String,
)

data class WelcomeUiState(
    val tagline: String = "Descubre lo que te gusta, deslizando.",
    val subtitle: String = "Ropa, trastes y comida casera de vendedores validados en tu zona, sin intermediarios.",
    val showcase: List<WelcomeShowcaseItem> = listOf(
        WelcomeShowcaseItem("Cazuelas", "$380 MXN", "trastes"),
        WelcomeShowcaseItem("Blusa bordada", "$260 MXN", "ropa"),
        WelcomeShowcaseItem("Enchiladas", "$130 MXN", "comida"),
    ),
)

class WelcomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(WelcomeUiState())
    val uiState: StateFlow<WelcomeUiState> = _uiState.asStateFlow()
}
