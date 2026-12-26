package com.argos.networking

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import java.nio.charset.StandardCharsets
import java.io.File
import java.util.UUID

private const val WIFI_QR_CACHE_MAX_AGE_MS = 24 * 60 * 60 * 1000L

@Composable
fun WifiQrGeneratorScreen() {
    val context = LocalContext.current
    var ssid by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var security by remember { mutableStateOf("WPA") }
    var showPassword by remember { mutableStateOf(false) }
    var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    fun escapeWifi(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\"", "\\\"")
        .replace(":", "\\:")

    fun generate() {
        val cleanSsid = ssid.trim()
        if (cleanSsid.isEmpty()) {
            error = "Enter the Wi-Fi network name (SSID)."
            qrBitmap = null
            return
        }
        if (security != "nopass" && password.isEmpty()) {
            error = "Enter the Wi-Fi password."
            qrBitmap = null
            return
        }
        if (security == "WPA" && password.length < 8) {
            error = "WPA/WPA2 passwords must contain at least 8 characters."
            qrBitmap = null
            return
        }
        val payload = "WIFI:T:$security;S:${escapeWifi(cleanSsid)};P:${if (security == "nopass") "" else escapeWifi(password)};;"
        runCatching {
            val matrix = QRCodeWriter().encode(
                payload,
                BarcodeFormat.QR_CODE,
                768,
                768,
                mapOf(EncodeHintType.MARGIN to 2, EncodeHintType.CHARACTER_SET to StandardCharsets.UTF_8.name())
            )
            val pixels = IntArray(768 * 768) { index ->
                if (matrix[index % 768, index / 768]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            Bitmap.createBitmap(768, 768, Bitmap.Config.ARGB_8888).apply { setPixels(pixels, 0, 768, 0, 0, 768, 768) }
        }.onSuccess {
            qrBitmap = it
            error = null
        }.onFailure {
            qrBitmap = null
            error = "Could not generate the QR code."
        }
    }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("QR WiFi Generator", style = MaterialTheme.typography.titleLarge)
        Text("Create a QR code that compatible devices can scan to join your Wi-Fi network.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(
            value = ssid,
            onValueChange = { ssid = it; qrBitmap = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Wi-Fi Name (SSID)") },
            singleLine = true
        )
        Text("Security", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("WPA", "WEP", "nopass").forEach { type ->
                FilterChip(
                    selected = security == type,
                    onClick = { security = type; qrBitmap = null },
                    label = { Text(if (type == "nopass") "Open" else type) }
                )
            }
        }
        if (security != "nopass") {
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; qrBitmap = null },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Wi-Fi Password") },
                singleLine = true,
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    TextButton(onClick = { showPassword = !showPassword }) {
                        Text(if (showPassword) "Hide" else "Show")
                    }
                }
            )
        }
        ArgosButton(onClick = { generate() }, modifier = Modifier.fillMaxWidth()) {
            Text("GENERATE QR CODE")
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        qrBitmap?.let { bitmap ->
            Card(
                Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Image(bitmap.asImageBitmap(), contentDescription = "Wi-Fi connection QR code", modifier = Modifier.size(240.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(ssid.trim(), style = MaterialTheme.typography.titleMedium)
                    Text(if (security == "nopass") "Open network" else "$security secured", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Scan with the device camera to connect.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        runCatching {
                            val directory = File(context.cacheDir, "shared_reports")
                            check(directory.exists() || directory.mkdirs()) { "Could not create the cache directory." }

                            // Keep old shared QR files only for a bounded period.
                            val now = System.currentTimeMillis()
                            directory.listFiles()
                                ?.filter {
                                    it.isFile && it.name.startsWith("argos_wifi_qr_") &&
                                        now - it.lastModified() > WIFI_QR_CACHE_MAX_AGE_MS
                                }
                                ?.forEach { it.delete() }

                            // Unique names avoid overwriting files another app may still be reading.
                            val file = File(directory, "argos_wifi_qr_${UUID.randomUUID()}.png")
                            file.outputStream().use { output ->
                                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) {
                                    "Could not write the QR image."
                                }
                            }
                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                file
                            )
                            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                clipData = android.content.ClipData.newUri(context.contentResolver, "Wi-Fi QR code", uri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(android.content.Intent.createChooser(intent, "Share Wi-Fi QR code"))
                        }.onFailure {
                            Toast.makeText(context, "Unable to share QR code", Toast.LENGTH_SHORT).show()
                        }
                    }) { AppIcon("share", "Share QR code") }
                }
            }
            Text("The QR code contains your Wi-Fi password. Share it only with people you trust.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}
