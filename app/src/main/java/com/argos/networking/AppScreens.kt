package com.argos.networking

import android.content.Context
import android.content.ClipData
import android.widget.Toast
import android.content.Intent
import android.os.Build
import android.net.ConnectivityManager
import android.net.Network
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.cancel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun App(themeMode: String, numberNotation: String, customIpKeypad: Boolean, onThemeModeChange: (String) -> Unit, onNumberNotationChange: (String) -> Unit, onCustomIpKeypadChange: (Boolean) -> Unit) {
    var screen by remember { mutableStateOf("home") }
    var backStack by remember { mutableStateOf(listOf("home")) }
    fun navigate(to: String) {
        if (to != screen) {
            backStack = backStack + to
            screen = to
        }
    }
    fun goBack() {
        when (screen) {
            
            "network_scan" -> { backStack = listOf("home", "hub_discovery"); screen = "hub_discovery" }
            "tethering" -> { backStack = listOf("home", "connectivity"); screen = "connectivity" }
            "connectivity" -> { backStack = listOf("home"); screen = "home" }
            "map", "history" -> { backStack = listOf("home", "hub_discovery"); screen = "hub_discovery" }
            "device_security" -> { backStack = listOf("home", "hub_diagnostics"); screen = "hub_diagnostics" }
            else -> {
                if (backStack.size > 1) backStack = backStack.dropLast(1)
                screen = backStack.lastOrNull() ?: "home"
            }
        }
    }
    var screenResetKey by remember { mutableIntStateOf(0) }
    var scannerRefreshSignal by remember { mutableIntStateOf(0) }
    var devices by remember { mutableStateOf(listOf<Device>()) }
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val connectivityViewModel: ConnectivityViewModel = viewModel()
    val context = LocalContext.current
    var localNetworkPermissionGranted by remember {
        mutableStateOf(NetScanner.hasLocalNetworkPermission(context))
    }
    val localNetworkPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localNetworkPermissionGranted = granted
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    "Local network access is required to discover devices on Wi-Fi or Ethernet."
                )
            }
        }
    }
    var refreshing by remember { mutableStateOf(false) }
    val pullRefreshState = rememberPullRefreshState(refreshing = refreshing, onRefresh = {
        if (!refreshing) scope.launch {
            refreshing = true
            screenResetKey++
            delay(650)
            refreshing = false
        }
    })
    val internetStatus by connectivityViewModel.internetStatus.collectAsStateWithLifecycle()
    var previousInternetStatus by remember { mutableStateOf<InternetStatus?>(null) }
    BackHandler(screen != "home") { goBack() }
    LaunchedEffect(screen, localNetworkPermissionGranted) {
        val needsLanAccess = screen in setOf(
            "home", "device_security", "network_scan", "lan_messenger",
            "ping", "traceroute", "mtr", "mtu_test", "wake_on_lan", "router_admin",
            "device_monitor", "network_health", "ssh_telnet", "http_headers",
            "http_tester", "sites_monitor", "ssl_tls"
        )
        if (needsLanAccess && !NetScanner.hasLocalNetworkPermission(context)) {
            localNetworkPermissionLauncher.launch("android.permission.ACCESS_LOCAL_NETWORK")
        } else if (screen == "home" || screen == "device_security") {
            val activeNet = withContext(Dispatchers.IO) {
                runCatching { NetScanner.getLocalNet(context) }.getOrNull()
            }
            if (activeNet != null) NetworkScanManager.ensureDeepScan(context, activeNet) { devices = it }
        }
    }
    LaunchedEffect(internetStatus) {
        val previousStatus = previousInternetStatus
        if (previousStatus != null && previousStatus != internetStatus) {
            val message = when (internetStatus) {
                InternetStatus.Available -> "Back online"
                InternetStatus.Unavailable -> "No internet connection"
                null -> return@LaunchedEffect
            }
            snackbarHostState.showSnackbar(message)
        }
        previousInternetStatus = internetStatus
    }
    val toolGroups = AppNavigationCatalog.groups
    val items = toolGroups.flatMap { it.second }
    val screensWithIndependentVerticalScroll = setOf(
        "devices_home", "ip_lookup", "ip_list", "connectivity", "network_scan",
        "tethering",
        "mtr", "mtu_test", "ssh_telnet", "http_headers", "http_tester",
        "lan_messenger", "device_monitor"
    )
    var expandedGroups by remember { mutableStateOf(setOf("Network Discovery")) }
    LaunchedEffect(screen) {
        toolGroups.firstOrNull { group -> group.second.any { it.first == screen } }?.let { group ->
            expandedGroups = expandedGroups + group.first
        }
    }
    Scaffold(bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp
            ) {
                val destinations = listOf(
                    Triple("Dashboard", "home", "home"),
                    Triple("IP", "public", "devices_home"),
                    Triple("Tools", "build", "tools_home"),
                    Triple("Connectivity", "hub", "connectivity"),
                    Triple("More", "more_vert", "more_home")
                )
                destinations.forEach { (label, icon, route) ->
                    NavigationBarItem(
                        selected = when (route) {
                            "home" -> screen == "home"
                            "devices_home" -> screen == "devices_home"
                            "tools_home" -> screen == "tools_home" || screen.startsWith("hub_") || items.any { it.first == screen } || screen in setOf("network_scan", "map", "history")
                            "connectivity" -> screen == "connectivity"
                            else -> screen in setOf("more_home", "settings", "privacy_policy", "feedback", "about", "app_version")
                        },
                        onClick = { backStack = listOf("home", route); screen = route },
                        icon = { AppIcon(icon, label) },
                        label = { Text(label, maxLines = 1) },
                        alwaysShowLabel = true
                    )
                }
            }
        }, snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).then(if (screen == "connectivity") Modifier else Modifier.pullRefresh(pullRefreshState))) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(16.dp).then(
                    if (screen in screensWithIndependentVerticalScroll) Modifier
                    else Modifier.verticalScroll(rememberScrollState())
                )) {
                    if (screen != "network_scan") {
                        Row(
                            Modifier.fillMaxWidth().height(40.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            if (screen in setOf("settings", "privacy_policy", "feedback", "about", "app_version")) {
                                IconButton(onClick = { goBack() }, modifier = Modifier.size(32.dp)) {
                                    AppIcon("arrow_back", "Back")
                                }
                            } else {
                                Spacer(Modifier.size(32.dp))
                            }
                            Spacer(Modifier.weight(1f))
                            AppIcon("search", "Search")
                        }
                    }
                    key(screenResetKey) {
                    if (screen == "devices_home") {
                        IpAddressLookupScreen()
                    } else if (screen == "tools_home") {
                        ToolCategoryScreen(
                            "Network Tools",
                            listOf(
                                listOf("Network Discovery", "Find devices and map your network", "hub_discovery"),
                                listOf("Network Diagnostics", "Test connectivity and troubleshoot issues", "hub_diagnostics"),
                                listOf("Monitoring & Security", "Monitor network health and security", "hub_monitoring"),
                                listOf("Network Utilities", "Useful network management tools", "hub_network_tools"),
                                listOf("IP & Subnet Tools", "Calculate and inspect IP networks", "hub_ip")
                            )
                        ) { navigate(it) }
                    } else if (screen == "more_home") {
                        Text("More", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text("App preferences, support and information.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        Text("PREFERENCES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        MoreMenuCard("Settings", "Appearance and app preferences", "settings", "settings") { navigate("settings") }
                        Spacer(Modifier.height(16.dp))
                        Text("SUPPORT & INFORMATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        MoreMenuCard("Privacy Policy", "Data, permissions and network activity", "privacy_tip", "privacy_policy") { navigate("privacy_policy") }
                        MoreMenuCard("Feedback", "Share suggestions or report a problem", "feedback", "feedback") { navigate("feedback") }
                        MoreMenuCard("About Argos", "Learn about the app and its features", "info", "about") { navigate("about") }
                        MoreMenuCard("App Version", "View installed version information", "app_version", "app_version") { navigate("app_version") }
                    } else if (screen == "settings") {
                        SettingsScreen(themeMode, onThemeModeChange, numberNotation, onNumberNotationChange, customIpKeypad, onCustomIpKeypadChange)
                    } else if (screen == "privacy_policy") {
                        PrivacyPolicyScreen()
                    } else if (screen == "feedback") {
                        FeedbackScreen()
                    } else if (screen == "about") {
                        AboutArgosScreen()
                    } else if (screen == "app_version") {
                        AppVersionScreen()
                    } else if (screen.startsWith("hub_")) {
                        val hubTools = when (screen) {
                            "hub_discovery" -> listOf(
                                listOf("Network Scan", "Discover devices on the connected network", "network_scan"),
                                listOf("Scan History", "Previous scan reports", "history"),
                                listOf("Network Map", "Visual device map", "map")
                            )
                            "hub_diagnostics" -> listOf(
                                listOf("Network Speed Test", "Download and upload", "speed_test"),
                                listOf("Ping / Reachability", "Latency and packet loss", "ping"),
                                listOf("Traceroute", "Inspect network path", "traceroute"),
                                listOf("SSH / Telnet", "Connect to remote hosts using SSH or Telnet", "ssh_telnet"),
                                listOf("LAN Messenger", "Discover devices and exchange messages on your local network", "lan_messenger"),
                                listOf("MTR", "Measure latency and packet loss per hop", "mtr"),
                                listOf("MTU Test", "Discover the path MTU using DF probes", "mtu_test"),
                                listOf("HTTP Header Checker", "Inspect HTTP response headers", "http_headers"),
                                listOf("HTTP / HTTPS Tester", "Send HTTP requests and inspect responses", "http_tester"),
                                listOf("DNS Lookup", "Resolve domain records", "dns"),
                                listOf("Network Security Scanner", "Review exposed services", "device_security")
                            )
                            "hub_monitoring" -> listOf(
                                listOf("Network Health Check", "Connectivity checks", "network_health"),
                                listOf("Wi-Fi Network Monitoring", "Connection information", "wifi_monitor"),
                                listOf("Wi-Fi Security Checker", "Inspect the connected Wi-Fi security type", "wifi_security"),
                                listOf("Device Monitoring", "Online device status", "device_monitor"),
                                listOf("Network Change Monitor", "Track network changes", "network_changes"),
                                listOf("Network Quality Monitor", "Track latency and availability", "network_quality"),
                                listOf("Sites & Services Monitor", "Check website and TCP service availability", "sites_monitor")
                            )
                            "hub_network_tools" -> listOf(
                                listOf("Wake on LAN", "Send a device magic packet", "wake_on_lan"),
                                listOf("QR WiFi Generator", "Create a scannable Wi-Fi connection QR code", "wifi_qr"),
                                listOf("Router Admin", "Open your router administration page", "router_admin"),
                                listOf("Wi-Fi Channel Analyzer", "Inspect nearby Wi-Fi channels", "wifi_channels"),
                                listOf("Wi-Fi Signal Strength", "Live signal, link speed and frequency", "wifi_signal"),
                                listOf("DNS Benchmark", "Compare resolver response times", "dns_benchmark"),
                                listOf("SSL / TLS Checker", "Inspect HTTPS certificates", "ssl_tls")
                            )
                            else -> listOf(
                                listOf("IP Address Lookup", "Look up public IP details and identify private addresses", "ip_lookup"),
                                listOf("IPv6 Calculator", "Address and prefix details", "ipv6"),
                                listOf("Subnet Calculator", "IPv4 subnet information", "subnet"),
                                listOf("IP Class Detector", "IPv4 classification", "class"),
                                listOf("Base Converter", "Binary, decimal and hex", "base"),
                                listOf("FLSM Calculator", "Fixed-length subnetting", "flsm"),
                                listOf("VLSM Calculator", "Variable-length subnetting", "vlsm"),
                                listOf("Route Summarization", "Combine network ranges", "summary"),
                                listOf("IP Address List", "Build and manage a list of IPv4 addresses", "ip_list"),
                            )
                        }
                        ToolCategoryScreen(
                            when (screen) {
                                "hub_discovery" -> "Network Discovery"
                                "hub_diagnostics" -> "Network Diagnostics"
                                "hub_monitoring" -> "Monitoring & Security"
                                "hub_network_tools" -> "Network Utilities"
                                else -> "IP & Subnet Tools"
                            },
                            hubTools
                        ) { navigate(it) }
                    } else if (screen != "home") {
                        Column(Modifier.fillMaxWidth().then(if (screen == "connectivity") Modifier.weight(1f) else Modifier)) {
                            Column((if (screen == "connectivity") Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) 0.dp else 16.dp)) {
                                when (screen) {
                        "home" -> HomeScreen(devices, { devices = it }) { navigate(it) }
                        
                        "connectivity" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "connectivity")
                        "network_scan" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "network_scan")
                        "tethering" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "tethering")
                        "device_security" -> NetworkSecurityScreen(devices, onScanAgain = { scope.launch { val net = withContext(Dispatchers.IO) { NetScanner.getLocalNet(context) }; if (net != null) NetworkScanManager.start(context, net, true) { devices = it } } })
                        "network_health" -> NetworkHealthScreen()
                        "wifi_monitor" -> WifiMonitoringScreen()
                        "wifi_security" -> WifiSecurityCheckerScreen()
                        "device_monitor" -> DeviceMonitoringScreen(devices)
                        "network_changes" -> NetworkChangeScreen()
                        "network_quality" -> NetworkQualityMonitorScreen()
                        "sites_monitor" -> SitesServicesMonitorScreen()
                        "wake_on_lan" -> WakeOnLanScreen()
                        "wifi_qr" -> WifiQrGeneratorScreen()
                        "ip_lookup" -> IpAddressLookupScreen()
                        "router_admin" -> RouterAdminScreen()
                        "wifi_channels" -> WifiChannelAnalyzerScreen()
                        "wifi_signal" -> WifiSignalStrengthScreen()
                        "dns_benchmark" -> DnsBenchmarkScreen()
                        "ssl_tls" -> SslTlsCheckerScreen()
                        "speed_test" -> SpeedTestScreen()
                        "map" -> NetworkMapScreen(devices)
                        "ipv6" -> Ipv6CalculatorScreen()
                        "dns" -> DnsLookupScreen()
                        "ping" -> PingScreen()
                        "traceroute" -> TracerouteScreen()
                        "ssh_telnet" -> SshTelnetScreen()
                        "mtr" -> MtrScreen()
                        "mtu_test" -> MtuTestScreen()
                        "http_headers" -> HttpHeaderCheckerScreen()
                        "http_tester" -> HttpHttpsTesterScreen()
                        "lan_messenger" -> LanMessengerScreen()
                        "subnet" -> ReferenceSubnetScreen()
                        "class" -> ReferenceClassScreen()
                        "base" -> ReferenceBaseScreen()
                        "flsm" -> ReferenceFlsmScreen()
                        "vlsm" -> ReferenceVlsmScreen()
                        "summary" -> ReferenceSummaryScreen()
                        "ip_list" -> ReferenceIpAddressListScreen()
                        "history" -> ScanHistoryScreen()
                                }
                            }
                        }
                    } else {
                        HomeScreen(devices, { devices = it }) { navigate(it) }
                    }
                    }
                }
            }
            PullRefreshIndicator(refreshing, pullRefreshState, Modifier.align(androidx.compose.ui.Alignment.TopCenter))
            }
        }
    }

@Composable
fun SettingsScreen(themeMode: String, onThemeModeChange: (String) -> Unit, numberNotation: String, onNumberNotationChange: (String) -> Unit, customIpKeypad: Boolean, onCustomIpKeypadChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text("Customize how Argos looks on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(18.dp))
        Text("APPEARANCE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppIcon(when (themeMode) { "dark" -> "dark_mode"; "light" -> "light_mode"; else -> "light_mode" }, "Appearance")
                    Column(Modifier.weight(1f)) {
                        Text(when (themeMode) { "dark" -> "Dark Mode"; "light" -> "Light Mode"; else -> "System Default" }, style = MaterialTheme.typography.titleMedium)
                        Text("Choose how Argos follows your display preference.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("system" to "System", "light" to "Light", "dark" to "Dark").forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "System mode automatically follows your device appearance. Light and Dark remain fixed until changed.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Text("NUMBER NOTATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose how large numeric values are grouped.")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = numberNotation == "international",
                        onClick = { onNumberNotationChange("international") },
                        label = { Text("International · 1,234,567") }
                    )
                    FilterChip(
                        selected = numberNotation == "indian",
                        onClick = { onNumberNotationChange("indian") },
                        label = { Text("Indian · 12,34,567") }
                    )
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("INPUT PREFERENCES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Custom IP Keypad", style = MaterialTheme.typography.titleMedium)
                    Text("Show an on-screen IPv4 keypad in supported IP address fields.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = customIpKeypad, onCheckedChange = onCustomIpKeypadChange)
            }
        }
    }
}

@Composable
private fun MoreMenuCard(title: String, subtitle: String, icon: String, contentDescription: String, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 3.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            AppIcon(icon, contentDescription)
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            AppIcon("arrow_forward", "Open $title")
        }
    }
}

@Composable
fun PrivacyPolicyScreen() {
    Column(Modifier.fillMaxWidth()) {
        Text("Privacy Policy", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text("Understand how Argos handles local data, network requests and permissions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        PolicySection("Local Data", "Scan history, device labels, monitoring records, theme preferences and recent speed-test results are stored in this app's private storage. Argos does not provide cloud synchronization for these records. Clearing app data or uninstalling the app can remove them.")
        PolicySection("Network Activity", "Network requests are made when you use related tools. The Home screen also checks the public IP address through ipify and can discover devices on connected Wi-Fi or Ethernet. Depending on the tool, requests may contact Cloudflare, Google DNS or the host you enter. These services and your network provider may receive normal connection metadata.")
        PolicySection("Sharing", "Reports and results are shared only when you choose a share or export action. Shared reports can contain IP addresses, hostnames, MAC addresses and other network details. Review them before sharing.")
        PolicySection("Permissions", "Android permissions are used for the corresponding network, Wi-Fi, Bluetooth and device information features. Location permission may be required by Android to expose Wi-Fi scan results; Argos does not use it as a location-tracking feature.")
        PolicySection("Responsible Use", "Use discovery and diagnostic tools only on networks and devices you own or are authorized to assess. Network checks are best-effort and do not prove that a device is secure or vulnerable.")
        Spacer(Modifier.height(8.dp))
        Text("For complete permission details and technical behavior, see the Privacy and Permissions document in the project repository.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun PolicySection(title: String, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(6.dp))
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun FeedbackScreen() {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth()) {
        Text("Feedback", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text("Your suggestions help improve Argos Networking.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcon("feedback", "Feedback")
                    Text("Write your feedback", style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 5,
                    label = { Text("Your feedback") },
                    placeholder = { Text("Describe your suggestion or issue") }
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Argos Networking Feedback")
                            putExtra(Intent.EXTRA_TEXT, message.trim())
                        }
                        runCatching { context.startActivity(Intent.createChooser(intent, "Send feedback")) }
                            .onFailure { Toast.makeText(context, "No app is available to send feedback.", Toast.LENGTH_SHORT).show() }
                    },
                    enabled = message.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("SEND FEEDBACK") }
            }
        }
    }
}

@Composable
fun AboutArgosScreen() {
    Column(Modifier.fillMaxWidth()) {
        Text("About Argos", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                AppIcon("hub", "Argos Networking")
                Spacer(Modifier.height(10.dp))
                Text("Argos Networking", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text("Network tools in one place", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("WHAT YOU CAN DO", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        PolicySection("Discover & Map", "Find devices on your connected network and understand how they are organized.")
        PolicySection("Diagnose & Monitor", "Troubleshoot connectivity and review network health, services and security information.")
        PolicySection("IP & Subnet Utilities", "Work with IP addresses, subnet calculations and network ranges.")
        Spacer(Modifier.height(8.dp))
        Text("Results are informational and may depend on Android permissions, device capabilities and network behavior.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun AppVersionScreen() {
    val context = LocalContext.current
    val packageInfo = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0) }.getOrNull()
    }
    Column(Modifier.fillMaxWidth()) {
        Text("App Version", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(
            "Installed application and build information.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(20.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
            ) {
                AppIcon("app_version", "Argos Networking")
                Spacer(Modifier.height(10.dp))
                Text("Argos Networking", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Application details",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(14.dp))
                VersionInfoRow("Version", packageInfo?.versionName ?: "Unavailable")
                Spacer(Modifier.height(14.dp))
                VersionInfoRow("Version Code", packageInfo?.versionCode?.toString() ?: "Unavailable")
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "Version details are read from the installed app package.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VersionInfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun HomeScreen(devices: List<Device>, onDevices: (List<Device>) -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var localNet by remember(context) { mutableStateOf<LocalNet?>(null) }
    var activeTransport by remember(context) { mutableStateOf("Disconnected") }
    var publicIp by remember(context) { mutableStateOf("Checking...") }
    DisposableEffect(context) {
        val handler = Handler(Looper.getMainLooper())
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val refreshScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main.immediate
        )
        var refreshJob: kotlinx.coroutines.Job? = null
        val refresh = Runnable {
            refreshJob?.cancel()
            refreshJob = refreshScope.launch {
                val updatedLocalNet = withContext(kotlinx.coroutines.Dispatchers.IO) {
                    runCatching { NetScanner.getLocalNet(context) }.getOrNull()
                }
                val updatedTransport = runCatching {
                    val network = cm?.activeNetwork
                    val capabilities = network?.let { cm?.getNetworkCapabilities(it) }
                    when {
                        capabilities == null -> "Disconnected"
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) -> "Bluetooth"
                        capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
                        else -> "Connected"
                    }
                }.getOrDefault("Disconnected")
                localNet = updatedLocalNet
                activeTransport = updatedTransport
            }
        }
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { handler.postDelayed(refresh, 350) }
            override fun onLost(network: Network) { handler.postDelayed(refresh, 500) }
            override fun onCapabilitiesChanged(network: Network, capabilities: android.net.NetworkCapabilities) { handler.postDelayed(refresh, 250) }
            override fun onLinkPropertiesChanged(network: Network, linkProperties: LinkProperties) { handler.postDelayed(refresh, 250) }
        }
        val registered = runCatching { cm?.registerDefaultNetworkCallback(callback); cm != null }.getOrDefault(false)
        val periodic = object : Runnable {
            override fun run() { refresh.run(); handler.postDelayed(this, 5000) }
        }
        refresh.run()
        handler.post(periodic)
        onDispose {
            handler.removeCallbacks(periodic)
            handler.removeCallbacks(refresh)
            refreshJob?.cancel()
            refreshScope.cancel()
            if (registered) runCatching { cm?.unregisterNetworkCallback(callback) }
        }
    }
    val activeLocalNet = localNet
    val statusIcon = when (activeTransport) {
        "Wi-Fi" -> "wifi"
        "Mobile Data" -> "signal_cellular_alt"
        "Ethernet" -> "lan"
        "Bluetooth" -> "bluetooth"
        "VPN", "Connected" -> "hub"
        else -> "wifi_off"
    }
    val isNetworkConnected = activeTransport != "Disconnected"
    LaunchedEffect(activeLocalNet?.ip, activeLocalNet?.prefix, activeLocalNet?.gateway, activeLocalNet?.ifaceName, activeLocalNet?.type) {
        NetworkScanManager.onNetworkChanged(activeLocalNet)
        activeLocalNet?.let { NetworkScanManager.ensureDeepScan(context, it, onDevices) }
    }
    LaunchedEffect(activeLocalNet?.ip, activeLocalNet?.ifaceName, activeTransport) {
        if (!isNetworkConnected) {
            publicIp = "Unavailable"
        } else {
            publicIp = "Checking..."
            publicIp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    val connection = (java.net.URL("https://api.ipify.org").openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 5000
                        readTimeout = 5000
                        useCaches = false
                    }
                    try {
                        if (connection.responseCode in 200..299) {
                            connection.inputStream.bufferedReader().use { it.readText().trim() }
                                .takeIf { it.matches(Regex("[0-9a-fA-F:.]{3,45}")) } ?: "Unavailable"
                        } else "Unavailable"
                    } finally {
                        connection.disconnect()
                    }
                }.getOrDefault("Unavailable")
            }
        }
    }
    val openPorts = devices.sumOf { it.openPorts.size }
    DashboardSectionHeader("NETWORK OVERVIEW", "Current connection and network details")
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                AppIcon("globe_book", "Network overview")
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("Argos Networking", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Network discovery and diagnostics",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isNetworkConnected) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.errorContainer
                ) {
                    Text(
                        if (isNetworkConnected) "ONLINE" else "OFFLINE",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isNetworkConnected) MaterialTheme.colorScheme.onSecondaryContainer
                        else MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AppIcon(statusIcon, "Network status: $activeTransport")
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isNetworkConnected) "$activeTransport connected" else "No active network",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isNetworkConnected) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.error
                )
            }
            if (activeLocalNet != null) {
                Spacer(Modifier.height(12.dp))
                Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text(
                            "LOCAL NETWORK",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${NetLogic.fmt(activeLocalNet.ip)}/${activeLocalNet.prefix}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.height(10.dp))
                        NetworkOverviewInfoRow(
                            "Gateway",
                            activeLocalNet.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"
                        )
                        Spacer(Modifier.height(6.dp))
                        NetworkOverviewInfoRow("Public IP", publicIp)
                        if (activeLocalNet.type.equals("Wi-Fi", ignoreCase = true)) {
                            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                            @Suppress("DEPRECATION")
                            val info = runCatching { wifi?.connectionInfo }.getOrNull()
                            val rssi = info?.rssi?.takeIf { it in -100..0 }
                            val level = rssi?.let { android.net.wifi.WifiManager.calculateSignalLevel(it, 5) }
                            Spacer(Modifier.height(12.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                AppIcon("wifi", "Wi-Fi connection")
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "WI-FI CONNECTION",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            NetworkOverviewInfoRow(
                                "Signal",
                                rssi?.let { "$it dBm · ${level}/4" } ?: "Unavailable"
                            )
                            Spacer(Modifier.height(6.dp))
                            NetworkOverviewInfoRow(
                                "Link speed",
                                info?.linkSpeed?.takeIf { it > 0 }?.let { "$it Mbps" } ?: "Unavailable"
                            )
                            Spacer(Modifier.height(6.dp))
                            NetworkOverviewInfoRow(
                                "Frequency",
                                info?.frequency?.takeIf { it > 0 }?.let { "$it MHz" } ?: "Unavailable"
                            )
                        }
                }
            }
        }
    }
    Spacer(Modifier.height(12.dp))
    if (NetworkScanManager.ui.scanning && devices.isEmpty()) {
        Text("DISCOVERING NETWORK DEVICES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        SkeletonMetricRow()
        Spacer(Modifier.height(10.dp))
        SkeletonDeviceList(3)
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("DEVICES", devices.size.toString(), "Latest scan", Modifier.weight(1f), MaterialTheme.colorScheme.secondary)
            StatCard("OPEN PORTS", openPorts.toString(), "Detected", Modifier.weight(1f), MaterialTheme.colorScheme.tertiary)
        }
    }
    Spacer(Modifier.height(16.dp))
    DashboardSectionHeader("QUICK ACTIONS", "Frequently used network tools")
    listOf(
        listOf("Network Scan", "Discover connected devices", "network_scan"),
        listOf("Network Map", "View network topology", "map"),
        listOf("Scan History", "Review previous scans", "history")
    ).chunked(2).forEach { rowItems ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowItems.forEach { item ->
                QuickToolCard(item[0], item[1], Modifier.weight(1f)) { onNavigate(item[2]) }
            }
            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
    Spacer(Modifier.height(8.dp))
    DashboardSectionHeader("TOOL CATEGORIES", "Browse tools by purpose")
    val categories = listOf(
        listOf("Network Discovery", "Devices, map and scan history", "hub_discovery"),
        listOf("Network Diagnostics", "Speed, ping, route and DNS", "hub_diagnostics"),
        listOf("Monitoring & Security", "Network health and security", "hub_monitoring"),
        listOf("IP & Subnet Tools", "IPv4, IPv6 and subnet tools", "hub_ip"),
        listOf("Network Utilities", "Wake, Wi-Fi, DNS and TLS tools", "hub_network_tools")
    )
    categories.chunked(2).forEach { rowItems ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowItems.forEach { item ->
                QuickToolCard(item[0], item[1], Modifier.weight(1f)) { onNavigate(item[2]) }
            }
            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
    Spacer(Modifier.height(16.dp))
    DashboardSectionHeader("DEVICE INFORMATION", "Hardware and Android details for this device")
    InfoTableCard(
        listOf(
            "Device" to "${Build.MANUFACTURER} ${Build.MODEL}",
            "Brand" to Build.BRAND,
            "Model" to Build.MODEL,
            "Device code" to Build.DEVICE,
            "Android version" to (Build.VERSION.RELEASE ?: "Unknown"),
            "Android API" to Build.VERSION.SDK_INT.toString()
        )
    )
}

@Composable
private fun DashboardSectionHeader(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun NetworkOverviewInfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = androidx.compose.ui.text.style.TextAlign.End,
            softWrap = true
        )
    }
}

@Composable
private fun ToolCategoryScreen(title: String, tools: List<List<String>>, onNavigate: (String) -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(6.dp))
    Text("Select a tool to open it.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(12.dp))
    tools.chunked(2).forEach { rowItems ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            rowItems.forEach { item ->
                QuickToolCard(item[0], item[1], Modifier.weight(1f)) { onNavigate(item[2]) }
            }
            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, caption: String, modifier: Modifier, accent: Color) {
    Card(
        modifier = modifier.heightIn(min = 108.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(3.dp),
                color = accent
            ) {}
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    value,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    caption,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun QuickToolCard(title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = modifier.heightIn(min = 132.dp),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp, pressedElevation = 3.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                AppIcon(appIconForTool(title), title)
                AppIcon("arrow_forward", "Open $title")
            }
            Spacer(Modifier.height(12.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                minLines = 2
            )
        }
    }
}


@Composable
fun ShareableResult(title: String, content: String) {
    val context = LocalContext.current
    val rows = content.lines().mapNotNull { raw ->
        val line = raw.trim()
        if (line.isBlank()) return@mapNotNull null
        val colon = line.indexOf(':')
        if (colon in 1..48) {
            line.substring(0, colon).trim() to line.substring(colon + 1).trim()
        } else {
            "Details" to line
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Text("RESULTS · $title", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        InfoTableCard(rows.ifEmpty { listOf("Status" to "Unavailable") })
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            IconButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(title, content))
                Toast.makeText(context, "Results copied", Toast.LENGTH_SHORT).show()
            }) { AppIcon("content_copy", "Copy") }
            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Argos · $title")
                    putExtra(Intent.EXTRA_TEXT, content)
                }
                context.startActivity(Intent.createChooser(intent, "Share $title"))
            }) { AppIcon("share", "Share") }
        }
    }
}

@Composable
fun Result(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text)
}

@Composable
fun ScanHistoryScreen() {
    val context = LocalContext.current
    val numberNotation = remember(context) {
        context.getSharedPreferences("argos_settings", Context.MODE_PRIVATE)
            .getString("number_notation", "international") ?: "international"
    }
    var records by remember { mutableStateOf(ScanHistory.load(context)) }
    val latest = records.getOrNull(0)
    val previous = records.getOrNull(1)
    val latestIps = latest?.devices?.map { it.ip }?.toSet().orEmpty()
    val previousIps = previous?.devices?.map { it.ip }?.toSet().orEmpty()
    val added = latest?.devices?.filter { it.ip !in previousIps }.orEmpty()
    val missing = previous?.devices?.filter { it.ip !in latestIps }.orEmpty()
    val comparisonAvailable = latest != null && previous != null && latest.network == previous.network

    fun reportText(): String = buildString {
        appendLine("Argos Scan Report")
        appendLine("Generated: " + java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US).format(java.util.Date()))
        records.take(5).forEachIndexed { index, record ->
            appendLine()
            appendLine("Scan ${index + 1}: ${record.network}")
            appendLine(java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US).format(java.util.Date(record.timestamp)))
            appendLine("Devices: ${formatRefNumber("Devices", record.devices.size.toString(), numberNotation)}")
            record.durationMs?.let { appendLine("Duration: ${formatScanDuration(it)}") }
            record.hostsChecked?.let { appendLine("Hosts checked: ${formatRefNumber("Hosts Checked", it.toString(), numberNotation)}") }
            record.scanMode?.let { appendLine("Scan mode: $it") }
            record.devices.forEach { device ->
                appendLine("- ${NetLogic.fmt(device.ip)} | ${device.hostname ?: device.type} | MAC: ${device.mac ?: "Unavailable"} | Ports: ${device.openPorts.ifEmpty { listOf() }.joinToString().ifBlank { "None detected" }}")
            }
        }
        if (comparisonAvailable) {
            appendLine()
            appendLine("Changes since previous scan:")
            appendLine("New: ${formatRefNumber("Devices", added.size.toString(), numberNotation)}")
            added.forEach { appendLine("+ ${NetLogic.fmt(it.ip)} | ${it.hostname ?: it.type}") }
            appendLine("Missing: ${formatRefNumber("Devices", missing.size.toString(), numberNotation)}")
            missing.forEach { appendLine("- ${NetLogic.fmt(it.ip)} | ${it.hostname ?: it.type}") }
        }
    }

    fun csvCell(value: String): String {
        // Excel may ignore leading whitespace/control characters before formulas.
        val firstMeaningful = value.dropWhile { it.isWhitespace() || it.isISOControl() }.firstOrNull()
        val isFormula = firstMeaningful == '=' || firstMeaningful == '+' ||
            firstMeaningful == '-' || firstMeaningful == '@'
        val safe = if (isFormula) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun csvReport(): String = buildString {
        appendLine(listOf("Scan date", "Network", "Custom name", "IP address", "MAC address", "Hostname", "Manufacturer", "Model", "Device type", "Trust", "Gateway", "Open ports", "Scan duration", "Hosts checked", "Scan mode").joinToString(",") { csvCell(it) })
        records.take(5).forEach { record ->
            val scanDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(record.timestamp))
            if (record.devices.isEmpty()) {
                val values = listOf(
                    scanDate,
                    record.network,
                    "",
                    "",
                    "",
                    "",
                    "",
                    "",
                    "No devices detected",
                    "",
                    "",
                    "",
                    record.durationMs?.let { formatScanDuration(it) } ?: "Unavailable",
                    record.hostsChecked?.toString() ?: "Unavailable",
                    record.scanMode ?: "Unavailable"
                )
                appendLine(values.joinToString(",") { csvCell(it) })
            } else {
                record.devices.forEach { device ->
                    val profile = DeviceInventoryStore.load(context, device)
                    val values = listOf(
                        scanDate,
                        record.network,
                        profile.customName,
                        NetLogic.fmt(device.ip),
                        device.mac ?: "Unavailable",
                        device.hostname ?: "Unavailable",
                        device.brand ?: "Unavailable",
                        device.model ?: "Unavailable",
                        device.type,
                        profile.trust,
                        if (device.isGateway) "Yes" else "No",
                        device.openPorts.joinToString(";").ifBlank { "None detected" },
                        record.durationMs?.let { formatScanDuration(it) } ?: "Unavailable",
                        record.hostsChecked?.toString() ?: "Unavailable",
                        record.scanMode ?: "Unavailable"
                    )
                    appendLine(values.joinToString(",") { csvCell(it) })
                }
            }
        }
    }

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Scan History", style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = { records = ScanHistory.load(context) }) { AppIcon("refresh", contentDescription = "Refresh scan history") }
            IconButton(onClick = { ScanHistory.clear(context); records = emptyList() }, enabled = records.isNotEmpty()) { AppIcon("delete", contentDescription = "Delete scan history") }
            IconButton(onClick = {
                if (records.isNotEmpty()) {
                    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Argos Network Scan Report"); putExtra(Intent.EXTRA_TEXT, reportText()) }
                    context.startActivity(Intent.createChooser(intent, "Share scan report"))
                }
            }, enabled = records.isNotEmpty()) { AppIcon("share", contentDescription = "Share scan report") }
            IconButton(onClick = {
                if (records.isNotEmpty()) runCatching {
                    val reportDirectory = java.io.File(context.cacheDir, "shared_reports")
                    reportDirectory.mkdirs()
                    val reportFile = java.io.File(reportDirectory, "Argos_Scan_Report.csv")
                    reportFile.writeText("\uFEFF" + csvReport(), Charsets.UTF_8)
                    val reportUri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", reportFile)
                    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/csv"; putExtra(Intent.EXTRA_SUBJECT, "Argos Scan Report.csv"); putExtra(Intent.EXTRA_STREAM, reportUri); clipData = ClipData.newUri(context.contentResolver, "Argos CSV report", reportUri); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                    context.startActivity(Intent.createChooser(intent, "Export CSV scan report"))
                    Toast.makeText(context, "CSV file ready to share", Toast.LENGTH_SHORT).show()
                }.onFailure { Toast.makeText(context, "Could not create CSV report", Toast.LENGTH_LONG).show() }
            }, enabled = records.isNotEmpty()) { AppIcon("download", contentDescription = "Export CSV") }
        }
    }
    Spacer(Modifier.height(4.dp))
    Text("Saved locally on this device. Latest 30 scans are kept.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    if (records.isEmpty()) {
        ToolEmptyState("No saved scans yet.", "Open Network Discovery and run Network Scan.")
    } else {
        if (previous == null) {
            Text("Run another scan to compare network changes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else if (!comparisonAvailable) {
            Text("Latest scans are from different networks. Device comparison is paused to avoid misleading results.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Spacer(Modifier.height(8.dp))
            Text("LATEST SCAN COMPARISON", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("${latest!!.network} · compared with previous scan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("NEW", style = MaterialTheme.typography.labelSmall)
                        Text(formatRefNumber("Devices", added.size.toString(), numberNotation), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("MISSING", style = MaterialTheme.typography.labelSmall)
                        Text(formatRefNumber("Devices", missing.size.toString(), numberNotation), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("CURRENT", style = MaterialTheme.typography.labelSmall)
                        Text(formatRefNumber("Devices", latest!!.devices.size.toString(), numberNotation), style = MaterialTheme.typography.headlineMedium)
                    }
                }
            }
            if (added.isNotEmpty() || missing.isNotEmpty()) {
                Card(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Column(Modifier.padding(12.dp)) {
                        if (added.isNotEmpty()) {
                            Text("New devices", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                            added.forEach { Text("+ ${NetLogic.fmt(it.ip)} · ${it.hostname ?: it.type}", style = MaterialTheme.typography.bodySmall) }
                        }
                        if (missing.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Missing from latest scan", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            missing.forEach { Text("− ${NetLogic.fmt(it.ip)} · ${it.hostname ?: it.type}", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            } else {
                Text("No device changes detected between these scans.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        records.forEachIndexed { index, record ->
            var expanded by remember(record.timestamp) { mutableStateOf(index == 0) }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.US).format(java.util.Date(record.timestamp)),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(record.network, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Devices found: ${formatRefNumber("Devices", record.devices.size.toString(), numberNotation)}", style = MaterialTheme.typography.bodySmall)
                            record.durationMs?.let { Text("Duration: ${formatScanDuration(it)}", style = MaterialTheme.typography.bodySmall) }
                            record.hostsChecked?.let { Text("Hosts checked: ${formatRefNumber("Hosts Checked", it.toString(), numberNotation)}", style = MaterialTheme.typography.bodySmall) }
                            record.scanMode?.let { Text("Scan mode: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Hide" else "View") }
                    }
                    if (expanded) record.devices.forEach { DeviceCard(it) }
                }
            }
        }
    }

}