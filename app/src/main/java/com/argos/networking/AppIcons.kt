package com.argos.networking

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size

internal fun appIconForTool(title: String): String = when (title) {
    "Overview" -> "globe_book"
    "Public IP" -> "public"
    "Open Ports statistic" -> "door_open"
    "Devices statistic", "Device Information" -> "devices"
    "Settings" -> "settings"
    "Refresh overview", "Refresh" -> "refresh"
    "Network Discovery" -> "radar"
    "Network Diagnostics" -> "network_check"
    "Monitoring & Security" -> "monitor_heart"
    "IP & Subnet Tools" -> "lan"
    "Network Utilities" -> "build"
    "Connectivity" -> "hub"
    "MTR" -> "alt_route"
    "MTU Test" -> "network_check"
    "HTTP Header Checker" -> "language"
    "LAN Messenger" -> "hub"
    "HTTP / HTTPS Tester", "SSH / Telnet" -> "lock"
    "Wi-Fi Security Checker" -> "security"
    "Sites & Services Monitor" -> "monitor_heart"
    "Router Admin" -> "settings"
    "QR WiFi Generator" -> "wifi"
    "IP Address Lookup" -> "public"
    "IP Address List" -> "public"
    "Subnet Design" -> "schema"
    "Network Scanner" -> "radar"
    "Network Scan" -> "network_check"
    "Network Map" -> "lan"
    "Scan History" -> "history"
    "Network Speed Test" -> "speed"
    "Ping / Reachability" -> "network_ping"
    "Traceroute" -> "route"
    "DNS Lookup", "DNS Benchmark" -> "dns"
    "Network Security Scanner" -> "security"
    "Network Health Check" -> "health_and_safety"
    "Wi-Fi Monitoring", "Wi-Fi Network Monitoring", "Wi-Fi Connection" -> "wifi"
    "Device Monitoring" -> "devices"
    "Saved Devices" -> "devices_other"
    "Network Change Monitor" -> "published_with_changes"
    "Network Quality Monitor" -> "signal_cellular_alt"
    "Wake on LAN" -> "bolt"
    "Wi-Fi Channel Analyzer" -> "wifi_channel"
    "Wi-Fi Signal Strength" -> "bigtop_updates"
    "SSL / TLS Checker" -> "lock"
    "IPv6 Calculator" -> "language"
    "Subnet Calculator" -> "lan"
    "IP Class Detector" -> "category"
    "Base Converter" -> "calculate"
    "FLSM Calculator", "VLSM Calculator" -> "schema"
    "Route Summarization" -> "alt_route"
    "Bluetooth Scan", "Bluetooth Scanner" -> "bluetooth_searching"
    "Bluetooth Radio", "Bluetooth information" -> "bluetooth"
    "Tethering" -> "wifi_tethering"
    "Search" -> "search"
    "Share" -> "share"
    "Delete" -> "delete"
    "Download", "Download / Export" -> "download"
    "Information" -> "info"
    "Warning" -> "warning"
    "Success" -> "check_circle"
    "Error" -> "error"
    "Back" -> "arrow_back"
    else -> error("Unmapped app icon: $title")
}

internal fun outlinedSymbolVector(name: String, vararg pathData: String): ImageVector =
    ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 960f,
        viewportHeight = 960f
    ).apply {
        addGroup(translationY = 960f)
        pathData.forEach { data ->
            addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                fill = SolidColor(Color.Black)
            )
        }
        clearGroup()
    }.build()

private fun appIconVector(name: String): ImageVector {
    val symbol = when (name) {
        "route" -> "alt_route"
        "schema" -> "account_tree"
        else -> name
    }
    return when (symbol) {
        "globe_book", "public", "radar", "troubleshoot", "build", "monitor_heart", "lan",
        "speed", "network_ping", "network_check", "devices_other", "alt_route",
        "dns", "security", "health_and_safety", "wifi_off" ->
            materialSymbolsOutlinedA(symbol)
        "wifi", "devices", "published_with_changes",
        "signal_cellular_alt", "bolt", "query_stats", "lock", "language",
        "account_tree", "category", "calculate", "bluetooth", "bluetooth_searching" ->
            materialSymbolsOutlinedB(symbol)
        "wifi_channel" -> wifiChannelIcon
        "bigtop_updates" -> bigtopUpdatesIcon
        "wifi_tethering", "history", "menu", "home", "dark_mode", "light_mode",
        "door_open", "refresh", "settings", "hub", "search", "share", "delete",
        "download", "info" ->
            materialSymbolsOutlinedC(symbol)
        "warning", "check_circle", "error", "arrow_back", "more_vert",
        "expand_more", "expand_less", "content_copy", "close", "add",
        "filter_list", "sort", "picture_as_pdf", "table_view", "content_paste", "chevron_right" ->
            materialSymbolsOutlinedD(symbol)
        else -> error("Unmapped app icon: $name")
    }
}

@Composable
internal fun AppIcon(
    name: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        imageVector = appIconVector(name),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}

@Composable
internal fun ScannerSectionIcon(kind: String) {
    val name = when (kind) {
        "wifi" -> "wifi"
        "mobile" -> "signal_cellular_alt"
        "bluetooth" -> "bluetooth"
        "devices" -> "devices"
        "tether" -> "wifi_tethering"
        else -> error("Unmapped scanner section icon: $kind")
    }
    AppIcon(name, kind, Modifier.size(34.dp), MaterialTheme.colorScheme.primary)
}
