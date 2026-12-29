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
fun WifiChannelAnalyzerScreen() {
    val context = LocalContext.current
    val numberNotation = context.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    var permitted by remember { mutableStateOf(hasWifiScanPermission(context)) }
    var entries by remember { mutableStateOf(emptyList<WifiChannelEntry>()) }
    var status by remember { mutableStateOf("Wi-Fi scan results require Location permission and Location services on many Android versions.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        permitted = hasWifiScanPermission(context)
        status = if (permitted) "Permission granted. Tap Refresh to scan nearby access points." else "Required Wi-Fi scan permission was not granted."
    }
    Column(Modifier.fillMaxWidth()) {
        Text("Wi-Fi Channel Analyzer", style = MaterialTheme.typography.titleLarge)
        Text("View nearby access points, bands, channels and signal levels from Android's Wi-Fi scan results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        if (!permitted) {
            ArgosButton(onClick = { permissionLauncher.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)) }, modifier = Modifier.fillMaxWidth()) { Text("Grant Wi-Fi Scan Permissions") }
        }
        ArgosButton(enabled = !loading && permitted, onClick = {
            loading = true
            status = "Scanning for nearby Wi-Fi networks..."
            scope.launch {
                try {
                    val scanResult = withContext(Dispatchers.IO) {
                        val fineLocationGranted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_FINE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        val nearbyWifiGranted = Build.VERSION.SDK_INT < 33 ||
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.NEARBY_WIFI_DEVICES
                            ) == PackageManager.PERMISSION_GRANTED
                        if (!fineLocationGranted || !nearbyWifiGranted) return@withContext false to emptyList()
                        try {
                            val manager = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
                            val scanStarted = manager.startScan()
                            if (scanStarted) delay(1800)
                            val cachedResults = manager.scanResults.map { scan ->
                                val frequency = scan.frequency
                                val (channel, band) = wifiChannel(frequency)
                                WifiChannelEntry(scan.SSID.ifBlank { "(Hidden network)" }, scan.BSSID ?: "Unavailable", frequency, channel, scan.level, band)
                            }.sortedByDescending { it.rssi }
                            scanStarted to cachedResults
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: SecurityException) {
                            false to emptyList()
                        } catch (_: Exception) {
                            false to emptyList()
                        }
                    }
                    val (scanStarted, result) = scanResult
                    if (result.isNotEmpty()) entries = result
                    status = when {
                        result.isEmpty() && entries.isNotEmpty() -> "Refresh returned no new results. Showing the previous ${formatRefNumber("Access Points", entries.size.toString(), numberNotation)} access points."
                        result.isEmpty() -> "No scan results available. Check Wi-Fi and Location settings, then retry."
                        scanStarted -> "Found ${formatRefNumber("Access Points", result.size.toString(), numberNotation)} nearby access points."
                        else -> "Showing ${formatRefNumber("Access Points", result.size.toString(), numberNotation)} cached access points. Android throttled the new scan request."
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    status = "Wi-Fi scan failed: ${e.message ?: e.javaClass.simpleName}"
                } finally {
                    loading = false
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Scanning..." else "Refresh Wi-Fi Scan") }
        if (loading && entries.isEmpty()) {
            Text("DISCOVERING ACCESS POINTS", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            SkeletonDeviceList(4)
        } else {
            if (loading || entries.isNotEmpty()) Text(status, style = MaterialTheme.typography.bodySmall)
            else if (entries.isEmpty() && status.startsWith("No scan results")) {
                ToolEmptyState("No scan results available.", "Check Wi-Fi and Location settings, then retry.")
            } else {
                Text(status, style = MaterialTheme.typography.bodySmall)
            }
        }
        val channelCounts = entries.groupingBy { it.channel }.eachCount().toList().sortedByDescending { it.second }
        if (channelCounts.isNotEmpty()) {
            Text("BUSIEST CHANNELS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                channelCounts.take(4).forEach { (channel, count) ->
                    QualityMetric("CH $channel", "${formatRefNumber("Access Points", count.toString(), numberNotation)} APs", Modifier.weight(1f))
                }
            }
        }
        entries.forEach { entry ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 3.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(entry.ssid, style = MaterialTheme.typography.titleSmall)
                    Text("Channel ${entry.channel} · ${entry.band} · ${entry.frequency} MHz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Text("Signal: ${entry.rssi} dBm · BSSID: ${entry.bssid}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Text("Android may return cached or incomplete scan results depending on device policy, permissions and scan throttling.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
