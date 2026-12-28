package com.argos.networking

import android.content.Context
import androidx.compose.ui.platform.LocalContext
import com.argos.networking.tools.support.formatRefNumber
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
fun DnsLookupScreen() {
    val context = LocalContext.current
    val numberNotation = context.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    var host by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Enter a hostname or IP address and tap Lookup.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("DNS Lookup", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Resolve hostnames to IPv4 / IPv6 addresses and inspect reverse names.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname or IP address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(onClick = {
            if (loading) return@ArgosButton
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
                            appendLine("Addresses found: ${formatRefNumber("DNS Addresses", addresses.size.toString(), numberNotation)}")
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
        if (loading) ToolLoadingState("Resolving hostname...")
        else DiagnosticResultCard("DNS lookup results", result)
    }
}
