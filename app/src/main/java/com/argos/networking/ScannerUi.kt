package com.argos.networking

import android.Manifest
import android.content.Context
import android.app.Activity
import android.bluetooth.BluetoothAdapter
import android.net.wifi.WifiManager
import android.telephony.TelephonyManager
import android.content.Intent
import android.content.ClipData
import android.content.ClipboardManager
import android.widget.Toast
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.Network
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun hasPreciseLocationPermission(ctx: Context): Boolean {
    return ContextCompat.checkSelfPermission(
        ctx,
        android.Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
}

private fun isLocationServiceEnabled(ctx: Context): Boolean {
    return try {
        val manager = ctx.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    } catch (_: Exception) {
        false
    }
}

@Composable
fun ScannerScreen(
    devices: List<Device>,
    onDevices: (List<Device>) -> Unit,
    refreshSignal: Int,
    snackbarHostState: SnackbarHostState,
    onNavigate: (String) -> Unit,
    destination: String = "overview"
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    if (destination == "connectivity") {
        ConnectivityTab(devices, onDevices, snackbarHostState)
        return
    }

    var tab by remember { mutableIntStateOf(-1) }
    LaunchedEffect(destination) {
        tab = when (destination) {
            "connectivity" -> -1
            "network_scan" -> 0
            "radio" -> 3
            "tethering" -> 4
            "bluetooth_scan" -> 5
            "saved_devices" -> 6
            else -> -1
        }
    }
    var tick by remember { mutableIntStateOf(0) }

    var phoneGranted by remember {
        mutableStateOf(MobileInfo.hasPhonePerm(ctx))
    }

    var locationGranted by remember {
        mutableStateOf(hasPreciseLocationPermission(ctx))
    }

    var locationEnabled by remember {
        mutableStateOf(isLocationServiceEnabled(ctx))
    }

    var lan by remember { mutableStateOf<LocalNet?>(null) }
    var mobile by remember { mutableStateOf("Mobile network information has not been loaded.") }
    var tethers by remember { mutableStateOf(emptyList<TetherIface>()) }
    var wifiLoaded by remember { mutableStateOf(false) }
    var mobileLoaded by remember { mutableStateOf(false) }
    var bluetoothLoaded by remember { mutableStateOf(false) }
    var tetherLoaded by remember { mutableStateOf(false) }
    var wifiRefreshing by remember { mutableStateOf(false) }
    var mobileRefreshing by remember { mutableStateOf(false) }
    var tetherRefreshing by remember { mutableStateOf(false) }

    val wifi = NetworkScanManager.ui
    val bt = remember { BtUi() }

    val phoneLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { ok ->
        phoneGranted = ok
        tick++
    }

    var localNetworkGranted by remember { mutableStateOf(NetScanner.hasLocalNetworkPermission(ctx)) }

    val localNetworkLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localNetworkGranted = granted || Build.VERSION.SDK_INT < 37
        if (!localNetworkGranted) {
            scope.launch { snackbarHostState.showSnackbar("Allow Local network access to discover devices on this network.") }
        }
    }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        locationGranted = hasPreciseLocationPermission(ctx)
        locationEnabled = isLocationServiceEnabled(ctx)
        tick++
    }

    var pendingBluetoothScan by remember { mutableStateOf(false) }

    val bluetoothEnableLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && BtScanner.isEnabled(ctx) == true) {
            pendingBluetoothScan = true
        } else {
            scope.launch { snackbarHostState.showSnackbar("Bluetooth remains OFF") }
        }
    }

    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        tick++
        if (BtScanner.hasPermissions(ctx)) {
            if (BtScanner.isEnabled(ctx) == true) pendingBluetoothScan = true
            else scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = "Bluetooth is OFF",
                    actionLabel = "Enable",
                    withDismissAction = true
                )
                if (result == SnackbarResult.ActionPerformed) {
                    bluetoothEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                }
            }
        } else {
            scope.launch { snackbarHostState.showSnackbar("Bluetooth permissions are required to scan nearby devices") }
        }
    }

    fun promptEnableBluetooth() {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Bluetooth is OFF",
                actionLabel = "Enable",
                withDismissAction = true
            )
            if (result == SnackbarResult.ActionPerformed) {
                bluetoothEnableLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }
        }
    }

    fun refreshBluetooth() {
        if (BtScanner.adapterOf(ctx) == null) {
            scope.launch { snackbarHostState.showSnackbar("This device has no Bluetooth hardware") }
        } else if (!BtScanner.hasPermissions(ctx)) {
            bluetoothPermissionLauncher.launch(BtScanner.requiredPermissions())
        } else if (BtScanner.isEnabled(ctx) != true) {
            promptEnableBluetooth()
        } else if (!bt.scanning) {
            pendingBluetoothScan = true
        }
    }

    fun refreshWifi() {
        wifiRefreshing = true
        scope.launch {
            try {
                locationGranted = hasPreciseLocationPermission(ctx)
                locationEnabled = isLocationServiceEnabled(ctx)
                val updated = withContext(Dispatchers.IO) {
                    runCatching { NetScanner.getLocalNet(ctx) }.getOrNull()
                }
                val changed = updated?.ip != lan?.ip || updated?.prefix != lan?.prefix ||
                    updated?.gateway != lan?.gateway || updated?.ifaceName != lan?.ifaceName
                lan = updated
                if (changed) {
                    onDevices(emptyList())
                    wifi.status = ""
                }
            } finally {
                wifiLoaded = true
                wifiRefreshing = false
            }
        }
    }

    fun refreshMobile() {
        mobileRefreshing = true
        scope.launch {
            try {
                mobile = withContext(Dispatchers.IO) {
                    runCatching { MobileInfo.describe(ctx) }
                        .getOrDefault("Mobile network information unavailable.")
                }
                phoneGranted = MobileInfo.hasPhonePerm(ctx)
            } finally {
                mobileLoaded = true
                mobileRefreshing = false
            }
        }
    }

    fun refreshTethering() {
        tetherRefreshing = true
        scope.launch {
            try {
                tethers = withContext(Dispatchers.IO) {
                    runCatching { Tethering.detect(ctx) }.getOrDefault(emptyList())
                }
            } finally {
                tetherLoaded = true
                tetherRefreshing = false
            }
        }
    }

    LaunchedEffect(pendingBluetoothScan) {
        if (pendingBluetoothScan) {
            pendingBluetoothScan = false
            bt.scanning = true
            bt.nearby = emptyList()
            bt.status = "Scanning for 12 seconds..."
            try {
                bt.paired = withContext(Dispatchers.IO) { BtScanner.paired(ctx) }
                val found = BtScanner.scan(ctx) { list -> bt.nearby = list }
                bt.nearby = found
                bt.status = "Done. Found ${found.size} devices."
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                bt.status = "Scan failed: ${e.message}"
            } finally {
                bt.scanning = false
            }
        }
    }

    LaunchedEffect(tab) {
        when (tab) {
            0, 1 -> if (!wifiLoaded) refreshWifi()
            2 -> if (!mobileLoaded) refreshMobile()
            3 -> if (!bluetoothLoaded) {
                bluetoothLoaded = true
                refreshBluetooth()
            }
            4 -> if (!tetherLoaded) refreshTethering()
        }
    }

    if (destination == "overview" || destination == "connectivity") {
    if (destination == "overview") {
    Text("Network Scanner", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    QuickToolCard("Network Scan", "Discover devices on the connected network", Modifier.fillMaxWidth()) { onNavigate("network_scan") }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
        QuickToolCard("Scan History", "Previous scan reports", Modifier.weight(1f)) { onNavigate("history") }
        QuickToolCard("Network Map", "Visual device map", Modifier.weight(1f)) { onNavigate("map") }
    }
    Spacer(Modifier.height(8.dp))
    }

    val scannerSections = listOf(
        Triple("Wi-Fi", "LAN device discovery", "wifi"),
        Triple("Mobile Network", "Cellular details", "mobile"),
        Triple("Bluetooth Radio", "Bluetooth radio information", "bluetooth"),
        Triple("Tethering", "Hotspot clients", "tether")
    )

    @Suppress("DEPRECATION")
    val wifiEnabled = runCatching {
        (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager)?.isWifiEnabled
    }.getOrNull()
    val mobileDataEnabled = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED
    ) {
        runCatching {
            (ctx.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager)?.isDataEnabled
        }.getOrNull()
    } else null
    val mobileConnected = mobile.contains("Mobile data: Connected (Active)")
    val bluetoothEnabled = if (BtScanner.hasPermissions(ctx)) BtScanner.isEnabled(ctx) else null

    fun indicatorColor(kind: String): Color = when (kind) {
        "wifi" -> connectivityIndicatorColor(
            enabled = wifiEnabled,
            connected = wifiEnabled == true && lan?.type.equals("Wi-Fi", ignoreCase = true)
        )
        "mobile" -> connectivityIndicatorColor(
            enabled = mobileDataEnabled,
            connected = mobileDataEnabled == true && mobileConnected
        )
        "bluetooth" -> connectivityIndicatorColor(
            enabled = bluetoothEnabled,
            connected = bluetoothEnabled == true && bt.paired.any { it.connected }
        )
        else -> connectivityIndicatorColor(
            enabled = tethers.isNotEmpty(),
            connected = tethers.isNotEmpty()
        )
    }



    if (destination == "connectivity") {
    Text("Connectivity", style = MaterialTheme.typography.titleLarge)
    Spacer(Modifier.height(8.dp))
    Column {
        scannerSections.chunked(2).forEach { rowItems ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEachIndexed { index, item ->
                    val sectionIndex = if (rowItems.size == 1) 2 else
                        scannerSections.indexOf(item)
                    Card(
                        onClick = { if (item.third == "tether") onNavigate("tethering") else tab = sectionIndex + 1 },
                        modifier = Modifier.weight(1f).heightIn(min = 104.dp),
                        colors = androidx.compose.material3.CardDefaults.cardColors(
                            containerColor = if (tab == sectionIndex + 1)
                                MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                ScannerSectionIcon(item.third)
                                Spacer(Modifier.weight(1f))
                                Canvas(Modifier.size(10.dp)) {
                                    drawCircle(indicatorColor(item.third))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(item.first, style = MaterialTheme.typography.titleSmall)
                            Text(item.second, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
        }
    }

    Spacer(Modifier.height(8.dp))

    }
    }

    if (tab >= 0) when (tab) {
        0 -> WifiTab(
            ctx,
            scope,
            lan,
            devices,
            onDevices,
            wifi,
            locationGranted,
            locationEnabled,
            showNetworkInformation = false,
            showScannerControls = true,
            onAllowLocalNetwork = {
                if (Build.VERSION.SDK_INT >= 37 && !localNetworkGranted) {
                    localNetworkLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
                }
            }
        ) {
            locationLauncher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }

        1 -> PullToRefreshBox(
            isRefreshing = wifiRefreshing,
            onRefresh = { refreshWifi() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                WifiTab(
                    ctx, scope, lan, devices, onDevices, wifi, locationGranted, locationEnabled,
                    showNetworkInformation = true, showScannerControls = false,
                    onAllowLocalNetwork = {
                        if (Build.VERSION.SDK_INT >= 37 && !localNetworkGranted) {
                            localNetworkLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
                        }
                    }
                ) {
                    locationLauncher.launch(
                        arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.ACCESS_FINE_LOCATION)
                    )
                }
            }
        }

        2 -> PullToRefreshBox(
            isRefreshing = mobileRefreshing,
            onRefresh = { refreshMobile() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                MobileTab(mobile, phoneGranted) {
                    phoneLauncher.launch(android.Manifest.permission.READ_PHONE_STATE)
                }
            }
        }

        3 -> PullToRefreshBox(
            isRefreshing = bt.scanning,
            onRefresh = { refreshBluetooth() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                BluetoothTab(ctx, scope, bt, tick, view = "radio") { tick++ }
            }
        }

        4 -> PullToRefreshBox(
            isRefreshing = tetherRefreshing,
            onRefresh = { refreshTethering() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) { TetherTab(tethers) }
        }

        5 -> BluetoothTab(ctx, scope, bt, tick, view = "scanner") { tick++ }

        6 -> BluetoothTab(ctx, scope, bt, tick, view = "saved") { tick++ }
    }
}

