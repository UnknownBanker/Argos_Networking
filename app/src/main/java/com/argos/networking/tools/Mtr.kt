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
fun MtrScreen() {
    var host by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Repeated TTL-limited probes estimate per-hop latency and ICMP reply loss.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("MTR", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Repeated route probes. Routers may rate-limit or block ICMP; missing replies do not always indicate forwarded traffic loss.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Destination hostname or IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = {
            if (loading) return@ArgosButton
            val destination = host.trim()
            if (destination.isBlank()) { result = "Enter a destination hostname or IP."; return@ArgosButton }
            loading = true
            result = "Running MTR probes..."
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    try {
                        val target = InetAddress.getByName(destination).hostAddress
                        val output = StringBuilder("Destination: $target\nProbes per hop: 3\n\n")
                        var reached = false
                        for (ttl in 1..10) {
                            currentCoroutineContext().ensureActive()
                            var hopAddress: String? = null
                            val times = mutableListOf<Double>()
                            var received = 0
                            repeat(3) {
                                currentCoroutineContext().ensureActive()
                                val process = try {
                                    ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "1", "-t", ttl.toString(), target).redirectErrorStream(true).start()
                                } catch (e: Exception) {
                                    return@withContext "MTR unavailable: system ping with TTL support is not available on this Android build."
                                }
                                val completed = try {
                                    withTimeoutOrNull(1800) {
                                        while (true) {
                                            currentCoroutineContext().ensureActive()
                                            try { process.exitValue(); break } catch (_: IllegalThreadStateException) { delay(75) }
                                        }
                                        true
                                    } ?: false
                                } catch (e: CancellationException) { process.destroy(); throw e }
                                if (!completed) process.destroy()
                                val raw = runCatching { process.inputStream.bufferedReader().readText() }.getOrDefault("")
                                val reply = raw.lineSequence().firstOrNull { it.contains("bytes from", true) || it.contains("time to live", true) }
                                if (reply != null) {
                                    val reachedHop = reply.contains("bytes from", true) || reply.contains("time to live", true)
                                    if (reachedHop) received++
                                    val parsedHop = Regex("bytes from ([^: ]+)", RegexOption.IGNORE_CASE).find(reply)?.groupValues?.getOrNull(1)
                                        ?: Regex("from ([^ ]+)", RegexOption.IGNORE_CASE).find(reply)?.groupValues?.getOrNull(1)
                                    hopAddress = parsedHop ?: hopAddress
                                    Regex("time[=<]([0-9.]+)\\s*ms", RegexOption.IGNORE_CASE).find(reply)?.groupValues?.getOrNull(1)?.toDoubleOrNull()?.let(times::add)
                                    if (hopAddress?.substringBefore("%") == target.substringBefore("%")) reached = true
                                }
                            }
                            val loss = ((3 - received) * 100) / 3
                            val average = if (times.isEmpty()) "—" else String.format(Locale.US, "%.2f ms", times.average())
                            output.appendLine(String.format(Locale.US, "%2d  %-18s  %d/3  %d%%  %s", ttl, hopAddress ?: "*", received, loss, average))
                            if (reached) break
                        }
                        output.append("\nICMP response loss may reflect router rate limiting, not end-to-end packet loss.")
                        output.toString().trim()
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { "MTR failed: ${e.localizedMessage ?: e.javaClass.simpleName}" }
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Measuring..." else "Start MTR") }
        Spacer(Modifier.height(12.dp))
        if (loading) ToolLoadingState("Running repeated route probes...")
        else DiagnosticResultCard("MTR results", result)
    }
}
