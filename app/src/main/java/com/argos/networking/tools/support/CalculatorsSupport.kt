package com.argos.networking

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.ui.text.TextStyle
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
internal fun OutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = TextStyle(
        color = RefText,
        fontSize = 16.sp,
        fontFamily = FontFamily.Monospace,
        textAlign = TextAlign.Center
    ),
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    prefix: (@Composable () -> Unit)? = null,
    suffix: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: androidx.compose.foundation.text.KeyboardActions = androidx.compose.foundation.text.KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    interactionSource: androidx.compose.foundation.interaction.MutableInteractionSource? = null,
    shape: Shape = RoundedCornerShape(9.dp),
    colors: TextFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = RefText,
        unfocusedTextColor = RefText,
        disabledTextColor = RefText,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
        disabledContainerColor = MaterialTheme.colorScheme.surface,
        focusedBorderColor = RefBlue,
        unfocusedBorderColor = RefBlue,
        disabledBorderColor = RefBlue,
        errorBorderColor = MaterialTheme.colorScheme.error,
        focusedLabelColor = RefBlue,
        unfocusedLabelColor = RefMuted,
        disabledLabelColor = RefMuted,
        focusedPlaceholderColor = RefMuted,
        unfocusedPlaceholderColor = RefMuted,
        disabledPlaceholderColor = RefMuted,
        cursorColor = RefPink
    )
) {
    val fieldInteraction = interactionSource ?: remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val focused by fieldInteraction.collectIsFocusedAsState()
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    androidx.compose.material3.OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        readOnly = readOnly,
        textStyle = textStyle,
        label = label,
        placeholder = placeholder,
        leadingIcon = leadingIcon,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                trailingIcon?.invoke()
                if (focused && enabled && !readOnly) {
                    IconButton(onClick = {
                        onValueChange("")
                        focusManager.clearFocus(force = true)
                        keyboardController?.hide()
                    }) {
                        AppIcon("close", "Clear input and dismiss keyboard")
                    }
                }
            }
        },
        prefix = prefix,
        suffix = suffix,
        supportingText = supportingText,
        isError = isError,
        visualTransformation = visualTransformation,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        interactionSource = fieldInteraction,
        shape = shape,
        colors = colors
    )
}

@Composable
internal fun RefInput(value: String, onValue: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier, number: Boolean = false, error: Boolean = false, outlined: Boolean = true, centered: Boolean = true, labelText: String = placeholder) {
    OutlinedTextField(
        value = value, onValueChange = onValue, label = { Text(labelText) }, isError = error, placeholder = { Box(Modifier.fillMaxWidth(), contentAlignment = if (centered) Alignment.Center else Alignment.CenterStart) {
            Text(placeholder, color = RefMuted, fontSize = 16.sp, fontFamily = FontFamily.Monospace)
        } },
        singleLine = true, modifier = modifier,
        textStyle = androidx.compose.ui.text.TextStyle(color = RefText, fontSize = 16.sp, fontFamily = FontFamily.Monospace,
            textAlign = if (centered) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start),
        keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Decimal),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = RefText, unfocusedTextColor = RefText,
            focusedContainerColor = MaterialTheme.colorScheme.surface, unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = if (error) MaterialTheme.colorScheme.error else if (outlined) RefBlue else RefCyan, unfocusedBorderColor = if (error || outlined) if (error) MaterialTheme.colorScheme.error else RefBlue else Color.Transparent,
            cursorColor = RefPink
        ),
        shape = RoundedCornerShape(9.dp)
    )
}

@Composable
internal fun RefButton(label: String, onClick: () -> Unit, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = Modifier.fillMaxWidth().height(40.dp),
        shape = RoundedCornerShape(22.dp),
        colors = ButtonDefaults.buttonColors(containerColor = RefPink, disabledContainerColor = RefPink.copy(alpha = .35f))
    ) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
internal fun RefLabel(text: String, color: Color? = null) {
    Text(text, color = color ?: MaterialTheme.colorScheme.secondary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                }) { AppIcon("share", "Share $title") }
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
    val networkSpace = ((1L shl (32 - prefix)) - 4L).coerceAtLeast(0L)
    val requiredSpace = requirements.sumOf { it.toLongOrNull() ?: 0L }
    val percent = if (networkSpace > 0) ((requiredSpace.toDouble() / networkSpace) * 100).roundToInt().coerceIn(0, 100) else 0
    val trackColor = MaterialTheme.colorScheme.surface
    val progressBrush = Brush.sweepGradient(listOf(RefPink, RefBlue))
    val markerColor = RefText
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("VLSM Summary:", color = RefBlue, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(12.dp)) {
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
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(10.dp)) {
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
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(10.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Text("Net ${index + 1}", color = RefCyan, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    }
                    fields.forEachIndexed { rowIndex, row ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(row.first, color = RefBlue, fontSize = 17.sp, modifier = Modifier.weight(1f))
                            Text(row.second, color = RefMuted, fontSize = 17.sp, fontFamily = FontFamily.Monospace, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                        }
                        if (rowIndex < fields.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}








