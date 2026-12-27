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
import androidx.compose.ui.platform.LocalContext
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ReferenceBaseScreen() {
    var tab by remember { mutableIntStateOf(0) }
    var binary by remember { mutableStateOf("") }
    var octal by remember { mutableStateOf("") }
    var decimal by remember { mutableStateOf("") }
    var hex by remember { mutableStateOf("") }
    var ip by remember { mutableStateOf("") }
    var ipOutput by remember { mutableStateOf("IP to Binary Conversion Result") }
    val context = LocalContext.current
    fun copyValue(label: String, value: String) {
        if (value.isNotBlank()) {
            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, value))
        }
    }
    fun convert(value: String, base: Int) {
        binary = ""
        octal = ""
        decimal = ""
        hex = ""
        if (value.isBlank()) return

        val conversion = NetLogic.convert(value, base)
        if (conversion.startsWith("Invalid")) {
            when (base) {
                2 -> binary = value
                8 -> octal = value
                10 -> decimal = value
                16 -> hex = value
            }
            return
        }

        val rows = refRows(conversion).toMap()
        binary = rows["Binary (2)"].orEmpty()
        octal = rows["Octal (8)"].orEmpty()
        decimal = rows["Decimal (10)"].orEmpty()
        hex = rows["Hex (16)"].orEmpty()
    }
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TabRow(selectedTabIndex = tab) {
            Tab(tab == 0, { tab = 0 }, icon = { Text("⇄") }, text = { Text("Base Converter") })
            Tab(tab == 1, { tab = 1 }, icon = { Text("⇄") }, text = { Text("IP to Binary") })
        }
        if (tab == 0) {
            RefLabel("BASE CONVERTER", RefBlue)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("Binary (Base 2)")
                OutlinedTextField(value = binary, onValueChange = { convert(it.take(50), 2) }, modifier = Modifier.fillMaxWidth(), singleLine = true, label = { Text("Binary") }, placeholder = { Text("E.g. 11001") }, trailingIcon = { IconButton(onClick = { copyValue("Binary", binary) }, enabled = binary.isNotBlank()) { AppIcon("content_copy", "Copy binary") } })
                Text("${binary.length}/50", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                OutlinedTextField(value = octal, onValueChange = { convert(it.take(15), 8) }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Octal (Base 8)") }, trailingIcon = { IconButton(onClick = { copyValue("Octal", octal) }, enabled = octal.isNotBlank()) { AppIcon("content_copy", "Copy octal") } })
                Text("${octal.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                OutlinedTextField(value = decimal, onValueChange = { convert(it.take(15), 10) }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Decimal (Base 10)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), trailingIcon = { IconButton(onClick = { copyValue("Decimal", decimal) }, enabled = decimal.isNotBlank()) { AppIcon("content_copy", "Copy decimal") } })
                Text("${decimal.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                OutlinedTextField(value = hex, onValueChange = { convert(it.take(15), 16) }, modifier = Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Hexadecimal (Base 16)") }, trailingIcon = { IconButton(onClick = { copyValue("Hexadecimal", hex) }, enabled = hex.isNotBlank()) { AppIcon("content_copy", "Copy hexadecimal") } })
                Text("${hex.length}/15", modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End)
            }
        } else {
            RefLabel("IP TO BINARY CONVERSION", RefBlue)
            RefLabel("IP Address", RefBlue)
            OutlinedTextField(value = ip, ipAddressField = true, onValueChange = { ip = it.take(15) }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = ip.isBlank(), label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.10.20") })
            if (ip.isBlank()) Text("Required", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(start = 16.dp))
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(ipOutput, modifier = Modifier.weight(1f))
                    IconButton(onClick = { copyValue("IPv4 binary", ipOutput) }, enabled = ipOutput != "IP to Binary Conversion Result" && !ipOutput.startsWith("Invalid")) { AppIcon("content_copy", "Copy binary IP") }
                }
            }
            RefButton("CONVERT", {
                ipOutput = NetLogic.parseIp(ip)?.let { NetLogic.bin(it) } ?: "Invalid IPv4 address."
            })
        }
    }
}
