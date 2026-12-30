package com.argos.networking

import android.content.*
import android.net.wifi.WifiManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope

@Composable
fun WifiTab(
    ctx: Context,
    scope: CoroutineScope,
    lan: LocalNet?,
    devices: List<Device>,
    onDevices: (List<Device>) -> Unit,
    st: WifiUi,
    locationGranted: Boolean,
    locationEnabled: Boolean,
    showNetworkInformation: Boolean = true,
    showScannerControls: Boolean = true,
    onAllowLocalNetwork: () -> Unit = {},
    onAllowLocation: () -> Unit
) {
    val numberNotation = remember(ctx) {
        ctx.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
            .getString("number_notation", "international") ?: "international"
    }
    var deviceQuery by remember { mutableStateOf("") }
    var deviceFilter by remember { mutableStateOf("All") }
    var trustFilter by remember { mutableStateOf("All") }
    var deviceSort by remember { mutableStateOf("IP") }
    var inventoryRefresh by remember { mutableIntStateOf(0) }
    var showMoreNetworkInfo by remember { mutableStateOf(false) }
    var showScanHelp by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showAllDevices by remember { mutableStateOf(false) }

    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Column {
            Text("ARGOS", style = MaterialTheme.typography.titleLarge)
            Text("NETWORK SCAN", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (lan != null) {
            Surface(color = MaterialTheme.colorScheme.primaryContainer,
                shape = MaterialTheme.shapes.small) {
                Text("ONLINE", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }
        if (showScannerControls) {
            AppIcon("search", "Search")
        }
    }
    if (showScanHelp) {
        AlertDialog(
            onDismissRequest = { showScanHelp = false },
            title = { Text("About device discovery") },
            text = {
                Text(
                    "Devices connected by Wi-Fi or by cable to your router/switch share the same local network and may appear here. " +
                        "Android 10+ restricts apps from seeing other devices' MAC addresses, so a MAC address is shown only when the device reports it itself (for example, some Windows PCs). " +
                        "Brand and model details are obtained through UPnP when the device makes them available. " +
                        "Discovery results depend on device responses and network settings."
                )
            },
            confirmButton = {
                TextButton(onClick = { showScanHelp = false }) { Text("Got it") }
            }
        )
    }

    if (!locationGranted) {
        Spacer(Modifier.height(8.dp))

        Result(
            "Precise Location permission is required to access Wi-Fi details such as SSID and BSSID."
        )

        Button(
            onClick = onAllowLocation,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Allow Location Permission")
        }

        Spacer(Modifier.height(8.dp))

    } else if (!locationEnabled) {
        Spacer(Modifier.height(8.dp))

        Result(
            "Location permission granted. Turn ON Location in phone settings to access Wi-Fi details."
        )

        Spacer(Modifier.height(8.dp))
    }

    if (lan == null) {
        Result(
            "No Wi-Fi or wired connection. Connect to a network to scan for devices."
        )
    } else {
        val canScanLan = ScannerLogic.supportsLanDiscovery(lan.type)

        if (showNetworkInformation) {
        val subnetMask = NetLogic.maskOf(lan.prefix)
        val networkAddress = lan.ip and subnetMask
        val broadcastAddress = networkAddress or (subnetMask.inv() and 0xFFFFFFFFL)
        val totalAddresses = 1L shl (32 - lan.prefix)
        val firstHost = if (lan.prefix >= 31) networkAddress else networkAddress + 1
        val lastHost = if (lan.prefix >= 31) broadcastAddress else broadcastAddress - 1
        val usableHosts = when (lan.prefix) { 32 -> 1L; 31 -> 2L; else -> totalAddresses - 2 }
        val dhcpInfo = if (lan.type == "Wi-Fi") runCatching {
            (ctx.applicationContext.getSystemService(Context.WIFI_SERVICE) as android.net.wifi.WifiManager).dhcpInfo
        }.getOrNull() else null
        val dhcpServer = dhcpInfo?.serverAddress?.takeIf { it != 0 }?.let {
            NetLogic.fmt(Integer.reverseBytes(it).toLong() and 0xFFFFFFFFL)
        }
        val dhcpMode = if ((dhcpInfo?.leaseDuration ?: 0) > 0 && dhcpServer != null) {
            "DHCP (lease provided)"
        } else "Unknown (not exposed by Android)"
        val frequencyBand = when {
            (lan.frequencyMhz ?: 0) >= 5925 -> "6 GHz"
            (lan.frequencyMhz ?: 0) >= 4900 -> "5 GHz"
            (lan.frequencyMhz ?: 0) > 0 -> "2.4 GHz"
            else -> "Not available"
        }
        val networkTiles = buildList {
            add("Connection" to lan.type)
            add("IP Address / CIDR" to "${NetLogic.fmt(lan.ip)}/${lan.prefix}")
            add("Network Class" to NetLogic.classOf(lan.ip))
            add("Address Scope" to NetLogic.ipv4Type(lan.ip))
            add("Subnet Mask" to NetLogic.fmt(subnetMask))
            add("Network Address" to NetLogic.fmt(networkAddress))
            add("Network Size" to "$totalAddresses addresses · $usableHosts usable")
            add("First Host" to NetLogic.fmt(firstHost))
            add("Last Host" to NetLogic.fmt(lastHost))
            add("Broadcast Address" to NetLogic.fmt(broadcastAddress))
            add("DHCP / Manual" to dhcpMode)
            if (dhcpServer != null) add("DHCP Server" to dhcpServer)
            add("Gateway" to (lan.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"))
            add("Interface" to lan.ifaceName.ifBlank { "Unavailable" })
            add("DNS Servers" to lan.dns.joinToString().ifBlank { "Unavailable" })
            if (lan.type == "Wi-Fi") {
                add("Wi-Fi Name (SSID)" to (lan.ssid ?: "Unavailable / hidden"))
                add("BSSID" to (lan.bssid ?: "Unavailable / hidden"))
            }
            add("Link Speed" to (lan.linkSpeedMbps?.let { "$it Mbps" } ?: "Unavailable"))
            if (lan.type == "Wi-Fi") {
                add("Frequency / Band" to (lan.frequencyMhz?.let { "$it MHz • $frequencyBand" } ?: "Unavailable"))
                add("Signal Strength" to (lan.rssi?.let { "$it dBm" } ?: "Unavailable"))
            }
        }
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.fillMaxWidth().padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text("CONNECTED NETWORK", style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    IconButton(
                        onClick = { showScanHelp = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        AppIcon("info", "Network scan information")
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(lan.ssid?.takeIf { it.isNotBlank() } ?: lan.type,
                    style = MaterialTheme.typography.titleLarge)
                Text("${NetLogic.fmt(lan.ip)}/${lan.prefix}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
        val primaryNetworkTiles = networkTiles.filter { it.first in setOf(
            "Connection", "IP Address / CIDR", "Gateway", "Subnet Mask", "Network Size", "DNS Servers"
        ) }
        val additionalNetworkTiles = networkTiles.filterNot { it in primaryNetworkTiles }
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Gateway", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(lan.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable",
                    style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("IP Addresses", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("$totalAddresses addresses", style = MaterialTheme.typography.bodySmall)
            }
        }
        TextButton(onClick = { showMoreNetworkInfo = !showMoreNetworkInfo }, modifier = Modifier.fillMaxWidth()) {
            Text(if (showMoreNetworkInfo) "Less network information" else "More Network Details")
            AppIcon(if (showMoreNetworkInfo) "expand_less" else "expand_more", "Toggle network information")
        }
                if (showMoreNetworkInfo) ConnectivityInfoTiles(additionalNetworkTiles)
            }
        }

        }

        if (showScannerControls) {
        if (!canScanLan) {
            Spacer(Modifier.height(8.dp))
            Result("LAN device discovery is available only on Wi-Fi or Ethernet. Mobile data is not scanned.")
        }
        Column(Modifier.fillMaxWidth()) {
            Text("NETWORK DISCOVERY", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(
                    onClick = { if (!st.scanning) st.detailed = false },
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (!st.detailed) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("Quick Scan", style = MaterialTheme.typography.titleSmall)
                        Text("Common ports · Faster scanning", style = MaterialTheme.typography.bodySmall)
                    }
                }
                Card(
                    onClick = { if (!st.scanning) st.detailed = true },
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(
                        containerColor = if (st.detailed) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text("Deep Scan", style = MaterialTheme.typography.titleSmall)
                        Text("More supported ports · Takes longer", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (st.scanning) {
                Text("Scan mode is locked while scanning.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary)
            }
        }
        Spacer(Modifier.height(12.dp))

        Button(
            enabled = !st.scanning && canScanLan,
            onClick = {
                if (!NetScanner.hasLocalNetworkPermission(ctx)) onAllowLocalNetwork()
                else NetworkScanManager.start(ctx, lan, st.detailed, onDevices)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                if (st.scanning) "Scanning..." else "START NETWORK SCAN"
            )
        }

        if (st.scanning) {
            val progress = if (st.progressTotal > 0) {
                st.progressCurrent.toFloat() / st.progressTotal.toFloat()
            } else 0f
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(progress = progress, modifier = Modifier.fillMaxWidth())
            Text(
                if (st.progressTotal > 0) {
                    "Hosts checked: ${formatRefNumber("Hosts Checked", st.progressCurrent.toString(), numberNotation)} / ${formatRefNumber("Hosts Checked", st.progressTotal.toString(), numberNotation)} · ${(progress * 100).toInt()}%"
                } else "Preparing device discovery...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (st.status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(st.status, style = MaterialTheme.typography.bodyMedium)
        }
        if (st.scanning && devices.isEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text("DISCOVERING DEVICES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            SkeletonDeviceList(4)
        }

        val lastScanAtMillis = st.lastScanAtMillis
        val lastScanDurationMs = st.lastScanDurationMs
        val durationSeconds = (lastScanDurationMs ?: 0L) / 1000.0
        val durationLabel = if ((lastScanDurationMs ?: 0L) < 1000L) {
            "${lastScanDurationMs ?: 0} ms"
        } else {
            String.format(java.util.Locale.US, "%.1f sec", durationSeconds)
        }
        val scanTime = lastScanAtMillis?.let {
            java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US)
                .format(java.util.Date(it))
        }
        
        if (st.scanning) {
            TextButton(onClick = {
                st.status = "Cancelling scan..."
                st.scanJob?.cancel()
            }) { Text("Cancel Scan") }
        }

        Spacer(Modifier.height(8.dp))

        val trustedCount = devices.count { DeviceInventoryStore.load(ctx, it).trust == "Trusted" }
        val untrustedCount = devices.count { DeviceInventoryStore.load(ctx, it).trust == "Untrusted" }
        val unknownCount = devices.size - trustedCount - untrustedCount
        val devicesWithPorts = devices.count { it.openPorts.isNotEmpty() }
        val devicesNeedingReview = devices.count { reviewablePorts(it).isNotEmpty() }
        val reviewPortTotal = devices.sumOf { reviewablePorts(it).size }
        Text("SCAN RESULTS", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Column(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("Last Scan · " + (if (lastScanAtMillis != null && android.text.format.DateUtils.isToday(lastScanAtMillis)) "Today" else scanTime ?: "Not scanned yet"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("${formatRefNumber("Devices", devices.size.toString(), numberNotation)} Devices discovered", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Trusted", style = MaterialTheme.typography.bodySmall)
                    Text(formatRefNumber("Trusted", trustedCount.toString(), numberNotation), style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF16A34A))
                }
                Column(Modifier.weight(1f)) {
                    Text("Untrusted", style = MaterialTheme.typography.bodySmall)
                    Text(formatRefNumber("Untrusted", untrustedCount.toString(), numberNotation), style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFF97316))
                }
                Column(Modifier.weight(1f)) {
                    Text("Unknown", style = MaterialTheme.typography.bodySmall)
                    Text(formatRefNumber("Unknown", unknownCount.toString(), numberNotation), style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF64748B))
                }
            }
            if (devices.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth().height(7.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (trustedCount > 0) Surface(Modifier.weight(trustedCount.toFloat()).fillMaxHeight(),
                        color = Color(0xFF16A34A), shape = MaterialTheme.shapes.small) {}
                    if (untrustedCount > 0) Surface(Modifier.weight(untrustedCount.toFloat()).fillMaxHeight(),
                        color = Color(0xFFF97316), shape = MaterialTheme.shapes.small) {}
                    if (unknownCount > 0) Surface(Modifier.weight(unknownCount.toFloat()).fillMaxHeight(),
                        color = Color(0xFF64748B), shape = MaterialTheme.shapes.small) {}
                }
            }
            if (lastScanAtMillis != null && lastScanDurationMs != null) {
                Spacer(Modifier.height(5.dp))
                Text("Duration · $durationLabel    Hosts checked · ${formatRefNumber("Hosts Checked", (st.lastScanHostsChecked ?: 0).toString(), numberNotation)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text("SECURITY REVIEW", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Surface(
                color = if (unknownCount > 0 || devicesWithPorts > 0) Color(0xFFFFF1E8)
                    else Color(0xFFEAF8EF),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    if (unknownCount > 0 || devicesWithPorts > 0) "ATTENTION" else "CLEAR",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (unknownCount > 0 || devicesWithPorts > 0) Color(0xFFC2410C)
                        else Color(0xFF15803D)
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(formatRefNumber("Unknown", unknownCount.toString(), numberNotation), style = MaterialTheme.typography.titleLarge)
                Text("Unknown Devices", style = MaterialTheme.typography.bodySmall)
                Text("Devices requiring identification", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f)) {
                Text(formatRefNumber("Devices", devicesWithPorts.toString(), numberNotation), style = MaterialTheme.typography.titleLarge)
                Text("Open Port Devices", style = MaterialTheme.typography.bodySmall)
                Text("Devices with exposed services", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text("CONNECTED DEVICES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Text("${formatRefNumber("Devices", devices.size.toString(), numberNotation)} devices discovered", style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        if (devices.isEmpty()) {
            if (!st.scanning) {
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        "No devices discovered yet. Start a network scan to find connected devices.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            if (showAllDevices) {
                OutlinedTextField(
                    value = deviceQuery,
                    onValueChange = { deviceQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text("Search name, IP, MAC or brand") }
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    listOf("All", "Gateway", "Open ports").forEach { option ->
                        FilterChip(
                            selected = deviceFilter == option,
                            onClick = { deviceFilter = option },
                            label = { Text(option) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("TRUST STATUS", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)
                ) {
                    listOf("All", "Trusted", "Untrusted", "Unknown").forEach { option ->
                        FilterChip(
                            selected = trustFilter == option,
                            onClick = { trustFilter = option },
                            label = { Text(option, maxLines = 1) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text("SORT BY", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                    listOf("IP" to "IP address", "Name" to "Device name", "Open ports" to "Open ports").forEach { (key, label) ->
                        FilterChip(
                            selected = deviceSort == key,
                            onClick = { deviceSort = key },
                            modifier = Modifier.weight(1f),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
                }
            val visibleDevices = remember(devices, deviceFilter, trustFilter, deviceQuery, deviceSort, inventoryRefresh) {
                devices.filter { device ->
                    val profile = DeviceInventoryStore.load(ctx, device)
                    val matchesFilter = when (deviceFilter) {
                        "Gateway" -> device.isGateway
                        "Open ports" -> device.openPorts.isNotEmpty()
                        else -> true
                    }
                    val matchesTrust = trustFilter == "All" || profile.trust == trustFilter
                    val searchable = listOfNotNull(NetLogic.fmt(device.ip), device.hostname, device.mac,
                        device.brand, device.model, device.type, profile.customName).joinToString(" ").lowercase()
                    matchesFilter && matchesTrust && searchable.contains(deviceQuery.trim().lowercase())
                }.let { filtered ->
                    when (deviceSort) {
                        "Name" -> filtered.sortedBy {
                            DeviceInventoryStore.load(ctx, it).customName.ifBlank { it.hostname ?: it.type }.lowercase()
                        }
                        "Open ports" -> filtered.sortedByDescending { it.openPorts.size }
                        else -> filtered.sortedBy { it.ip }
                    }
                }
            }
            Text(
                "Showing ${visibleDevices.size} of ${devices.size} devices · ${devices.sumOf { it.openPorts.size }} detected open ports",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (visibleDevices.isEmpty()) {
                Card(Modifier.fillMaxWidth().padding(vertical = 6.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Text(
                        "No matching devices. Try another search or filter.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            } else {
                (if (showAllDevices) visibleDevices else visibleDevices.take(3)).forEach { device ->
                    DeviceCard(device, onProfileChanged = { inventoryRefresh++ }, compact = !showAllDevices)
                }
                if (visibleDevices.size > 3) {
                    TextButton(onClick = { showAllDevices = !showAllDevices },
                        modifier = Modifier.fillMaxWidth()) {
                        Text(if (showAllDevices) "Show Less" else "View All")
                    }
                }
            }
        }

        Text("NETWORK TOOLS", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                onClick = {
                    deviceQuery = ""
                    deviceFilter = "All"
                    trustFilter = "All"
                    deviceSort = "IP"
                    showAllDevices = true
                },
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppIcon("devices", "Device Inventory")
                    Spacer(Modifier.width(8.dp))
                    Text("Device Inventory", style = MaterialTheme.typography.labelMedium)
                }
            }
            Card(
                onClick = {
                    deviceFilter = "All"
                    trustFilter = "Unknown"
                    showAllDevices = true
                },
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppIcon("security", "Security")
                    Spacer(Modifier.width(8.dp))
                    Text("Security", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(
                onClick = {
                    deviceFilter = "Open ports"
                    trustFilter = "All"
                    showAllDevices = true
                },
                modifier = Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppIcon("lan", "Port Analysis")
                    Spacer(Modifier.width(8.dp))
                    Text("Port Analysis", style = MaterialTheme.typography.labelMedium)
                }
            }
            Card(
                onClick = { showHistoryDialog = true },
                modifier = Modifier.weight(1f)
            ) {
                Row(Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    AppIcon("history", "History")
                    Spacer(Modifier.width(8.dp))
                    Text("History", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        if (showHistoryDialog) {
            AlertDialog(
                onDismissRequest = { showHistoryDialog = false },
                title = { Text("Scan History") },
                text = {
                    Text(if (lastScanAtMillis != null) {
                        "Last scan: ${scanTime ?: "Available"}\nDevices discovered: ${formatRefNumber("Devices", (st.lastScanDeviceCount ?: devices.size).toString(), numberNotation)}\nDuration: $durationLabel\nHosts checked: ${formatRefNumber("Hosts Checked", (st.lastScanHostsChecked ?: 0).toString(), numberNotation)}"
                    } else "No completed scan is available yet.")
                },
                confirmButton = {
                    TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        if (devices.isNotEmpty()) {
            val report = buildString {
                appendLine("Argos Network Scan Report")
                appendLine("Devices found: ${formatRefNumber("Devices", devices.size.toString(), numberNotation)}")
                appendLine("Open ports: ${formatRefNumber("Open Ports", devices.sumOf { it.openPorts.size }.toString(), numberNotation)}")
                appendLine()
                devices.forEachIndexed { index, device ->
                    appendLine("Device ${index + 1}")
                    appendLine("IP: ${NetLogic.fmt(device.ip)}")
                    val profile = DeviceInventoryStore.load(ctx, device)
                    appendLine("Custom name: ${profile.customName.ifBlank { "Not set" }}")
                    appendLine("Trust status: ${profile.trust}")
                    appendLine("Hostname: ${device.hostname ?: "Unknown"}")
                    appendLine("Manufacturer: ${device.brand ?: "Unknown"}")
                    appendLine("Device type: ${device.type}")
                    appendLine("MAC: ${device.mac ?: "Unavailable"}")
                    appendLine("Open ports: ${device.openPorts.joinToString().ifBlank { "None detected" }}")
                    val review = reviewablePorts(device)
                    appendLine("Services to review: ${review.joinToString { "${it.first} (${it.second})" }.ifBlank { "None identified" }}")
                    appendLine()
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.End) {
                IconButton(onClick = {
                    val clipboard = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("Argos scan report", report))
                    Toast.makeText(ctx, "Scan report copied", Toast.LENGTH_SHORT).show()
                }) { AppIcon("content_copy", "Copy Report") }
                IconButton(onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "Argos Network Scan Report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    ctx.startActivity(Intent.createChooser(intent, "Share scan report"))
                }) { AppIcon("share", "Share Report") }
            }
        }
        }
    }
}
