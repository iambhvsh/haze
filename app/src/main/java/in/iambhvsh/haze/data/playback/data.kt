package `in`.iambhvsh.haze.data.playback

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/** Tracks active network metering, connectivity, and bytes streamed this session. */
@Singleton
class StreamDataGuard @Inject constructor(
    @ApplicationContext context: Context
) {
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    private val _isMetered = MutableStateFlow(isActiveNetworkMetered())
    val isMetered: StateFlow<Boolean> = _isMetered.asStateFlow()

    private val _dataUsedBytes = MutableStateFlow(0L)
    val dataUsedBytes: StateFlow<Long> = _dataUsedBytes.asStateFlow()

    private val _online = MutableStateFlow(true)
    val online: StateFlow<Boolean> = _online.asStateFlow()

    @Volatile
    var reachesInternet: Boolean = true
        private set

    private val defaultNetworkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _online.value = true
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            reachesInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        }

        // Only called when no other network took over.
        override fun onLost(network: Network) {
            _online.value = false
        }
    }

    private var askedThisRun = false

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            _isMetered.value = !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }

        override fun onLost(network: Network) {
            _isMetered.value = isActiveNetworkMetered()
        }
    }

    init {
        runCatching {
            connectivityManager?.registerNetworkCallback(
                NetworkRequest.Builder()
                    .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                    .build(),
                networkCallback
            )
        }
        runCatching {
            connectivityManager?.let { manager ->
                manager.registerDefaultNetworkCallback(defaultNetworkCallback)
                // No network means no callback until one connects.
                if (manager.activeNetwork == null) _online.value = false
            }
        }
    }

    val meteredNow: Boolean get() = _isMetered.value

    fun shouldWarn(): Boolean = _isMetered.value && !askedThisRun

    fun markAsked() {
        askedThisRun = true
    }

    fun addBytesLoaded(bytes: Long) {
        if (bytes > 0L) _dataUsedBytes.update { it + bytes }
    }

    private fun isActiveNetworkMetered(): Boolean {
        val manager = connectivityManager ?: return false
        return runCatching {
            val capabilities = manager.getNetworkCapabilities(manager.activeNetwork)
            capabilities != null && !capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        }.getOrDefault(false)
    }
}
