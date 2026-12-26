package com.argos.networking
import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WifiMonitoringScreen() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var network by remember(context) {
        mutableStateOf<LocalNet?>(null)
    }
    var lastRefreshed by remember { mutableStateOf("--") }
    var refreshing by remember { mutableStateOf(false) }
    var refreshJob by remember { mutableStateOf<Job?>(null) }

    fun refreshNetwork() {
        refreshJob?.cancel()
        val job = scope.launch {
            refreshing = true
            try {
                val updated = withContext(Dispatchers.IO) {
                    runCatching { NetScanner.getLocalNet(context) }.getOrNull()
                }
                if (currentCoroutineContext().isActive) {
                    network = updated
                    lastRefreshed = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date())
                }
            } finally {
                if (refreshJob === currentCoroutineContext()[Job]) {
                    refreshing = false
                    refreshJob = null
                }
            }
        }
        refreshJob = job
    }

    DisposableEffect(context) {
        val handler = Handler(Looper.getMainLooper())
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val refresh = Runnable { refreshNetwork() }
        var callbackRegistered = false
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { handler.post(refresh) }
            override fun onLost(network: Network) { handler.post(refresh) }
            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) { handler.post(refresh) }
        }
        if (cm != null) {
            callbackRegistered = runCatching {
                cm.registerDefaultNetworkCallback(callback)
                true
            }.getOrDefault(false)
        }
        val periodic = object : Runnable {
            override fun run() {
                refreshNetwork()
                handler.postDelayed(this, 5000)
            }
        }
        handler.post(periodic)
        onDispose {
            handler.removeCallbacks(periodic)
            handler.removeCallbacks(refresh)
            refreshJob?.cancel()
            if (callbackRegistered && cm != null) runCatching { cm.unregisterNetworkCallback(callback) }
        }
    }

    val current = network
    val signalQuality = current?.rssi?.let { rssi ->
        when {
            rssi >= -55 -> "Excellent"
            rssi >= -67 -> "Good"
            rssi >= -75 -> "Fair"
            else -> "Weak"
        }
    } ?: "Unavailable"
    val subnetMask = current?.let { NetLogic.fmt(NetLogic.maskOf(it.prefix)) } ?: "Unavailable"

    Column(Modifier.fillMaxWidth()) {
        Text("Wi-Fi Network Monitoring", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Live connection details with automatic updates every 5 seconds.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = { refreshNetwork() }) { Text("Refresh Now") }
        }
        Spacer(Modifier.height(8.dp))
        if (refreshing && current == null) {
            ToolLoadingState("Refreshing network information...")
        }
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    if (current?.type == "Wi-Fi") "Wi-Fi Connected"
                    else if (current != null) "Network Connected"
                    else "Disconnected",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (current == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
                if (current != null) {
                    Text("Connection type: ${current.type}")
                    Text("SSID: ${current.ssid ?: "Unavailable / hidden by Android"}")
                    Text("BSSID: ${current.bssid ?: "Unavailable / hidden by Android"}")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Device IP: ${NetLogic.fmt(current.ip)}/${current.prefix}")
                    Text("Subnet Mask: $subnetMask")
                    Text("Gateway IP: ${current.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"}")
                    Text("Interface: ${current.ifaceName}")
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    Text("Link Speed: ${current.linkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable"}")
                    Text("Frequency: ${current.frequencyMhz?.let { "$it MHz" } ?: "Unavailable"}")
                    Text("Signal Strength: ${current.rssi?.let { "$it dBm" } ?: "Unavailable"} ($signalQuality)")
                    Text("DNS Servers: ${current.dns.joinToString().ifBlank { "Unavailable" }}")
                } else {
                    Text("Connect to Wi-Fi or Ethernet to view network details.")
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("Last refreshed: $lastRefreshed", style = MaterialTheme.typography.labelSmall)
        Text("Android may hide SSID, BSSID, and signal information unless the required system permissions and Location settings are enabled.", style = MaterialTheme.typography.bodySmall)
    }
}
