package com.argos.networking

import com.argos.networking.tools.support.formatRefNumber

import android.content.Context
import androidx.core.content.edit
import java.net.InetAddress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

private data class WatchedDevice(
    val ip: Long,
    val name: String,
    val mac: String,
    val status: String = "Unknown",
    val latencyMs: Long? = null,
    val checkedAt: Long = 0L
)

private data class MonitorEvent(
    val ip: Long,
    val name: String,
    val status: String,
    val timestamp: Long,
    val kind: String = "status",
    val latencyMs: Long? = null
)

private object DeviceMonitorStore {
    private const val PREFS = "argos_device_monitor"
    private const val WATCHED = "watched"
    private const val EVENTS = "events"
    private const val SCAN_SNAPSHOT = "last_scan_snapshot"

    private fun readArray(prefs: android.content.SharedPreferences, key: String): JSONArray {
        val raw = try {
            prefs.getString(key, "[]") ?: "[]"
        } catch (_: ClassCastException) {
            null
        }
        if (raw == null) {
            prefs.edit { remove(key) }
            return JSONArray()
        }
        return try {
            JSONArray(raw)
        } catch (_: org.json.JSONException) {
            prefs.edit { remove(key) }
            JSONArray()
        }
    }

    fun load(context: Context): Pair<List<WatchedDevice>, List<MonitorEvent>> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val watchedJson = readArray(prefs, WATCHED)
        val eventsJson = readArray(prefs, EVENTS)
        val watched = buildList {
            for (i in 0 until watchedJson.length()) {
                val item = watchedJson.optJSONObject(i) ?: continue
                add(WatchedDevice(
                    ip = item.optLong("ip"),
                    name = item.optString("name", "Unknown device"),
                    mac = item.optString("mac", ""),
                    status = item.optString("status", "Unknown"),
                    latencyMs = if (item.has("latency")) item.optLong("latency") else null,
                    checkedAt = item.optLong("checkedAt")
                ))
            }
        }
        val events = buildList {
            for (i in 0 until eventsJson.length()) {
                val item = eventsJson.optJSONObject(i) ?: continue
                add(MonitorEvent(
                    item.optLong("ip"), item.optString("name"), item.optString("status"),
                    item.optLong("timestamp"), item.optString("kind", "status"),
                    if (item.has("latency")) item.optLong("latency") else null
                ))
            }
        }
        return watched to events
    }

    fun recordScan(context: Context, devices: List<Device>): List<MonitorEvent> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val previous = readArray(prefs, SCAN_SNAPSHOT)
        val currentByIp = devices.associateBy { it.ip }
        val previousByIp = buildMap<Long, String> {
            for (i in 0 until previous.length()) {
                val item = previous.optJSONObject(i) ?: continue
                put(item.optLong("ip"), item.optString("name", "Unknown device"))
            }
        }
        val now = System.currentTimeMillis()
        val changes = DeviceMonitorLogic.detectChanges(
            previous = previousByIp,
            current = currentByIp.mapValues { (_, device) ->
                device.hostname ?: device.model ?: device.type
            }
        ).map { change ->
            MonitorEvent(change.ip, change.name, change.status, now, change.kind)
        }
        val snapshot = JSONArray().apply {
            devices.forEach { device ->
                put(JSONObject().apply {
                    put("ip", device.ip)
                    put("name", device.hostname ?: device.model ?: device.type)
                })
            }
        }
        prefs.edit { putString(SCAN_SNAPSHOT, snapshot.toString()) }
        if (changes.isNotEmpty()) {
            val (watched, oldEvents) = load(context)
            save(context, watched, (changes + oldEvents).take(100))
        }
        return load(context).second
    }

    fun save(context: Context, watched: List<WatchedDevice>, events: List<MonitorEvent>) {
        val watchedJson = JSONArray().apply {
            watched.forEach { d -> put(JSONObject().apply {
                put("ip", d.ip); put("name", d.name); put("mac", d.mac); put("status", d.status)
                if (d.latencyMs != null) put("latency", d.latencyMs)
                put("checkedAt", d.checkedAt)
            }) }
        }
        val eventsJson = JSONArray().apply {
            events.take(100).forEach { e -> put(JSONObject().apply {
                put("ip", e.ip); put("name", e.name); put("status", e.status); put("timestamp", e.timestamp)
                put("kind", e.kind); if (e.latencyMs != null) put("latency", e.latencyMs)
            }) }
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(WATCHED, watchedJson.toString())
            putString(EVENTS, eventsJson.toString())
        }
    }
}

private suspend fun probeMonitoredHost(ip: Long): Pair<String, Long?> = withContext(Dispatchers.IO) {
    val address = InetAddress.getByName(NetLogic.fmt(ip))
    coroutineContext.ensureActive()
    val start = System.nanoTime()
    val reachable = try {
        address.isReachable(1200)
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }
    coroutineContext.ensureActive()
    if (reachable) return@withContext "Online" to ((System.nanoTime() - start) / 1_000_000L)

    // Some Android/network combinations block ICMP. A successful TCP handshake
    // to a common service is also a valid sign that the host is reachable.
    for (port in listOf(443, 80, 22, 445, 53, 62078)) {
        coroutineContext.ensureActive()
        val tcpStart = System.nanoTime()
        val connected = try {
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress(address, port), 450)
            }
            true
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
        coroutineContext.ensureActive()
        if (connected) return@withContext "Online" to ((System.nanoTime() - tcpStart) / 1_000_000L)
    }
    "Offline" to null
}

@Composable
fun DeviceMonitoringScreen(devices: List<Device>) {
    val context = LocalContext.current.applicationContext
    val numberNotation = context.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    val initial = remember(context) { DeviceMonitorStore.load(context) }
    var watched by remember { mutableStateOf(initial.first) }
    var events by remember { mutableStateOf(initial.second) }
    var autoMonitor by remember { mutableStateOf(true) }
    var checking by remember { mutableStateOf(false) }
    var lastCycle by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()

    fun persist() = DeviceMonitorStore.save(context, watched, events)

    suspend fun checkDevices() {
        if (checking || watched.isEmpty()) return
        checking = true
        try {
            val snapshot = watched.toList()
            for (item in snapshot) {
                val (status, latency) = probeMonitoredHost(item.ip)
                val now = System.currentTimeMillis()
                val updated = item.copy(status = status, latencyMs = latency, checkedAt = now)
                watched = watched.map { if (it.ip == item.ip) updated else it }
                if (item.status == "Unknown" || item.status != status) {
                    events = (listOf(MonitorEvent(item.ip, item.name, status, now, "status")) + events).take(100)
                }
                if (latency != null) {
                    events = (listOf(MonitorEvent(item.ip, item.name, "Latency sample", now, "latency", latency)) + events).take(100)
                }
                persist()
            }
            lastCycle = System.currentTimeMillis()
        } finally {
            checking = false
        }
    }

    LaunchedEffect(autoMonitor, watched.map { it.ip }) {
        if (autoMonitor && watched.isNotEmpty()) {
            while (isActive) {
                checkDevices()
                delay(15_000)
            }
        }
    }

    LaunchedEffect(devices.map { it.ip }) {
        if (devices.isNotEmpty()) {
            events = DeviceMonitorStore.recordScan(context, devices)
        }
    }

    val available = devices.filter { d -> watched.none { it.ip == d.ip } }
    val onlineCount = watched.count { it.status == "Online" }
    val offlineCount = watched.count { it.status == "Offline" }

    Column(Modifier.fillMaxWidth()) {
        Text("Device Monitoring", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Track selected devices on the current local network. Checks run while this screen is open.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Column { Text("WATCHED", style = MaterialTheme.typography.labelSmall); Text(formatRefNumber("Watched", watched.size.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall) }
                Column { Text("ONLINE", style = MaterialTheme.typography.labelSmall); Text(formatRefNumber("Online", onlineCount.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary) }
                Column { Text("OFFLINE", style = MaterialTheme.typography.labelSmall); Text(formatRefNumber("Offline", offlineCount.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.error) }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Auto monitoring", style = MaterialTheme.typography.titleSmall)
                Text("Every 15 seconds while this screen is open", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = autoMonitor, onCheckedChange = { autoMonitor = it })
        }
        OutlinedButton(onClick = { scope.launch { checkDevices() } }, enabled = !checking && watched.isNotEmpty(), modifier = Modifier.fillMaxWidth()) {
            Text(if (checking) "Checking devices…" else "Check Now")
        }
        if (checking) ToolLoadingState("Checking watched devices...")
        if (lastCycle > 0L) Text("Last check: " + java.text.SimpleDateFormat("hh:mm:ss a", java.util.Locale.US).format(java.util.Date(lastCycle)), style = MaterialTheme.typography.labelSmall)
        Spacer(Modifier.height(12.dp))
        Text("Add devices from latest scan", style = MaterialTheme.typography.titleMedium)
        if (available.isEmpty()) {
            Text(if (devices.isEmpty()) "Run Network Scanner first to discover devices." else "All devices from the latest scan are already in your watchlist.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            available.forEach { device ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(device.hostname ?: device.model ?: device.type, style = MaterialTheme.typography.bodyMedium)
                        Text(NetLogic.fmt(device.ip), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    TextButton(onClick = {
                        val item = WatchedDevice(device.ip, device.hostname ?: device.model ?: device.type, device.mac ?: "")
                        watched = watched + item
                        persist()
                    }) { Text("Add") }
                }
                HorizontalDivider()
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Watchlist", style = MaterialTheme.typography.titleMedium)
        if (watched.isEmpty()) {
            ToolEmptyState("No devices selected yet.", "Add devices from the latest network scan to start monitoring.")
        }
        watched.forEach { item ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (item.status == "Offline") MaterialTheme.colorScheme.error.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                )
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall)
                            Text(NetLogic.fmt(item.ip), style = MaterialTheme.typography.bodySmall)
                        }
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            val statusColor = when (item.status) {
                                "Online" -> MaterialTheme.colorScheme.secondary
                                "Offline" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Canvas(Modifier.size(9.dp)) { drawCircle(statusColor) }
                            Spacer(Modifier.width(6.dp))
                            Text(item.status, color = statusColor)
                        }
                    }
                    Text("Latency: ${item.latencyMs?.let { "${it} ms" } ?: "Unavailable"} · MAC: ${item.mac.ifBlank { "Unavailable" }}", style = MaterialTheme.typography.labelSmall)
                    TextButton(onClick = {
                        watched = watched.filterNot { it.ip == item.ip }
                        persist()
                    }) { Text("Remove") }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("Monitoring insights", style = MaterialTheme.typography.titleMedium)
        val recentChanges = events.count { it.kind == "device_added" || it.kind == "device_missing" }
        val latencySamples = events.count { it.kind == "latency" }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(10.dp)) {
                    Text("DEVICE CHANGES", style = MaterialTheme.typography.labelSmall)
                    Text(formatRefNumber("Device Changes", recentChanges.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall)
                }
            }
            Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(10.dp)) {
                    Text("LATENCY SAMPLES", style = MaterialTheme.typography.labelSmall)
                    Text(formatRefNumber("Latency Samples", latencySamples.toString(), numberNotation), style = MaterialTheme.typography.headlineSmall)
                }
            }
        }
        var historyFilter by remember { mutableStateOf("All") }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Status", "Latency", "Device changes").forEach { filter ->
                FilterChip(selected = historyFilter == filter, onClick = { historyFilter = filter }, label = { Text(filter) })
            }
        }
        val visibleEvents = events.filter { event ->
            when (historyFilter) {
                "Status" -> event.kind == "status"
                "Latency" -> event.kind == "latency"
                "Device changes" -> event.kind == "device_added" || event.kind == "device_missing"
                else -> true
            }
        }
        Text("Monitoring history", style = MaterialTheme.typography.titleMedium)
        if (visibleEvents.isEmpty()) Text("No matching history yet. Run a scan and keep monitoring active to collect data.", style = MaterialTheme.typography.bodySmall)
        visibleEvents.take(30).forEach { event ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${event.name} · ${event.status}", style = MaterialTheme.typography.bodySmall)
                    Text(NetLogic.fmt(event.ip) + if (event.latencyMs != null) " · ${event.latencyMs} ms" else "", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(java.text.SimpleDateFormat("MMM d, hh:mm a", java.util.Locale.US).format(java.util.Date(event.timestamp)), style = MaterialTheme.typography.labelSmall)
            }
            HorizontalDivider()
        }
        Text("Reachability is best-effort: routers may block ping and TCP probes. Offline means no probe answered; it is not proof that a device is powered off. Monitoring pauses when you leave this screen or close the app.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
