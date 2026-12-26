package com.argos.networking


import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun RouterAdminScreen() {
    val context = LocalContext.current
    var gateway by remember { mutableStateOf<String?>(null) }
    var address by remember { mutableStateOf("") }
    LaunchedEffect(context) {
        val detectedGateway = withContext(Dispatchers.IO) {
            runCatching {
                NetScanner.getLocalNet(context)?.gateway?.let { NetLogic.fmt(it) }
            }.getOrNull()
        }
        gateway = detectedGateway
        if (address.isBlank() && detectedGateway != null) {
            address = "https://$detectedGateway"
        }
    }
    var status by remember { mutableStateOf("Detects the default gateway and opens its administration page in your browser.") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Router Admin", style = MaterialTheme.typography.titleLarge)
        Text(
            "Connect to your router's local administration interface. HTTPS is preferred; some routers support only HTTP. Sign-in and available controls are provided by the router itself.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.padding(16.dp)) {
                Text("DETECTED GATEWAY", style = MaterialTheme.typography.labelMedium)
                Spacer(Modifier.height(4.dp))
                Text(gateway ?: "Unavailable", style = MaterialTheme.typography.bodyLarge)
            }
        }
        OutlinedTextField(
            value = address,
            onValueChange = { address = it.trim() },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Router address") },
            placeholder = { Text("https://192.168.1.1") },
            singleLine = true
        )
        ArgosButton(
            onClick = {
                val target = address.trim().let {
                    if (it.startsWith("http://", true) || it.startsWith("https://", true)) it
                    else "https://$it"
                }
                val uri = runCatching { Uri.parse(target) }.getOrNull()
                if (uri == null || uri.host.isNullOrBlank() || uri.scheme !in setOf("http", "https")) {
                    status = "Enter a valid router HTTP or HTTPS address."
                } else {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                    }.onSuccess {
                        status = if (uri.scheme == "https") "Router page opened using HTTPS. If the router does not support HTTPS, change the address to HTTP on your trusted LAN." else "Router page opened using HTTP. HTTP is not encrypted; use it only on a trusted local network."
                    }.onFailure {
                        status = "No browser is available to open this router address."
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Open Router Admin")
        }
        Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
