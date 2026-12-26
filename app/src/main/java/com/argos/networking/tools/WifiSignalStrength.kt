package com.argos.networking
import android.Manifest
import android.content.Context
import android.os.Build
import android.net.wifi.WifiManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.net.HttpURLConnection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import java.security.cert.X509Certificate

@Composable
fun WifiSignalStrengthScreen() {
    val context = LocalContext.current
    var snapshot by remember { mutableStateOf(WifiSignalSnapshot(null, null, null, System.currentTimeMillis())) }
    var refreshing by remember { mutableStateOf(false) }

    fun refreshSignal() {
        val manager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        @Suppress("DEPRECATION")
        val info = runCatching { manager?.connectionInfo }.getOrNull()
        snapshot = WifiSignalSnapshot(
            info?.rssi?.takeIf { it in -100..0 },
            info?.linkSpeed?.takeIf { it > 0 },
            info?.frequency?.takeIf { it > 0 },
            System.currentTimeMillis()
        )
    }

    LaunchedEffect(Unit) {
        while (isActive) {
            refreshSignal()
            delay(1000)
        }
    }
    val rssi = snapshot.rssi
    val quality = when {
        rssi == null -> "Unavailable"
        rssi >= -50 -> "Excellent"
        rssi >= -60 -> "Very good"
        rssi >= -67 -> "Good"
        rssi >= -70 -> "Fair"
        else -> "Weak"
    }
    val bars = rssi?.let { WifiManager.calculateSignalLevel(it, 5) } ?: 0
    val activeBarColor = MaterialTheme.colorScheme.secondary
    val inactiveBarColor = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth()) {
        Text("Wi-Fi Signal Strength", style = MaterialTheme.typography.titleLarge)
        Text("Live signal level and current Wi-Fi link information. Values refresh automatically while this screen is open.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(14.dp))
        Card(
            Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Text(quality.uppercase(java.util.Locale.US), style = MaterialTheme.typography.labelLarge, color = if (rssi == null || rssi < -70) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(rssi?.let { "$it dBm" } ?: "— dBm", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
                    repeat(5) { index ->
                        androidx.compose.foundation.Canvas(Modifier.width(25.dp).height((18 + index * 11).dp)) {
                            drawRoundRect(
                                color = if (index < bars) activeBarColor else inactiveBarColor,
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityMetric("LINK SPEED", snapshot.linkMbps?.let { "$it Mbps" } ?: "—", Modifier.weight(1f))
            QualityMetric("FREQUENCY", snapshot.frequencyMhz?.let { "$it MHz" } ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = { refreshing = true; refreshSignal(); refreshing = false }, modifier = Modifier.fillMaxWidth(), enabled = !refreshing) {
            Text(if (refreshing) "Refreshing..." else "Refresh Signal")
        }
        Text("Signal interpretation is approximate and depends on the device and access point. Android may hide some connection details on certain versions. This screen reads the connected Wi-Fi signal; it does not scan nearby networks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
