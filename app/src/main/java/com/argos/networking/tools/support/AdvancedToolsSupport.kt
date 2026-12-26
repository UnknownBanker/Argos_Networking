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
internal fun DiagnosticResultCard(title: String, result: String) {
    val rows = result.lines().mapNotNull { raw ->
        val line = raw.trim()
        if (line.isBlank()) return@mapNotNull null
        val hop = Regex("^(\\d+)\\s+(.*)$").matchEntire(line)
        val address = Regex("^(\\d+)\\.\\s+(.*)$").matchEntire(line)
        when {
            hop != null -> "Hop ${hop.groupValues[1]}" to hop.groupValues[2]
            address != null -> "Address ${address.groupValues[1]}" to address.groupValues[2]
            line.startsWith("PTR:", true) -> "Reverse DNS (PTR)" to line.substringAfter(":").trim()
            line.startsWith("Traceroute is not supported", true) -> "Status" to line
            line.startsWith("Traceroute failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.startsWith("DNS lookup failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.startsWith("Ping failed:", true) -> "Status" to line.substringAfter(":").trim()
            line.contains(':') && line.indexOf(':') in 1..40 ->
                line.substringBefore(':').trim() to line.substringAfter(':').trim()
            else -> "Details" to line
        }
    }
    Spacer(Modifier.height(8.dp))
    Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    InfoTableCard(rows.ifEmpty { listOf("Status" to "Unavailable") })
}

@Composable
internal fun InfoCard(title: String, content: @Composable ColumnScope.() -> Unit) {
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

@Composable
internal fun DetailLine(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}





