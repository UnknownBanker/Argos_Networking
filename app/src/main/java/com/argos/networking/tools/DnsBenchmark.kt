package com.argos.networking
import android.Manifest
import android.content.Context
import android.os.Build
import android.net.wifi.WifiManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.net.HttpURLConnection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import java.security.cert.X509Certificate

@Composable
fun DnsBenchmarkScreen() {
    var host by remember { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<DnsBenchResult>()) }
    var running by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Compare Android's configured resolver with two public DNS-over-HTTPS endpoints.") }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("DNS Benchmark", style = MaterialTheme.typography.titleLarge)
        Text("Measure lookup response time for the system resolver, Cloudflare DoH and Google DoH.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname to resolve") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        ArgosButton(enabled = !running, onClick = {
            running = true
            status = "Benchmarking DNS resolvers..."
            scope.launch {
                try {
                    val measured = withContext(Dispatchers.IO) { benchmarkDns(host.trim()) }
                    results = measured
                    status = if (measured.any { it.averageMs != null }) "Benchmark complete." else "No resolver returned a successful answer."
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    status = "DNS benchmark failed: ${e.message ?: "Unknown error"}"
                } finally {
                    running = false
                }
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Testing..." else "Run DNS Benchmark") }
        if (running) ToolLoadingState("Benchmarking DNS resolvers...")
        else Text(status, style = MaterialTheme.typography.bodySmall)
        results.forEach { item ->
            Card(
                Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(item.resolver, style = MaterialTheme.typography.titleSmall)
                    Text(item.averageMs?.let { "Average: $it ms" } ?: "No successful response", color = if (item.averageMs == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                    Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("DoH results use HTTPS endpoints and may not match the resolver configured by your network. Each resolver is tested with three requests; network/server load affects results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
