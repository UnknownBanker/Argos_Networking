package com.argos.networking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

private val RefBg = Color(0xFF11121F)
private val RefPanel = Color(0xFF20212C)
private val RefField = Color(0xFF343540)
private val RefPink = Color(0xFFE91E63)
private val RefBlue = Color(0xFF00C9D5)
private val RefCyan = Color(0xFF00C9D5)
private val RefOrange = Color(0xFFFFA000)
private val RefText = Color(0xFFF2F1F7)
private val RefMuted = Color(0xFFB9B8C7)

@Composable
private fun RefInput(value: String, onValue: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, number: Boolean = false, error: Boolean = false, outlined: Boolean = false, centered: Boolean = true, fieldHeight: Int = 42) {
    OutlinedTextField(
        value = value, onValueChange = onValue, placeholder = { Box(Modifier.fillMaxWidth(), contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart) {
            Text(placeholder, color = RefMuted, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
        } },
        singleLine = true, modifier = modifier.height(fieldHeight.dp),
        textStyle = androidx.compose.ui.text.TextStyle(color = RefText, fontSize = 16.sp, fontFamily = FontFamily.Monospace,
            textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = RefText, unfocusedTextColor = RefText,
            focusedContainerColor = RefField, unfocusedContainerColor = RefField,
            focusedBorderColor = if (error) Color(0xFFFF5252) else if (outlined) RefBlue else RefCyan, unfocusedBorderColor = if (error || outlined) if (error) Color(0xFFFF5252) else RefBlue else Color.Transparent,
            cursorColor = RefPink
        ),
        shape = RoundedCornerShape(9.dp)
    )
}

@Composable
private fun RefField(value: String, onValue: (String) -> Unit, label: String, modifier: Modifier = Modifier, number: Boolean = false) {
    Column(modifier) {
        Text("$label:", color = RefBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        RefInput(value, onValue, "E.g. 192.168.1.1", Modifier.fillMaxWidth(), number)
    }
}
@Composable
private fun RefButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(40.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RefPink, disabledContainerColor = RefPink.copy(alpha = .35f))
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun RefLabel(text: String, color: Color = RefCyan) {
    Text(text, color = color, fontSize = 16.sp, fontWeight = FontWeight.Bold)
}

private fun refRows(value: String): List<Pair<String, String>> {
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

@Composable
private fun RefResult(title: String, value: String, compact: Boolean = false) {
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1E27))
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            val context = androidx.compose.ui.platform.LocalContext.current
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, value)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, title)
                    }
                    context.startActivity(android.content.Intent.createChooser(intent, "Share $title"))
                }) { AppIcon("share", "Share $title", Modifier.size(22.dp), RefMuted) }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(title, color = RefCyan, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(40.dp))
            }
            Spacer(Modifier.height(18.dp))
            rows.forEachIndexed { index, row ->
                Column(Modifier.fillMaxWidth().padding(vertical = if (compact) 3.dp else 6.dp)) {
                    val binaryRow = row.first in setOf("IP (binary)", "Subnet Mask (binary)", "Wildcard (binary)", "Summary (binary)")
                    if (binaryRow) {
                        Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace,
                            modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(row.first, color = RefBlue, fontSize = 17.sp, modifier = Modifier.weight(1f))
                            Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace)
                        }
                    }
                    val primaryBeforeBinary = row.first in setOf("IP Address", "Subnet Mask", "Wildcard Mask", "Summary Address") &&
                        rows.getOrNull(index + 1)?.first in setOf("IP (binary)", "Subnet Mask (binary)", "Wildcard (binary)")
                    if (!compact && index < rows.lastIndex && !primaryBeforeBinary) {
                        Spacer(Modifier.height(7.dp))
                        HorizontalDivider(color = Color(0xFF41414A))
                    }
                }
            }
        }
    }
}

@Composable
fun ReferenceSubnetScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableFloatStateOf(24f) }
    var output by remember { mutableStateOf<String?>(null) }
    val p = prefix.toInt()
    val previewAddress = address.ifBlank { "192.168.1.1" }
    val info = NetLogic.subnetInfo("$previewAddress/$p")
    val values = refRows(info).toMap()
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column {
            Text("IP Address:", color = RefBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RefInput(address, { address = it; output = null }, "E.g. 192.168.1.1", Modifier.weight(4f))
                Text("/", color = RefText, fontSize = 18.sp)
                RefInput(p.toString(), { it.toFloatOrNull()?.let { n -> prefix = n.coerceIn(0f, 32f) }; output = null }, "24", Modifier.weight(1f), true)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Subnet Mask: ", color = RefBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(values["Subnet Mask"] ?: "—", color = RefText, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
        }
        Card(colors = CardDefaults.cardColors(containerColor = RefPanel), shape = RoundedCornerShape(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 24.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(4.dp).height(68.dp).background(RefPink))
                Column(Modifier.weight(1f)) {
                    Text("Network Bits: $p", color = RefCyan, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Networks: ${java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(1L shl p)}", color = RefCyan, fontSize = 15.sp)
                }
                Box(Modifier.width(4.dp).height(68.dp).background(RefOrange))
                Column(Modifier.weight(1f)) {
                    Text("Host Bits: ${32-p}", color = RefCyan, fontSize = 15.sp)
                    Spacer(Modifier.height(12.dp))
                    Text("Hosts: ${values["Usable Hosts"] ?: "—"}", color = RefCyan, fontSize = 15.sp)
                }
            }
        }
        Column {
            Text("Prefix Length:", color = RefBlue, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Slider(value = prefix, onValueChange = { prefix = it; output = null }, valueRange = 0f..32f, steps = 31,
                colors = SliderDefaults.colors(thumbColor = RefPink, activeTrackColor = RefPink, inactiveTrackColor = RefOrange))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("0", "8", "16", "24", "32").forEach { Text(it, color = RefMuted, fontSize = 12.sp) }
            }
        }
        Spacer(Modifier.height(18.dp))
        RefButton("CALCULATE", { val target = address.ifBlank { "192.168.1.1" }; output = if (NetLogic.parseIp(target) == null) "Invalid IPv4 address." else NetLogic.subnetInfo("$target/$p") }, true)
        output?.let { Spacer(Modifier.height(14.dp)); RefResult("RESULTS", it) }
    }
}

@Composable
fun ReferenceClassScreen() {
    var address by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("IP Address", RefBlue)
        RefInput(address, { address = it; output = null }, "E.g. 192.168.1.1", Modifier.fillMaxWidth())
        output?.let { RefResult("IP DATA", it) }
        RefButton("CALCULATE", { output = NetLogic.classInfo(address) })
    }
}

@Composable
fun ReferenceBaseScreen() {
    var tab by remember { mutableIntStateOf(0) }
    var binary by remember { mutableStateOf("") }
    var octal by remember { mutableStateOf("") }
    var decimal by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    var ipOutput by remember { mutableStateOf("IP to Binary Conversion Result") }
    fun convert(value: String, base: Int) {
        if (value.isBlank()) { binary = ""; octal = ""; decimal = ""; hex = ""; return }
        val rows = refRows(NetLogic.convert(value, base)).toMap()
        if (rows.isNotEmpty()) {
            binary = rows["Binary (2)"].orEmpty(); octal = rows["Octal (8)"].orEmpty()
            decimal = rows["Decimal (10)"].orEmpty(); hex = rows["Hex (16)"].orEmpty()
        } else when (base) { 2 -> binary = value; 8 -> octal = value; 10 -> decimal = value; 16 -> hex = value }
    }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab, containerColor = RefBg, contentColor = RefCyan) {
            Tab(tab == 0, { tab = 0 }, icon = { Text("⇄", color = if (tab == 0) RefCyan else RefMuted, fontSize = 24.sp) }, text = { Text("Base Converter", fontSize = 13.sp) })
            Tab(tab == 1, { tab = 1 }, icon = { Text("⇄", color = if (tab == 1) RefCyan else RefMuted, fontSize = 24.sp) }, text = { Text("IP to Binary", fontSize = 13.sp) })
        }
        if (tab == 0) {
            RefLabel("BASE CONVERTER", RefBlue)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Binary (Base 2)", color = RefBlue, fontSize = 13.sp)
                RefInput(binary, { convert(it, 2) }, "E.g. 11001", Modifier.fillMaxWidth(), outlined = true)
                Text("${binary.length}/50", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End, color = RefBlue, fontSize = 12.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RefInput(octal, { convert(it, 8) }, "Octal (Base 8)", Modifier.fillMaxWidth(), centered = false)
                Text("${octal.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End, color = RefBlue, fontSize = 12.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RefInput(decimal, { convert(it, 10) }, "Decimal (Base 10)", Modifier.fillMaxWidth(), number = true, centered = false)
                Text("${decimal.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End, color = RefBlue, fontSize = 12.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RefInput(hex, { convert(it, 16) }, "Hexadecimal (Base 16)", Modifier.fillMaxWidth(), centered = false)
                Text("${hex.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End, color = RefBlue, fontSize = 12.sp)
            }
        } else {
            RefLabel("IP TO BINARY CONVERSION", RefBlue)
            RefLabel("IP Address", RefBlue)
            RefInput(ip, { ip = it }, "E.g. 192.168.10.20", Modifier.fillMaxWidth(), error = ip.isBlank())
            if (ip.isBlank()) Text("Required", color = Color(0xFFFF5252), fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1E27)), shape = RoundedCornerShape(10.dp)) {
                Box(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(14.dp), contentAlignment = Alignment.Center) {
                    Text(ipOutput, color = RefMuted, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                }
            }
            RefButton("CONVERT", {
                ipOutput = NetLogic.parseIp(ip)?.let { NetLogic.bin(it) } ?: "Invalid IPv4 address."
            })
        }
    }
}

@Composable
private fun RefVlsmSummary(address: String, prefixText: String, requirements: List<String>) {
    val prefix = prefixText.toIntOrNull()?.takeIf { it in 0..32 } ?: return
    val ip = NetLogic.parseIp(address) ?: return
    val mask = NetLogic.maskOf(prefix)
    val network = ip and mask
    val networkSpace = ((1L shl (32 - prefix)) - 4L).coerceAtLeast(0L)
    val requiredSpace = requirements.sumOf { it.toLongOrNull() ?: 0L }
    val percent = if (networkSpace > 0) ((requiredSpace.toDouble() / networkSpace) * 100).roundToInt().coerceIn(0, 100) else 0
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("VLSM Summary:", color = RefBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1E27)), shape = RoundedCornerShape(12.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.requiredSize(116.dp)) {
                        val strokeWidth = 6.dp.toPx()
                        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        val arcBounds = androidx.compose.ui.geometry.Size(size.width - strokeWidth, size.height - strokeWidth)
                        val arcTopLeft = androidx.compose.ui.geometry.Offset(strokeWidth / 2f, strokeWidth / 2f)
                        val startAngle = 135f
                        val sweepAngle = 270f
                        drawArc(color = RefField, startAngle = startAngle, sweepAngle = sweepAngle, useCenter = false,
                            topLeft = arcTopLeft, size = arcBounds, style = stroke)
                        drawArc(brush = Brush.sweepGradient(listOf(RefPink, RefBlue)), startAngle = startAngle,
                            sweepAngle = sweepAngle * percent / 100f, useCenter = false,
                            topLeft = arcTopLeft, size = arcBounds, style = stroke)
                        val angle = Math.toRadians((startAngle + sweepAngle * percent / 100f).toDouble())
                        val radius = minOf(size.width, size.height) / 2f - strokeWidth / 2f
                        val markerX = size.width / 2f + cos(angle).toFloat() * radius
                        val markerY = size.height / 2f + sin(angle).toFloat() * radius
                        drawCircle(color = RefText, radius = 5.dp.toPx(),
                            center = androidx.compose.ui.geometry.Offset(markerX, markerY))
                    }
                    Text("$percent%", color = RefText, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                }
                Text("Approximate Space Usage", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    color = RefText, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                val rows = listOf(
                    "Major IP address" to "$address/$prefix",
                    "Major Network" to "${NetLogic.fmt(network)}/$prefix",
                    "Subnet Mask" to NetLogic.fmt(mask),
                    "Major Network Space" to java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(networkSpace),
                    "Subnets Required" to requirements.size.toString(),
                    "Total Space Required" to java.text.NumberFormat.getIntegerInstance(java.util.Locale.US).format(requiredSpace)
                )
                rows.forEachIndexed { index, row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(row.first, color = RefBlue, fontSize = 17.sp, modifier = Modifier.weight(1f))
                        Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                    }
                    if (index < rows.lastIndex) HorizontalDivider(color = Color(0xFF41414A))
                }
            }
        }
    }
}

@Composable
private fun RefSubnetResults(output: String) {
    val sections = output.split(Regex("(?m)(?=^#\\d+\\s)")).filter { it.trimStart().startsWith("#") }
    val context = androidx.compose.ui.platform.LocalContext.current
    val needLines = output.lineSequence().filter { it.trim().startsWith("Need ") }.toList()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Calculated Subnet(s):", color = RefBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"; putExtra(android.content.Intent.EXTRA_TEXT, output)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "VLSM Results")
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share VLSM Results"))
            }) { AppIcon("share", "Share calculated subnets", Modifier.size(22.dp), RefMuted) }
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
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1E27)), shape = RoundedCornerShape(10.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Net ${index + 1}", color = RefCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        TextButton(onClick = { expanded = !expanded }, modifier = Modifier.align(Alignment.CenterEnd)) {
                            Text(if (expanded) "⌃" else "⌄", color = RefCyan, fontSize = 20.sp)
                        }
                    }
                    if (expanded) {
                        fields.forEachIndexed { rowIndex, row ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(row.first, color = RefBlue, fontSize = 17.sp, modifier = Modifier.weight(1f))
                                Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                            }
                            if (rowIndex < fields.lastIndex) HorizontalDivider(color = Color(0xFF41414A))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RefFlsmResults(output: String) {
    val sections = output.split(Regex("(?m)(?=^#\\d+\\s)")).filter { it.trimStart().startsWith("#") }
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Calculated Subnet(s):", color = RefBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = {
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(android.content.Intent.EXTRA_TEXT, output)
                    putExtra(android.content.Intent.EXTRA_SUBJECT, "FLSM Results")
                }
                context.startActivity(android.content.Intent.createChooser(intent, "Share FLSM Results"))
            }) { AppIcon("share", "Share calculated subnets", Modifier.size(22.dp), RefMuted) }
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
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1E27)), shape = RoundedCornerShape(10.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Net ${index + 1}", color = RefCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    fields.forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(row.first, color = RefBlue, fontSize = 17.sp, modifier = Modifier.weight(1f))
                            Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        if (rowIndex < fields.lastIndex) HorizontalDivider(color = Color(0xFF41414A))
                    }
                }
            }
        }
    }
}

@Composable
fun ReferenceFlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RefLabel("Major IP Address:", RefBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RefInput(address, { address = it; output = null }, "E.g. 192.168.1.1", Modifier.weight(4f))
            Text("/", color = RefText, fontSize = 18.sp)
            RefInput(prefix, { prefix = it.filter(Char::isDigit).take(2); output = null }, "1-32", Modifier.weight(1f), true)
        }
        RefLabel("Subnets", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Number of subnets required:", color = RefMuted, fontSize = 14.sp, modifier = Modifier.weight(1f))
            RefInput(count, { count = it.filter(Char::isDigit); output = null }, "E.g. 5", Modifier.weight(1f), true)
        }
        Spacer(Modifier.height(4.dp))
        RefButton("CALCULATE", { output = NetLogic.flsm("$address/$prefix", false, count) })
        output?.let { result ->
            if (!Regex("(?m)^#\\d+\\s").containsMatchIn(result)) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2028)), shape = RoundedCornerShape(10.dp)) {
                    Text(result, color = Color(0xFFFF8A80), fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(14.dp))
                }
            } else {
                RefFlsmResults(result)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceVlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var hostEntry by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf(listOf<String>()) }
    var output by remember { mutableStateOf<String?>(null) }
    val valid = NetLogic.parseIp(address) != null && prefix.toIntOrNull()?.let { it in 0..32 } == true &&
        requirements.isNotEmpty() && requirements.all { it.toLongOrNull()?.let { n -> n > 0 } == true }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val addSubnet = {
            if (hostEntry.toLongOrNull()?.let { it > 0 } == true) {
                requirements = requirements + hostEntry
                hostEntry = ""
                output = null
            }
        }
        RefLabel("Major IP Address:", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RefInput(address, { address = it; output = null }, "E.g. 192.168.1.1", Modifier.weight(4f), fieldHeight = 52)
            Text("/", color = RefText, fontSize = 18.sp)
            RefInput(prefix, { prefix = it.filter(Char::isDigit).take(2); output = null }, "1-32", Modifier.weight(1f), true, fieldHeight = 52)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(4f), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RefLabel("Add Subnet", RefBlue)
                Text("Number of hosts required:", color = RefMuted, fontSize = 16.sp)
                RefInput(hostEntry, { hostEntry = it.filter(Char::isDigit); output = null }, "E.g. 10", Modifier.width(118.dp), true, fieldHeight = 52)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(4.dp))
                IconButton(
                    onClick = addSubnet,
                    modifier = Modifier.size(40.dp).background(RefOrange, androidx.compose.foundation.shape.CircleShape)
                ) {
                    AppIcon("add", "Add subnet", Modifier.size(22.dp), RefBg)
                }
            }
        }
        Card(colors = CardDefaults.cardColors(containerColor = RefPanel), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("REQUIRED SUBNETS", color = RefCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { requirements = requirements.sortedByDescending { it.toLongOrNull() ?: 0L }; output = null }) {
                        AppIcon("filter_list", "Sort required subnets", Modifier.size(22.dp), RefOrange)
                    }
                }
                if (requirements.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(58.dp), contentAlignment = Alignment.Center) {
                        Text("No subnets!", color = RefMuted, fontSize = 15.sp)
                    }
                } else {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        requirements.forEachIndexed { index, hosts ->
                            Row(
                                Modifier.background(Color(0xFF292A35), RoundedCornerShape(12.dp))
                                    .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(28.dp).background(RefBlue, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                                    Text("${index + 1}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(8.dp))
                                Text("H: $hosts", color = RefText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    Modifier.size(24.dp).background(RefPink, androidx.compose.foundation.shape.CircleShape)
                                        .clickable { requirements = requirements.filterIndexed { i, _ -> i != index }; output = null },
                                    contentAlignment = Alignment.Center
                                ) {
                                    AppIcon("close", "Remove subnet ${index + 1}", Modifier.size(14.dp), Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(2.dp))
        RefButton("CALCULATE", { output = NetLogic.vlsm("$address/$prefix", requirements.joinToString(",")) })
        output?.let { result ->
            if (result.startsWith("ERROR:")) {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF3A2028)), shape = RoundedCornerShape(10.dp)) {
                    Text(result.removePrefix("ERROR:").trim(), color = Color(0xFFFF8A80), fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().padding(14.dp))
                }
            } else {
                RefVlsmSummary(address, prefix, requirements)
                RefSubnetResults(result)
            }
        }
    }
}

@Composable
fun ReferenceIpAddressListScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var entry by remember { mutableStateOf("") }
    var addresses by remember { mutableStateOf(listOf<String>()) }
    fun shareList() {
        if (addresses.isNotEmpty()) {
            val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(android.content.Intent.EXTRA_SUBJECT, "IP Address List")
                putExtra(android.content.Intent.EXTRA_TEXT, addresses.joinToString("\n"))
            }
            context.startActivity(android.content.Intent.createChooser(intent, "Share IP Address List"))
        }
    }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("Add IP Address", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RefInput(entry, { entry = it }, "E.g. 192.168.1.10", Modifier.weight(1f))
            IconButton(onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                if (NetLogic.parseIp(pasted) != null) entry = pasted
            }) { AppIcon("content_paste", "Paste IP address", Modifier.size(22.dp), RefMuted) }
        }
        RefButton("ADD IP ADDRESS", {
            val value = entry.trim()
            if (NetLogic.parseIp(value) != null && value !in addresses) {
                addresses = addresses + value
                entry = ""
            }
        }, enabled = NetLogic.parseIp(entry.trim()) != null && entry.trim() !in addresses)
        Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = RefPanel), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("IP ADDRESSES LIST", color = RefCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { shareList() }, enabled = addresses.isNotEmpty()) {
                            AppIcon("share", "Share IP address list", Modifier.size(20.dp), RefMuted)
                        }
                        IconButton(onClick = { addresses = emptyList() }, enabled = addresses.isNotEmpty()) {
                            AppIcon("delete", "Clear IP address list", Modifier.size(20.dp), RefMuted)
                        }
                    }
                }
                if (addresses.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(64.dp), contentAlignment = Alignment.Center) {
                        Text("No IP addresses added.", color = RefMuted, fontSize = 15.sp)
                    }
                } else {
                    addresses.forEachIndexed { index, address ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("IP ${index + 1}", color = RefBlue, fontSize = 13.sp)
                                Text(address, color = RefText, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
                                Text(NetLogic.parseIp(address)?.let { NetLogic.bin(it) }.orEmpty(),
                                    color = RefMuted, fontSize = 10.sp, fontFamily = FontFamily.Monospace)
                            }
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("IP address", address))
                            }) { AppIcon("content_copy", "Copy $address", Modifier.size(20.dp), RefOrange) }
                            IconButton(onClick = { addresses = addresses.filterIndexed { i, _ -> i != index } }) {
                                AppIcon("close", "Remove $address", Modifier.size(20.dp), RefPink)
                            }
                        }
                        if (index < addresses.lastIndex) HorizontalDivider(color = Color(0xFF41414A))
                    }
                }
            }
        }
    }
}

@Composable
fun ReferenceSummaryScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var entry by remember { mutableStateOf("") }
    var networks by remember { mutableStateOf(listOf<String>()) }
    var output by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("Add IP Address", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            RefInput(entry, { entry = it; output = null }, "E.g. 192.168.10.10", Modifier.weight(1f))
            IconButton(onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (pasted.isNotBlank()) { entry = pasted.trim(); output = null }
            }) { AppIcon("content_paste", "Paste IP address", Modifier.size(22.dp), RefMuted) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                if (NetLogic.parseIp(entry.trim()) != null && entry.trim() !in networks) {
                    networks = networks + entry.trim()
                    entry = ""
                    output = null
                }
            }) { Text("+  Add IP Address", color = RefOrange, fontSize = 15.sp, fontWeight = FontWeight.Bold) }
        }
        Card(colors = CardDefaults.cardColors(containerColor = RefPanel), shape = RoundedCornerShape(10.dp)) {
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("IP ADDRESSES LIST", color = RefCyan, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Swipe to Remove", color = RefMuted, fontSize = 12.sp)
                        Text("‹", color = RefPink, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }
                if (networks.isEmpty()) {
                    Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.Center) {
                        Text("No IP Addresses!", color = RefMuted, fontSize = 15.sp)
                    }
                } else {
                    networks.forEachIndexed { index, network ->
                        var dragOffset by remember(network) { mutableFloatStateOf(0f) }
                        Row(
                            Modifier.fillMaxWidth().graphicsLayer { translationX = dragOffset }
                                .pointerInput(network) {
                                    detectHorizontalDragGestures(
                                        onHorizontalDrag = { _, amount -> dragOffset = (dragOffset + amount).coerceIn(-180f, 0f) },
                                        onDragEnd = {
                                            if (dragOffset < -90f) {
                                                networks = networks.filterIndexed { i, _ -> i != index }
                                                output = null
                                            }
                                            dragOffset = 0f
                                        }
                                    )
                                }.padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("IP ${index + 1}", color = RefBlue, fontSize = 13.sp)
                                Text(network, color = RefText, fontFamily = FontFamily.Monospace, fontSize = 14.sp)
                                Text(NetLogic.parseIp(network)?.let { NetLogic.bin(it) }.orEmpty(), color = RefMuted, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                            }
                            IconButton(onClick = {
                                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                clipboard.setPrimaryClip(android.content.ClipData.newPlainText("IP address", network))
                            }) { AppIcon("content_copy", "Copy $network", Modifier.size(20.dp), RefOrange) }
                        }
                        if (index < networks.lastIndex) HorizontalDivider(color = Color(0xFF41414A))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        output?.let { RefResult("SUMMARIZATION RESULT", it) }
    }
}
