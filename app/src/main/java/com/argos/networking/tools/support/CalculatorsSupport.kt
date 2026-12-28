package com.argos.networking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

// Calculator surfaces and accents resolve from the active app theme, so these
// screens follow the same Light/Dark mode palette as the rest of Argos.
internal val RefBg: Color @Composable get() = MaterialTheme.colorScheme.background
internal val RefPanel: Color @Composable get() = MaterialTheme.colorScheme.surface
internal val RefPink: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val RefBlue: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val RefCyan: Color @Composable get() = MaterialTheme.colorScheme.secondary
internal val RefOrange: Color @Composable get() = MaterialTheme.colorScheme.tertiary
internal val RefText: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val RefMuted: Color @Composable get() = MaterialTheme.colorScheme.onSurface


/**
 * Shared Argos styling for Material 3 OutlinedTextField call sites.
 * Existing field modifiers, keyboard options, transformations, validation,
 * and single-/multi-line behaviour are passed through unchanged.
 */
@Composable
internal fun RefButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth()) {
        Text(label)
    }
}

@Composable
internal fun RefLabel(text: String, color: Color? = null) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = color ?: RefText)
}

internal fun refRows(value: String): List<Pair<String, String>> {
    val lines = value.lines()
    val rows = mutableListOf<Pair<String, String>>()
    var index = 0
    while (index < lines.size) {
        val line = lines[index].trim()
        val split = line.indexOf(':')
        if (split > 0) {
            val key = line.substring(0, split).trim()
            var fieldValue = line.substring(split + 1).trim()
            if (fieldValue.isBlank() && index + 1 < lines.size && !lines[index + 1].contains(':')) {
                fieldValue = lines[index + 1].trim()
                index++
            }
            rows += key to fieldValue
        } else if (line.startsWith("#")) {
            rows += "Subnet" to line
        }
        index++
    }
    return rows
}

internal fun formatRefNumber(label: String, value: String, notation: String): String {
    val numericLabels = setOf("Block Size", "Network Bits", "Host Bits", "Required Hosts", "Available Space",
        "Usable Hosts", "Total Hosts", "Total Addresses", "Addresses", "Possible Networks", "Network Space",
        "Major Network Space", "Total Space Required", "Subnets Required", "IP Count", "Devices",
        "Watched", "Online", "Offline", "Device Changes", "Latency Samples",
        "Services", "Needs Review", "Affected Devices", "Caution Devices", "Unaffected Devices", "Access Points", "Saved Plans", "DNS Addresses", "Trusted", "Untrusted", "Unknown", "Device Groups", "Identified Devices", "Hosts Checked", "Open Ports", "Total addresses", "/64 subnets")
    if (label !in numericLabels || !value.matches(Regex("\\d+"))) return value
    val number = runCatching { java.math.BigInteger(value) }.getOrNull() ?: return value
    val locale = if (notation == "indian") java.util.Locale("en", "IN") else java.util.Locale.US
    return java.text.NumberFormat.getIntegerInstance(locale).format(number)
}

@Composable
internal fun RefResult(title: String, value: String, compact: Boolean = false) {
    val rawRows = refRows(value)
    val rawMap = rawRows.toMap()
    val rows = if (title == "RESULTS" && rawMap.containsKey("IP")) {
        listOf(
            "IP Address" to "${rawMap["IP"].orEmpty()}/${rawMap["CIDR"].orEmpty()}",
            "IP (binary)" to rawMap["IP (binary)"].orEmpty(),
            "Subnet Mask" to rawMap["Subnet Mask"].orEmpty(),
            "Subnet Mask (binary)" to rawMap["Mask (binary)"].orEmpty(),
            "Wildcard Mask" to rawMap["Wildcard"].orEmpty(),
            "Wildcard (binary)" to rawMap["Wildcard (binary)"].orEmpty(),
            "Block Size" to rawMap["Block Size"].orEmpty(),
            "Network Bits" to rawMap["Network Bits"].orEmpty(),
            "Host Bits" to rawMap["Host Bits"].orEmpty(),
            "Network Address" to rawMap["Network Address"].orEmpty(),
            "First IP" to rawMap["First IP"].orEmpty(),
            "Last IP" to rawMap["Last IP"].orEmpty(),
            "Broadcast" to rawMap["Broadcast"].orEmpty()
        ).filter { it.second.isNotBlank() }
    } else if (title == "SUMMARIZATION RESULT" && rawMap.containsKey("Summary route")) {
        val route = rawMap["Summary route"].orEmpty()
        val networkIp = NetLogic.parseIp(route.substringBefore('/')) ?: 0L
        val prefix = route.substringAfter('/', "32").toIntOrNull()?.coerceIn(0, 32) ?: 32
        val mask = NetLogic.maskOf(prefix)
        val maskParts = NetLogic.fmt(mask).split(".").mapNotNull { it.toIntOrNull() }
        val partialOctet = maskParts.firstOrNull { it != 255 }
        val blockSize = partialOctet?.let { 256 - it } ?: 1
        val broadcast = networkIp or (mask.inv() and 0xFFFFFFFFL)
        val first = if (prefix >= 31) networkIp else networkIp + 1
        val last = if (prefix >= 31) broadcast else broadcast - 1
        listOf(
            "Summary Address" to route,
            "Summary (binary)" to NetLogic.bin(networkIp),
            "Subnet Mask" to NetLogic.fmt(mask),
            "Block Size" to blockSize.toString(),
            "Wildcard Mask" to NetLogic.fmt(mask.inv() and 0xFFFFFFFFL),
            "First IP" to NetLogic.fmt(first),
            "Last IP" to NetLogic.fmt(last),
            "Broadcast" to NetLogic.fmt(broadcast)
        )
    } else rawRows
    val context = androidx.compose.ui.platform.LocalContext.current
    val notation = context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, value)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "Share $title"))
                }) { AppIcon("share", "Share $title") }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Text(title) }
                IconButton(onClick = {
                    val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText(title, value))
                }) { AppIcon("content_copy", "Copy all results") }
            }
            Spacer(Modifier.height(12.dp))
            rows.forEachIndexed { index, row ->
                Column(Modifier.fillMaxWidth().padding(vertical = if (compact) 3.dp else 6.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(row.first, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatRefNumber(row.first, row.second, notation), style = MaterialTheme.typography.bodyMedium)
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText(row.first, row.second))
                            },
                            modifier = Modifier.size(36.dp)
                        ) { AppIcon("content_copy", "Copy ${row.first}") }
                    }
                    val primaryBeforeBinary = row.first in setOf("IP Address", "Subnet Mask", "Wildcard Mask", "Summary Address") &&
                        rows.getOrNull(index + 1)?.first in setOf("IP (binary)", "Subnet Mask (binary)", "Wildcard (binary)")
                    if (!compact && index < rows.lastIndex && !primaryBeforeBinary) {
                        Spacer(Modifier.height(5.dp))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun RefVlsmSummary(address: String, prefixText: String, requirements: List<String>) {
    val prefix = prefixText.toIntOrNull()?.takeIf { it in 0..32 } ?: return
    val ip = NetLogic.parseIp(address) ?: return
    val mask = NetLogic.maskOf(prefix)
    val network = ip and mask
    val networkSpace = 1L shl (32 - prefix)
    val requiredSpace = NetLogic.vlsmAllocatedAddressCount(requirements)
    val percent = if (networkSpace > 0) ((requiredSpace.toDouble() / networkSpace) * 100).roundToInt().coerceIn(0, 100) else 0
    val trackColor = MaterialTheme.colorScheme.surface
    val progressBrush = Brush.sweepGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary))
    val markerColor = RefText
    val context = androidx.compose.ui.platform.LocalContext.current
    val notation = context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    val numberLocale = if (notation == "indian") java.util.Locale("en", "IN") else java.util.Locale.US
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("VLSM Summary:")
        Card() {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.requiredSize(116.dp)) {
                        val strokeWidth = 6.dp.toPx()
                        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        val arcBounds = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth)
                        val arcTopLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val startAngle = 135f
                        val sweepAngle = 270f
                        drawArc(color = trackColor, startAngle = startAngle, sweepAngle = sweepAngle, useCenter = false,
                            topLeft = arcTopLeft, size = arcBounds, style = stroke)
                        drawArc(brush = progressBrush, startAngle = startAngle,
                            sweepAngle = sweepAngle * percent / 100f, useCenter = false,
                            topLeft = arcTopLeft, size = arcBounds, style = stroke)
                        val angle = Math.toRadians((startAngle + sweepAngle * percent / 100f).toDouble())
                        val radius = minOf(size.width, size.height) / 2f - strokeWidth / 2f
                        val markerX = size.width / 2f + cos(angle).toFloat() * radius
                        val markerY = size.height / 2f + sin(angle).toFloat() * radius
                        drawCircle(color = markerColor, radius = 5.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(markerX, markerY))
                    }
                    Text("$percent%")
                }
                Text("Approximate Space Usage", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                val rows = listOf(
                    "Major IP address" to "$address/$prefix",
                    "Major Network" to "${NetLogic.fmt(network)}/$prefix",
                    "Subnet Mask" to NetLogic.fmt(mask),
                    "Major Network Space" to java.text.NumberFormat.getIntegerInstance(numberLocale).format(networkSpace),
                    "Subnets Required" to requirements.size.toString(),
                    "Total Space Required" to java.text.NumberFormat.getIntegerInstance(numberLocale).format(requiredSpace)
                )
                rows.forEachIndexed { index, row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(row.first, modifier = Modifier.weight(1f))
                        Text(formatRefNumber(row.first, row.second, notation), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                    if (index < rows.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
internal fun RefSubnetResults(output: String) {
    val sections = output.split(Regex("(?m)(?=^#\\d+\\s)")).filter { it.trimStart().startsWith("#") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val notation = context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    val needLines = output.lineSequence().filter { it.trim().startsWith("Need ") }.toList()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Calculated Subnet(s):")
            IconButton(onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, output)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "VLSM Results")
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share VLSM Results"))
            }) { AppIcon("share", "Share calculated subnets") }
        }
        sections.forEachIndexed { index, section ->
            var expanded by remember(section) { mutableStateOf(true) }
            val lines = section.lines()
            val heading = lines.firstOrNull().orEmpty().trim()
            val network = heading.substringAfter(Regex("#\\d+\\s").find(heading)?.value.orEmpty()).trim()
            val needLine = needLines.getOrNull(index).orEmpty()
            val needMatch = Regex("Need\\s+(\\d+)\\s+hosts\\s+\\(usable:\\s*(\\d+)").find(needLine)
            val requestedHosts = needMatch?.groupValues?.getOrNull(1).orEmpty()
            val networkIp = NetLogic.parseIp(network.substringBefore('/'))
            val prefix = network.substringAfter('/', "").toIntOrNull()?.takeIf { it in 0..32 }
            val derivedBroadcast = if (networkIp != null && prefix != null) {
                NetLogic.fmt(networkIp + (1L shl (32 - prefix)) - 1L)
            } else ""
            val derivedFirst = if (networkIp != null && prefix != null) {
                NetLogic.fmt(if (prefix >= 31) networkIp else networkIp + 1L)
            } else ""
            val derivedLast = if (networkIp != null && prefix != null) {
                val broadcastValue = networkIp + (1L shl (32 - prefix)) - 1L
                NetLogic.fmt(if (prefix >= 31) broadcastValue else broadcastValue - 1L)
            } else ""
            val mask = lines.firstOrNull { it.trim().startsWith("Mask:") }?.substringAfter(':')?.trim()
                ?.takeIf { it.isNotBlank() } ?: prefix?.let { NetLogic.fmt(NetLogic.maskOf(it)) }.orEmpty()
            val hostRange = lines.firstOrNull { it.trim().startsWith("Hosts:") }?.substringAfter(':')?.trim().orEmpty()
            val firstIp = hostRange.substringBefore(" - ").trim().ifBlank { derivedFirst }
            val lastIp = hostRange.substringAfter(" - ", "").trim().ifBlank { derivedLast }
            val broadcast = lines.firstOrNull { it.trim().startsWith("Broadcast:") }?.substringAfter(':')?.trim()
                ?.ifBlank { derivedBroadcast } ?: derivedBroadcast
            val availableSpace = needMatch?.groupValues?.getOrNull(2)
                ?: Regex("Usable hosts:\\s*(\\d+)").find(lines.firstOrNull { it.contains("Addresses:") }.orEmpty())?.groupValues?.getOrNull(1).orEmpty()
            val fields = listOf(
                "Required Hosts" to requestedHosts.ifBlank { "—" },
                "Available Space" to availableSpace.ifBlank { "—" },
                "Network ID" to network.ifBlank { "—" },
                "Subnet Mask" to mask.ifBlank { "—" },
                "First IP" to firstIp.ifBlank { "—" },
                "Last IP" to lastIp.ifBlank { "—" },
                "Broadcast" to broadcast.ifBlank { "—" }
            )
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Net ${index + 1}")
                        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterEnd)) {
                            Text(if (expanded) "⌃" else "⌄")
                        }
                    }
                    if (expanded) {
                        fields.forEachIndexed { rowIndex, row ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(row.first, modifier = Modifier.weight(1f))
                                Text(formatRefNumber(row.first, row.second, notation), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                            if (rowIndex < fields.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun RefFlsmResults(output: String) {
    val sections = output.split(Regex("(?m)(?=^#\\d+\\s)")).filter { it.trimStart().startsWith("#") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val notation = context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Calculated Subnet(s):")
            IconButton(onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, output)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "FLSM Results")
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share FLSM Results"))
            }) { AppIcon("share", "Share calculated subnets") }
        }
        sections.forEachIndexed { index, section ->
            val lines = section.lines()
            val heading = lines.firstOrNull().orEmpty().trim()
            val network = heading.substringAfter(Regex("#\\d+\\s").find(heading)?.value.orEmpty()).trim()
            val networkIp = NetLogic.parseIp(network.substringBefore('/'))
            val prefix = network.substringAfter('/', "").toIntOrNull()?.takeIf { it in 0..32 }
            val broadcastValue = if (networkIp != null && prefix != null) {
                networkIp + (1L shl (32 - prefix)) - 1L
            } else null
            val broadcast = lines.firstOrNull { it.trim().startsWith("Broadcast:") }
                ?.substringAfter(':')?.trim().orEmpty()
                .ifBlank { broadcastValue?.let(NetLogic::fmt).orEmpty() }
            val hostRange = lines.firstOrNull { it.trim().startsWith("Hosts:") }
                ?.substringAfter(':')?.trim().orEmpty()
            val firstIp = hostRange.substringBefore(" - ").trim().ifBlank {
                if (networkIp != null && prefix != null) NetLogic.fmt(if (prefix >= 31) networkIp else networkIp + 1L) else ""
            }
            val lastIp = hostRange.substringAfter(" - ", "").trim().ifBlank {
                if (broadcastValue != null && prefix != null) NetLogic.fmt(if (prefix >= 31) broadcastValue else broadcastValue - 1L) else ""
            }
            val mask = lines.firstOrNull { it.trim().startsWith("Mask:") }
                ?.substringAfter(':')?.trim().orEmpty()
                .ifBlank { prefix?.let { NetLogic.fmt(NetLogic.maskOf(it)) }.orEmpty() }
            val availableSpace = Regex("Usable hosts:\\s*(\\d+)")
                .find(lines.firstOrNull { it.contains("Addresses:") }.orEmpty())
                ?.groupValues?.getOrNull(1).orEmpty()
            val fields = listOf(
                "Available Space" to availableSpace.ifBlank { "—" },
                "Network ID" to network.ifBlank { "—" },
                "Subnet Mask" to mask.ifBlank { "—" },
                "First IP" to firstIp.ifBlank { "—" },
                "Last IP" to lastIp.ifBlank { "—" },
                "Broadcast" to broadcast.ifBlank { "—" }
            )
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Net ${index + 1}")
                    }
                    fields.forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(row.first, modifier = Modifier.weight(1f))
                            Text(formatRefNumber(row.first, row.second, notation), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        if (rowIndex < fields.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}








