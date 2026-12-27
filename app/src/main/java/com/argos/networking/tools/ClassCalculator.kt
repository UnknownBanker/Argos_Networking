package com.argos.networking

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ReferenceClassScreen() {
    var address by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    val validAddress = NetLogic.parseIp(address.trim()) != null
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("IP ADDRESS", RefBlue)
        OutlinedTextField(
            value = address,
            ipAddressField = true,
            onValueChange = { address = it; output = null },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("IPv4 Address") },
            placeholder = { Text("192.168.1.1") },
            isError = address.isNotBlank() && !validAddress
        )
        if (address.isNotBlank() && !validAddress) {
            Text("Enter a valid IPv4 address.", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        RefButton("DETECT IP CLASS", { output = NetLogic.classInfo(address.trim()) }, enabled = validAddress)
        output?.let { RefResult("IP DATA", it) }
    }
}
