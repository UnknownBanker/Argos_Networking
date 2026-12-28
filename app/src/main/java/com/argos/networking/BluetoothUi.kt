package com.argos.networking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BtUi {
    var scanning by mutableStateOf(false)
    var status by mutableStateOf("")
    var nearby by mutableStateOf(listOf<BtDevice>())
    var paired by mutableStateOf(listOf<BtDevice>())
}

@Composable
fun BtCard(d: BtDevice) {
    Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.padding(12.dp)) {

            Text(
                d.name ?: "Unknown device",
                style = MaterialTheme.typography.titleSmall
            )

            val signal = d.rssi?.let {
                "\nSignal: $it dBm"
            } ?: ""

            Text(
                "Address: ${d.address}\n" +
                    "Type: ${d.kind}\n" +
                    "Category: ${d.category}\n" +
                    "Brand: ${d.brand ?: "Unknown"}\n" +
                    "Paired: ${if (d.paired) "Yes" else "No"}\n" +
                    "Connected: ${if (d.connected) "Yes" else "No"}" +
                    signal,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}

@Composable
fun BluetoothTab(
    ctx: Context,
    scope: CoroutineScope,
    st: BtUi,
    permissionRefreshKey: Int,
    view: String = "radio",
    onPermissionChanged: () -> Unit
) {
    val numberNotation = remember(ctx) { ctx.getSharedPreferences("argos_settings", Context.MODE_PRIVATE).getString("number_notation", "international") ?: "international" }
    var granted by remember {
        mutableStateOf(BtScanner.hasPermissions(ctx))
    }

    var tick by remember { mutableIntStateOf(0) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        granted = BtScanner.hasPermissions(ctx)
        tick++
        onPermissionChanged()
    }

    val enabled = BtScanner.isEnabled(ctx)

    LaunchedEffect(permissionRefreshKey) {
        granted = BtScanner.hasPermissions(ctx)
    }

    LaunchedEffect(tick, granted, enabled) {
        if (granted && enabled == true) {
            st.paired = withContext(Dispatchers.IO) {
                BtScanner.paired(ctx)
            }
        } else {
            // Never retain paired-device details after permission is revoked
            // or the Bluetooth radio becomes unavailable.
            st.paired = emptyList()
        }
    }

    Text(
        "Bluetooth devices",
        style = MaterialTheme.typography.titleMedium
    )

    Spacer(Modifier.height(8.dp))
    Button(onClick = { tick++ }) { Text("Refresh") }
    Spacer(Modifier.height(8.dp))
    val adapter = if (granted && enabled == true) BtScanner.adapterOf(ctx) else null
    val adapterName = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    ) runCatching { adapter?.name }.getOrNull() else null
    val connectedCount = st.paired.count { it.connected }
    if (view == "radio") {
        Text("BLUETOOTH RADIO INFORMATION", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        ConnectivityInfoTiles(
            listOf(
                "Radio Status" to when (enabled) {
                    true -> "ON"
                    false -> "OFF"
                    null -> "Unavailable"
                },
                "Adapter Name" to (adapterName?.takeIf { it.isNotBlank() } ?: "Unavailable"),
                "Adapter Address" to "Restricted by Android",
                "Bluetooth Version" to "Not exposed by Android",
                "Paired Devices" to if (granted && enabled == true) st.paired.size.toString() else "Unavailable",
                "Connected Devices" to connectedCount.toString(),
                "Discoverability" to "Controlled by system",
                "Radio Capability" to if (ctx.packageManager.hasSystemFeature("android.hardware.bluetooth_le")) "Bluetooth LE supported" else "Classic Bluetooth"
            )
        )
    }

    if (enabled == null) {
        Result("This device has no Bluetooth.")
    } else {

        if (!granted) {

            Text("Bluetooth permission is needed to list and scan devices.")

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    launcher.launch(BtScanner.requiredPermissions())
                }
            ) {
                Text("Grant permission")
            }

        } else if (!enabled) {

            Text("Turn on Bluetooth in your phone settings, then tap Refresh.")

        } else {

            when (view) {
                "saved" -> {
                    Text("Paired devices (${formatRefNumber("Devices", st.paired.size.toString(), numberNotation)})", style = MaterialTheme.typography.titleSmall)
                    if (st.paired.isEmpty()) Result("No paired Bluetooth devices.")
                    st.paired.forEach { BtCard(it) }
                }
                "scanner" -> {
                    Text("Nearby devices", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Button(
                        enabled = !st.scanning,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            st.scanning = true
                            st.nearby = emptyList()
                            st.status = "Scanning for 12 seconds..."
                            scope.launch {
                                try {
                                    val found = BtScanner.scan(ctx) { list -> st.nearby = list }
                                    st.nearby = found
                                    st.status = "Done. Found ${formatRefNumber("Devices", found.size.toString(), numberNotation)} devices."
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    st.status = "Scan failed: ${e.message}"
                                } finally {
                                    st.scanning = false
                                }
                            }
                        }
                    ) { Text(if (st.scanning) "Scanning..." else "Scan nearby devices") }
                    if (st.status.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(st.status)
                    }
                    if (st.scanning && st.nearby.isEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Text("SEARCHING FOR NEARBY DEVICES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        SkeletonDeviceList(3)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "On Android 11 and older, Location must be turned on for Bluetooth scanning. " +
                            "Devices must be in discoverable/advertising mode to be found.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(Modifier.height(8.dp))
                    st.nearby.forEach { BtCard(it) }
                }
                else -> Unit
            }
        }
    }
}
