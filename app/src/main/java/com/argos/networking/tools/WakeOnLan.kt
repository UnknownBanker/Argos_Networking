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
fun WakeOnLanScreen() {
    val context = LocalContext.current
    var mac by remember { mutableStateOf("") }
    var broadcast by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("Enter the target device MAC address to send a Wake-on-LAN magic packet.") }
    var sending by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        Text("Wake on LAN", style = MaterialTheme.typography.titleLarge)
        Text("Send a standard magic packet to wake a supported device on your local network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(mac, { mac = it }, label = { Text("Device MAC address") }, placeholder = { Text("AA:BB:CC:DD:EE:FF") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(broadcast, { broadcast = it }, label = { Text("Broadcast address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        ArgosButton(enabled = !sending, onClick = {
            sending = true
            result = "Sending magic packet..."
            scope.launch {
                result = withContext(Dispatchers.IO) { sendWakePacket(mac, broadcast) }
                sending = false
            }
        }, modifier = Modifier.fillMaxWidth()) { Text(if (sending) "Sending..." else "Send Wake Packet") }
        Spacer(Modifier.height(10.dp))
        if (sending) {
            ToolLoadingState("Sending Wake-on-LAN magic packet...")
        } else if (result.startsWith("Could not send Wake-on-LAN packet:")) {
            ToolErrorState("Wake-on-LAN send failed", result.substringAfter(":").trim())
        } else {
            NewToolInfoCard("Result") { Text(result, style = MaterialTheme.typography.bodySmall) }
        }
        Text("The target must support Wake-on-LAN and have it enabled in firmware/operating-system settings. Routers may block broadcast packets; waking devices across subnets is not guaranteed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
