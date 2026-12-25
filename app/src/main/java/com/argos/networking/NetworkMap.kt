package com.argos.networking


import android.content.Context
import android.content.res.Configuration
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val CATS = listOf(
    "Phones & tablets", "Computers", "Printers", "TV & media",
    "Cameras", "Servers & NAS", "Other / unknown"
)

private fun detectHostDeviceIcon(context: Context): String {
    val packageManager = context.packageManager
    val uiModeType = context.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
    return when {
        uiModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK) -> "tv"
        packageManager.hasSystemFeature("android.software.pc") ||
            Build.DEVICE.startsWith("cheets", ignoreCase = true) -> "laptop"
        context.resources.configuration.smallestScreenWidthDp >= 600 -> "tablet"
        else -> "mobile"
    }
}

private fun categoryOf(d: Device): String {
    if (d.isSelf) return CATS[0]
    val t = d.type.lowercase()
    return when {
        t.contains("phone") || t.contains("tablet") || t.contains("android") -> CATS[0]
        t.contains("web device") -> CATS[6]
        t.contains("pc") || t.contains("mac") || t.contains("computer") -> CATS[1]
        t.contains("printer") -> CATS[2]
        t.contains("tv") || t.contains("chromecast") || t.contains("roku") ||
            t.contains("media") || t.contains("airplay") -> CATS[3]
        t.contains("camera") -> CATS[4]
        t.contains("nas") || t.contains("server") || t.contains("linux") -> CATS[5]
        else -> CATS[6]
    }
}

@Composable
private fun NetworkMapNode(
    title: String,
    subtitle: String,
    icon: String,
    container: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit
) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = container)) {
        Row(Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(icon, null)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle.isNotBlank()) Text(subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppIcon("chevron_right", null)
        }
    }
}

@Composable
private fun NetworkMapConnector() {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = MaterialTheme.colorScheme.outline
    Canvas(Modifier.fillMaxWidth().height(24.dp)) {
        val x = size.width / 2f
        drawLine(lineColor,
            androidx.compose.ui.geometry.Offset(x, 0f),
            androidx.compose.ui.geometry.Offset(x, size.height),
            strokeWidth = 2.dp.toPx())
        drawCircle(dotColor, 3.dp.toPx(),
            androidx.compose.ui.geometry.Offset(x, size.height / 2f))
    }
}

@Composable
private fun NetworkDeviceMapRow(
    device: Device,
    context: Context,
    selected: Boolean,
    onClick: () -> Unit
) {
    val profile = DeviceInventoryStore.load(context, device)
    val name = profile.customName.ifBlank {
        if (device.isSelf) "This device"
        else (device.hostname ?: device.model ?: device.type).substringBefore('.')
    }
    val trustColor = when (profile.trust) {
        "Untrusted" -> MaterialTheme.colorScheme.error
        "Trusted" -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor =
            if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface),
        border = if (selected) androidx.compose.foundation.BorderStroke(
            1.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Row(Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AppIcon("devices", null)
            Column(Modifier.weight(1f)) {
                Text(name, style = MaterialTheme.typography.bodyMedium)
                Text(NetLogic.fmt(device.ip) + " · " + (device.brand ?: device.type),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(profile.trust, style = MaterialTheme.typography.labelSmall, color = trustColor)
        }
    }
}

private fun shareNetworkMapPdf(context: Context, devices: List<Device>, lan: LocalNet?) {
    try {
        val folder = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        val file = File(folder, "argos-network-map.pdf")
        val document = PdfDocument()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.BLACK }
        var pageNumber = 0
        var page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
        var y = 48f
        fun nextPage() {
            document.finishPage(page)
            page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, ++pageNumber).create())
            y = 48f
        }
        fun line(value: String, heading: Boolean = false) {
            if (y > 790f) nextPage()
            paint.textSize = if (heading) 16f else 10.5f
            paint.isFakeBoldText = heading
            page.canvas.drawText(value.take(100), 40f, y, paint)
            y += if (heading) 27f else 18f
        }
        line("Argos — Network Map", true)
        line("Generated: " + java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault()).format(java.util.Date()))
        line("")
        line("NETWORK INFORMATION", true)
        if (lan != null) {
            val mask = NetLogic.maskOf(lan.prefix)
            val network = lan.ip and mask
            val broadcast = network or (mask.inv() and 0xFFFFFFFFL)
            line("Connection: ${lan.type}")
            line("Device IP / CIDR: ${NetLogic.fmt(lan.ip)}/${lan.prefix}")
            line("Network: ${NetLogic.fmt(network)}")
            line("Gateway: ${lan.gateway?.let { NetLogic.fmt(it) } ?: "Not detected"}")
            line("Broadcast: ${NetLogic.fmt(broadcast)}")
        } else line("Current network details unavailable.")
        line("")
        line("DEVICES", true)
        line("Total detected: ${devices.size}")
        devices.sortedBy { it.ip }.forEach { device ->
            val name = if (device.isSelf) "This device" else (device.hostname ?: device.brand ?: device.type)
            val role = when {
                device.isSelf -> "This device"
                device.isGateway -> "Gateway"
                else -> device.type
            }
            line("$name — ${NetLogic.fmt(device.ip)} — $role")
            line("  Brand: ${device.brand ?: "Unknown"} · Model: ${device.model ?: "Unknown"}")
            line("  Wi-Fi Channel (current network): ${device.wifiChannel ?: "Unavailable"} · Frequency Band: ${device.frequencyBand ?: "Unavailable"}")
            line("  Open ports: ${device.openPorts.joinToString(", ").ifBlank { "None detected" }}")
        }
        document.finishPage(page)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Argos Network Map")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Network Map PDF"))
    } catch (error: Exception) {
        Toast.makeText(context, "Could not export PDF: ${error.message}", Toast.LENGTH_LONG).show()
    }
}

@Composable
fun NetworkMapScreen(devices: List<Device>) {
    val context = LocalContext.current.applicationContext
    val thisDeviceIcon = remember(context) { detectHostDeviceIcon(context) }
    var lan by remember(context) { mutableStateOf<LocalNet?>(null) }
    LaunchedEffect(context) {
        lan = withContext(Dispatchers.IO) {
            runCatching { NetScanner.getLocalNet(context) }.getOrNull()
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Column {
            Text("Network Map", style = MaterialTheme.typography.titleLarge)
            Text("Your local network at a glance", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(onClick = { shareNetworkMapPdf(context, devices, lan) }) {
            AppIcon("share", "Share Network Map PDF")
        }
    }
    Spacer(Modifier.height(12.dp))

    if (devices.isEmpty()) {
        if (NetworkScanManager.ui.scanning) {
            Text("BUILDING NETWORK MAP", style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            SkeletonMetricRow(3)
            Spacer(Modifier.height(10.dp))
            SkeletonDeviceList(4)
        } else {
            Result("No scan results yet.\n\nOpen Network Discovery and run Network Scan first. Then come back here to see the map.")
        }
        return
    }

    var collapsed by remember { mutableStateOf(emptySet<String>()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var trustFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var profileRefresh by remember { mutableIntStateOf(0) }

    val gateway = devices.firstOrNull { it.isGateway }
    val regularDevices = devices.filterNot { it.isGateway }
    val trustCounts = remember(devices, profileRefresh) {
        devices.groupingBy { DeviceInventoryStore.load(context, it).trust }.eachCount()
    }
    val query = searchQuery.trim().lowercase()
    val filteredDevices = regularDevices
        .filter { trustFilter == "All" || DeviceInventoryStore.load(context, it).trust == trustFilter }
        .filter { device ->
            query.isBlank() || run {
                val profile = DeviceInventoryStore.load(context, device)
                listOfNotNull(device.ip.toString(), NetLogic.fmt(device.ip), device.hostname,
                    device.brand, device.model, device.type, profile.customName)
                    .any { it.lowercase().contains(query) }
            }
        }
        .sortedWith(compareByDescending<Device> { it.isSelf }.thenBy { it.ip })
    val grouped = CATS.mapNotNull { category ->
        val members = filteredDevices.filter { categoryOf(it) == category }
        if (members.isEmpty()) null else category to members
    }
    val identifiedCount = devices.count {
        !it.hostname.isNullOrBlank() || !it.brand.isNullOrBlank() ||
            !it.model.isNullOrBlank() || it.type.equals("Android", ignoreCase = true)
    }
    val categoryCount = regularDevices.map { categoryOf(it) }.distinct().size
    val colors = MaterialTheme.colorScheme

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val stats = listOf(
            Triple("DEVICES", devices.size.toString(), "devices"),
            Triple("GATEWAY", if (gateway == null) "Not found" else "Found", "wifi"),
            Triple("THIS DEVICE", if (devices.any { it.isSelf }) "Included" else "Not found", thisDeviceIcon)
        )
        stats.forEach { item ->
            Card(Modifier.weight(1f),
                colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
                Column(Modifier.padding(12.dp)) {
                    AppIcon(item.third, null)
                    Spacer(Modifier.height(8.dp))
                    Text(item.second, style = MaterialTheme.typography.titleMedium)
                    Text(item.first, style = MaterialTheme.typography.labelSmall,
                        color = colors.onSurfaceVariant)
                }
            }
        }
    }

    if (lan != null) {
        val current = lan!!
        val networkAddress = NetLogic.fmt(current.ip and NetLogic.maskOf(current.prefix))
        val speed = current.linkSpeedMbps?.let { " · " + it + " Mbps" } ?: ""
        Spacer(Modifier.height(10.dp))
        Card(Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer)) {
            Row(Modifier.padding(12.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AppIcon("lan", null)
                Spacer(Modifier.size(10.dp))
                Column {
                    Text(networkAddress + "/" + current.prefix,
                        style = MaterialTheme.typography.titleSmall)
                    Text(current.type + speed, style = MaterialTheme.typography.bodySmall,
                        color = colors.onSecondaryContainer)
                }
            }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text("DEVICE TRUST", style = MaterialTheme.typography.labelMedium, color = colors.primary)
    Text("Trusted: " + (trustCounts["Trusted"] ?: 0) + "  ·  Untrusted: " +
        (trustCounts["Untrusted"] ?: 0) + "  ·  Unknown: " + (trustCounts["Unknown"] ?: 0),
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("All", "Trusted", "Untrusted", "Unknown").forEach { option ->
            FilterChip(selected = trustFilter == option,
                onClick = { trustFilter = option; selected = null },
                label = { Text(option) })
        }
    }

    Spacer(Modifier.height(8.dp))
    OutlinedTextField(value = searchQuery,
        onValueChange = { searchQuery = it; selected = null },
        label = { Text("Search name, IP, hostname or device type") },
        singleLine = true, modifier = Modifier.fillMaxWidth())
    Spacer(Modifier.height(4.dp))
    Text("Showing " + filteredDevices.size + " of " + regularDevices.size +
        " devices · " + identifiedCount + " identified · " + categoryCount + " groups",
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { collapsed = emptySet(); selected = null },
            modifier = Modifier.weight(1f)) { Text("Expand all") }
        OutlinedButton(onClick = { collapsed = CATS.toSet(); selected = null },
            modifier = Modifier.weight(1f)) { Text("Collapse all") }
    }

    Spacer(Modifier.height(18.dp))
    Text("NETWORK TOPOLOGY", style = MaterialTheme.typography.labelLarge, color = colors.primary)
    Text("Internet connection, gateway and discovered devices",
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(10.dp))

    Card(Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(12.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Box(Modifier.width(250.dp)) {
                    NetworkMapNode("Internet", "Upstream network reference", "public",
                        colors.secondaryContainer) { selected = "internet" }
                }
            }
            NetworkMapConnector()
            Box(Modifier.fillMaxWidth(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Box(Modifier.width(250.dp)) {
                    NetworkMapNode(
                        gateway?.let { (it.hostname ?: "Router / Gateway").substringBefore('.') } ?: "Router / Gateway",
                        gateway?.let { NetLogic.fmt(it.ip) + " · " + (it.brand ?: "Gateway") } ?: "Gateway not detected",
                        "wifi", colors.tertiaryContainer
                    ) { selected = "router" }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("CONNECTED DEVICE GROUPS", style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text(filteredDevices.size.toString(), style = MaterialTheme.typography.labelMedium,
                    color = colors.primary)
            }
            Spacer(Modifier.height(8.dp))

            if (grouped.isEmpty()) {
                Text("No devices match the current search or trust filter.",
                    style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 12.dp))
            } else {
                val branchWidth = 210
                val topologyWidth = (grouped.size * branchWidth).dp
                Box(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    Column(Modifier.width(topologyWidth)) {
                        Canvas(Modifier.fillMaxWidth().height(28.dp)) {
                            val step = size.width / grouped.size
                            val first = step / 2f
                            val last = size.width - first
                            val y = 1.dp.toPx()
                            drawLine(colors.outline, androidx.compose.ui.geometry.Offset(first, y),
                                androidx.compose.ui.geometry.Offset(last, y), 2.dp.toPx())
                            grouped.indices.forEach { index ->
                                val x = step * index + step / 2f
                                drawLine(colors.outline,
                                    androidx.compose.ui.geometry.Offset(x, y),
                                    androidx.compose.ui.geometry.Offset(x, size.height),
                                    2.dp.toPx())
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(0.dp)) {
                            grouped.forEach { entry ->
                                val category = entry.first
                                val members = entry.second
                                val isCollapsed = category in collapsed
                                Column(Modifier.width(branchWidth.dp).padding(horizontal = 8.dp)) {
                                    Card(Modifier.fillMaxWidth().clickable {
                                        collapsed = if (isCollapsed) collapsed - category else collapsed + category
                                    }, colors = CardDefaults.cardColors(containerColor = colors.secondaryContainer),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineVariant)) {
                                        Row(Modifier.fillMaxWidth().padding(12.dp),
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                            AppIcon("devices", null)
                                            Spacer(Modifier.size(8.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(category, style = MaterialTheme.typography.titleSmall)
                                                Text(members.size.toString() + " device" +
                                                    if (members.size == 1) "" else "s",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = colors.onSecondaryContainer)
                                            }
                                            AppIcon(if (isCollapsed) "expand_more" else "expand_less", null)
                                        }
                                    }
                                    Canvas(Modifier.fillMaxWidth().height(22.dp)) {
                                        val x = size.width / 2f
                                        drawLine(colors.outline,
                                            androidx.compose.ui.geometry.Offset(x, 0f),
                                            androidx.compose.ui.geometry.Offset(x, size.height),
                                            2.dp.toPx())
                                    }
                                    if (!isCollapsed) {
                                        Column(Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            members.forEach { device ->
                                                NetworkDeviceMapRow(device, context,
                                                    selected == "d:" + device.ip) {
                                                    selected = "d:" + device.ip
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    Text("Groups are based on detected device type. The scan cannot identify the exact switch or access point each device uses.",
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

    Spacer(Modifier.height(14.dp))
    when (selected) {
        null -> Text("Select Internet, the gateway or a device to inspect its details.",
            style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
        "internet" -> Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp)) {
                Text("Internet", style = MaterialTheme.typography.titleMedium)
                Text("This is the upstream Internet reference point in the diagram, not an active connectivity test.",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
        "router" -> {
            if (gateway == null) Result("Router / gateway was not detected during the scan.")
            else DeviceCard(gateway) { profileRefresh++ }
        }
        else -> devices.firstOrNull { "d:" + it.ip == selected }?.let {
            DeviceCard(it) { profileRefresh++ }
        }
    }
}
