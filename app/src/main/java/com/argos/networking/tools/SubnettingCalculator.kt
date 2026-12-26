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
fun ReferenceSubnetScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableFloatStateOf(24f) }
    var prefixInput by remember { mutableStateOf("") }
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
                OutlinedTextField(value = address, onValueChange = { address = it; output = null }, modifier = Modifier.weight(4f), singleLine = true, label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.1.1") })
                Text("/", color = RefText, fontSize = 18.sp)
                OutlinedTextField(value = prefixInput, onValueChange = { text -> prefixInput = text.filter(Char::isDigit).take(2); prefixInput.toFloatOrNull()?.let { n -> prefix = n.coerceIn(0f, 32f) }; output = null }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = null, placeholder = { Text("24") }, clearable = false, removeTrailingIconSpace = true)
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
