package com.argos.networking

import com.argos.networking.tools.support.formatRefNumber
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

@Composable
fun NetworkSecurityScreen(devices: List<Device>, onScanAgain: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current.applicationContext
    val numberNotation = context.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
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
            ToolEmptyState("No scan data available.", "Run a Network Scan first. Insights use detected devices and common TCP ports.")
        }
        return
    }

    val findingsByDevice = devices.associateWith { securityFindings(it.openPorts) }
    val reviewDevices = findingsByDevice.filterValues { list -> list.any { it.level == "Review" } }.keys
    val cautionDevices = findingsByDevice.filterValues { list -> list.any { it.level == "Caution" } }.keys
    val totalFindings = findingsByDevice.values.sumOf { it.size }
    val reviewCount = findingsByDevice.values.sumOf { list -> list.count { it.level == "Review" } }
    val affectedCount = findingsByDevice.count { it.value.isNotEmpty() }

    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = colors.surface)) {
        Column(Modifier.padding(14.dp)) {
            Text("Latest scan overview", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("DEVICES", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(formatRefNumber("Devices", devices.size.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text("SERVICES", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(formatRefNumber("Services", totalFindings.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall)
                }
                Column(Modifier.weight(1f)) {
                    Text("NEEDS REVIEW", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                    Text(formatRefNumber("Needs Review", reviewCount.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall, color = if (reviewCount > 0) colors.error else colors.primary)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("${formatRefNumber("Affected Devices", affectedCount.toString(), numberNotation)} devices have detected services · ${formatRefNumber("Needs Review", reviewDevices.size.toString(), numberNotation)} need review · ${formatRefNumber("Caution Devices", cautionDevices.size.toString(), numberNotation)} have caution items")
            Text("No common scanned ports found on ${formatRefNumber("Unaffected Devices", (devices.size - affectedCount).toString(), numberNotation)} devices.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        }
    }

    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !reviewOnly, onClick = { reviewOnly = false }, label = { Text("All devices") })
        FilterChip(selected = reviewOnly, onClick = { reviewOnly = true }, label = { Text("Needs review (${formatRefNumber("Needs Review", reviewDevices.size.toString(), numberNotation)})") })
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
}
