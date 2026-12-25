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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ReferenceSummaryScreen() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var entry by remember { mutableStateOf("") }
    var networks by remember { mutableStateOf(listOf<String>()) }
    var output by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RefLabel("Add IP Address", RefBlue)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = entry, onValueChange = { entry = it; output = null }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.10.10") })
            IconButton(onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (pasted.isNotBlank()) { entry = pasted.trim(); output = null }
            }) { AppIcon("content_paste") }
            IconButton(onClick = {
                if (NetLogic.parseIp(entry.trim()) != null && entry.trim() !in networks) {
                    networks = networks + entry.trim()
                    entry = ""
                    output = null
                }
            }) { AppIcon("add", "Add IP Address") }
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
                            }) { AppIcon("content_copy", "Copy $network") }
                        }
                        if (index < networks.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
        RefButton(
            "CALCULATE",
            { output = NetLogic.summarize(networks.joinToString("\n")) },
            enabled = networks.isNotEmpty()
        )
        Spacer(Modifier.height(10.dp))
        output?.let { RefResult("SUMMARIZATION RESULT", it) }
    }
}
