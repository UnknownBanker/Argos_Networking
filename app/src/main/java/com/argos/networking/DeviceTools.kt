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
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class SecurityFinding(val port: Int, val service: String, val level: String, val reason: String, val action: String)

private fun securityFindings(ports: List<Int>): List<SecurityFinding> {
    val rules = mapOf(
        22 to SecurityFinding(22, "SSH", "Review", "Remote command-line access is available.", "Disable if unused; otherwise use key-based authentication and restrict trusted devices."),
        53 to SecurityFinding(53, "DNS", "Info", "A DNS service is listening.", "Confirm this is an expected router or DNS service."),
        80 to SecurityFinding(80, "HTTP", "Info", "A web service is listening; encryption is not confirmed by the port alone.", "Use HTTPS for sign-in or sensitive administration."),
        139 to SecurityFinding(139, "NetBIOS", "Review", "Legacy Windows file and name-sharing is available.", "Disable if unused and restrict file sharing to trusted networks."),
        443 to SecurityFinding(443, "HTTPS", "Info", "An HTTPS service is listening.", "Confirm the service and certificate are expected."),
        445 to SecurityFinding(445, "SMB", "Review", "Windows file sharing is reachable on the local network.", "Disable SMB if unused; use strong credentials and restrict access."),
        515 to SecurityFinding(515, "LPD printing", "Caution", "A legacy print service is listening.", "Disable legacy printing if not required."),
        554 to SecurityFinding(554, "RTSP", "Caution", "A streaming service is listening; it may expose camera or media streams.", "Require authentication and disable streaming when unused."),
        631 to SecurityFinding(631, "IPP printing", "Caution", "A network printing service is listening.", "Restrict printer administration to trusted devices."),
        3389 to SecurityFinding(3389, "RDP", "Review", "Remote Desktop access is reachable.", "Disable if unused; otherwise require strong authentication and restrict source devices."),
        5000 to SecurityFinding(5000, "Web / app service", "Caution", "An application or management web service is listening.", "Verify the app, require authentication and restrict LAN access."),
        7000 to SecurityFinding(7000, "Media / app service", "Caution", "A media or application service is listening.", "Verify the service and disable it if unneeded."),
        8008 to SecurityFinding(8008, "Web / media service", "Caution", "A web or media control service is listening.", "Confirm the service is expected and restrict access."),
        8009 to SecurityFinding(8009, "Device control", "Caution", "A device-control service is listening.", "Keep firmware updated and limit access to trusted devices."),
        8060 to SecurityFinding(8060, "Media service", "Caution", "A media service is listening.", "Disable if unused and check authentication settings."),
        8080 to SecurityFinding(8080, "HTTP alternate", "Caution", "An alternate web or administration service is listening.", "Check for an admin interface and require authentication."),
        9100 to SecurityFinding(9100, "Raw printing", "Caution", "A raw printer service is reachable.", "Restrict printer access; disable raw printing if unused."),
        62078 to SecurityFinding(62078, "Device service", "Info", "A device-specific service is listening.", "Confirm it belongs to a trusted device.")
    )
    return ports.distinct().sorted().mapNotNull { rules[it] }
}

private fun securityLevelRank(level: String): Int = when (level) {
    "Review" -> 3
    "Caution" -> 2
    else -> 1
}

@Composable
fun NetworkSecurityScreen(devices: List<Device>, onScanAgain: () -> Unit, onOpenScanner: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var reviewOnly by remember { mutableStateOf(false) }
    var expandedDevices by remember { mutableStateOf(emptySet<Long>()) }

    Text("Network Security Intelligence", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(6.dp))
    Text("A local-network review of services detected in your latest scan. Findings indicate exposure to your LAN, not confirmed vulnerabilities.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))

    if (devices.isEmpty()) {
        if (NetworkScanManager.ui.scanning) {
            Text("ANALYZING NETWORK EXPOSURE", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Spacer(Modifier.height(10.dp))
            SkeletonMetricRow(3)
            Spacer(Modifier.height(10.dp))
            SkeletonDeviceList(3)
        } else {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("No scan data available", style = MaterialTheme.typography.titleMedium)
                    Text("Run a Network Scanner scan first. Insights use detected devices and common TCP ports.")
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = onOpenScanner, modifier = Modifier.fillMaxWidth()) { Text("Open Network Scanner") }
                }
            }
        }
        return
    }

    val findingsByDevice = devices.associateWith { securityFindings(it.openPorts) }
    val reviewDevices = findingsByDevice.filterValues { list -> list.any { it.level == "Review" } }.keys
    val cautionDevices = findingsByDevice.filterValues { list -> list.any { it.level == "Caution" } }.keys
    val totalFindings = findingsByDevice.values.sumOf { it.size }
    val reviewCount = findingsByDevice.values.sumOf { list -> list.count { it.level == "Review" } }
    val affectedCount = findingsByDevice.count { it.value.isNotEmpty() }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
        Column(Modifier.padding(14.dp)) {
            Text("Latest scan overview", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("DEVICES", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(devices.size.toString(), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text("SERVICES", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(totalFindings.toString(), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text("NEEDS REVIEW", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(reviewCount.toString(), style = MaterialTheme.typography.headlineSmall, color = if (reviewCount > 0) colors.error else colors.primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("$affectedCount devices have detected services · ${reviewDevices.size} need review · ${cautionDevices.size} have caution items")
            Text("No common scanned ports found on ${devices.size - affectedCount} devices.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !reviewOnly, onClick = { reviewOnly = false }, label = { Text("All devices") })
        FilterChip(selected = reviewOnly, onClick = { reviewOnly = true }, label = { Text("Needs review (${reviewDevices.size})") })
    }

    val visibleDevices = devices.filter { device ->
        !reviewOnly || findingsByDevice[device].orEmpty().any { it.level == "Review" }
    }.sortedWith(compareByDescending<Device> { findingsByDevice[it].orEmpty().maxOfOrNull { f -> securityLevelRank(f.level) } ?: 0 }.thenBy { it.ip })

    if (visibleDevices.isEmpty()) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("No devices need review", style = MaterialTheme.typography.titleMedium)
                Text("The latest scan did not detect the selected higher-priority services. This does not guarantee that devices are secure.")
            }
        }
    }

    visibleDevices.forEach { device ->
        val findings = findingsByDevice[device].orEmpty()
        val highest = findings.maxOfOrNull { securityLevelRank(it.level) } ?: 0
        val expanded = device.ip in expandedDevices
        val status = when (highest) {
            3 -> "Needs review"
            2 -> "Caution"
            1 -> "Informational"
            else -> "No common ports detected"
        }
        val statusColor = when (highest) {
            3 -> colors.error
            2 -> colors.tertiary
            else -> colors.primary
        }
        Card(onClick = {
            expandedDevices = if (expanded) expandedDevices - device.ip else expandedDevices + device.ip
        }, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            Column(Modifier.padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(device.hostname ?: device.model ?: device.type, style = MaterialTheme.typography.titleSmall)
                        Text(NetLogic.fmt(device.ip), style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    Text(status, style = MaterialTheme.typography.labelMedium, color = statusColor)
                }
                Spacer(Modifier.height(6.dp))
                Text(if (findings.isEmpty()) "No common scanned TCP ports detected" else findings.joinToString(" · ") { "${it.port}/${it.service}" }, style = MaterialTheme.typography.bodySmall)
                if (expanded) {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    if (findings.isEmpty()) {
                        Text("No findings from this common-port scan. Filtered, blocked or unscanned services may not appear here.", style = MaterialTheme.typography.bodySmall)
                    } else {
                        findings.forEach { finding ->
                            val tint = when (finding.level) {
                                "Review" -> colors.error
                                "Caution" -> colors.tertiary
                                else -> colors.primary
                            }
                            Text("${finding.level} · ${finding.port}/${finding.service}", style = MaterialTheme.typography.labelLarge, color = tint)
                            Text(finding.reason, style = MaterialTheme.typography.bodySmall)
                            Text("Suggested action: ${finding.action}", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                    Text("Manufacturer: ${device.brand ?: "Unknown"} · MAC: ${device.mac ?: "Unavailable"}", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                } else {
                    Text("Tap for service details and recommended actions", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Text("Severity guide: Review = remote access or file-sharing service worth checking; Caution = service should be verified and restricted if unnecessary; Info = service detected with no risk conclusion. Port numbers alone cannot confirm a vulnerability.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Text("Coverage is limited to common TCP ports checked by Argos. A port not shown may be filtered, blocked, outside the scan list, or temporarily unavailable.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Button(onClick = onScanAgain, modifier = Modifier.fillMaxWidth()) { Text("Scan Network Again") }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = onOpenScanner, modifier = Modifier.fillMaxWidth()) { Text("Go to Network Scanner") }
}

@Composable
fun WifiMonitoringScreen() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var network by remember(context) {
        mutableStateOf<LocalNet?>(null)
    }
    var lastRefreshed by remember { mutableStateOf("--") }

    fun refreshNetwork() {
        scope.launch {
            val updated = withContext(Dispatchers.IO) {
                runCatching { NetScanner.getLocalNet(context) }.getOrNull()
            }
            network = updated
            lastRefreshed = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(Date())
        }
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
        Text("Live connection details with automatic updates every 5 seconds.")
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            OutlinedButton(onClick = { refreshNetwork() }) { Text("Refresh Now") }
        }
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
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
