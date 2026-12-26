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
fun MtuTestScreen() {
    var host by remember { mutableStateOf("") }
    var minimum by remember { mutableStateOf("") }
    var maximum by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Uses IPv4 ping probes with the Don't Fragment flag. This Android device must support ping -M do.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
        Text("MTU Test", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Find the largest IPv4 ICMP payload that passes with fragmentation prohibited. Add 28 bytes for IPv4 and ICMP headers to estimate path MTU.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Destination hostname or IP") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(minimum, { minimum = it.filter(Char::isDigit).take(4) }, label = { Text("Minimum payload (bytes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(maximum, { maximum = it.filter(Char::isDigit).take(4) }, label = { Text("Maximum payload (bytes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = {
            if (loading) return@ArgosButton
            val lowInput = minimum.toIntOrNull()
            val highInput = maximum.toIntOrNull()
            if (host.isBlank() || lowInput == null || highInput == null || lowInput !in 0..1472 || highInput !in 1..1472 || lowInput >= highInput) {
                result = "Enter a destination and valid payload range (0–1472 bytes, minimum below maximum)."
                return@ArgosButton
            }
            loading = true
            result = "Testing path MTU..."
            scope.launch {
                result = withContext(Dispatchers.IO) {
                    try {
                        val target = InetAddress.getByName(host.trim()).hostAddress
                        suspend fun probe(size: Int): Boolean {
                            currentCoroutineContext().ensureActive()
                            val process = ProcessBuilder("/system/bin/ping", "-c", "1", "-W", "2", "-M", "do", "-s", size.toString(), target).redirectErrorStream(true).start()
                            val completed = withTimeoutOrNull(3000) {
                                while (true) {
                                    currentCoroutineContext().ensureActive()
                                    try { process.exitValue(); break } catch (_: IllegalThreadStateException) { delay(75) }
                                }
                                true
                            } ?: false
                            if (!completed) process.destroy()
                            val raw = runCatching { process.inputStream.bufferedReader().readText() }.getOrDefault("")
                            if (raw.contains("invalid option", true) || raw.contains("unknown option", true) || raw.contains("unrecognized option", true) || raw.contains("usage:", true) && !raw.contains("-M", true)) {
                                throw IllegalStateException("This Android ping implementation does not support DF (-M do); a reliable MTU test cannot run on this device.")
                            }
                            return completed && raw.contains("bytes from", true)
                        }
                        val minPayload = lowInput ?: throw IllegalArgumentException("Invalid minimum payload.")
                        val maxPayload = highInput ?: throw IllegalArgumentException("Invalid maximum payload.")
                        if (!probe(minPayload)) throw IllegalStateException("Minimum payload probe failed. Check connectivity or lower the minimum.")
                        var low = minPayload
                        var high = maxPayload
                        while (low < high) {
                            currentCoroutineContext().ensureActive()
                            val mid = (low + high + 1) / 2
                            if (probe(mid)) low = mid else high = mid - 1
                        }
                        if (!probe(low)) throw IllegalStateException("Final verification failed; path MTU could not be confirmed.")
                        "Destination: $target\nLargest verified ICMP payload: $low bytes\nEstimated IPv4 path MTU: ${low + 28} bytes\nMethod: DF (Don't Fragment) binary search\n\nICMP filtering at the destination can affect the estimate."
                    } catch (e: CancellationException) { throw e }
                    catch (e: Exception) { "MTU test unavailable: ${e.localizedMessage ?: e.javaClass.simpleName}" }
                }
                loading = false
            }
        }, enabled = !loading, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Testing..." else "Find Path MTU") }
        Spacer(Modifier.height(12.dp))
        if (loading) ToolLoadingState("Testing path MTU...")
        else DiagnosticResultCard("MTU test results", result)
    }
}
