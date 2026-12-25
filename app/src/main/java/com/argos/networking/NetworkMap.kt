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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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

private class TNode(
    val key: String,
    val kind: Int, // 0 = internet, 1 = router, 2 = category, 3 = device
    val device: Device?,
    val icon: String,
    val title: String,
    val sub: String,
    val rect: Rect,
    val cat: String?,
    val trust: String = "Unknown"
)

private class TLayout(
    val wDp: Float,
    val hDp: Float,
    val nodes: List<TNode>,
    val links: List<Pair<TNode, TNode>>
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

private val CATS = listOf(
    "Phones & tablets", "Computers", "Printers", "TV & media",
    "Cameras", "Servers & NAS", "Other / unknown"
)

private fun categoryIcon(c: String): String = "devices"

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

private fun deviceNode(d: Device, rect: Rect, selfSpeed: Int?, context: Context): TNode {
    val profile = DeviceInventoryStore.load(context, d)
    val title = profile.customName.ifBlank { if (d.isSelf) "This device" else (d.hostname ?: d.model ?: d.type).substringBefore('.') }
    val extra = if (d.isSelf && selfSpeed != null) "$selfSpeed Mbps" else "${profile.trust} · ${d.brand ?: d.type}"
    return TNode(
        "d:${d.ip}", 3, d, categoryIcon(categoryOf(d)), title,
        "${NetLogic.fmt(d.ip)} · $extra", rect, null, profile.trust
    )
}

private fun buildTree(devices: List<Device>, collapsed: Set<String>, selfSpeed: Int?, density: Float, context: Context, trustFilter: String, searchQuery: String): TLayout {
    fun px(v: Float) = v * density
    fun box(l: Float, t: Float, w: Float, h: Float) = Rect(px(l), px(t), px(l + w), px(t + h))
    fun boxAt(l: Float, cyPx: Float, w: Float, h: Float) =
        Rect(px(l), cyPx - px(h) / 2f, px(l + w), cyPx + px(h) / 2f)

    val gateway = devices.firstOrNull { it.isGateway }
    val groups = LinkedHashMap<String, MutableList<Device>>()
    for (category in CATS) groups[category] = ArrayList()
    val query = searchQuery.trim().lowercase()
    val rest = devices.filterNot { it.isGateway }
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
    for (device in rest) groups.getValue(categoryOf(device)).add(device)

    val rowH = 54f
    val gap = 8f
    val x0 = 8f
    val w0 = 76f
    val x1 = x0 + w0 + 28f
    val w1 = 124f
    val x2 = x1 + w1 + 28f
    val w2 = 136f
    val x3 = x2 + w2 + 28f
    val w3 = 190f
    val widthDp = x3 + w3 + 8f

    val nodes = ArrayList<TNode>()
    val links = ArrayList<Pair<TNode, TNode>>()
    val categoryNodes = ArrayList<TNode>()
    var y = 8f
    for ((category, members) in groups) {
        if (members.isEmpty()) continue
        val startY = y
        val deviceNodes = ArrayList<TNode>()
        if (category in collapsed) {
            y += rowH + gap
        } else {
            for (device in members) {
                deviceNodes.add(deviceNode(device, box(x3, y, w3, rowH), selfSpeed, context))
                y += rowH + gap
            }
        }
        val centerY = (startY + (y - gap)) / 2f
        val categoryNode = TNode(
            "cat:$category", 2, null, categoryIcon(category), "$category (${members.size})", "",
            box(x2, centerY - rowH / 2f, w2, rowH), category
        )
        categoryNodes.add(categoryNode)
        nodes.add(categoryNode)
        for (deviceNode in deviceNodes) {
            nodes.add(deviceNode)
            links.add(categoryNode to deviceNode)
        }
    }

    val first = categoryNodes.firstOrNull()
    val last = categoryNodes.lastOrNull()
    val routerCenterY = if (first != null && last != null) {
        (first.rect.center.y + last.rect.center.y) / 2f
    } else {
        px(8f + rowH / 2f)
    }
    val router = TNode(
        "router", 1, gateway, "wifi",
        gateway?.let { (it.hostname ?: "Router").substringBefore('.') } ?: "Router?",
        gateway?.let { "${NetLogic.fmt(it.ip)} · ${it.brand ?: "Gateway"}" } ?: "not detected",
        boxAt(x1, routerCenterY, w1, rowH), null,
        gateway?.let { DeviceInventoryStore.load(context, it).trust } ?: "Unknown"
    )
    val internet = TNode("internet", 0, null, "public", "Internet", "", boxAt(x0, routerCenterY, w0, rowH), null)
    nodes.add(0, router)
    nodes.add(0, internet)
    links.add(0, internet to router)
    for (categoryNode in categoryNodes) links.add(router to categoryNode)

    return TLayout(widthDp, max(y, rowH + 16f) + 4f, nodes, links)
}

private fun fit(s: String, paint: Paint, maxPx: Float): String {
    val count = paint.breakText(s, true, maxPx, null)
    return if (count < s.length) s.substring(0, max(count - 1, 1)) + "…" else s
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
    val density = LocalDensity.current.density
    val colors = MaterialTheme.colorScheme
    var lan by remember(context) { mutableStateOf<LocalNet?>(null) }
    LaunchedEffect(context) {
        lan = withContext(Dispatchers.IO) {
            runCatching { NetScanner.getLocalNet(context) }.getOrNull()
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Network Map", style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = { shareNetworkMapPdf(context, devices, lan) }, modifier = Modifier.size(40.dp)) {
            AppIcon("share", "Share Network Map PDF")
        }
    }
    Spacer(Modifier.height(8.dp))

    if (devices.isEmpty()) {
        if (NetworkScanManager.ui.scanning) {
            Text("BUILDING NETWORK MAP", style = MaterialTheme.typography.labelMedium, color = colors.primary)
            Spacer(Modifier.height(10.dp))
            SkeletonMetricRow(3)
            Spacer(Modifier.height(10.dp))
            SkeletonDeviceList(4)
        } else {
            Result(
                "No scan results yet.\n\n" +
                    "Open Network Discovery and run Network Scan first. Then come back here to see the map."
            )
        }
        return
    }

    var collapsed by remember { mutableStateOf(emptySet<String>()) }
    var selected by remember { mutableStateOf<String?>(null) }
    var trustFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var profileRefresh by remember { mutableIntStateOf(0) }
    val trustCounts = remember(devices, profileRefresh) {
        devices.groupingBy { DeviceInventoryStore.load(context, it).trust }.eachCount()
    }
    val matchingDevices = devices.filterNot { it.isGateway }
        .filter { trustFilter == "All" || DeviceInventoryStore.load(context, it).trust == trustFilter }
        .filter { device ->
            val query = searchQuery.trim().lowercase()
            query.isBlank() || run {
                val profile = DeviceInventoryStore.load(context, device)
                listOfNotNull(device.ip.toString(), NetLogic.fmt(device.ip), device.hostname,
                    device.brand, device.model, device.type, profile.customName)
                    .any { it.lowercase().contains(query) }
            }
        }
    val visibleCount = matchingDevices.size
    val layout = remember(devices, collapsed, density, lan?.linkSpeedMbps, trustFilter, searchQuery, profileRefresh) {
        buildTree(devices, collapsed, lan?.linkSpeedMbps, density, context, trustFilter, searchQuery)
    }

    val gateway = devices.firstOrNull { it.isGateway }
    val selfCount = devices.count { it.isSelf }
    val identifiedCount = devices.count {
        !it.hostname.isNullOrBlank() || !it.brand.isNullOrBlank() ||
            !it.model.isNullOrBlank() || it.type.equals("Android", ignoreCase = true)
    }
    val categoryCount = devices.count { !it.isGateway }.let { count ->
        CATS.count { category -> devices.any { !it.isGateway && categoryOf(it) == category } }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
            Column(Modifier.padding(10.dp)) {
                Text("DEVICES", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(devices.size.toString(), style = MaterialTheme.typography.titleLarge)
            }
        }
        Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
            Column(Modifier.padding(10.dp)) {
                Text("GATEWAY", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(if (gateway == null) "Not found" else "Found", style = MaterialTheme.typography.titleMedium)
            }
        }
        Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = colors.surfaceVariant)) {
            Column(Modifier.padding(10.dp)) {
                AppIcon(thisDeviceIcon, null)
                Text("THIS DEVICE", style = MaterialTheme.typography.labelSmall, color = colors.onSurfaceVariant)
                Text(if (selfCount > 0) "Included" else "Not found", style = MaterialTheme.typography.titleMedium)
            }
        }
    }

    Spacer(Modifier.height(8.dp))
    val currentLan = lan
    if (currentLan != null) {
        val networkAddress = NetLogic.fmt(currentLan.ip and NetLogic.maskOf(currentLan.prefix))
        val speed = currentLan.linkSpeedMbps?.let { " · Link $it Mbps" } ?: ""
        Text("Network: $networkAddress/${currentLan.prefix} · ${currentLan.type}$speed", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    }
    Text("$identifiedCount of ${devices.size} devices have a hostname, manufacturer, or device-type match · $categoryCount categories", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)

    Spacer(Modifier.height(8.dp))
    Text("DEVICE TRUST", style = MaterialTheme.typography.labelMedium, color = colors.primary)
    Text("Trusted: ${trustCounts["Trusted"] ?: 0} · Untrusted: ${trustCounts["Untrusted"] ?: 0} · Unknown: ${trustCounts["Unknown"] ?: 0}",
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("All", "Trusted", "Untrusted", "Unknown").forEach { option ->
            FilterChip(selected = trustFilter == option, onClick = { trustFilter = option; selected = null }, label = { Text(option) })
        }
    }
    OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it; selected = null },
        label = { Text("Search name, IP, hostname or device type") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
    )
    Text("Showing $visibleCount of ${devices.count { !it.isGateway }} devices on the map",
        style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(
            onClick = { collapsed = emptySet(); selected = null },
            modifier = Modifier.weight(1f)
        ) { Text("Expand all") }
        OutlinedButton(
            onClick = {
                collapsed = devices.filterNot { it.isGateway }.map { categoryOf(it) }.toSet()
                selected = null
            },
            modifier = Modifier.weight(1f)
        ) { Text("Collapse all") }
    }
    Spacer(Modifier.height(8.dp))

    Spacer(Modifier.height(10.dp))
    Text("NETWORK MAP", style = MaterialTheme.typography.labelMedium, color = colors.primary)
    Spacer(Modifier.height(6.dp))

    val titlePaint = remember(density) {
        Paint().apply {
            textSize = 12f * density
            isFakeBoldText = true
            isAntiAlias = true
        }
    }
    val subPaint = remember(density) {
        Paint().apply {
            textSize = 10f * density
            isAntiAlias = true
        }
    }
    val centerPaint = remember(density) {
        Paint().apply {
            textSize = 11f * density
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
            isAntiAlias = true
        }
    }

    Box(Modifier.horizontalScroll(rememberScrollState())) {
        Canvas(
            Modifier
                .size(layout.wDp.dp, layout.hDp.dp)
                .pointerInput(layout) {
                    detectTapGestures { offset ->
                        val hit = layout.nodes.firstOrNull { it.rect.contains(offset) }
                        if (hit == null) {
                            selected = null
                        } else if (hit.kind == 2) {
                            val category = hit.cat ?: ""
                            collapsed = if (category in collapsed) collapsed - category else collapsed + category
                            selected = null
                        } else {
                            selected = hit.key
                        }
                    }
                }
        ) {
            val canvas = drawContext.canvas.nativeCanvas
            val corner = CornerRadius(8f * density, 8f * density)
            titlePaint.color = colors.onSurface.toArgb()
            subPaint.color = colors.onSurfaceVariant.toArgb()
            centerPaint.color = colors.onSurface.toArgb()

            for ((from, to) in layout.links) {
                val startX = from.rect.right
                val startY = from.rect.center.y
                val endX = to.rect.left
                val endY = to.rect.center.y
                val middleX = (startX + endX) / 2f
                val path = Path().apply {
                    moveTo(startX, startY)
                    cubicTo(middleX, startY, middleX, endY, endX, endY)
                }
                drawPath(path, colors.outlineVariant, style = Stroke(width = 2f * density))
            }

            for (node in layout.nodes) {
                val isSelected = node.key == selected
                val fillAndBorder = when (node.kind) {
                    0 -> colors.secondaryContainer to colors.secondary
                    1 -> colors.tertiaryContainer to colors.tertiary
                    2 -> colors.surfaceVariant to colors.outline
                    else -> when (node.trust) {
                        "Untrusted" -> colors.errorContainer to colors.error
                        "Trusted" -> if (node.device?.isSelf == true) colors.primaryContainer to colors.primary
                            else colors.tertiaryContainer to colors.tertiary
                        else -> if (node.device?.isSelf == true) colors.primaryContainer to colors.primary
                            else colors.surface to colors.secondary
                    }
                }
                drawRoundRect(fillAndBorder.first, topLeft = node.rect.topLeft, size = node.rect.size, cornerRadius = corner)
                drawRoundRect(
                    fillAndBorder.second,
                    topLeft = node.rect.topLeft,
                    size = node.rect.size,
                    cornerRadius = corner,
                    style = Stroke(width = (if (isSelected) 4f else 2f) * density)
                )

                val left = node.rect.left
                val top = node.rect.top
                val textX = left + 36f * density
                val maxWidth = node.rect.width - 44f * density
                when (node.kind) {
                    0 -> {
                        canvas.drawText(node.title, node.rect.center.x, top + 46f * density, centerPaint)
                    }
                    2 -> {
                        canvas.drawText(fit(node.title, titlePaint, maxWidth - 14f * density), textX, node.rect.center.y + 4f * density, titlePaint)
                        val arrow = if (node.cat in collapsed) "▸" else "▾"
                        canvas.drawText(arrow, node.rect.right - 14f * density, node.rect.center.y + 5f * density, centerPaint)
                    }
                    else -> {
                        canvas.drawText(fit(node.title, titlePaint, maxWidth), textX, top + 22f * density, titlePaint)
                        canvas.drawText(fit(node.sub, subPaint, maxWidth), textX, top + 38f * density, subPaint)
                    }
                }
            }
        }
        layout.nodes.forEach { node ->
            val iconX = if (node.kind == 0) node.rect.center.x / density - 11f else node.rect.left / density + 7f
            val iconY = if (node.kind == 0) node.rect.top / density + 2f else node.rect.center.y / density - 11f
            AppIcon(name = node.icon, contentDescription = null)
        }
    }

    Spacer(Modifier.height(8.dp))
    Text(
        "Tap a category to expand or collapse it. Tap Internet, Router or a device to select it. " +
            "Primary theme color = this device · Orange = gateway · Green/teal = trusted · Red = untrusted · Neutral = unknown.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )
    Text(
        "Device groups are based on detected device type. Android cannot identify the exact switch or access point each device uses.",
        style = MaterialTheme.typography.bodySmall,
        color = colors.onSurfaceVariant
    )

    Spacer(Modifier.height(8.dp))
    val selectedNode = layout.nodes.firstOrNull { it.key == selected }
    if (selectedNode == null) {
        Text("Select a node on the map to inspect it.", style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
    } else {
        when (selectedNode.kind) {
            0 -> Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("Internet", style = MaterialTheme.typography.titleMedium)
                    Text("This is the upstream Internet reference point in the network diagram. It is not an active connectivity test.")
                }
            }
            1 -> {
                val device = selectedNode.device
                if (device == null) {
                    Result("Router / gateway was not detected during the scan.")
                } else {
                    DeviceCard(device) { profileRefresh++ }
                }
            }
            else -> selectedNode.device?.let { DeviceCard(it) { profileRefresh++ } }
        }
    }

}
