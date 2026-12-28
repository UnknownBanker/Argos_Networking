package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReferenceVlsmScreen() {
    var address by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var hostEntry by remember { mutableStateOf("") }
    var requirements by remember { mutableStateOf(listOf<String>()) }
    var growthPercent by remember { mutableIntStateOf(0) }
    var output by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val numberNotation = context.getSharedPreferences("argos_settings", android.content.Context.MODE_PRIVATE)
        .getString("number_notation", "international") ?: "international"
    val savedPrefs = remember { context.getSharedPreferences("argos_vlsm_plans", android.content.Context.MODE_PRIVATE) }
    var savedPlans by remember { mutableStateOf(savedPrefs.getStringSet("plans", emptySet()).orEmpty().toList().sorted()) }
    var showSavedPlans by remember { mutableStateOf(false) }
    val validNetwork = NetLogic.parseIp(address.trim()) != null &&
        prefix.toIntOrNull()?.let { it in 0..30 } == true
    val validRequirements = requirements.isNotEmpty() &&
        requirements.all { it.toLongOrNull()?.let { n -> n > 0 } == true }
    val effectiveRequirements = requirements.map { raw ->
        val hosts = raw.toLong()
        ceil(hosts.toDouble() * (100 + growthPercent) / 100.0).toLong().toString()
    }
    val valid = validNetwork && validRequirements &&
        effectiveRequirements.all { it.toLongOrNull()?.let { n -> n > 0 } == true }

    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cidrWidth = (maxWidth - 28.dp) / 5f
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val addSubnet = {
                if (hostEntry.toLongOrNull()?.let { it > 0 } == true) {
                    requirements = requirements + hostEntry
                    hostEntry = ""
                    output = null
                }
            }
            RefLabel("MAJOR IP ADDRESS", RefBlue)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(value = address, ipAddressField = true, onValueChange = { address = it; output = null }, modifier = Modifier.weight(4f), singleLine = true, label = { Text("IPv4 Address") }, placeholder = { Text("192.168.1.1") })
                Text("/")
                OutlinedTextField(value = prefix, onValueChange = { prefix = it.filter(Char::isDigit).take(2); output = null }, modifier = Modifier.width(cidrWidth), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text("CIDR") }, placeholder = { Text("0-30") }, isError = prefix.isNotBlank() && prefix.toIntOrNull()?.let { it !in 0..30 } != false)
            }
            RefLabel("ADD SUBNET REQUIREMENTS", RefBlue)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
                OutlinedTextField(value = hostEntry, onValueChange = { hostEntry = it.filter(Char::isDigit); output = null }, modifier = Modifier.weight(1f), singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), label = { Text("Hosts required") }, placeholder = { Text("e.g. 50") })
                IconButton(onClick = addSubnet, enabled = hostEntry.toLongOrNull()?.let { it > 0 } == true, modifier = Modifier.size(52.dp)) {
                    AppIcon("add", "Add subnet")
                }
            }
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("REQUIRED SUBNETS")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { requirements = requirements.sortedByDescending { it.toLongOrNull() ?: 0L }; output = null }, enabled = requirements.isNotEmpty()) {
                                AppIcon("sort", "Sort by hosts")
                            }
                            IconButton(onClick = { requirements = emptyList(); output = null }) {
                                AppIcon("delete", "Clear requirements")
                            }
                        }
                    }
                    if (requirements.isEmpty()) {
                        Box(Modifier.fillMaxWidth().height(58.dp), contentAlignment = Alignment.Center) { Text("Add host requirements to begin.") }
                    } else {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            requirements.forEachIndexed { index, hosts ->
                                InputChip(
                                    selected = false,
                                    onClick = { requirements = requirements.filterIndexed { i, _ -> i != index }; output = null },
                                    label = { Text("${index + 1}. ${formatRefNumber("Required Hosts", hosts, numberNotation)} hosts") },
                                    trailingIcon = { AppIcon("close", "Remove subnet ${index + 1}", Modifier.size(16.dp)) }
                                )
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        val nextNumber = savedPlans.size + 1
                        val plan = listOf("Plan $nextNumber", address.trim(), prefix, growthPercent.toString(), requirements.joinToString(",")).joinToString("|")
                        savedPlans = (savedPlans + plan).distinct().sorted()
                        savedPrefs.edit().putStringSet("plans", savedPlans.toSet()).apply()
                    },
                    enabled = valid,
                    modifier = Modifier.weight(1f)
                ) { AppIcon("download", "Save VLSM plan"); Spacer(Modifier.width(6.dp)); Text("Save Plan") }
                OutlinedButton(
                    onClick = { showSavedPlans = true },
                    enabled = savedPlans.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) { AppIcon("history", "Load saved VLSM plan"); Spacer(Modifier.width(6.dp)); Text("Saved Plans (${formatRefNumber("Saved Plans", savedPlans.size.toString(), numberNotation)})") }
            }
            RefLabel("GROWTH ALLOWANCE", RefBlue)
            Text("Reserve additional capacity for future host growth.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(0, 10, 20, 50, 100).forEach { percent ->
                    FilterChip(
                        selected = growthPercent == percent,
                        onClick = { growthPercent = percent; output = null },
                        label = { Text(if (percent == 0) "Off" else "+$percent%") }
                    )
                }
            }
            if (requirements.isNotEmpty() && growthPercent > 0) {
                Text(
                    "Adjusted host demand: ${effectiveRequirements.joinToString(" · ") { formatRefNumber("Required Hosts", it, numberNotation) }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            RefButton(
                "CALCULATE VLSM",
                { output = NetLogic.vlsm("$address/$prefix", effectiveRequirements.joinToString(",")) },
                enabled = valid
            )
            if (showSavedPlans) {
                AlertDialog(
                    onDismissRequest = { showSavedPlans = false },
                    title = { Text("Saved VLSM Plans") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            savedPlans.forEach { saved ->
                                val fields = saved.split("|")
                                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            if (fields.size == 5) {
                                                address = fields[1]
                                                prefix = fields[2]
                                                growthPercent = fields[3].toIntOrNull() ?: 0
                                                requirements = fields[4].split(",").filter { it.isNotBlank() }
                                                output = null
                                            }
                                            showSavedPlans = false
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.Start) {
                                            Text(fields.firstOrNull().orEmpty())
                                            Text(fields.getOrNull(1)?.let { "$it/${fields.getOrNull(2).orEmpty()}" }.orEmpty(), style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                    IconButton(onClick = {
                                        savedPlans = savedPlans.filterNot { it == saved }
                                        savedPrefs.edit().putStringSet("plans", savedPlans.toSet()).apply()
                                    }) { AppIcon("delete", "Delete saved plan") }
                                }
                            }
                        }
                    },
                    confirmButton = { TextButton(onClick = { showSavedPlans = false }) { Text("Close") } }
                )
            }
            output?.let { result ->
                if (result.startsWith("ERROR:") || result.startsWith("Invalid") || result.startsWith("Enter ") || result.startsWith("Each ")) {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(result.removePrefix("ERROR:").trim(), color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.fillMaxWidth().padding(14.dp))
                    }
                } else {
                    RefVlsmSummary(address, prefix, effectiveRequirements)
                    if (growthPercent > 0) {
                        Text("Host requirements include a $growthPercent% growth allowance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    RefSubnetResults(result)
                }
            }
        }
    }
}
