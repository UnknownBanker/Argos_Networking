package com.argos.networking

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NetworkHealthResult(
    val network: LocalNet?,
    val internetValidated: Boolean,
    val gatewayResponded: Boolean?,
    val dnsResolved: Boolean,
    val checkedAt: Long
)

private suspend fun runNetworkHealthCheck(context: Context): NetworkHealthResult =
    withContext(Dispatchers.IO) {
        val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = connectivity.activeNetwork
        val capabilities = active?.let { connectivity.getNetworkCapabilities(it) }
        val validated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        val network = runCatching { NetScanner.getLocalNet(context) }.getOrNull()
        val gatewayResponded = network?.gateway?.let { gateway ->
            runCatching { InetAddress.getByName(NetLogic.fmt(gateway)).isReachable(900) }.getOrNull()
        }

        val dnsResolved = withTimeoutOrNull(2500) {
            withContext(Dispatchers.IO) {
                runCatching { InetAddress.getAllByName("example.com").isNotEmpty() }.getOrDefault(false)
            }
        } ?: false

        NetworkHealthResult(network, validated, gatewayResponded, dnsResolved, System.currentTimeMillis())
    }

@Composable
fun NetworkHealthScreen() {
    val context = LocalContext.current.applicationContext
    var refreshKey by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<NetworkHealthResult?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            result = runNetworkHealthCheck(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "Unable to complete the network check."
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Network Health Check", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text(
            "Run a quick check of Android's internet status, your local gateway, and DNS resolution.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArgosButton(
                onClick = { refreshKey++ },
                enabled = !loading,
                modifier = Modifier.weight(1f)
            ) { Text(if (loading) "Checking…" else "Run Health Check") }
            OutlinedButton(
                onClick = { refreshKey++ },
                enabled = !loading
            ) { Text("Refresh") }
        }
        Spacer(Modifier.height(10.dp))
        if (loading && result == null) {
            Text("CHECKING NETWORK HEALTH", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SkeletonBlock(Modifier.fillMaxWidth(0.34f), 11.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.78f), 18.dp)
                    SkeletonBlock(Modifier.fillMaxWidth(0.52f), 11.dp)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("CONNECTIVITY CHECKS", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            SkeletonHealthCheckRows(3)
            Spacer(Modifier.height(12.dp))
            Text("NETWORK DETAILS", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            SkeletonInfoTable(5)
        }
        error?.let {
            Card(Modifier.fillMaxWidth()) {
                ToolErrorState("Network check failed", it)
            }
        }
        result?.let { check ->
            val network = check.network
            val checksPassed = listOf(
                check.internetValidated,
                check.gatewayResponded == true,
                check.dnsResolved
            ).count { it }
            val summary = when {
                network == null -> "No active IPv4 network detected"
                check.internetValidated && check.dnsResolved -> "Internet and DNS look healthy"
                check.internetValidated -> "Internet validated; DNS lookup needs attention"
                else -> "Internet connectivity is not validated"
            }
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text("OVERALL STATUS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(summary, style = MaterialTheme.typography.titleMedium)
                    Text("$checksPassed of 3 checks responded positively", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text("CONNECTIVITY CHECKS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            HealthCheckRow(
                "Internet access",
                if (check.internetValidated) "Validated by Android" else "Not validated",
                check.internetValidated
            )
            HealthCheckRow(
                "Gateway response",
                when (check.gatewayResponded) {
                    true -> "Responded to reachability probe"
                    false -> "No probe response"
                    null -> "Gateway unavailable"
                },
                check.gatewayResponded == true
            )
            HealthCheckRow(
                "DNS lookup",
                if (check.dnsResolved) "example.com resolved" else "Lookup failed or timed out",
                check.dnsResolved
            )
            Spacer(Modifier.height(12.dp))
            Text("NETWORK DETAILS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            InfoTableCard(
                listOf(
                    "Connection" to (network?.type ?: "Unavailable"),
                    "Local IP / CIDR" to (network?.let { "${NetLogic.fmt(it.ip)}/${it.prefix}" } ?: "Unavailable"),
                    "Gateway" to (network?.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"),
                    "DNS servers" to (network?.dns?.joinToString().orEmpty().ifBlank { "Unavailable" }),
                    "Interface" to (network?.ifaceName?.ifBlank { "Unavailable" } ?: "Unavailable")
                )
            )
            ResultActions(
                text = buildString {
                    appendLine("Network Health: $summary")
                    appendLine("Checks passed: $checksPassed of 3")
                    appendLine("Internet: ${if (check.internetValidated) "Validated" else "Not validated"}")
                    appendLine("Gateway: ${check.gatewayResponded?.toString() ?: "Unavailable"}")
                    appendLine("DNS: ${if (check.dnsResolved) "Resolved" else "Failed or timed out"}")
                    appendLine("Connection: ${network?.type ?: "Unavailable"}")
                    appendLine("Local IP / CIDR: ${network?.let { "${NetLogic.fmt(it.ip)}/${it.prefix}" } ?: "Unavailable"}")
                    appendLine("Gateway IP: ${network?.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"}")
                    appendLine("DNS servers: ${network?.dns?.joinToString().orEmpty().ifBlank { "Unavailable" }}")
                    append("Interface: ${network?.ifaceName?.ifBlank { "Unavailable" } ?: "Unavailable"}")
                },
                subject = "Network Health Report"
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Last checked: ${SimpleDateFormat("MMM d, yyyy · hh:mm:ss a", java.util.Locale.US).format(Date(check.checkedAt))}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            "Note: Gateway probes can be blocked by routers or Android networks even when the gateway is working. A missing probe response is not proof of a fault. Internet status uses Android's validated-network signal; DNS is checked with a standard hostname lookup. Checks run only when this screen is opened or refreshed.",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun HealthCheckRow(title: String, detail: String, passed: Boolean) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                if (passed) "PASS" else "CHECK",
                style = MaterialTheme.typography.labelMedium,
                color = if (passed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
            )
        }
    }
}


