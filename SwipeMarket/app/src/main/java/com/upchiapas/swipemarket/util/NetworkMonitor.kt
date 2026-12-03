package com.upchiapas.swipemarket.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Monitor reactivo de conectividad para el motor offline-first.
 * Expone [isOnline] en tiempo real y dispara el callback al recuperar red.
 */
class NetworkMonitor(context: Context) {
    private val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val _isOnline = MutableStateFlow(checkCurrent())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private var onReconnected: (() -> Unit)? = null

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val wasOffline = !_isOnline.value
            _isOnline.value = true
            if (wasOffline) onReconnected?.invoke()
        }

        override fun onLost(network: Network) {
            _isOnline.value = checkCurrent()
        }

        override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
            val hasNet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val wasOffline = !_isOnline.value
            _isOnline.value = hasNet
            if (wasOffline && hasNet) onReconnected?.invoke()
        }
    }

    fun start(onReconnect: () -> Unit) {
        onReconnected = onReconnect
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(request, callback) }
        _isOnline.value = checkCurrent()
    }

    fun isConnectedNow(): Boolean {
        val current = checkCurrent()
        _isOnline.value = current
        return current
    }

    private fun checkCurrent(): Boolean {
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
