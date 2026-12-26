package com.argos.networking
import android.Manifest
import android.content.Context
import android.os.Build
import android.net.wifi.WifiManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder
import java.net.HttpURLConnection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.net.ssl.HttpsURLConnection
import java.security.cert.X509Certificate

@Composable
fun SslTlsCheckerScreen() {
    var host by remember { mutableStateOf("") }
    var port by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Enter a hostname and check its HTTPS certificate.") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("SSL / TLS Checker", style = MaterialTheme.typography.titleLarge)
        Text("Inspect the publicly presented TLS certificate and hostname validation using Android's trusted HTTPS stack.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(host, { host = it }, label = { Text("Hostname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(port, { port = it }, label = { Text("Port") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        ArgosButton(enabled = !loading, onClick = {
            loading = true
            result = "Checking certificate..."
            scope.launch {
                result = withContext(Dispatchers.IO) { inspectTlsCertificate(host.trim(), port.toIntOrNull() ?: 443) }
                loading = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (loading) "Checking..." else "Check TLS Certificate") }
        Spacer(Modifier.height(10.dp))
        if (loading) {
            ToolLoadingState("Checking TLS certificate and hostname...")
        } else if (
            result.startsWith("TLS check failed") ||
            result.startsWith("Could not create HTTPS connection") ||
            result.startsWith("The server did not present")
        ) {
            ToolErrorState("TLS certificate check failed", result)
            ShareableResult("SSL / TLS Checker", result)
        } else {
            ShareableResult("SSL / TLS Checker", result)
        }
    }
}
