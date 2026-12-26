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
fun TracerouteScreen() {
    var host by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Traceroute uses Android's system ping with increasing TTL values. Support varies by device.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Traceroute", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Discover intermediate network hops toward a destination (best effort).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Destination hostname or IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = {
            if (loading) return@ArgosButton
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
        if (loading) ToolLoadingState("Tracing network route...")
        else DiagnosticResultCard("Traceroute results", result)
    }
}
