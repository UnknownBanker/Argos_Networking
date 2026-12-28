package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.text.NumberFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalContext

@Composable
fun ReferenceSubnetScreen() {
    var address by remember { mutableStateOf("") }
    var prefixInput by remember { mutableStateOf("24") }
    var output by remember { mutableStateOf<String?>(null) }
    val prefix = prefixInput.toIntOrNull()
    val validAddress = address.isBlank() || NetLogic.parseIp(address.trim()) != null
    val validPrefix = prefix != null && prefix in 0..32
    val effectiveAddress = address.trim().ifBlank { "192.168.1.1" }
    val preview = if (validAddress && validPrefix) NetLogic.subnetInfo("$effectiveAddress/$prefix") else ""
    val values = refRows(preview).toMap()
    val context = LocalContext.current
    val numberLocale = if (context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE).getString("number_notation", "international") == "indian") Locale("en", "IN") else Locale.US
    val inputError = when {
        address.isNotBlank() && !validAddress -> "Enter a valid IPv4 address."
        prefixInput.isBlank() -> "Enter a prefix from 0 to 32."
        !validPrefix -> "IPv4 prefix must be between 0 and 32."
        else -> null
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("IP ADDRESS / CIDR", RefBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = address,
                ipAddressField = true,
                onValueChange = { address = it; output = null },
                modifier = Modifier.weight(4f),
                singleLine = true,
                label = { Text("IPv4 Address") },
                placeholder = { Text("192.168.1.1") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = address.isNotBlank() && !validAddress
            )
            Text("/")
            OutlinedTextField(
                value = prefixInput,
                onValueChange = { text ->
                    prefixInput = text.filter(Char::isDigit).take(3)
                    output = null
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                label = { Text("CIDR") },
                placeholder = { Text("24") },
                isError = !validPrefix
            )
        }
        inputError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

        RefLabel("QUICK PREFIX", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(8, 16, 24, 30, 32).forEach { value ->
                FilterChip(
                    selected = prefix == value,
                    onClick = { prefixInput = value.toString(); output = null },
                    label = { Text("/$value") }
                )
            }
        }

        if (validAddress && validPrefix) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Subnet Mask")
                        Text(values["Subnet Mask"] ?: "—", fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Network Bits")
                        Text(NumberFormat.getIntegerInstance(numberLocale).format(prefix))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Host Bits")
                        Text(NumberFormat.getIntegerInstance(numberLocale).format(32 - prefix))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Possible Networks")
                        Text(NumberFormat.getIntegerInstance(numberLocale).format(1L shl prefix))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Usable Hosts")
                        Text(formatRefNumber("Usable Hosts", values["Usable Hosts"] ?: values["Hosts"] ?: "—", if (numberLocale == Locale("en", "IN")) "indian" else "international"))
                    }
                }
            }
        }

        RefLabel("PREFIX LENGTH", RefBlue)
        Slider(
            value = (prefix?.takeIf { it in 0..32 } ?: 24).toFloat(),
            onValueChange = { value -> prefixInput = value.toInt().toString(); output = null },
            valueRange = 0f..32f,
            steps = 31
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("/0"); Text("/8"); Text("/16"); Text("/24"); Text("/32")
        }

        RefButton(
            "CALCULATE SUBNET",
            {
                val target = effectiveAddress
                output = if (NetLogic.parseIp(target) == null || prefix == null || prefix !in 0..32) {
                    "Invalid IPv4 address or prefix."
                } else NetLogic.subnetInfo("$target/$prefix")
            },
            enabled = validAddress && validPrefix
        )
        output?.let { RefResult("RESULTS", it) }
    }
}
