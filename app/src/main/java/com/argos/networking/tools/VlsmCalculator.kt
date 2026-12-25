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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceVlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var hostEntry by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf(listOf<String>()) }
    var output by remember { mutableStateOf<String?>(null) }
    val cidrInteraction = remember { MutableInteractionSource() }
    val cidrFocused by cidrInteraction.collectIsFocusedAsState()
    val hostsInteraction = remember { MutableInteractionSource() }
    val hostsFocused by hostsInteraction.collectIsFocusedAsState()
    val valid = NetLogic.parseIp(address) != null && prefix.toIntOrNull()?.let { it in 0..32 } == true &&
        requirements.isNotEmpty() && requirements.all { it.toLongOrNull()?.let { n -> n > 0 } == true }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // Keep the CIDR and Hosts fields exactly the same width. The slash and
        // two 8dp gaps are accounted for before dividing the remaining row
        // width in the same 4:1 proportion as the IP Address and CIDR fields.
        val cidrWidth = (maxWidth - 28.dp) / 5f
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
                OutlinedTextField(value = address, onValueChange = { address = it; output = null }, modifier = Modifier.weight(4f), singleLine = true, label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.1.1") })
                Text("/", modifier = Modifier.width(12.dp), color = RefText, fontSize = 18.sp)
                Column(Modifier.width(cidrWidth), verticalArrangement = Arrangement.spacedBy(3.dp)) {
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
            // Same column widths as the IP/CIDR row: Hosts ends where IP Address ends,
            // and the add button is centred below CIDR.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                // Labels on the left, Hosts box on the right of the same row.
                Row(Modifier.weight(4f), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        RefLabel("Add Subnet", RefBlue)
                        Text("Number of hosts required:", color = RefMuted, fontSize = 16.sp)
                    }
                    Column(Modifier.width(cidrWidth), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Hosts", color = RefMuted, fontSize = 12.sp, maxLines = 1)
                        OutlinedTextField(
                            value = hostEntry,
                            onValueChange = { hostEntry = it.filter(Char::isDigit); output = null },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            placeholder = { Text("E.g. 10") },
                            interactionSource = hostsInteraction,
                            trailingIcon = {
                                if (hostsFocused && hostEntry.isNotEmpty()) {
                                    IconButton(onClick = { hostEntry = ""; output = null }) {
                                        AppIcon("close", "Clear Hosts")
                                    }
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(Modifier.width(cidrWidth).height(56.dp), contentAlignment = Alignment.Center) {
                    IconButton(onClick = addSubnet) {
                        AppIcon("add", "Add subnet")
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
                                    Modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                                        .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(Modifier.size(28.dp).background(RefBlue, androidx.compose.foundation.shape.CircleShape), contentAlignment = Alignment.Center) {
                                        Text("${index + 1}", color = MaterialTheme.colorScheme.onPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text("H: $hosts", color = RefText, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier.size(24.dp).background(RefPink, androidx.compose.foundation.shape.CircleShape)
                                            .clickable { requirements = requirements.filterIndexed { i, _ -> i != index }; output = null },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AppIcon("close", "Remove subnet ${index + 1}", Modifier.size(14.dp), MaterialTheme.colorScheme.onPrimary)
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
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer), shape = RoundedCornerShape(10.dp)) {
                        Text(result.removePrefix("ERROR:").trim(), color = MaterialTheme.colorScheme.onErrorContainer, fontSize = 14.sp,
                            modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                } else {
                    RefVlsmSummary(address, prefix, requirements)
                    RefSubnetResults(result)
                }
            }
        }
    }
}
