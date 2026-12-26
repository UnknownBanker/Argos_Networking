package com.argos.networking

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

internal fun connectivityIndicatorColor(
    enabled: Boolean?,
    connected: Boolean,
    colors: ColorScheme
): Color = when {
    enabled == false -> colors.error
    enabled == true && connected -> colors.primary
    else -> colors.tertiary
}


@Composable
internal fun InfoTableCard(items: List<Pair<String, String>>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
            items.forEachIndexed { index, (label, value) ->
                if (index > 0) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f).padding(start = 8.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = value.ifBlank { "Unavailable" },
                        modifier = Modifier.weight(1.15f).padding(start = 12.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = androidx.compose.ui.text.style.TextAlign.End
                    )
                }
            }
        }
    }
}

@Composable
internal fun ConnectivityInfoTiles(items: List<Pair<String, String>>) {
    InfoTableCard(items)
}

@Composable
fun MobileTab(
    info: String,
    phoneGranted: Boolean,
    onAllow: () -> Unit
) {
    Text("Mobile network", style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))

    val mobileTiles = info.lines().mapNotNull { line ->
        val split = line.split(": ", limit = 2)
        if (split.size == 2) split[0].trim() to split[1].trim() else null
    }.ifEmpty { listOf("Mobile Network" to info.ifBlank { "Unavailable" }) }

    Text("MOBILE NETWORK INFORMATION", style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
    ConnectivityInfoTiles(mobileTiles)

    if (!phoneGranted) {
        Spacer(Modifier.height(8.dp))
        Button(onClick = onAllow) {
            Text("Allow phone state (shows 4G/5G and signal)")
        }
    }
}

@Composable
fun TetherTab(tethers: List<TetherIface>) {
    Text(
        "Tethering / Hotspot",
        style = MaterialTheme.typography.titleMedium
    )

    if (tethers.isEmpty()) {
        Text("TETHERING INFORMATION", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        ConnectivityInfoTiles(
            listOf(
                "Status" to "Not detected / Inactive",
                "Available Interfaces" to "None detected",
                "Connected Clients" to "No active tethering interface"
            )
        )
        Result(
            "Turn on Wi-Fi hotspot, USB tethering or Bluetooth tethering in " +
                "Settings > Network > Hotspot & tethering, then tap Refresh. " +
                "Some Android versions hide tethering interfaces from apps."
        )
    } else {

        Text("TETHERING INFORMATION", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        tethers.forEach { t ->
            Spacer(Modifier.height(8.dp))
            Text("${t.kind} (${t.name})", style = MaterialTheme.typography.titleSmall)
            val infoTiles = buildList {
                add("Status" to "Active")
                add("Tethering Type" to t.kind)
                add("Interface" to t.name)
                add("Client Discovery" to "Not available on tethering interfaces")
                add("Gateway IP" to NetLogic.fmt(t.ip))
                add("Network / CIDR" to "${NetLogic.fmt(t.ip)}/${t.prefix}")
                val subnetLines = NetLogic.subnetInfo("${NetLogic.fmt(t.ip)}/${t.prefix}")
                    .lines().mapNotNull { line ->
                        val pair = line.split(": ", limit = 2)
                        if (pair.size == 2) pair[0].trim() to pair[1].trim() else null
                    }
                addAll(subnetLines)
            }
            ConnectivityInfoTiles(infoTiles)

            Spacer(Modifier.height(8.dp))

            Result(
                "Device discovery is limited to Wi-Fi and Ethernet LANs. " +
                    "This tethering interface is shown for information only and is not scanned."
            )

        }
    }
}
