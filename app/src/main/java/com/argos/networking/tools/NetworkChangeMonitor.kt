package com.argos.networking

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class NetworkSnapshot(
    val signature: String,
    val title: String,
    val details: List<Pair<String, String>>
)

private data class NetworkChangeEvent(
    val timestamp: Long,
    val title: String,
    val changes: List<String>
)

private object NetworkChangeStore {
    private const val PREFS = "argos_network_changes"
    private const val BASELINE = "baseline"
    private const val EVENTS = "events"

    private fun snapshot(context: Context): NetworkSnapshot? {
        val net = NetScanner.getLocalNet(context) ?: return null
        val details = listOf(
            "Connection" to net.type,
            "Local IP / CIDR" to "${NetLogic.fmt(net.ip)}/${net.prefix}",
            "Gateway" to (net.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"),
            "Interface" to net.ifaceName.ifBlank { "Unavailable" },
            "DNS servers" to net.dns.joinToString().ifBlank { "Unavailable" },
            "Wi-Fi name" to (net.ssid ?: "Unavailable"),
            "BSSID" to (net.bssid ?: "Unavailable")
        )
        val signature = listOf(
            net.type, net.ip.toString(), net.prefix.toString(),
            net.gateway?.toString().orEmpty(), net.ifaceName,
            net.dns.sorted().joinToString(","), net.ssid.orEmpty(), net.bssid.orEmpty()
        ).joinToString("|")
        val title = net.ssid?.takeIf { it.isNotBlank() } ?: "${net.type} network"
        return NetworkSnapshot(signature, title, details)
    }

    fun sample(context: Context): Pair<NetworkSnapshot?, List<NetworkChangeEvent>> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val current = snapshot(context)
        val previousRaw = prefs.getString(BASELINE, null)
        if (current != null) {
            if (previousRaw == null) {
                prefs.edit { putString(BASELINE, JSONObject().put("signature", current.signature).put("title", current.title).put("details", JSONArray().apply {
                    current.details.forEach { (key, value) -> put(JSONObject().put("key", key).put("value", value)) }
                }).toString()) }
            } else {
                val previous = runCatching { JSONObject(previousRaw) }.getOrNull()
                val previousSignature = previous?.optString("signature").orEmpty()
                if (previousSignature.isNotBlank() && previousSignature != current.signature) {
                    val oldDetails = mutableMapOf<String, String>()
                    val oldArray = previous?.optJSONArray("details") ?: JSONArray()
                    for (i in 0 until oldArray.length()) {
                        val item = oldArray.optJSONObject(i) ?: continue
                        oldDetails[item.optString("key")] = item.optString("value")
                    }
                    val changes = current.details.mapNotNull { (key, value) ->
                        val oldValue = oldDetails[key] ?: return@mapNotNull null
                        if (oldValue != value) "$key: $oldValue → $value" else null
                    }
                    val event = NetworkChangeEvent(
                        System.currentTimeMillis(),
                        "Network changed to ${current.title}",
                        if (changes.isEmpty()) listOf("Network connection details changed.") else changes
                    )
                    val oldEvents = loadEvents(prefs)
                    val updated = (listOf(event) + oldEvents).take(50)
                    prefs.edit { putString(EVENTS, encodeEvents(updated)) }
                    prefs.edit { putString(BASELINE, JSONObject().put("signature", current.signature).put("title", current.title).put("details", JSONArray().apply {
                        current.details.forEach { (key, value) -> put(JSONObject().put("key", key).put("value", value)) }
                    }).toString()) }
                } else if (previousSignature.isBlank()) {
                    prefs.edit { putString(BASELINE, JSONObject().put("signature", current.signature).put("title", current.title).put("details", JSONArray().apply {
                        current.details.forEach { (key, value) -> put(JSONObject().put("key", key).put("value", value)) }
                    }).toString()) }
                }
            }
        }
        return current to loadEvents(prefs)
    }

    private fun loadEvents(prefs: android.content.SharedPreferences): List<NetworkChangeEvent> {
        val raw = prefs.getString(EVENTS, "[]") ?: "[]"
        val array = runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val changes = item.optJSONArray("changes") ?: JSONArray()
                add(NetworkChangeEvent(
                    item.optLong("timestamp"),
                    item.optString("title"),
                    (0 until changes.length()).map { changes.optString(it) }
                ))
            }
        }
    }

    private fun encodeEvents(events: List<NetworkChangeEvent>): String = JSONArray().apply {
        events.forEach { event ->
            put(JSONObject().put("timestamp", event.timestamp).put("title", event.title).put("changes", JSONArray(event.changes)))
        }
    }.toString()

    fun clearEvents(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit { remove(EVENTS) }
    }
}

@Composable
fun NetworkChangeScreen() {
    val context = LocalContext.current.applicationContext
    var refreshKey by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf<NetworkSnapshot?>(null) }
    var events by remember { mutableStateOf<List<NetworkChangeEvent>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf("Checking the current network…") }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val result = withContext(Dispatchers.IO) { NetworkChangeStore.sample(context) }
            snapshot = result.first
            events = result.second
            message = if (result.first == null) "No active IPv4 network is available." else "Network details checked and baseline updated."
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.message ?: "An unexpected error occurred."
        } finally {
            loading = false
        }
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Network Change Monitor", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Keeps a local baseline of your network and records changes when you refresh this screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArgosButton(onClick = { refreshKey++ }, enabled = !loading, modifier = Modifier.weight(1f)) {
                Text(if (loading) "Checking…" else "Check Network")
            }
            OutlinedButton(onClick = {
                NetworkChangeStore.clearEvents(context)
                events = emptyList()
            }, modifier = Modifier.weight(1f)) { Text("Clear History") }
        }
        Spacer(Modifier.height(8.dp))
        when {
            loading -> ToolLoadingState("Checking current network...")
            error != null -> ToolErrorState("Network check failed", error)
            else -> Text(message, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        Text("CURRENT NETWORK", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (snapshot != null) {
            ResultActions(
                text = buildString {
                    appendLine("Current Network: ${snapshot!!.title}")
                    snapshot!!.details.forEach { (label, value) -> appendLine("$label: $value") }
                },
                subject = "Current Network Details"
            )
        }
        if (snapshot == null) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Connect to Wi-Fi, Ethernet, or mobile data to view network details.", Modifier.padding(14.dp))
            }
        } else {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp)) {
                    Text(snapshot!!.title, style = MaterialTheme.typography.titleMedium)
                    snapshot!!.details.forEach { (label, value) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, modifier = Modifier.weight(0.9f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(value, modifier = Modifier.weight(1.1f), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Text("NETWORK CHANGE HISTORY", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (events.isNotEmpty()) {
            ResultActions(
                text = buildString {
                    events.forEach { event ->
                        appendLine(event.title)
                        appendLine(SimpleDateFormat("MMM d, yyyy · hh:mm a", java.util.Locale.US).format(Date(event.timestamp)))
                        event.changes.forEach { change -> appendLine("- $change") }
                        appendLine()
                    }
                },
                subject = "Network Change History"
            )
        }
        if (events.isEmpty()) {
            Card(
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("No network changes recorded yet. The first check saves a baseline; later checks record differences.", Modifier.padding(14.dp), style = MaterialTheme.typography.bodySmall)
            }
        } else {
            events.forEach { event ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Text(event.title, style = MaterialTheme.typography.titleSmall)
                        Text(SimpleDateFormat("MMM d, yyyy · hh:mm a", java.util.Locale.US).format(Date(event.timestamp)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        event.changes.forEach { change ->
                            Text("• $change", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("History is stored only on this device. Checks are manual; this screen does not run continuously or send notifications. Android may hide Wi-Fi name or BSSID unless the required permission and system settings are enabled.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
