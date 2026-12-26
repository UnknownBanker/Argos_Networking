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
fun PingScreen() {
    var host by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Ready to test reachability.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Ping / Reachability", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Tests ICMP reachability where Android permits it, with a TCP fallback.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname or IP address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = {
            if (loading) return@ArgosButton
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
        if (loading) ToolLoadingState("Testing host reachability...")
        else DiagnosticResultCard("Ping results", result)
    }
}
