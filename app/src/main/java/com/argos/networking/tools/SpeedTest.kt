package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.core.content.edit
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt


@Composable
fun SpeedTestScreen() {
    val context = LocalContext.current
    val prefs = remember(context) {
        context.getSharedPreferences("argos_speed_test", android.content.Context.MODE_PRIVATE)
    }
    var result by remember {
        mutableStateOf(
            if (prefs.contains("tested_at")) {
                SpeedTestResult(
                    prefs.getInt("ping", 0),
                    prefs.getFloat("download", 0f).toDouble(),
                    prefs.getFloat("upload", 0f).toDouble(),
                    prefs.getLong("tested_at", 0L)
                )
            } else null
        )
    }
    var running by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Ready to test your internet connection.") }
    var liveDownloadMbps by remember { mutableDoubleStateOf(0.0) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun startTest() {
        if (running) return
        running = true
        error = null
        status = "Checking connection latency..."
        liveDownloadMbps = 0.0
        scope.launch {
            try {
                val tested = runNetworkSpeedTest { stage, speed ->
                    status = stage
                    if (speed != null) liveDownloadMbps = speed
                }
                result = tested
                prefs.edit {
                    putInt("ping", tested.pingMs)
                    putFloat("download", tested.downloadMbps.toFloat())
                    putFloat("upload", tested.uploadMbps.toFloat())
                    putLong("tested_at", tested.testedAt)
                }
                status = "Test completed successfully."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Speed test failed. Please try again."
                status = "Test could not be completed."
            } finally {
                running = false
            }
        }
    }

    Text("Network Speed Test", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    Text(
        "Measure your internet connection using Cloudflare's public speed-test service.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(14.dp))

    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Internet Speed", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            if (result != null || running) {
                val gaugeValue = if (running) liveDownloadMbps else result?.downloadMbps ?: 0.0
                SpeedometerGauge(gaugeValue)
                Text(if (running) "LIVE DOWNLOAD" else "DOWNLOAD SPEED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally))
                Text(
                    "Download  ${String.format(java.util.Locale.US, "%.2f", if (running) liveDownloadMbps else result?.downloadMbps ?: 0.0)} Mbps",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.align(androidx.compose.ui.Alignment.CenterHorizontally)
                )
                Spacer(Modifier.height(10.dp))
            }
            if (result == null && running) {
                SkeletonBlock(Modifier.fillMaxWidth().height(120.dp), 120.dp)
                Spacer(Modifier.height(10.dp))
                SkeletonMetricRow(2)
            } else if (result == null) {
                Text("No speed test results yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SpeedMetric("DOWNLOAD", String.format(java.util.Locale.US, "%.2f", result!!.downloadMbps), "Mbps")
                    SpeedMetric("UPLOAD", String.format(java.util.Locale.US, "%.2f", result!!.uploadMbps), "Mbps")
                }
                HorizontalDivider(Modifier.padding(vertical = 14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SpeedMetric("PING / LATENCY", result!!.pingMs.toString(), "ms")
                    Column {
                        Text("LAST TEST", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            SimpleDateFormat("dd MMM, hh:mm a", java.util.Locale.US).format(Date(result!!.testedAt)),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    if (running) {
        LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
    }
    Text(status, style = MaterialTheme.typography.bodyMedium)
    if (error != null) {
        Spacer(Modifier.height(6.dp))
        Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
    }
    Spacer(Modifier.height(12.dp))
    Button(
        onClick = { startTest() },
        enabled = !running,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (running) "Testing..." else if (result == null) "Start Speed Test" else "Retest")
    }
    Spacer(Modifier.height(10.dp))
    Text(
        "The test uses mobile data or Wi-Fi and transfers about 14 MiB of data (10 MiB download and 4 MiB upload). Mobile data charges may apply. Results may vary with signal strength, server load, and your internet plan. Ping is measured as HTTPS response latency, not ICMP ping.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun SpeedometerGauge(value: Double) {
    val progress = SpeedTestLogic.gaugeProgress(value)
    val track = MaterialTheme.colorScheme.outlineVariant
    val accent = MaterialTheme.colorScheme.secondary
    val needle = MaterialTheme.colorScheme.primary
    Canvas(Modifier.fillMaxWidth().height(142.dp)) {
        val center = Offset(size.width / 2f, size.height * 0.55f)
        val radius = minOf(size.width * 0.42f, size.height * 0.57f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = androidx.compose.ui.geometry.Size(radius * 2f, radius * 2f)
        drawArc(track, 135f, 270f, false, topLeft, arcSize, style = Stroke(12f, cap = StrokeCap.Round))
        drawArc(accent, 135f, 270f * progress, false, topLeft, arcSize, style = Stroke(12f, cap = StrokeCap.Round))
        val angle = Math.toRadians(135.0 + 270.0 * progress)
        val end = Offset(
            center.x + kotlin.math.cos(angle).toFloat() * radius * 0.78f,
            center.y + kotlin.math.sin(angle).toFloat() * radius * 0.78f
        )
        drawLine(needle, center, end, strokeWidth = 4f, cap = StrokeCap.Round)
        drawCircle(needle, radius = 7f, center = center)
    }
}

@Composable
private fun SpeedMetric(label: String, value: String, unit: String) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = androidx.compose.ui.Alignment.Bottom) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.width(4.dp))
            Text(unit, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 5.dp))
        }
    }
}

private suspend fun runNetworkSpeedTest(onStage: (String, Double?) -> Unit): SpeedTestResult =
    withContext(Dispatchers.IO) {
        val baseUrl = "https://speed.cloudflare.com"
        val pingSamples = (1..3).map {
            onStage("Measuring connection latency... ($it/3)", null)
            val connection = (URL("$baseUrl/__down?bytes=0").openConnection() as HttpURLConnection)
            try {
                connection.requestMethod = "GET"
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                connection.useCaches = false
                val started = System.nanoTime()
                val code = connection.responseCode
                if (code !in 200..299) throw java.io.IOException("Speed-test server returned HTTP $code")
                ((System.nanoTime() - started) / 1_000_000.0).roundToInt()
            } finally {
                connection.disconnect()
            }
        }
        val ping = SpeedTestLogic.medianLatency(pingSamples)

        onStage("Measuring download speed...", 0.0)
        val downloadBytes = 10 * 1024 * 1024
        val downloadConnection = (URL("$baseUrl/__down?bytes=$downloadBytes").openConnection() as HttpURLConnection)
        val downloadStart = System.nanoTime()
        val received = try {
            downloadConnection.requestMethod = "GET"
            downloadConnection.connectTimeout = 10000
            downloadConnection.readTimeout = 20000
            downloadConnection.useCaches = false
            val code = downloadConnection.responseCode
            if (code !in 200..299) throw java.io.IOException("Download test failed (HTTP $code)")
            var total = 0L
            var windowBytes = 0L
            var windowStart = System.nanoTime()
            val buffer = ByteArray(64 * 1024)
            downloadConnection.inputStream.use { input ->
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    windowBytes += count
                    val now = System.nanoTime()
                    val windowSeconds = (now - windowStart).coerceAtLeast(1L) / 1_000_000_000.0
                    if (windowSeconds >= 0.25) {
                        onStage("Measuring download speed...", SpeedTestLogic.megabitsPerSecond(windowBytes, (windowSeconds * 1_000_000_000.0).toLong()))
                        windowBytes = 0L
                        windowStart = now
                    }
                }
                if (windowBytes > 0L) {
                    val windowSeconds = (System.nanoTime() - windowStart).coerceAtLeast(1L) / 1_000_000_000.0
                    onStage("Measuring download speed...", SpeedTestLogic.megabitsPerSecond(windowBytes, (windowSeconds * 1_000_000_000.0).toLong()))
                }
            }
            total
        } finally {
            downloadConnection.disconnect()
        }
        val downloadSeconds = ((System.nanoTime() - downloadStart).coerceAtLeast(1L)) / 1_000_000_000.0
        if (received <= 0L) throw java.io.IOException("No download data received")
        val downloadMbps = SpeedTestLogic.megabitsPerSecond(received, (downloadSeconds * 1_000_000_000.0).toLong())

        onStage("Measuring upload speed...", null)
        val uploadBytes = 4 * 1024 * 1024
        val payload = ByteArray(uploadBytes) { (it % 251).toByte() }
        val uploadConnection = (URL("$baseUrl/__up").openConnection() as HttpURLConnection)
        val uploadStart = System.nanoTime()
        try {
            uploadConnection.requestMethod = "POST"
            uploadConnection.doOutput = true
            uploadConnection.connectTimeout = 10000
            uploadConnection.readTimeout = 20000
            uploadConnection.useCaches = false
            uploadConnection.setRequestProperty("Content-Type", "application/octet-stream")
            uploadConnection.setFixedLengthStreamingMode(payload.size)
            uploadConnection.outputStream.use { output -> output.write(payload) }
            val code = uploadConnection.responseCode
            if (code !in 200..299) throw java.io.IOException("Upload test failed (HTTP $code)")
            runCatching { uploadConnection.inputStream.close() }
        } finally {
            uploadConnection.disconnect()
        }
        val uploadSeconds = ((System.nanoTime() - uploadStart).coerceAtLeast(1L)) / 1_000_000_000.0
        val uploadMbps = SpeedTestLogic.megabitsPerSecond(uploadBytes.toLong(), (uploadSeconds * 1_000_000_000.0).toLong())

        SpeedTestResult(ping, downloadMbps, uploadMbps, System.currentTimeMillis())
    }
