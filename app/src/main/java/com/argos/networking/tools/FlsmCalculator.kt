package com.argos.networking
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ReferenceFlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var count by remember { mutableStateOf("") }
    var output by remember { mutableStateOf<String?>(null) }
    val cidrInteraction = remember { MutableInteractionSource() }
    val cidrFocused by cidrInteraction.collectIsFocusedAsState()
    Column(Modifier.fillMaxWidth().background(RefBg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        RefLabel("Major IP Address:", RefBlue)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(value = address, onValueChange = { address = it; output = null }, modifier = Modifier.weight(4f), singleLine = true, label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.1.1") })
            Text("/", color = RefText, fontSize = 18.sp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("CIDR", color = RefMuted, fontSize = 12.sp, maxLines = 1)
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { prefix = it.filter(Char::isDigit).take(2); output = null },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    placeholder = { Text("1-32") },
                    interactionSource = cidrInteraction,
                    trailingIcon = {
                        if (cidrFocused && prefix.isNotEmpty()) {
                            IconButton(onClick = { prefix = ""; output = null }) {
                                AppIcon("close", "Clear CIDR")
                            }
                        }
                    }
                )
            }
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                RefLabel("Subnets", RefBlue)
                Spacer(Modifier.weight(1f))
                OutlinedTextField(value = count, onValueChange = { count = it.filter(Char::isDigit); output = null }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text("Subnets") }, placeholder = { Text("E.g. 5") })
            }
            Text("Number of subnets required:", color = RefMuted, fontSize = 14.sp)
        }
        Spacer(Modifier.height(4.dp))
        RefButton("CALCULATE", { output = NetLogic.flsm("$address/$prefix", false, count) })
        output?.let { result ->
            if (!Regex("(?m)^#\\d+\\s").containsMatchIn(result)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(10.dp)) {
                    Text(result, color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp, modifier = Modifier.fillMaxWidth().padding(14.dp))
                }
            } else {
                RefFlsmResults(result)
            }
        }
    }
}
