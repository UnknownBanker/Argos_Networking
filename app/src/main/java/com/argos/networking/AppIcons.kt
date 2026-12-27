package com.argos.networking

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothSearching
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Error
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LaptopChromebook
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.TabletAndroid
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.TableView
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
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

private fun appIconVector(name: String): ImageVector = when (name) {
    "globe_book", "public" -> Icons.Outlined.Public
    "door_open" -> Icons.Outlined.Home
    "devices", "devices_other" -> Icons.Outlined.Devices
    "mobile" -> Icons.Outlined.PhoneAndroid
    "tablet" -> Icons.Outlined.TabletAndroid
    "tv" -> Icons.Outlined.Tv
    "laptop" -> Icons.Outlined.LaptopChromebook
    "settings" -> Icons.Outlined.Settings
    "refresh" -> Icons.Outlined.Refresh
    "radar" -> Icons.Outlined.WifiTethering
    "network_check", "network_ping" -> Icons.Outlined.NetworkCheck
    "monitor_heart" -> Icons.Outlined.Monitor
    "lan", "hub" -> Icons.Outlined.Hub
    "build" -> Icons.Outlined.Build
    "alt_route", "route" -> Icons.Outlined.Route
    "language" -> Icons.Outlined.Language
    "lock" -> Icons.Outlined.Lock
    "security", "health_and_safety", "privacy_tip" -> Icons.Outlined.Security
    "wifi" -> Icons.Outlined.Wifi
    "history" -> Icons.Outlined.History
    "speed" -> Icons.Outlined.Speed
    "dns" -> Icons.Outlined.Dns
    "signal_cellular_alt", "bigtop_updates" -> Icons.Outlined.SignalCellularAlt
    "published_with_changes" -> Icons.Outlined.Sync
    "bolt" -> Icons.Outlined.Bolt
    "wifi_channel" -> Icons.Outlined.Equalizer
    "category" -> Icons.Outlined.Category
    "calculate" -> Icons.Outlined.Calculate
    "schema", "account_tree" -> Icons.Outlined.AccountTree
    "bluetooth" -> Icons.Outlined.Bluetooth
    "bluetooth_searching" -> Icons.Outlined.BluetoothSearching
    "wifi_tethering" -> Icons.Outlined.WifiTethering
    "search", "troubleshoot" -> Icons.Outlined.Search
    "share" -> Icons.Outlined.Share
    "delete" -> Icons.Outlined.Delete
    "download" -> Icons.Outlined.Download
    "info", "feedback", "app_version" -> Icons.Outlined.Info
    "warning" -> Icons.Outlined.Warning
    "check_circle" -> Icons.Outlined.CheckCircle
    "error" -> Icons.Outlined.Error
    "arrow_back" -> Icons.Outlined.ArrowBack
    "arrow_forward" -> Icons.Outlined.ArrowForward
    "menu" -> Icons.Outlined.Menu
    "home" -> Icons.Outlined.Home
    "dark_mode" -> Icons.Outlined.DarkMode
    "light_mode" -> Icons.Outlined.LightMode
    "wifi_off" -> Icons.Outlined.WifiOff
    "more_vert" -> Icons.Outlined.MoreVert
    "expand_more" -> Icons.Outlined.ExpandMore
    "expand_less" -> Icons.Outlined.ExpandLess
    "content_copy" -> Icons.Outlined.ContentCopy
    "content_paste" -> Icons.Outlined.ContentPaste
    "close" -> Icons.Outlined.Close
    "add" -> Icons.Outlined.Add
    "filter_list" -> Icons.Outlined.FilterList
    "sort" -> Icons.Outlined.Sort
    "picture_as_pdf" -> Icons.Outlined.PictureAsPdf
    "table_view" -> Icons.Outlined.TableView
    "chevron_right" -> Icons.Outlined.ChevronRight
    "query_stats" -> Icons.Outlined.ShowChart
    else -> error("Unmapped app icon: $name")
}

@Composable
internal fun AppIcon(
    name: String,
    contentDescription: String? = null,
    modifier: Modifier = Modifier.size(24.dp),
    tint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.primary
) {
    Icon(
        imageVector = appIconVector(name),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = tint
    )
}
