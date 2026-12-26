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
fun Ipv6CalculatorScreen() {
    var input by remember { mutableStateOf("") }
    val result = remember(input) { Ipv6Logic.calculate(input) }
    Column(Modifier.fillMaxWidth()) {
        Text("IPv6 Calculator", style = MaterialTheme.typography.titleLarge)
        Text("IPv6 address, prefix, network range and address capacity.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            label = { Text("IPv6 Address / Prefix") },
            placeholder = { Text("2001:db8::1/64") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        if (result == null) {
            Text("Enter a valid IPv6 address and prefix from /0 to /128.", color = MaterialTheme.colorScheme.error)
        } else {
            InfoCard("Address details") {
                DetailLine("Compressed", result.address)
                DetailLine("Expanded", result.expanded)
                DetailLine("Prefix", "/${result.prefix}")
                DetailLine("Address type", result.type)
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Network details") {
                DetailLine("Network", "${result.network}/${result.prefix}")
                DetailLine("First address", result.network)
                DetailLine("Last address", result.last)
                DetailLine("Total addresses", result.total)
                DetailLine("/64 subnets", result.subnets64)
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Reverse DNS") { DetailLine("ip6.arpa", result.reverse) }
            Spacer(Modifier.height(8.dp))
            ShareableResult(
                "IPv6 Calculator",
                listOf(
                    "Address: ${result.address}",
                    "Expanded: ${result.expanded}",
                    "Prefix: /${result.prefix}",
                    "Address type: ${result.type}",
                    "Network: ${result.network}/${result.prefix}",
                    "First address: ${result.network}",
                    "Last address: ${result.last}",
                    "Total addresses: ${result.total}",
                    "/64 subnets: ${result.subnets64}",
                    "Reverse DNS: ${result.reverse}"
                ).joinToString("\n")
            )
        }
    }
}
