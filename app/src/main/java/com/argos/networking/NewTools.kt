package com.argos.networking

import android.Manifest
import android.content.Context
import android.location.LocationManager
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


private data class WifiSignalSnapshot(val rssi: Int?, val linkMbps: Int?, val frequencyMhz: Int?, val updatedAt: Long)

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
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                Text(quality.uppercase(java.util.Locale.US), style = MaterialTheme.typography.labelLarge, color = if (rssi == null || rssi < -70) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.height(8.dp))
                Text(rssi?.let { "$it dBm" } ?: "— dBm", style = MaterialTheme.typography.headlineLarge, fontFamily = FontFamily.Monospace)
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
        Button(onClick = { refreshing = true; refreshSignal(); refreshing = false }, modifier = Modifier.fillMaxWidth(), enabled = !refreshing) {
            Text(if (refreshing) "Refreshing..." else "Refresh Signal")
        }
        Text("Signal interpretation is approximate and depends on the device and access point. Android may hide some connection details on certain versions. This screen reads the connected Wi-Fi signal; it does not scan nearby networks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun WakeOnLanScreen() {
    val context = LocalContext.current
    var mac by remember { mutableStateOf("") }
    var broadcast by remember { mutableStateOf("255.255.255.255") }
    var result by remember { mutableStateOf("Enter the target device MAC address to send a Wake-on-LAN magic packet.") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Wake on LAN", style = MaterialTheme.typography.titleLarge)
        Text("Send a standard magic packet to wake a supported device on your local network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(mac, { mac = it }, label = { Text("Device MAC address") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(broadcast, { broadcast = it }, label = { Text("Broadcast address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(enabled = !sending, onClick = {
            sending = true
            result = "Sending magic packet..."
            scope.launch {
                result = withContext(Dispatchers.IO) { sendWakePacket(mac, broadcast) }
                sending = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (sending) "Sending..." else "Send Wake Packet") }
        Spacer(Modifier.height(10.dp))
        NewToolInfoCard("Result") { Text(result, style = MaterialTheme.typography.bodySmall) }
        Text("The target must support Wake-on-LAN and have it enabled in firmware/operating-system settings. Routers may block broadcast packets; waking devices across subnets is not guaranteed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun sendWakePacket(rawMac: String, rawBroadcast: String): String {
    val normalized = rawMac.trim().replace('-', ':').uppercase(Locale.US)
    if (!normalized.matches(Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}"))) return "Invalid MAC address. Use AA:BB:CC:DD:EE:FF."
    val macBytes = normalized.split(":").map { it.toInt(16).toByte() }
    val packet = ByteArray(102)
    for (i in 0 until 6) packet[i] = 0xFF.toByte()
    for (i in 0 until 16) macBytes.forEachIndexed { index, byte -> packet[6 + i * 6 + index] = byte }
    return try {
        val target = InetAddress.getByName(rawBroadcast.trim())
        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.send(DatagramPacket(packet, packet.size, target, 9))
        }
        "Magic packet sent to $normalized via ${target.hostAddress}:9. This confirms packet transmission, not that the device powered on."
    } catch (e: Exception) {
        "Could not send Wake-on-LAN packet: ${e.message ?: "network error"}"
    }
}

private data class QualitySample(val latencyMs: Long?, val checkedAt: Long)

@Composable
fun NetworkQualityMonitorScreen() {
    var running by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf(emptyList<QualitySample>()) }
    var status by remember { mutableStateOf("Start monitoring to collect connection-quality samples.") }
    LaunchedEffect(running) {
        if (running) {
            while (isActive) {
                val sample = withContext(Dispatchers.IO) { measureHttpsLatency() }
                samples = (listOf(QualitySample(sample, System.currentTimeMillis())) + samples).take(20)
                status = if (sample == null) "Cloudflare HTTPS check did not complete." else "Connection responded in $sample ms."
                delay(3000)
            }
        }
    }
    val valid = samples.mapNotNull { it.latencyMs }
    val average = if (valid.isEmpty()) null else valid.average().toLong()
    val best = valid.minOrNull()
    val worst = valid.maxOrNull()
    val availability = if (samples.isEmpty()) 0 else valid.size * 100 / samples.size
    Column(Modifier.fillMaxWidth()) {
        Text("Network Quality Monitor", style = MaterialTheme.typography.titleLarge)
        Text("Repeated HTTPS reachability and response-time sampling while this screen is open.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityMetric("AVERAGE", average?.let { "$it ms" } ?: "—", Modifier.weight(1f))
            QualityMetric("BEST", best?.let { "$it ms" } ?: "—", Modifier.weight(1f))
            QualityMetric("WORST", worst?.let { "$it ms" } ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        QualityMetric("SUCCESS RATE", if (samples.isEmpty()) "—" else "$availability%", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Stop Monitoring" else "Start Monitoring") }
        OutlinedButton(onClick = { samples = emptyList(); status = "Samples cleared." }, modifier = Modifier.fillMaxWidth()) { Text("Clear Samples") }
        Text(status, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Text("RECENT SAMPLES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (samples.isEmpty()) Text("No samples yet.", style = MaterialTheme.typography.bodySmall)
        samples.forEachIndexed { index, sample ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("#${index + 1} · " + SimpleDateFormat("hh:mm:ss a", java.util.Locale.US).format(Date(sample.checkedAt)), style = MaterialTheme.typography.bodySmall)
                    Text(sample.latencyMs?.let { "$it ms" } ?: "No response", color = if (sample.latencyMs == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                }
            }
        }
        Text("This is an HTTPS response-time indicator, not a guaranteed end-to-end Wi-Fi quality score or ICMP ping. Monitoring stops when you leave this screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun measureHttpsLatency(): Long? {
    val connection = runCatching { URL("https://www.cloudflare.com/cdn-cgi/trace").openConnection() as HttpURLConnection }.getOrNull() ?: return null
    return try {
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.useCaches = false
        val start = System.nanoTime()
        val code = connection.responseCode
        val elapsed = (System.nanoTime() - start) / 1_000_000L
        if (code in 200..399) elapsed else null
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun QualityMetric(label: String, value: String, modifier: Modifier) {
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

private fun hasWifiScanPermission(context: Context): Boolean {
    val fineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val nearbyWifi = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
    return fineLocation && nearbyWifi
}

private data class WifiChannelEntry(val ssid: String, val bssid: String, val frequency: Int, val channel: Int, val rssi: Int, val band: String)

@Composable
fun WifiChannelAnalyzerScreen() {
    val context = LocalContext.current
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
            Button(onClick = { permissionLauncher.launch(if (Build.VERSION.SDK_INT >= 33) arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.NEARBY_WIFI_DEVICES) else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)) }, modifier = Modifier.fillMaxWidth()) { Text("Grant Wi-Fi Scan Permissions") }
        }
        Button(enabled = !loading && permitted, onClick = {
            loading = true
            status = "Scanning for nearby Wi-Fi networks..."
            scope.launch {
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
                entries = result
                status = when {
                    result.isEmpty() -> "No scan results available. Check Wi-Fi and Location settings, then retry."
                    scanStarted -> "Found ${result.size} nearby access points."
                    else -> "Showing ${result.size} cached access points. Android throttled the new scan request."
                }
                loading = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Scanning..." else "Refresh Wi-Fi Scan") }
        Text(status, style = MaterialTheme.typography.bodySmall)
        if (loading && entries.isEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text("SCANNING ACCESS POINTS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            SkeletonMetricRow(3)
            Spacer(Modifier.height(10.dp))
            SkeletonDeviceList(4)
        }
        val channelCounts = entries.groupingBy { it.channel }.eachCount().toList().sortedByDescending { it.second }
        if (channelCounts.isNotEmpty()) {
            Text("BUSIEST CHANNELS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                channelCounts.take(4).forEach { (channel, count) ->
                    QualityMetric("CH $channel", "$count APs", Modifier.weight(1f))
                }
            }
        }
        entries.forEach { entry ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(10.dp)) {
                    Text(entry.ssid, style = MaterialTheme.typography.titleSmall)
                    Text("Channel ${entry.channel} · ${entry.band} · ${entry.frequency} MHz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                    Text("Signal: ${entry.rssi} dBm · BSSID: ${entry.bssid}", style = MaterialTheme.typography.labelSmall, fontFamily = FontFamily.Monospace)
                }
            }
        }
        Text("Android may return cached or incomplete scan results depending on device policy, permissions and scan throttling.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun wifiChannel(frequency: Int): Pair<Int, String> = when {
    frequency == 2484 -> 14 to "2.4 GHz"
    frequency == 5935 -> 2 to "6 GHz"
    frequency in 2412..2472 -> ((frequency - 2407) / 5) to "2.4 GHz"
    frequency in 5000..5895 -> ((frequency - 5000) / 5) to "5 GHz"
    frequency in 5955..7115 -> ((frequency - 5950) / 5) to "6 GHz"
    else -> 0 to "Unknown band"
}

private data class DnsBenchResult(val resolver: String, val averageMs: Long?, val status: String, val detail: String)

@Composable
fun DnsBenchmarkScreen() {
    var host by remember { mutableStateOf("example.com") }
    var results by remember { mutableStateOf(emptyList<DnsBenchResult>()) }
    var running by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Compare Android's configured resolver with two public DNS-over-HTTPS endpoints.") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("DNS Benchmark", style = MaterialTheme.typography.titleLarge)
        Text("Measure lookup response time for the system resolver, Cloudflare DoH and Google DoH.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname to resolve") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Button(enabled = !running, onClick = {
            running = true
            status = "Benchmarking DNS resolvers..."
            scope.launch {
                try {
                    val measured = withContext(Dispatchers.IO) { benchmarkDns(host.trim()) }
                    results = measured
                    status = if (measured.any { it.averageMs != null }) "Benchmark complete." else "No resolver returned a successful answer."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    status = "DNS benchmark failed: ${e.message ?: "Unknown error"}"
                } finally {
                    running = false
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Testing..." else "Run DNS Benchmark") }
        Text(status, style = MaterialTheme.typography.bodySmall)
        results.forEach { item ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.resolver, style = MaterialTheme.typography.titleSmall)
                    Text(item.averageMs?.let { "Average: $it ms" } ?: "No successful response", color = if (item.averageMs == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("DoH results use HTTPS endpoints and may not match the resolver configured by your network. Each resolver is tested with three requests; network/server load affects results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private suspend fun benchmarkDns(host: String): List<DnsBenchResult> {
    if (host.isBlank()) return listOf(DnsBenchResult("Input", null, "Error", "Enter a hostname."))
    suspend fun measure(name: String, request: () -> String): DnsBenchResult {
        val samples = mutableListOf<Long>()
        var detail = ""
        repeat(3) {
            currentCoroutineContext().ensureActive()
            val started = System.nanoTime()
            try {
                detail = request()
                samples += (System.nanoTime() - started) / 1_000_000L
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                detail = e.message ?: "Lookup failed"
            }
        }
        return DnsBenchResult(name, samples.takeIf { it.isNotEmpty() }?.average()?.toLong(), if (samples.isEmpty()) "Failed" else "Success", detail)
    }
    return listOf(
        measure("Android system resolver") {
            val addresses = InetAddress.getAllByName(host)
            addresses.joinToString { it.hostAddress.substringBefore("%") }
        },
        measure("Cloudflare DNS-over-HTTPS") { dnsOverHttps("https://cloudflare-dns.com/dns-query", host) },
        measure("Google DNS-over-HTTPS") { dnsOverHttps("https://dns.google/resolve", host) }
    )
}

private fun dnsOverHttps(endpoint: String, host: String): String {
    val encoded = URLEncoder.encode(host, "UTF-8")
    val separator = if (endpoint.contains("?")) "&" else "?"
    val url = if (endpoint.contains("dns-query")) "$endpoint${separator}name=$encoded&type=A" else "$endpoint${separator}name=$encoded&type=A"
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 6000
        connection.readTimeout = 6000
        connection.setRequestProperty("Accept", "application/dns-json")
        val code = connection.responseCode
        if (code !in 200..299) throw java.io.IOException("HTTP $code")
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val answers = json.optJSONArray("Answer")
        if (json.optInt("Status", -1) != 0) throw java.io.IOException("DNS status ${json.optInt("Status")}")
        if (answers == null || answers.length() == 0) "No A record in response"
        else (0 until answers.length()).mapNotNull { answers.optJSONObject(it)?.optString("data") }.joinToString()
    } finally {
        connection.disconnect()
    }
}

@Composable
fun SslTlsCheckerScreen() {
    var host by remember { mutableStateOf("example.com") }
    var port by remember { mutableStateOf("443") }
    var result by remember { mutableStateOf("Enter a hostname and check its HTTPS certificate.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("SSL / TLS Checker", style = MaterialTheme.typography.titleLarge)
        Text("Inspect the publicly presented TLS certificate and hostname validation using Android's trusted HTTPS stack.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(port, { port = it }, label = { Text("Port") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Button(enabled = !loading, onClick = {
            loading = true
            result = "Checking certificate..."
            scope.launch {
                result = withContext(Dispatchers.IO) { inspectTlsCertificate(host.trim(), port.toIntOrNull() ?: 443) }
                loading = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Checking..." else "Check TLS Certificate") }
        Spacer(Modifier.height(10.dp))
        ShareableResult("SSL / TLS Checker", result)
    }
}

private fun inspectTlsCertificate(rawHost: String, port: Int): String {
    val host = rawHost.removePrefix("https://").removePrefix("http://").substringBefore("/").trim()
    if (host.isBlank()) return "Enter a valid hostname."
    if (port !in 1..65535) return "Port must be between 1 and 65535."
    val connection = try {
        (URL("https://$host:$port/").openConnection() as HttpsURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = false
        }
    } catch (e: Exception) {
        return "Could not create HTTPS connection: ${e.message}"
    }
    return try {
        connection.connect()
        val certificates = connection.serverCertificates.filterIsInstance<X509Certificate>()
        if (certificates.isEmpty()) return "The server did not present an X.509 certificate."
        val leaf = certificates.first()
        val now = System.currentTimeMillis()
        val daysLeft = (leaf.notAfter.time - now) / 86_400_000L
        val validity = runCatching { leaf.checkValidity(); "Valid now" }.getOrElse { "Not currently valid: ${it.message}" }
        buildString {
            appendLine("Host: $host:$port")
            appendLine("HTTPS status: ${connection.responseCode}")
            appendLine("Hostname verification: passed by Android HTTPS stack")
            appendLine("TLS cipher: ${connection.cipherSuite}")
            appendLine("Certificate subject: ${leaf.subjectX500Principal.name}")
            appendLine("Issuer: ${leaf.issuerX500Principal.name}")
            appendLine("Valid from: ${leaf.notBefore}")
            appendLine("Expires: ${leaf.notAfter}")
            appendLine("Days until expiry: $daysLeft")
            appendLine("Validity: $validity")
            appendLine("Signature: ${leaf.sigAlgName}")
            appendLine("Chain certificates: ${certificates.size}")
        }.trim()
    } catch (e: Exception) {
        "TLS check failed. The certificate may be untrusted, expired, mismatched, or the service may not support TLS: ${e.message ?: "connection error"}"
    } finally {
        connection.disconnect()
    }
}

@Composable
private fun NewToolInfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
