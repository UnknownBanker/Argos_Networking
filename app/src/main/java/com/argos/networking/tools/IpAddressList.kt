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
            OutlinedTextField(value = entry, onValueChange = { entry = it }, modifier = Modifier.weight(1f), singleLine = true, label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.1.10") })
            IconButton(onClick = {
                val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty().trim()
                if (NetLogic.parseIp(pasted) != null) entry = pasted
            }) { AppIcon("content_paste") }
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
                            AppIcon("share", "Share IP address list")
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
                            }) { AppIcon("content_copy", "Copy $address") }
                            IconButton(onClick = { addresses = addresses.filterIndexed { i, _ -> i != index } }) {
                                AppIcon("close", "Remove $address", Modifier.size(20.dp), RefPink)
                            }
                        }
                        if (index < addresses.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    }
                }
            }
        }
    }
}
