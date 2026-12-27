package com.argos.networking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

@Composable
fun ReferenceFlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("24") }
    var count by remember { mutableStateOf("") }
    var byHosts by remember { mutableStateOf(false) }
    var output by remember { mutableStateOf<String?>(null) }
    val validAddress = NetLogic.parseIp(address.trim()) != null
    val prefixValue = prefix.toIntOrNull()
    val validPrefix = prefixValue != null && prefixValue in 0..30
    val validCount = count.toLongOrNull()?.let { it > 0 } == true
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("MAJOR IP ADDRESS", RefBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = address, ipAddressField = true, onValueChange = { address = it; output = null }, modifier = Modifier.weight(4f), singleLine = true, label = { Text("IPv4 Address") }, placeholder = { Text("192.168.1.1") }, isError = address.isNotBlank() && !validAddress)
            Text("/")
            OutlinedTextField(value = prefix, onValueChange = { prefix = it.filter(Char::isDigit).take(2); output = null }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text("CIDR") }, placeholder = { Text("0-30") }, isError = !validPrefix)
        }
        if (address.isNotBlank() && !validAddress) Text("Enter a valid IPv4 address.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        if (!validPrefix) Text("FLSM requires a valid IPv4 prefix from /0 to /30.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)

        RefLabel("ALLOCATION METHOD", RefBlue)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(selected = !byHosts, onClick = { byHosts = false; output = null }, shape = SegmentedButtonDefaults.itemShape(0, 2)) { Text("By Subnets") }
            SegmentedButton(selected = byHosts, onClick = { byHosts = true; output = null }, shape = SegmentedButtonDefaults.itemShape(1, 2)) { Text("By Hosts") }
        }
        OutlinedTextField(
            value = count,
            onValueChange = { count = it.filter(Char::isDigit); output = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            label = { Text(if (byHosts) "Hosts per subnet" else "Number of subnets") },
            placeholder = { Text(if (byHosts) "e.g. 50" else "e.g. 4") },
            isError = count.isNotBlank() && !validCount
        )
        Text(
            if (byHosts) "Every subnet will be sized to support the requested number of hosts."
            else "The requested subnet count is rounded up to the next power of two.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        RefButton(
            "CALCULATE FLSM",
            { output = NetLogic.flsm("$address/$prefix", byHosts, count) },
            enabled = validAddress && validPrefix && validCount
        )
        output?.let { result ->
            if (!Regex("(?m)^#\\d+\\s").containsMatchIn(result)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(result, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.fillMaxWidth().padding(14.dp))
                }
            } else RefFlsmResults(result)
        }
    }
}
