package com.upchiapas.swipemarket.ui.views.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.upchiapas.swipemarket.AppContainer
import com.upchiapas.swipemarket.SwipeMarketApp

@Composable
fun rememberAppContainer(): AppContainer {
    val app = LocalContext.current.applicationContext as SwipeMarketApp
    return app.container
}

@Composable
inline fun <reified VM : ViewModel> appViewModel(
    key: String? = null,
    viewModelStoreOwner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current),
    crossinline create: (AppContainer) -> VM,
): VM {
    val container = rememberAppContainer()
    val factory = object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = create(container) as T
    }
    return viewModel(
        modelClass = VM::class.java,
        viewModelStoreOwner = viewModelStoreOwner,
        key = key,
        factory = factory,
    )
}
