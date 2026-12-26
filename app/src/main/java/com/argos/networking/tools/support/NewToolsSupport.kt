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


internal data class WifiSignalSnapshot(val rssi: Int?, val linkMbps: Int?, val frequencyMhz: Int?, val updatedAt: Long)





internal fun sendWakePacket(rawMac: String, rawBroadcast: String): String {
    val normalized = rawMac.trim().replace('-', ':').uppercase(Locale.US)
    if (!normalized.matches(Regex("([0-9A-F]{2}:){5}[0-9A-F]{2}"))) return "Invalid MAC address. Use AA:BB:CC:DD:EE:FF."
    val macBytes = normalized.split(":").map { it.toInt(16).toByte() }
    val packet = ByteArray(102)
    for (i in 0 until 6) packet[i] = 0xFF.toByte()
    for (i in 0 until 16) macBytes.forEachIndexed { index, byte -> packet[6 + i * 6 + index] = byte }
    return try {
        val target = InetAddress.getByName(rawBroadcast.trim())
        DatagramSocket().use { socket ->
            socket.broadcast = true
            socket.send(DatagramPacket(packet, packet.size, target, 9))
        }
        "Magic packet sent to $normalized via ${target.hostAddress}:9. This confirms packet transmission, not that the device powered on."
    } catch (e: Exception) {
        "Could not send Wake-on-LAN packet: ${e.message ?: "network error"}"
    }
}

internal data class QualitySample(val latencyMs: Long?, val checkedAt: Long)



internal fun measureHttpsLatency(): Long? {
    val connection = runCatching { URL("https://www.cloudflare.com/cdn-cgi/trace").openConnection() as HttpURLConnection }.getOrNull() ?: return null
    return try {
        connection.connectTimeout = 5000
        connection.readTimeout = 5000
        connection.useCaches = false
        val start = System.nanoTime()
        val code = connection.responseCode
        val elapsed = (System.nanoTime() - start) / 1_000_000L
        if (code in 200..399) elapsed else null
    } catch (_: Exception) {
        null
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun QualityMetric(label: String, value: String, modifier: Modifier) {
    Card(
        modifier,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(10.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

internal fun hasWifiScanPermission(context: Context): Boolean {
    val fineLocation = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val nearbyWifi = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(context, Manifest.permission.NEARBY_WIFI_DEVICES) == PackageManager.PERMISSION_GRANTED
    return fineLocation && nearbyWifi
}

internal data class WifiChannelEntry(val ssid: String, val bssid: String, val frequency: Int, val channel: Int, val rssi: Int, val band: String)



internal fun wifiChannel(frequency: Int): Pair<Int, String> = when {
    frequency == 2484 -> 14 to "2.4 GHz"
    frequency == 5935 -> 2 to "6 GHz"
    frequency in 2412..2472 -> ((frequency - 2407) / 5) to "2.4 GHz"
    frequency in 5000..5895 -> ((frequency - 5000) / 5) to "5 GHz"
    frequency in 5955..7115 -> ((frequency - 5950) / 5) to "6 GHz"
    else -> 0 to "Unknown band"
}

internal data class DnsBenchResult(val resolver: String, val averageMs: Long?, val status: String, val detail: String)



internal suspend fun benchmarkDns(host: String): List<DnsBenchResult> {
    if (host.isBlank()) return listOf(DnsBenchResult("Input", null, "Error", "Enter a hostname."))
    suspend fun measure(name: String, request: () -> String): DnsBenchResult {
        val samples = mutableListOf<Long>()
        var detail = ""
        repeat(3) {
            currentCoroutineContext().ensureActive()
            val started = System.nanoTime()
            try {
                detail = request()
                samples += (System.nanoTime() - started) / 1_000_000L
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                detail = e.message ?: "Lookup failed"
            }
        }
        return DnsBenchResult(name, samples.takeIf { it.isNotEmpty() }?.average()?.toLong(), if (samples.isEmpty()) "Failed" else "Success", detail)
    }
    return listOf(
        measure("Android system resolver") {
            val addresses = InetAddress.getAllByName(host)
            addresses.joinToString { it.hostAddress.substringBefore("%") }
        },
        measure("Cloudflare DNS-over-HTTPS") { dnsOverHttps("https://cloudflare-dns.com/dns-query", host) },
        measure("Google DNS-over-HTTPS") { dnsOverHttps("https://dns.google/resolve", host) }
    )
}

internal fun dnsOverHttps(endpoint: String, host: String): String {
    val encoded = URLEncoder.encode(host, "UTF-8")
    val separator = if (endpoint.contains("?")) "&" else "?"
    val url = if (endpoint.contains("dns-query")) "$endpoint${separator}name=$encoded&type=A" else "$endpoint${separator}name=$encoded&type=A"
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 6000
        connection.readTimeout = 6000
        connection.setRequestProperty("Accept", "application/dns-json")
        val code = connection.responseCode
        if (code !in 200..299) throw java.io.IOException("HTTP $code")
        val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        val answers = json.optJSONArray("Answer")
        if (json.optInt("Status", -1) != 0) throw java.io.IOException("DNS status ${json.optInt("Status")}")
        if (answers == null || answers.length() == 0) "No A record in response"
        else (0 until answers.length()).mapNotNull { answers.optJSONObject(it)?.optString("data") }.joinToString()
    } finally {
        connection.disconnect()
    }
}



internal fun inspectTlsCertificate(rawHost: String, port: Int): String {
    val host = rawHost.removePrefix("https://").removePrefix("http://").substringBefore("/").trim()
    if (host.isBlank()) return "Enter a valid hostname."
    if (port !in 1..65535) return "Port must be between 1 and 65535."
    val connection = try {
        (URL("https://$host:$port/").openConnection() as HttpsURLConnection).apply {
            connectTimeout = 8000
            readTimeout = 8000
            instanceFollowRedirects = false
        }
    } catch (e: Exception) {
        return "Could not create HTTPS connection: ${e.message}"
    }
    return try {
        connection.connect()
        val certificates = connection.serverCertificates.filterIsInstance<X509Certificate>()
        if (certificates.isEmpty()) return "The server did not present an X.509 certificate."
        val leaf = certificates.first()
        val now = System.currentTimeMillis()
        val daysLeft = (leaf.notAfter.time - now) / 86_400_000L
        val validity = runCatching { leaf.checkValidity(); "Valid now" }.getOrElse { "Not currently valid: ${it.message}" }
        buildString {
            appendLine("Host: $host:$port")
            appendLine("HTTPS status: ${connection.responseCode}")
            appendLine("Hostname verification: passed by Android HTTPS stack")
            appendLine("TLS cipher: ${connection.cipherSuite}")
            appendLine("Certificate subject: ${leaf.subjectX500Principal.name}")
            appendLine("Issuer: ${leaf.issuerX500Principal.name}")
            appendLine("Valid from: ${leaf.notBefore}")
            appendLine("Expires: ${leaf.notAfter}")
            appendLine("Days until expiry: $daysLeft")
            appendLine("Validity: $validity")
            appendLine("Signature: ${leaf.sigAlgName}")
            appendLine("Chain certificates: ${certificates.size}")
        }.trim()
    } catch (e: Exception) {
        "TLS check failed. The certificate may be untrusted, expired, mismatched, or the service may not support TLS: ${e.message ?: "connection error"}"
    } finally {
        connection.disconnect()
    }
}

@Composable
internal fun NewToolInfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}
