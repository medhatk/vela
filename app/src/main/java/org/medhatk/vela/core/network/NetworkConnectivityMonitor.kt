package org.medhatk.vela.core.network

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "NetworkConnectivityMon"

/**
 * Observes Android's default network via [ConnectivityManager] (API 26+) so Vela can automatically
 * download and cache missing game covers and metadata the instant internet becomes available.
 */
class NetworkConnectivityMonitor(context: Context) {

    private val connectivityManager =
        context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    private val lastValidated = AtomicBoolean(false)
    private val _isOnline = MutableStateFlow(queryHasInternet())
    private val _onlinePulse = MutableStateFlow(if (_isOnline.value) 1 else 0)

    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    /** Increments whenever network becomes available or transitions to validated internet. */
    val onlinePulse: StateFlow<Int> = _onlinePulse.asStateFlow()

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            val caps = runCatching { connectivityManager?.getNetworkCapabilities(network) }.getOrNull()
            lastValidated.set(caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true)
            _isOnline.value = true
            _onlinePulse.value = _onlinePulse.value + 1
        }

        override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
            val hasInternet = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            val validated = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val wasOnline = _isOnline.value
            val wasValidated = lastValidated.getAndSet(validated)
            _isOnline.value = hasInternet
            val becameReady = !wasOnline || (!wasValidated && validated)
            if (hasInternet && becameReady) {
                _onlinePulse.value = _onlinePulse.value + 1
            }
        }

        override fun onLost(network: Network) {
            val stillOnline = queryHasInternet()
            _isOnline.value = stillOnline
            if (!stillOnline) lastValidated.set(false)
        }
    }

    private var registered = false

    init {
        registered = runCatching {
            connectivityManager?.registerDefaultNetworkCallback(callback)
            connectivityManager != null
        }.onFailure { Log.w(TAG, "Unable to register default network callback", it) }.getOrDefault(false)
    }

    fun isCurrentlyOnline(): Boolean {
        val online = queryHasInternet()
        _isOnline.value = online
        return online
    }

    fun refresh() {
        val online = queryHasInternet()
        _isOnline.value = online
        if (online) _onlinePulse.value = _onlinePulse.value + 1
    }

    fun close() {
        if (!registered) return
        registered = false
        runCatching { connectivityManager?.unregisterNetworkCallback(callback) }
    }

    private fun queryHasInternet(): Boolean = runCatching {
        val cm = connectivityManager ?: return false
        val active = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(active) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(false)
}
