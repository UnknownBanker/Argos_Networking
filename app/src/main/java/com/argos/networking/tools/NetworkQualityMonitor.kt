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
fun NetworkQualityMonitorScreen() {
    var running by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf(emptyList<QualitySample>()) }
    var status by remember { mutableStateOf("Start monitoring to collect connection-quality samples.") }
    LaunchedEffect(running) {
        if (running) {
            while (isActive) {
                val sample = withContext(Dispatchers.IO) { measureHttpsLatency() }
                samples = (listOf(QualitySample(sample, System.currentTimeMillis())) + samples).take(20)
                status = if (sample == null) "Cloudflare HTTPS check did not complete." else "Connection responded in $sample ms."
                delay(3000)
            }
        }
    }
    val valid = samples.mapNotNull { it.latencyMs }
    val average = if (valid.isEmpty()) null else valid.average().toLong()
    val best = valid.minOrNull()
    val worst = valid.maxOrNull()
    val availability = if (samples.isEmpty()) 0 else valid.size * 100 / samples.size
    Column(Modifier.fillMaxWidth()) {
        Text("Network Quality Monitor", style = MaterialTheme.typography.titleLarge)
        Text("Repeated HTTPS reachability and response-time sampling while this screen is open.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            QualityMetric("AVERAGE", average?.let { "$it ms" } ?: "—", Modifier.weight(1f))
            QualityMetric("BEST", best?.let { "$it ms" } ?: "—", Modifier.weight(1f))
            QualityMetric("WORST", worst?.let { "$it ms" } ?: "—", Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        QualityMetric("SUCCESS RATE", if (samples.isEmpty()) "—" else "$availability%", Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) { Text(if (running) "Stop Monitoring" else "Start Monitoring") }
        OutlinedButton(onClick = { samples = emptyList(); status = "Samples cleared." }, modifier = Modifier.fillMaxWidth()) { Text("Clear Samples") }
        Text(status, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Text("RECENT SAMPLES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        if (samples.isEmpty()) ToolEmptyState("No samples yet.", "Start monitoring to collect connection-quality data.")
        samples.forEachIndexed { index, sample ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("#${index + 1} · " + SimpleDateFormat("hh:mm:ss a", java.util.Locale.US).format(Date(sample.checkedAt)), style = MaterialTheme.typography.bodySmall)
                    Text(sample.latencyMs?.let { "$it ms" } ?: "No response", color = if (sample.latencyMs == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                }
            }
        }
        if (samples.isNotEmpty()) {
            ResultActions(
                text = buildString {
                    appendLine("Network Quality Monitor")
                    appendLine("Average: ${average?.let { "$it ms" } ?: "Unavailable"}")
                    appendLine("Best: ${best?.let { "$it ms" } ?: "Unavailable"}")
                    appendLine("Worst: ${worst?.let { "$it ms" } ?: "Unavailable"}")
                    appendLine("Success rate: $availability%")
                    samples.forEachIndexed { index, sample ->
                        appendLine("#${index + 1}: ${sample.latencyMs?.let { "$it ms" } ?: "No response"} · ${SimpleDateFormat("hh:mm:ss a", java.util.Locale.US).format(Date(sample.checkedAt))}")
                    }
                },
                subject = "Network Quality Report"
            )
        }
        Text("This is an HTTPS response-time indicator, not a guaranteed end-to-end Wi-Fi quality score or ICMP ping. Monitoring stops when you leave this screen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
