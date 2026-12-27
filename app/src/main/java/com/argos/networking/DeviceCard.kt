package com.argos.networking


import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.IconButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private val REVIEW_PORTS = mapOf(
    21 to "FTP",
    23 to "Telnet",
    445 to "SMB",
    3389 to "Remote Desktop",
    5900 to "VNC",
    7547 to "TR-069"
)

internal fun reviewablePorts(device: Device): List<Pair<Int, String>> =
    device.openPorts.distinct().mapNotNull { port ->
        REVIEW_PORTS[port]?.let { port to it }
    }

@Composable
fun DeviceCard(d: Device, onProfileChanged: () -> Unit = {}, compact: Boolean = false) {
    val ctx = LocalContext.current
    val profileKey = remember(d.mac, d.ip) { DeviceInventoryStore.key(d) }
    var profile by remember(profileKey) { mutableStateOf(DeviceInventoryStore.load(ctx, d)) }
    var detailsOpen by remember { mutableStateOf(false) }
    Card(onClick = { detailsOpen = true }, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(horizontal = if (compact) 12.dp else 10.dp, vertical = if (compact) 10.dp else 8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        profile.customName.ifBlank { d.hostname ?: d.type },
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        NetLogic.fmt(d.ip) + if (compact) "" else " · " + d.type,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    profile.trust.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = when (profile.trust) {
                        "Trusted" -> Color(0xFF16A34A)
                        "Untrusted" -> MaterialTheme.colorScheme.error
                        else -> Color(0xFF64748B)
                    }
                )
            }
            if (!compact) {
                Spacer(Modifier.height(2.dp))
                Text(
                    "Manufacturer: ${d.brand ?: "Unknown"} · MAC: ${d.mac ?: "Unavailable"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Open ports: ${if (d.openPorts.isEmpty()) "None found" else d.openPorts.joinToString(", ")}",
                    style = MaterialTheme.typography.bodySmall
                )
                val reviewPorts = reviewablePorts(d)
                if (reviewPorts.isNotEmpty()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "SECURITY REVIEW: " + reviewPorts.joinToString { "${it.first} (${it.second})" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
    if (detailsOpen) {
        AlertDialog(
            onDismissRequest = { detailsOpen = false },
            title = { Text(profile.customName.ifBlank { d.hostname ?: d.type }) },
            text = {
                Column {
                    OutlinedTextField(value = profile.customName,
                        onValueChange = { profile = profile.copy(customName = it) },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Custom device name") },
                        placeholder = { Text(d.hostname ?: d.type) })
                    Spacer(Modifier.height(8.dp))
                    Text("Trust status", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                        listOf("Unknown", "Trusted", "Untrusted").forEach { option ->
                            FilterChip(selected = profile.trust == option,
                                onClick = { profile = profile.copy(trust = option) },
                                label = { Text(option) })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Status: Detected online")
                    Text("IP Address: ${NetLogic.fmt(d.ip)}")
                    Text("MAC Address: ${d.mac ?: d.macReason ?: "Unavailable"}")
                    Text("Hostname: ${d.hostname ?: "Unavailable"}")
                    Text("Manufacturer: ${d.brand ?: "Unavailable"}")
                    Text("Model: ${d.model ?: "Unavailable"}")
                    Text("Device type: ${d.type}")
                    Text("Wi-Fi Channel (current network): ${d.wifiChannel?.toString() ?: "Unavailable"}")
                    Text("Frequency Band (current network): ${d.frequencyBand ?: "Unavailable"}")
                    Text("These values describe the scanned Wi-Fi network, not an individual client's radio connection.")
                    Text("Gateway: ${if (d.isGateway) "Yes" else "No"}")
                    Text("Open ports: ${if (d.openPorts.isEmpty()) "None detected" else d.openPorts.joinToString(", ")}")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(onClick = {
                            val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("IP Address", NetLogic.fmt(d.ip)))
                            Toast.makeText(ctx, "IP address copied", Toast.LENGTH_SHORT).show()
                        }) { AppIcon("content_copy", "Copy IP") }
                        IconButton(
                            enabled = !d.mac.isNullOrBlank(),
                            onClick = {
                                val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("MAC Address", d.mac.orEmpty()))
                                Toast.makeText(ctx, "MAC address copied", Toast.LENGTH_SHORT).show()
                            }
                        ) { AppIcon("content_copy", "Copy MAC") }
                        TextButton(onClick = {
                            val details = buildString {
                                appendLine("Argos Device Details")
                                appendLine("Name: ${profile.customName.ifBlank { d.hostname ?: d.type }}")
                                appendLine("IP: ${NetLogic.fmt(d.ip)}")
                                appendLine("MAC: ${d.mac ?: d.macReason ?: "Unavailable"}")
                                appendLine("Hostname: ${d.hostname ?: "Unavailable"}")
                                appendLine("Manufacturer: ${d.brand ?: "Unknown"}")
                                appendLine("Model: ${d.model ?: "Unavailable"}")
                                appendLine("Type: ${d.type}")
                                appendLine("Wi-Fi Channel (current network): ${d.wifiChannel ?: "Unavailable"}")
                                appendLine("Frequency Band (current network): ${d.frequencyBand ?: "Unavailable"}")
                                appendLine("Trust: ${profile.trust}")
                                appendLine("Gateway: ${if (d.isGateway) "Yes" else "No"}")
                                appendLine("Open ports: ${d.openPorts.joinToString(", ").ifBlank { "None detected" }}")
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "Argos Device Details")
                                putExtra(Intent.EXTRA_TEXT, details)
                            }
                            ctx.startActivity(Intent.createChooser(intent, "Share device details"))
                        }) { AppIcon("share", "Share device details") }
                    }
                }
            },
            confirmButton = { TextButton(onClick = {
                DeviceInventoryStore.save(ctx, d, profile)
                onProfileChanged()
                detailsOpen = false
            }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { detailsOpen = false }) { Text("Cancel") } }
        )
    }
}
