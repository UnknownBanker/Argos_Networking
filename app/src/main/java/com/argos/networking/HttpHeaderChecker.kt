package com.argos.networking

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

@Composable
fun HttpHeaderCheckerScreen() {
    var address by remember { mutableStateOf("https://example.com") }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("HTTP Header Checker", style = MaterialTheme.typography.titleLarge)
        Text(
            "Send an HTTP request and inspect the response status and headers returned by the server.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Website URL") },
            placeholder = { Text("https://example.com") },
            singleLine = true
        )
        Button(
            onClick = {
                val input = address.trim().let {
                    if (it.startsWith("http://", true) || it.startsWith("https://", true)) it else "https://$it"
                }
                val parsed = runCatching { URL(input) }.getOrNull()
                if (parsed == null || parsed.host.isBlank() || parsed.protocol !in setOf("http", "https")) {
                    result = "Enter a valid HTTP or HTTPS URL."
                } else {
                    loading = true
                    result = ""
                    scope.launch {
                        result = withContext(Dispatchers.IO) {
                            runCatching {
                                val connection = (parsed.openConnection() as HttpURLConnection).apply {
                                    requestMethod = "GET"
                                    connectTimeout = 10000
                                    readTimeout = 10000
                                    instanceFollowRedirects = true
                                    setRequestProperty("Range", "bytes=0-0")
                                    setRequestProperty("User-Agent", "ArgosNetworking/1.0")
                                }
                                try {
                                    val code = connection.responseCode
                                    val message = connection.responseMessage.orEmpty()
                                    val headers = connection.headerFields
                                        .filterKeys { !it.isNullOrBlank() }
                                        .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                                        .entries
                                        .joinToString("\n\n") { (name, values) ->
                                            "$name: ${values.orEmpty().joinToString(", ")}"
                                        }
                                    "HTTP $code $message\n\n${headers.ifBlank { "No response headers were returned." }}"
                                } finally {
                                    connection.disconnect()
                                }
                            }.getOrElse { error ->
                                "Request failed: ${error.localizedMessage ?: error.javaClass.simpleName}"
                            }
                        }
                        loading = false
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (loading) "Checking..." else "Check Headers")
        }
        if (loading) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Connecting to server...")
            }
        }
        if (result.isNotBlank()) {
            Text("RESPONSE", style = MaterialTheme.typography.labelLarge)
            Text(
                result,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}
