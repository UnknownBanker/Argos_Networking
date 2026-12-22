package com.argos.networking

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

enum class InternetStatus {
    Available,
    Unavailable
}

class ConnectivityObserver(context: Context) {

    private val cm = context.applicationContext.getSystemService(
        Context.CONNECTIVITY_SERVICE
    ) as? ConnectivityManager

    private fun isInternetAvailable(): Boolean {
        return try {
            val manager = cm ?: return false
            val network = manager.activeNetwork ?: return false
            val capabilities = manager.getNetworkCapabilities(network) ?: return false

            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: SecurityException) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }

    fun observe(): Flow<InternetStatus> = callbackFlow {
        val manager = cm
        if (manager == null) {
            trySend(InternetStatus.Unavailable)
            awaitClose { }
            return@callbackFlow
        }

        fun updateStatus() {
            trySend(
                if (isInternetAvailable()) {
                    InternetStatus.Available
                } else {
                    InternetStatus.Unavailable
                }
            )
        }

        var callbackRegistered = false
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                updateStatus()
            }

            override fun onLost(network: Network) {
                updateStatus()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                capabilities: NetworkCapabilities
            ) {
                updateStatus()
            }
        }

        try {
            manager.registerDefaultNetworkCallback(callback)
            callbackRegistered = true
            updateStatus()
        } catch (_: SecurityException) {
            trySend(InternetStatus.Unavailable)
        } catch (_: RuntimeException) {
            trySend(InternetStatus.Unavailable)
        }

        awaitClose {
            if (callbackRegistered) {
                try {
                    manager.unregisterNetworkCallback(callback)
                } catch (_: Exception) {
                    // Ignore callback cleanup failures during teardown.
                }
            }
        }
    }
}
