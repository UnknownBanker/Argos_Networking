package com.argos.networking


import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder

internal data class IpLookupResult(
    val address: String,
    val type: String,
    val scope: String,
    val country: String,
    val region: String,
    val city: String,
    val postal: String,
    val coordinates: String,
    val timezone: String,
    val isp: String,
    val organization: String,
    val asn: String,
    val hostname: String
)

internal fun isValidIpLiteral(value: String): Boolean {
    val input = value.trim()
    if (input.isEmpty() || input.any { it.isWhitespace() }) return false
    return runCatching {
        if (input.contains(':')) InetAddress.getByName(input).address.size == 16
        else input.matches(Regex("""^(?:[0-9]{1,3}[.]){3}[0-9]{1,3}$""")) &&
            InetAddress.getByName(input).address.size == 4 &&
            input.split('.').all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }
    }.getOrDefault(false)
}

internal fun isNonPublicIp(address: InetAddress): Boolean {
    if (address.isAnyLocalAddress || address.isLoopbackAddress ||
        address.isLinkLocalAddress || address.isSiteLocalAddress || address.isMulticastAddress
    ) return true
    val bytes = address.address.map { it.toInt() and 0xff }
    if (bytes.size == 16) {
        if ((bytes[0] and 0xfe) == 0xfc) return true
        // Documentation-only IPv6 prefix (RFC 3849).
        if (bytes[0] == 0x20 && bytes[1] == 0x01 && bytes[2] == 0x0d && bytes[3] == 0xb8) return true
    }
    if (bytes.size == 4) {
        val first = bytes[0]
        val second = bytes[1]
        val third = bytes[2]
        if (first == 100 && second in 64..127) return true // Shared address space (RFC 6598).
        if (first == 0 || first >= 224) return true
        if (first == 192 && second == 0 && third in setOf(0, 2)) return true
        if (first == 192 && second == 88 && third == 99) return true
        if (first == 198 && second in 18..19) return true // Benchmarking (RFC 2544).
        if (first == 198 && second == 51 && third == 100) return true
        if (first == 203 && second == 0 && third == 113) return true
    }
    return false
}

private fun lookupIpAddress(input: String): IpLookupResult {
    val isCurrentAddress = input.isBlank()
    val address = if (isCurrentAddress) null else InetAddress.getByName(input)
    val type = address?.let { if (it.address.size == 16) "IPv6" else "IPv4" }.orEmpty()
    val scope = address?.let { if (isNonPublicIp(it)) "Private / Reserved" else "Public" }.orEmpty()
    if (address != null && scope != "Public") {
        return IpLookupResult(
            input, type, scope, "Not applicable", "Not applicable", "Not applicable",
            "Unavailable", "Unavailable", "Unavailable", "Unavailable", "Unavailable",
            "Unavailable", address.hostAddress
        )
    }

    val endpoint = if (isCurrentAddress) "https://ipwho.is/" else "https://ipwho.is/${URLEncoder.encode(input, "UTF-8")}"
    val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
        requestMethod = "GET"
        connectTimeout = 10000
        readTimeout = 10000
        setRequestProperty("Accept", "application/json")
        setRequestProperty("User-Agent", "ArgosNetworking/1.0")
    }
    try {
        val status = connection.responseCode
        val stream = if (status in 200..299) connection.inputStream else connection.errorStream
        val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
        if (status !in 200..299) throw IllegalStateException("Lookup service returned HTTP $status.")
        val json = JSONObject(body)
        if (!json.optBoolean("success", false)) {
            throw IllegalArgumentException(json.optString("message").ifBlank { "The IP lookup service could not find this address." })
        }
        val resolvedIp = json.optString("ip", input)
        val resolvedAddress = address ?: InetAddress.getByName(resolvedIp)
        val resolvedType = json.optString("type", if (resolvedAddress.address.size == 16) "IPv6" else "IPv4")
        val resolvedScope = if (isNonPublicIp(resolvedAddress)) "Private / Reserved" else "Public"
        val timezone = json.optJSONObject("timezone")
        val connectionInfo = json.optJSONObject("connection")
        val latitude = json.optString("latitude").takeUnless { it == "null" || it.isBlank() }
        val longitude = json.optString("longitude").takeUnless { it == "null" || it.isBlank() }
        val coordinateText = if (latitude != null && longitude != null) "$latitude, $longitude" else "Unavailable"
        val hostName = runCatching { resolvedAddress.canonicalHostName }
            .getOrNull()?.takeUnless { it == resolvedIp || it == resolvedAddress.hostAddress } ?: "Unavailable"
        return IpLookupResult(
            address = resolvedIp,
            type = resolvedType,
            scope = resolvedScope,
            country = listOf(json.optString("country"), json.optString("country_code"))
                .filter { it.isNotBlank() && it != "null" }.joinToString(" · ").ifBlank { "Unavailable" },
            region = json.optString("region").takeUnless { it == "null" }.orEmpty().ifBlank { "Unavailable" },
            city = json.optString("city").takeUnless { it == "null" }.orEmpty().ifBlank { "Unavailable" },
            postal = json.optString("postal").takeUnless { it == "null" }.orEmpty().ifBlank { "Unavailable" },
            coordinates = coordinateText,
            timezone = listOf(timezone?.optString("id").orEmpty(), timezone?.optString("utc").orEmpty())
                .filter { it.isNotBlank() && it != "null" }.joinToString(" · ").ifBlank { "Unavailable" },
            isp = connectionInfo?.optString("isp").orEmpty().ifBlank { "Unavailable" },
            organization = connectionInfo?.optString("org").orEmpty().ifBlank { "Unavailable" },
            asn = connectionInfo?.optString("asn").orEmpty().ifBlank { "Unavailable" },
            hostname = hostName
        )
    } finally {
        connection.disconnect()
    }
}

@Composable
fun IpAddressLookupScreen() {
    var address by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<IpLookupResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    fun runLookup(value: String, useCurrent: Boolean = false) {
        val input = value.trim()
        if (!useCurrent && !isValidIpLiteral(input)) {
            error = "Enter a valid IPv4 or IPv6 address."
            result = null
            return
        }
        loading = true
        error = null
        result = null
        scope.launch {
            try {
                result = withContext(Dispatchers.IO) { lookupIpAddress(input) }
            } catch (exception: Exception) {
                error = "Lookup failed: ${exception.localizedMessage ?: exception.javaClass.simpleName}"
            } finally {
                loading = false
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("IP Address Lookup", style = MaterialTheme.typography.titleLarge)
        Text(
            "Find public IP network, ISP and approximate location details, or identify private and reserved addresses.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("IPv4 or IPv6 address") },
            placeholder = { Text("e.g. 8.8.8.8 or 2001:4860:4860::8888") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ArgosButton(onClick = { runLookup(address) }, enabled = !loading) { Text("Lookup IP") }
            TextButton(onClick = {
                address = ""
                runLookup("", useCurrent = true)
            }, enabled = !loading) { Text("My Public IP") }
        }
        if (loading) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Looking up IP address...")
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        result?.let { item ->
            Text("LOOKUP RESULT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(item.address, style = MaterialTheme.typography.headlineSmall)
            Text("${item.type} · ${item.scope}", style = MaterialTheme.typography.bodyMedium)
            val shareText = buildString {
                appendLine("IP Address: ${item.address}")
                appendLine("Type: ${item.type}")
                appendLine("Scope: ${item.scope}")
                appendLine("Country: ${item.country}")
                appendLine("Region / State: ${item.region}")
                appendLine("City: ${item.city}")
                appendLine("Postal Code: ${item.postal}")
                appendLine("Coordinates: ${item.coordinates}")
                appendLine("Time Zone: ${item.timezone}")
                appendLine("ISP: ${item.isp}")
                appendLine("Organization: ${item.organization}")
                appendLine("ASN: ${item.asn}")
                append("Hostname: ${item.hostname}")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IconButton(onClick = {
                    val clipboard = context.getSystemService(ClipboardManager::class.java)
                    clipboard.setPrimaryClip(ClipData.newPlainText("IP information", shareText))
                    Toast.makeText(context, "IP information copied", Toast.LENGTH_SHORT).show()
                }) { AppIcon("content_copy", "Copy Details") }
                IconButton(onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "IP Address Details")
                        putExtra(Intent.EXTRA_TEXT, shareText)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share IP details"))
                }) { AppIcon("share", "Share Details") }
            }
            val fields = listOf(
                "Country" to item.country,
                "Region / State" to item.region,
                "City" to item.city,
                "Postal Code" to item.postal,
                "Latitude, Longitude" to item.coordinates,
                "Time Zone" to item.timezone,
                "ISP" to item.isp,
                "Organization" to item.organization,
                "ASN" to item.asn,
                "Reverse DNS / Hostname" to item.hostname
            )
            fields.forEach { (label, value) ->
                Column(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(value, style = MaterialTheme.typography.bodyMedium)
                }
            }
            Text(
                "Location is approximate. Public IP details are provided by ipwho.is; private and reserved IPs are identified locally.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
