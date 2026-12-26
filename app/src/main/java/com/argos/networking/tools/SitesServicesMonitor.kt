package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL

private data class MonitoredTarget(
    val name: String,
    val address: String,
    val port: Int? = null
)

private data class MonitorResult(
    val target: MonitoredTarget,
    val available: Boolean,
    val latencyMs: Long?,
    val detail: String
)

@Composable
fun SitesServicesMonitorScreen() {
    val targets = remember {
        listOf(
            MonitoredTarget("Google", "https://www.google.com"),
            MonitoredTarget("Cloudflare", "https://www.cloudflare.com"),
            MonitoredTarget("GitHub", "https://github.com"),
            MonitoredTarget("Cloudflare DNS", "1.1.1.1", 53),
            MonitoredTarget("HTTPS Service", "1.1.1.1", 443)
        )
    }
    var results by remember { mutableStateOf(emptyList<MonitorResult>()) }
    var checking by remember { mutableStateOf(false) }
    var host by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("") }
    var customTargets by remember { mutableStateOf(emptyList<MonitoredTarget>()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val allTargets = targets + customTargets

    fun runCheck() {
        if (checking) return
        checking = true
        error = null
        scope.launch {
            results = withContext(Dispatchers.IO) {
                allTargets.map { target -> checkMonitoredTarget(target) }
            }
            checking = false
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Sites & Services Monitor", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        Text(
            "Check website availability and TCP service connectivity from this device.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(14.dp))
        ArgosButton(onClick = { runCheck() }, enabled = !checking, modifier = Modifier.fillMaxWidth()) {
            Text(if (checking) "Checking services..." else "Check All")
        }
        if (checking) ToolLoadingState("Checking monitored websites and TCP services...")
        Spacer(Modifier.height(16.dp))
        Text("Monitored targets", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        allTargets.forEach { target ->
            val result = results.firstOrNull { it.target == target }
            Card(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Column(Modifier.fillMaxWidth().padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(target.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            when {
                                result == null -> "Not checked"
                                result.available -> "Online"
                                else -> "Offline"
                            },
                            color = when {
                                result == null -> MaterialTheme.colorScheme.onSurfaceVariant
                                result.available -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.error
                            }
                        )
                    }
                    Text(
                        if (target.port == null) target.address else "${target.address}:${target.port}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (result != null) {
                        Text(
                            result.detail + (result.latencyMs?.let { " • ${it} ms" } ?: ""),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Add TCP service", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = host,
            onValueChange = { host = it },
            label = { Text("Hostname or IP address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = portText,
            onValueChange = { portText = it.filter(Char::isDigit).take(5) },
            label = { Text("TCP port (1–65535)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                val port = portText.toIntOrNull()
                val cleanHost = host.trim()
                if (cleanHost.isBlank() || port == null || port !in 1..65535) {
                    error = "Enter a valid hostname or IP address and TCP port."
                } else if (allTargets.any { it.address.equals(cleanHost, true) && it.port == port }) {
                    error = "This service is already in the list."
                } else {
                    customTargets = customTargets + MonitoredTarget(cleanHost, cleanHost, port)
                    host = ""
                    error = null
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add Service") }
    }
}

private fun checkMonitoredTarget(target: MonitoredTarget): MonitorResult {
    val start = System.nanoTime()
    return try {
        if (target.port == null) {
            val connection = (URL(target.address).openConnection() as HttpURLConnection).apply {
                requestMethod = "HEAD"
                connectTimeout = 5000
                readTimeout = 5000
                instanceFollowRedirects = true
            }
            try {
                val code = connection.responseCode
                val elapsed = (System.nanoTime() - start) / 1_000_000
                MonitorResult(target, code in 200..499, elapsed, "HTTP $code")
            } finally {
                connection.disconnect()
            }
        } else {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(target.address, target.port), 4000)
            }
            val elapsed = (System.nanoTime() - start) / 1_000_000
            MonitorResult(target, true, elapsed, "TCP connection successful")
        }
    } catch (e: Exception) {
        val elapsed = (System.nanoTime() - start) / 1_000_000
        MonitorResult(target, false, elapsed, e.message ?: "Connection failed")
    }
}
