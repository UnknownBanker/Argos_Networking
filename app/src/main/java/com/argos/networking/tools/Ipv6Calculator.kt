package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp

@Composable
fun Ipv6CalculatorScreen() {
    var input by remember { mutableStateOf("") }
    val result = remember(input) { Ipv6Logic.calculate(input) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val numberNotation = remember(context) {
        context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
            .getString("number_notation", "international") ?: "international"
    }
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
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                if (input.isNotBlank()) IconButton(onClick = { input = "" }) { AppIcon("close", "Clear IPv6 address") }
            }
        )
        Spacer(Modifier.height(12.dp))
        if (result == null) {
            Text("Enter a valid IPv6 address and prefix from /0 to /128.", color = MaterialTheme.colorScheme.error)
        } else {
            val shareText = listOf(
                "Address: ${result.address}",
                "Expanded: ${result.expanded}",
                "Prefix: /${result.prefix}",
                "Address type: ${result.type}",
                "Network: ${result.network}/${result.prefix}",
                "First address: ${result.network}",
                "Last address: ${result.last}",
                "Total addresses: ${formatRefNumber("Total addresses", result.total, numberNotation)}",
                "/64 subnets: ${formatRefNumber("/64 subnets", result.subnets64, numberNotation)}",
                "Reverse DNS: ${result.reverse}"
            ).joinToString("\n")
            InfoCard("Address details") {
                CopyableIpv6Detail("Compressed", result.address)
                CopyableIpv6Detail("Expanded", result.expanded)
                CopyableIpv6Detail("Prefix", "/${result.prefix}")
                CopyableIpv6Detail("Address type", result.type)
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Network details") {
                CopyableIpv6Detail("Network", "${result.network}/${result.prefix}")
                CopyableIpv6Detail("First address", result.network)
                CopyableIpv6Detail("Last address", result.last)
                CopyableIpv6Detail("Total addresses", result.total, formatRefNumber("Total addresses", result.total, numberNotation))
                CopyableIpv6Detail("/64 subnets", result.subnets64, formatRefNumber("/64 subnets", result.subnets64, numberNotation))
            }
            Spacer(Modifier.height(10.dp))
            InfoCard("Reverse DNS") { CopyableIpv6Detail("ip6.arpa", result.reverse) }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("IPv6 Calculator", shareText))
                    },
                    modifier = Modifier.weight(1f)
                ) { AppIcon("content_copy", "Copy all results"); Spacer(Modifier.width(6.dp)); Text("Copy All") }
                Button(
                    onClick = {
                        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(android.content.Intent.EXTRA_TEXT, shareText)
                            putExtra(android.content.Intent.EXTRA_SUBJECT, "IPv6 Calculator")
                        }
                        context.startActivity(android.content.Intent.createChooser(intent, "Share IPv6 Results"))
                    },
                    modifier = Modifier.weight(1f)
                ) { AppIcon("share", "Share results"); Spacer(Modifier.width(6.dp)); Text("Share") }
            }
        }
    }
}

@Composable
private fun CopyableIpv6Detail(label: String, value: String, displayValue: String = value) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(displayValue, style = MaterialTheme.typography.bodyMedium)
        }
        IconButton(onClick = {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        }) { AppIcon("content_copy", "Copy $label") }
    }
}
