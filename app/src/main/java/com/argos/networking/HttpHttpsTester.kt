package com.argos.networking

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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets

private data class HttpTestResult(
    val statusCode: Int,
    val statusMessage: String,
    val elapsedMs: Long,
    val responseHeaders: String,
    val responseBody: String
)

@Composable
fun HttpHttpsTesterScreen() {
    var address by remember { mutableStateOf("https://example.com") }
    var method by remember { mutableStateOf("GET") }
    var headers by remember { mutableStateOf("") }
    var requestBody by remember { mutableStateOf("") }
    var timeoutText by remember { mutableStateOf("10000") }
    var result by remember { mutableStateOf<HttpTestResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("HTTP / HTTPS Tester", style = MaterialTheme.typography.titleLarge)
        Text(
            "Send HTTP requests and inspect the response status, headers, body and duration.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Request URL") },
            placeholder = { Text("https://example.com/api") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri)
        )
        Text("Method", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("GET", "POST", "PUT", "DELETE", "HEAD", "OPTIONS").forEach { option ->
                androidx.compose.material3.FilterChip(
                    selected = method == option,
                    onClick = { method = option },
                    label = { Text(option) }
                )
            }
        }
        OutlinedTextField(
            value = headers,
            onValueChange = { headers = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Request headers (one Name: Value per line)") },
            minLines = 2,
            maxLines = 5
        )
        if (method in setOf("POST", "PUT")) {
            OutlinedTextField(
                value = requestBody,
                onValueChange = { requestBody = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Request body") },
                minLines = 3,
                maxLines = 8
            )
        }
        OutlinedTextField(
            value = timeoutText,
            onValueChange = { timeoutText = it.filter(Char::isDigit).take(5) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Timeout (milliseconds)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Button(
            onClick = {
                val cleanUrl = address.trim()
                val parsed = runCatching { URL(cleanUrl) }.getOrNull()
                val timeout = timeoutText.toIntOrNull()
                val headerLines = headers.lineSequence().filter { it.isNotBlank() }.toList()
                val parsedHeaders = headerLines.mapNotNull { line ->
                    val separator = line.indexOf(':')
                    if (separator <= 0) null
                    else line.substring(0, separator).trim() to line.substring(separator + 1).trim()
                }
                val invalidHeader = headerLines.any { line ->
                    val separator = line.indexOf(':')
                    separator <= 0 || line.substring(0, separator).trim().isBlank()
                }
                when {
                    parsed == null || parsed.host.isBlank() || parsed.protocol !in setOf("http", "https") ->
                        error = "Enter a valid HTTP or HTTPS URL."
                    timeout == null || timeout !in 1000..60000 ->
                        error = "Timeout must be between 1000 and 60000 milliseconds."
                    invalidHeader ->
                        error = "Each request header must use the Name: Value format."
                    parsedHeaders.any { header -> header.first.any { it <= ' ' || it == ':' } } ->
                        error = "A request header name is invalid."
                    else -> {
                        error = null
                        result = null
                        loading = true
                        scope.launch {
                            try {
                                val response = withContext(Dispatchers.IO) {
                                    val started = System.nanoTime()
                                    val connection = (parsed.openConnection() as HttpURLConnection).apply {
                                        requestMethod = method
                                        connectTimeout = timeout
                                        readTimeout = timeout
                                        instanceFollowRedirects = true
                                        setRequestProperty("User-Agent", "ArgosNetworking/1.0")
                                        parsedHeaders.forEach { (name, value) -> setRequestProperty(name, value) }
                                    }
                                    try {
                                        if (method in setOf("POST", "PUT")) {
                                            connection.doOutput = true
                                            if (parsedHeaders.none { it.first.equals("Content-Type", true) }) {
                                                connection.setRequestProperty("Content-Type", "text/plain; charset=utf-8")
                                            }
                                            connection.outputStream.use {
                                                it.write(requestBody.toByteArray(StandardCharsets.UTF_8))
                                            }
                                        }
                                        val status = connection.responseCode
                                        val elapsed = (System.nanoTime() - started) / 1_000_000
                                        val responseHeaders = connection.headerFields
                                            .filterKeys { !it.isNullOrBlank() }
                                            .toSortedMap(String.CASE_INSENSITIVE_ORDER)
                                            .entries.joinToString("\n") { (name, values) ->
                                                "$name: ${values.orEmpty().joinToString(", ")}"
                                            }.ifBlank { "No response headers returned." }
                                        val stream = if (status >= 400) connection.errorStream else connection.inputStream
                                        val body = if (method == "HEAD" || stream == null) "" else stream.use {
                                            val output = java.io.ByteArrayOutputStream()
                                            val buffer = ByteArray(4096)
                                            var total = 0
                                            while (total < 65536) {
                                                val count = it.read(buffer, 0, minOf(buffer.size, 65536 - total))
                                                if (count <= 0) break
                                                output.write(buffer, 0, count)
                                                total += count
                                            }
                                            output.toString(StandardCharsets.UTF_8.name()) +
                                                if (total >= 65536) "\n\n[Response body truncated at 64 KiB]" else ""
                                        }
                                        HttpTestResult(status, connection.responseMessage.orEmpty(), elapsed, responseHeaders, body)
                                    } finally {
                                        connection.disconnect()
                                    }
                                }
                                result = response
                            } catch (exception: Exception) {
                                error = "Request failed: ${exception.localizedMessage ?: exception.javaClass.simpleName}"
                            } finally {
                                loading = false
                            }
                        }
                    }
                }
            },
            enabled = !loading,
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (loading) "Sending request..." else "Send Request") }
        if (loading) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CircularProgressIndicator()
                Text("Waiting for server response...")
            }
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        result?.let { response ->
            Text("RESPONSE", style = MaterialTheme.typography.labelLarge)
            Text("HTTP ${response.statusCode} ${response.statusMessage}", style = MaterialTheme.typography.titleMedium)
            Text("Duration: ${response.elapsedMs} ms", style = MaterialTheme.typography.bodySmall)
            Text("Response headers", style = MaterialTheme.typography.titleSmall)
            Text(response.responseHeaders, style = MaterialTheme.typography.bodySmall)
            if (response.responseBody.isNotBlank()) {
                Text("Response body", style = MaterialTheme.typography.titleSmall)
                Text(response.responseBody, style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}
