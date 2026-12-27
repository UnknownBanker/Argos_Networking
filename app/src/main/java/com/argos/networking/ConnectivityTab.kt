package com.argos.networking

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ConnectivitySection { WIFI, MOBILE, BLUETOOTH, TETHERING }

@Composable
fun ConnectivityTab(
    devices: List<Device>,
    onDevices: (List<Device>) -> Unit,
    snackbarHostState: SnackbarHostState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf<ConnectivitySection?>(null) }
    BackHandler(enabled = selected != null) { selected = null }
    var lan by remember { mutableStateOf<LocalNet?>(null) }
    var mobileInfo by remember { mutableStateOf("Mobile network information has not been loaded.") }
    var tethers by remember { mutableStateOf(emptyList<TetherIface>()) }
    var wifiRefreshing by remember { mutableStateOf(false) }
    var mobileRefreshing by remember { mutableStateOf(false) }
    var bluetoothRefreshing by remember { mutableStateOf(false) }
    var tetherRefreshing by remember { mutableStateOf(false) }
    var wifiLoaded by remember { mutableStateOf(false) }
    var mobileLoaded by remember { mutableStateOf(false) }
    var bluetoothLoaded by remember { mutableStateOf(false) }
    var tetherLoaded by remember { mutableStateOf(false) }
    var bluetoothTick by remember { mutableIntStateOf(0) }
    var bluetoothView by remember { mutableStateOf("radio") }
    val bluetoothUi = remember { BtUi() }
    var phoneGranted by remember { mutableStateOf(MobileInfo.hasPhonePerm(context)) }
    var locationGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
    }
    var locationEnabled by remember {
        mutableStateOf(runCatching {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) manager?.isLocationEnabled == true
            else manager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                manager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        }.getOrDefault(false))
    }

    val phonePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        phoneGranted = MobileInfo.hasPhonePerm(context)
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        locationEnabled = runCatching {
            val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) manager?.isLocationEnabled == true
            else manager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
                manager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true
        }.getOrDefault(false)
    }

    fun refreshWifi() {
        if (wifiRefreshing) return
        wifiRefreshing = true
        scope.launch {
            try {
                val networkResult = withContext(Dispatchers.IO) {
                    try {
                        Result.success(NetScanner.getLocalNet(context))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure<LocalNet?>(e)
                    }
                }
                networkResult.onSuccess { updated ->
                    val changed = updated?.ip != lan?.ip || updated?.prefix != lan?.prefix ||
                        updated?.gateway != lan?.gateway || updated?.ifaceName != lan?.ifaceName ||
                        updated?.type != lan?.type
                    lan = updated
                    if (changed) {
                        onDevices(emptyList())
                        NetworkScanManager.onNetworkChanged(updated)
                    }
                }.onFailure {
                    snackbarHostState.showSnackbar("Could not refresh Wi-Fi network information. Existing scan results were kept.")
                }
            } finally {
                wifiLoaded = true
                wifiRefreshing = false
            }
        }
    }
    fun refreshMobile() {
        if (mobileRefreshing) return
        mobileRefreshing = true
        scope.launch {
            try {
                val infoResult = withContext(Dispatchers.IO) {
                    try {
                        Result.success(MobileInfo.describe(context))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure<String>(e)
                    }
                }
                infoResult.onSuccess { mobileInfo = it }
                    .onFailure {
                        snackbarHostState.showSnackbar("Could not refresh mobile network information. Previous details were kept.")
                    }
                phoneGranted = MobileInfo.hasPhonePerm(context)
            } finally {
                mobileLoaded = true
                mobileRefreshing = false
            }
        }
    }
    fun refreshBluetooth() {
        if (bluetoothRefreshing || bluetoothUi.scanning) return
        bluetoothTick++
        if (!BtScanner.hasPermissions(context) || BtScanner.isEnabled(context) != true) {
            bluetoothLoaded = true
            return
        }
        if (bluetoothView == "scanner") {
            scope.launch {
                bluetoothRefreshing = true
                bluetoothUi.scanning = true
                bluetoothUi.nearby = emptyList()
                bluetoothUi.status = "Scanning for 12 seconds..."
                try {
                    val found = BtScanner.scan(context) { list -> bluetoothUi.nearby = list }
                    bluetoothUi.nearby = found
                    bluetoothUi.status = "Done. Found ${found.size} devices."
                } catch (e: kotlinx.coroutines.CancellationException) {
                    throw e
                } catch (e: Exception) {
                    bluetoothUi.status = "Scan failed: ${e.message}"
                } finally {
                    bluetoothUi.scanning = false
                    bluetoothRefreshing = false
                    bluetoothLoaded = true
                }
            }
        } else {
            bluetoothLoaded = true
        }
    }
    fun refreshTethering() {
        if (tetherRefreshing) return
        tetherRefreshing = true
        scope.launch {
            try {
                val tetherResult = withContext(Dispatchers.IO) {
                    try {
                        Result.success(Tethering.detect(context))
                    } catch (e: kotlinx.coroutines.CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Result.failure<List<TetherIface>>(e)
                    }
                }
                tetherResult.onSuccess { tethers = it }
                    .onFailure {
                        snackbarHostState.showSnackbar("Could not refresh tethering information. Previous details were kept.")
                    }
            } finally {
                tetherLoaded = true
                tetherRefreshing = false
            }
        }
    }

    val sectionForEffect = selected
    DisposableEffect(sectionForEffect, context) {
        onDispose {
            if (sectionForEffect == ConnectivitySection.MOBILE) {
                MobileInfo.unregisterDisplayCallback(context)
            }
        }
    }

    LaunchedEffect(selected) {
        when (selected) {
            ConnectivitySection.WIFI -> if (!wifiLoaded) refreshWifi()
            // Re-register the telephony display callback whenever this section is reopened.
            // The callback is deliberately unregistered when leaving the section.
            ConnectivitySection.MOBILE -> refreshMobile()
            ConnectivitySection.BLUETOOTH -> if (!bluetoothLoaded) refreshBluetooth()
            ConnectivitySection.TETHERING -> if (!tetherLoaded) refreshTethering()
            null -> Unit
        }
    }

    Column(Modifier.fillMaxSize()) {
        Text("Connectivity", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        if (selected == null) {
            val sections = listOf(
                Triple(ConnectivitySection.WIFI, "Wi-Fi", "LAN and wireless network information"),
                Triple(ConnectivitySection.MOBILE, "Mobile Network", "Cellular connection and signal information"),
                Triple(ConnectivitySection.BLUETOOTH, "Bluetooth", "Radio, nearby scan and paired devices"),
                Triple(ConnectivitySection.TETHERING, "Tethering", "Hotspot and tethering interfaces")
            )
            sections.chunked(2).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    group.forEach { (section, title, description) ->
                        Card(
                            onClick = { selected = section },
                            modifier = Modifier.weight(1f).heightIn(min = 112.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                AppIcon(when (section) { ConnectivitySection.WIFI -> "wifi"; ConnectivitySection.MOBILE -> "signal_cellular_alt"; ConnectivitySection.BLUETOOTH -> "bluetooth"; ConnectivitySection.TETHERING -> "wifi_tethering" }, title)
                                Spacer(Modifier.height(6.dp))
                                Text(title, style = MaterialTheme.typography.titleSmall)
                                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        } else {
            OutlinedButton(onClick = { selected = null }) { Text("Back to Connectivity") }
            Spacer(Modifier.height(8.dp))
            when (selected) {
                ConnectivitySection.WIFI -> PullToRefreshBox(
                    isRefreshing = wifiRefreshing,
                    onRefresh = ::refreshWifi,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        WifiTab(
                            context, scope, lan, devices, onDevices, NetworkScanManager.ui,
                            locationGranted, locationEnabled,
                            showNetworkInformation = true, showScannerControls = false
                        ) {
                            locationPermission.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION))
                        }
                    }
                }
                ConnectivitySection.MOBILE -> PullToRefreshBox(
                    isRefreshing = mobileRefreshing,
                    onRefresh = ::refreshMobile,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        MobileTab(mobileInfo, phoneGranted) {
                            phonePermission.launch(Manifest.permission.READ_PHONE_STATE)
                        }
                    }
                }
                ConnectivitySection.BLUETOOTH -> Column(Modifier.weight(1f).fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("radio" to "Radio", "scanner" to "Nearby Scan", "saved" to "Paired Devices").forEach { (view, label) ->
                            FilterChip(
                                selected = bluetoothView == view,
                                onClick = { bluetoothView = view },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PullToRefreshBox(
                        isRefreshing = bluetoothRefreshing || bluetoothUi.scanning,
                        onRefresh = ::refreshBluetooth,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    ) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            BluetoothTab(context, scope, bluetoothUi, bluetoothTick, view = bluetoothView) { bluetoothTick++ }
                        }
                    }
                }
                ConnectivitySection.TETHERING -> PullToRefreshBox(
                    isRefreshing = tetherRefreshing,
                    onRefresh = ::refreshTethering,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { TetherTab(tethers) }
                }
                null -> Unit
            }
        }
    }
}
