package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Locale

@Composable
fun Ipv6CalculatorScreen() {
    var input by remember { mutableStateOf("2001:db8::1/64") }
    val result = remember(input) { Ipv6Logic.calculate(input) }
    Column(Modifier.fillMaxWidth()) {
        Text("IPv6 Calculator", style = MaterialTheme.typography.headlineSmall)
        Text("IPv6 address, prefix, network range and address capacity.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("IPv6 Address / Prefix") },
            placeholder = { Text("2001:db8::1/64") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        if (result == null) {
            Text("Enter a valid IPv6 address and prefix from /0 to /128.", color = MaterialTheme.colorScheme.error)
        } else {
            InfoCard("Address details") {
                DetailLine("Compressed", result.address)
                DetailLine("Expanded", result.expanded)
                DetailLine("Prefix", "/${result.prefix}")
                DetailLine("Address type", result.type)
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Network details") {
                DetailLine("Network", "${result.network}/${result.prefix}")
                DetailLine("First address", result.network)
                DetailLine("Last address", result.last)
                DetailLine("Total addresses", result.total)
                DetailLine("/64 subnets", result.subnets64)
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Reverse DNS") { DetailLine("ip6.arpa", result.reverse) }
            Spacer(Modifier.height(8.dp))
            ShareableResult(
                "IPv6 Calculator",
                listOf(
                    "Address: ${result.address}",
                    "Expanded: ${result.expanded}",
                    "Prefix: /${result.prefix}",
                    "Address type: ${result.type}",
                    "Network: ${result.network}/${result.prefix}",
                    "First address: ${result.network}",
                    "Last address: ${result.last}",
                    "Total addresses: ${result.total}",
                    "/64 subnets: ${result.subnets64}",
                    "Reverse DNS: ${result.reverse}"
                ).joinToString("\n")
            )
        }
    }
}


@Composable
fun DnsLookupScreen() {
    var host by remember { mutableStateOf("example.com") }
    var result by remember { mutableStateOf("Enter a hostname or IP address and tap Lookup.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("DNS Lookup", style = MaterialTheme.typography.headlineSmall)
        Text("Resolve hostnames to IPv4 / IPv6 addresses and inspect reverse names.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname or IP address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            if (loading) return@Button
            loading = true
            result = "Looking up DNS records..."
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    try {
                        val query = host.trim().removePrefix("https://").removePrefix("http://").substringBefore("/")
                        require(query.isNotBlank()) { "Enter a hostname or IP address." }
                        val addresses = InetAddress.getAllByName(query)
                        buildString {
                            appendLine("Host: $query")
                            appendLine("Addresses found: ${addresses.size}")
                            addresses.forEachIndexed { index, address ->
                                appendLine("${index + 1}. ${address.hostAddress.substringBefore("%")}")
                                val reverse = runCatching { address.canonicalHostName }.getOrNull()
                                if (!reverse.isNullOrBlank() && reverse != address.hostAddress) appendLine("   PTR: $reverse")
                            }
                        }.trim()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) { "DNS lookup failed: ${e.message ?: "Unknown error"}" }
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Looking up..." else "Lookup DNS") }
        Spacer(Modifier.height(12.dp))
        DiagnosticResultCard("DNS lookup results", result)
    }
}

@Composable
fun PingScreen() {
    var host by remember { mutableStateOf("1.1.1.1") }
    var result by remember { mutableStateOf("Ready to test reachability.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Ping / Reachability", style = MaterialTheme.typography.headlineSmall)
        Text("Tests ICMP reachability where Android permits it, with a TCP fallback.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname or IP address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            if (loading) return@Button
            loading = true
            result = "Testing..."
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    try {
                        val target = host.trim()
                        require(target.isNotBlank()) { "Enter a hostname or IP address." }
                        val address = InetAddress.getByName(target)
                        val start = System.nanoTime()
                        val icmp = runCatching { address.isReachable(2500) }.getOrDefault(false)
                        val elapsed = (System.nanoTime() - start) / 1_000_000.0
                        if (icmp) "Reply from ${address.hostAddress}\nICMP reachability: success\nResponse time: ${String.format(Locale.US, "%.1f", elapsed)} ms"
                        else {
                            val tcpStart = System.nanoTime()
                            val socket = Socket()
                            val tcp = try { socket.connect(InetSocketAddress(address, 443), 2000); true } catch (_: Exception) { false } finally { runCatching { socket.close() } }
                            val tcpTime = (System.nanoTime() - tcpStart) / 1_000_000.0
                            if (tcp) "Host: ${address.hostAddress}\nICMP: no reply (may be blocked)\nTCP port 443: reachable\nTCP connect time: ${String.format(Locale.US, "%.1f", tcpTime)} ms"
                            else "Host: ${address.hostAddress}\nNo ICMP reply and TCP port 443 did not connect. This does not prove the host is offline; firewalls may block probes."
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) { "Ping failed: ${e.message ?: "Unknown error"}" }
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Testing..." else "Start Ping") }
        Spacer(Modifier.height(12.dp))
        DiagnosticResultCard("Ping results", result)
    }
}

@Composable
fun TracerouteScreen() {
    var host by remember { mutableStateOf("1.1.1.1") }
    var result by remember { mutableStateOf("Traceroute uses Android's system ping with increasing TTL values. Support varies by device.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Traceroute", style = MaterialTheme.typography.headlineSmall)
        Text("Discover intermediate network hops toward a destination (best effort).", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Destination hostname or IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = {
            if (loading) return@Button
            loading = true
            result = "Tracing route..."
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    try {
                        val target = InetAddress.getByName(host.trim()).hostAddress
                        require(target.isNotBlank()) { "Enter a valid destination." }
                        val output = StringBuilder("Destination: $target\n")
                        var reached = false
                        for (ttl in 1..12) {
                            val process = try {
                                ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", "-t", ttl.toString(), target)
                                    .redirectErrorStream(true).start()
                            } catch (e: Exception) {
                                return@withContext "Traceroute is not supported by this Android build: ${e.message ?: "system ping unavailable"}"
                            }
                            val finished = try {
                                withTimeoutOrNull(1800) {
                                    var exited = false
                                    while (!exited) {
                                        currentCoroutineContext().ensureActive()
                                        try {
                                            process.exitValue()
                                            exited = true
                                        } catch (_: IllegalThreadStateException) {
                                            delay(100)
                                        }
                                    }
                                    true
                                } ?: false
                            } catch (e: CancellationException) {
                                process.destroy()
                                throw e
                            }
                            if (!finished) process.destroy()
                            val line = runCatching { process.inputStream.bufferedReader().readText() }.getOrDefault("")
                                .lineSequence().firstOrNull { it.contains("bytes from", true) || it.contains("Time to live", true) || it.contains("unreachable", true) }
                            val hop = when {
                                line == null -> "*  Request timed out"
                                line.contains("bytes from", true) -> line.substringAfter("bytes from").trim().take(100)
                                else -> line.trim().take(100)
                            }
                            output.appendLine("$ttl  $hop")
                            if (line != null && line.contains(target.substringBefore("%"), true) && line.contains("bytes from", true)) { reached = true; break }
                        }
                        if (!reached) output.append("Route may be incomplete: destination was not confirmed within 12 hops.")
                        output.toString().trim()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) { "Traceroute failed: ${e.message ?: "Unknown error"}" }
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Tracing..." else "Start Traceroute") }
        Spacer(Modifier.height(12.dp))
        DiagnosticResultCard("Traceroute results", result)
    }
}

@Composable
private fun DiagnosticResultCard(title: String, result: String) {
    val rows = result.lines().mapNotNull { raw ->
        val line = raw.trim()
        if (line.isBlank()) return@mapNotNull null
        val hop = Regex("^(\\d+)\\s+(.*)$").matchEntire(line)
        val address = Regex("^(\\d+)\\.\\s+(.*)$").matchEntire(line)
        when {
            hop != null -> "Hop ${hop.groupValues[1]}" to hop.groupValues[2]
            address != null -> "Address ${address.groupValues[1]}" to address.groupValues[2]
            line.startsWith("PTR:", true) -> "Reverse DNS (PTR)" to line.substringAfter(":").trim()
            line.startsWith("Traceroute is not supported", true) -> "Status" to line
            line.startsWith("Traceroute failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.startsWith("DNS lookup failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.startsWith("Ping failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.contains(':') && line.indexOf(':') in 1..40 ->
                line.substringBefore(':').trim() to line.substringAfter(':').trim()
            else -> "Details" to line
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    InfoTableCard(rows.ifEmpty { listOf("Status" to "Unavailable") })
}

@Composable
private fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
    }
}
