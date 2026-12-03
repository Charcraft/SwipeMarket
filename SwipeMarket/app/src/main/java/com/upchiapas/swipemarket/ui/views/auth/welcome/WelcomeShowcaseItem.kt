package com.upchiapas.swipemarket.ui.views.auth.welcome

import com.upchiapas.swipemarket.ui.views.common.*
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class WelcomeShowcaseItem(
    val title: String,
    val price: String,
    val category: String,
)
