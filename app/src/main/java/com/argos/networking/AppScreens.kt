package com.argos.networking

import android.content.Context
import android.content.ClipData
import android.widget.Toast
import android.content.Intent
import android.os.Bundle
import android.os.Build
import android.net.ConnectivityManager
import android.net.Network
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import androidx.compose.ui.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.Image
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterialApi::class)
@Composable
fun App(darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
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
            "scanner" -> { backStack = listOf("home"); screen = "home" }
            "network_scan" -> { backStack = listOf("home", "hub_discovery"); screen = "hub_discovery" }
            "bluetooth_scan", "saved_devices", "tethering", "radio" -> { backStack = listOf("home", "scanner"); screen = "scanner" }
            "connectivity" -> { backStack = listOf("home", "hub_discovery"); screen = "hub_discovery" }
            "map", "history" -> { backStack = listOf("home", "scanner"); screen = "scanner" }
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
            if (screen == "scanner") scannerRefreshSignal++ else screenResetKey++
            delay(650)
            refreshing = false
        }
    })
    val internetStatus by connectivityViewModel.internetStatus.collectAsStateWithLifecycle()
    var previousInternetStatus by remember { mutableStateOf<InternetStatus?>(null) }
    BackHandler(screen != "home") { goBack() }
    LaunchedEffect(screen, localNetworkPermissionGranted) {
        val needsLanAccess = screen in setOf(
            "home", "device_security", "scanner", "network_scan", "lan_messenger",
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
    val toolGroups = listOf(
        "Network Discovery" to listOf("hub_discovery" to "Network Discovery"),
        "Network Diagnostics" to listOf(
            "speed_test" to "Network Speed Test", "ping" to "Ping / Reachability",
            "traceroute" to "Traceroute", "mtr" to "MTR", "mtu_test" to "MTU Test",
            "http_headers" to "HTTP Header Checker", "lan_messenger" to "LAN Messenger", "http_tester" to "HTTP / HTTPS Tester", "ssh_telnet" to "SSH / Telnet", "dns" to "DNS Lookup",
            "device_security" to "Network Security Scanner"
        ),
        "Monitoring & Security" to listOf(
            "network_health" to "Network Health Check", "wifi_monitor" to "Wi-Fi Network Monitoring",
            "wifi_security" to "Wi-Fi Security Checker",
            "device_monitor" to "Device Monitoring", "network_changes" to "Network Change Monitor",
            "network_quality" to "Network Quality Monitor", "sites_monitor" to "Sites & Services Monitor"
        ),
        "Network Utilities" to listOf(
            "wake_on_lan" to "Wake on LAN", "router_admin" to "Router Admin",
            "wifi_qr" to "QR WiFi Generator",
            "wifi_channels" to "Wi-Fi Channel Analyzer",
            "wifi_signal" to "Wi-Fi Signal Strength",
            "dns_benchmark" to "DNS Benchmark",
            "ssl_tls" to "SSL / TLS Checker"
        ),
        "IP & Subnet Tools" to listOf(
            "ipv6" to "IPv6 Calculator", "subnet" to "Subnet Calculator",
            "class" to "IP Class Detector", "base" to "Base Converter",
            "flsm" to "FLSM Calculator", "vlsm" to "VLSM Calculator",
            "summary" to "Route Summarization", "ip_list" to "IP Address List",
            "ip_lookup" to "IP Address Lookup"
        )
    )
    val items = toolGroups.flatMap { it.second }
    val screensWithIndependentVerticalScroll = setOf(
        "devices_home", "ip_lookup", "ip_list", "scanner", "connectivity", "network_scan",
        "bluetooth_scan", "saved_devices", "tethering", "radio",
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
            NavigationBar {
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
                            "tools_home" -> screen == "tools_home" || screen.startsWith("hub_") || items.any { it.first == screen }
                            "connectivity" -> screen in setOf("connectivity", "network_scan", "map", "history")
                            else -> screen in setOf("more_home", "settings", "privacy_policy", "feedback", "about", "app_version")
                        },
                        onClick = { backStack = listOf("home", route); screen = route },
                        icon = { AppIcon(icon, label, Modifier.size(22.dp)) },
                        label = { Text(label, maxLines = 1) },
                        alwaysShowLabel = true
                    )
                }
            }
        }, topBar = {
            TopAppBar(
                navigationIcon = {
                    if (screen in setOf("settings", "privacy_policy", "feedback", "about", "app_version")) {
                        IconButton(onClick = { goBack() }) {
                            AppIcon("arrow_back", "Back", Modifier.size(22.dp))
                        }
                    }
                },
                title = { val label = when (screen) { "home" -> "Dashboard"; "devices_home" -> "IP"; "tools_home" -> "Tools"; "more_home" -> "More"; "network_scan" -> "Network Scan"; "bluetooth_scan" -> "Bluetooth Scan"; "saved_devices" -> "Saved Devices"; "tethering" -> "Tethering"; "radio" -> "Bluetooth"; "connectivity" -> "Connectivity"; "hub_discovery" -> "Network Discovery"; "hub_diagnostics" -> "Network Diagnostics"; "hub_monitoring" -> "Monitoring & Security"; "hub_network_tools" -> "Network Utilities"; "hub_ip" -> "IP & Subnet Tools"; "subnet" -> "Subnetting Calculator"; else -> items.firstOrNull { it.first == screen }?.second ?: "Argos" }; Text(if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) label.uppercase() else label, modifier = Modifier.fillMaxWidth(), textAlign = if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start, fontWeight = if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) androidx.compose.ui.text.font.FontWeight.Bold else androidx.compose.ui.text.font.FontWeight.Normal) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background, titleContentColor = MaterialTheme.colorScheme.onBackground),
                actions = { if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) IconButton(onClick = { backStack = listOf("home"); screen = "home" }) { AppIcon("close", "Close calculator", Modifier.size(24.dp), MaterialTheme.colorScheme.onBackground) } })
        }, snackbarHost = { SnackbarHost(hostState = snackbarHostState) }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).then(if (screen == "connectivity") Modifier else Modifier.pullRefresh(pullRefreshState))) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxSize().padding(16.dp).then(
                    if (screen in screensWithIndependentVerticalScroll) Modifier
                    else Modifier.verticalScroll(rememberScrollState())
                )) {
                    if (screen != "home" && screen != "devices_home" && screen !in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) {
                        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text("NETWORK UTILITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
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
                        Spacer(Modifier.height(12.dp))
                        listOf(
                            "Settings" to "settings",
                            "Privacy Policy" to "privacy_policy",
                            "Feedback" to "feedback",
                            "About Argos" to "about",
                            "App Version" to "app_version"
                        ).forEach { (entry, destination) ->
                            Card(
                                onClick = { navigate(destination) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                            ) {
                                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                    Text(entry, style = MaterialTheme.typography.titleMedium)
                                    Spacer(Modifier.size(18.dp))
                                }
                            }
                        }
                    } else if (screen == "settings") {
                        SettingsScreen(darkMode, onDarkModeChange)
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
                        Card(Modifier.fillMaxWidth().then(if (screen == "connectivity") Modifier.weight(1f) else Modifier), colors = CardDefaults.cardColors(containerColor = if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) 0.dp else 20.dp)) {
                            Column((if (screen == "connectivity") Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(if (screen in setOf("subnet", "class", "base", "flsm", "vlsm", "summary", "ip_list")) 0.dp else 16.dp)) {
                                when (screen) {
                        "home" -> HomeScreen(devices, { devices = it }) { navigate(it) }
                        "scanner" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "overview")
                        "connectivity" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "connectivity")
                        "network_scan" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "network_scan")
                        "bluetooth_scan" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "bluetooth_scan")
                        "saved_devices" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "saved_devices")
                        "tethering" -> ScannerScreen(devices, { devices = it }, scannerRefreshSignal, snackbarHostState, { navigate(it) }, "tethering")
                        "device_security" -> NetworkSecurityScreen(devices, onScanAgain = { scope.launch { val net = withContext(Dispatchers.IO) { NetScanner.getLocalNet(context) }; if (net != null) NetworkScanManager.start(context, net, true) { devices = it } } }, onOpenScanner = { navigate("scanner") })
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
                        "map" -> NetworkMapScreen(devices) { navigate("scanner") }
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
fun SettingsScreen(darkMode: Boolean, onDarkModeChange: (Boolean) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text("Settings", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(if (darkMode) "Dark Mode" else "Light Mode", style = MaterialTheme.typography.titleMedium)
                    Text("Choose the app appearance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = darkMode, onCheckedChange = onDarkModeChange)
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen() {
    Column(Modifier.fillMaxWidth()) {
        Text("Privacy Policy", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(10.dp))
        Text("Local Data", style = MaterialTheme.typography.titleMedium)
        Text("Scan history, device labels, monitoring records, theme preferences and recent speed-test results are stored in this app's private storage. Argos does not provide cloud synchronization for these records. Clearing app data or uninstalling the app can remove them.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("Network Activity", style = MaterialTheme.typography.titleMedium)
        Text("Network requests are made when you use related tools. The Home screen also checks the public IP address through ipify and can discover devices on connected Wi-Fi or Ethernet. Depending on the tool, requests may contact Cloudflare, Google DNS or the host you enter. These services and your network provider may receive normal connection metadata.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("Sharing", style = MaterialTheme.typography.titleMedium)
        Text("Reports and results are shared only when you choose a share or export action. Shared reports can contain IP addresses, hostnames, MAC addresses and other network details. Review them before sharing.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("Permissions", style = MaterialTheme.typography.titleMedium)
        Text("Android permissions are used for the corresponding network, Wi-Fi, Bluetooth and device information features. Location permission may be required by Android to expose Wi-Fi scan results; Argos does not use it as a location-tracking feature.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("Responsible Use", style = MaterialTheme.typography.titleMedium)
        Text("Use discovery and diagnostic tools only on networks and devices you own or are authorized to assess. Network checks are best-effort and do not prove that a device is secure or vulnerable.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        Text("For complete permission details and technical behavior, see the Privacy and Permissions document in the project repository.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FeedbackScreen() {
    val context = LocalContext.current
    var message by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth()) {
        Text("Feedback", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Share a suggestion or report a problem.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
fun AboutArgosScreen() {
    Column(Modifier.fillMaxWidth()) {
        Text("About Argos", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("Argos Networking Utility", style = MaterialTheme.typography.titleMedium)
        Text("Network discovery, diagnostics, monitoring, security checks and IP/subnet utilities.", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(12.dp))
        Text("Argos helps you understand your connected network, inspect devices, troubleshoot connectivity and work with IP network calculations. Results are informational and may depend on Android permissions, device capabilities and network behavior.", style = MaterialTheme.typography.bodyMedium)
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
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text("Argos Networking Utility", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                Text("Version", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(packageInfo?.versionName ?: "Unavailable", style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(8.dp))
                Text("Version Code", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(packageInfo?.versionCode?.toString() ?: "Unavailable", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
fun HomeScreen(devices: List<Device>, onDevices: (List<Device>) -> Unit, onNavigate: (String) -> Unit) {
    val context = LocalContext.current
    var localNet by remember(context) { mutableStateOf(runCatching { NetScanner.getLocalNet(context) }.getOrNull()) }
    var activeTransport by remember(context) { mutableStateOf("Disconnected") }
    var publicIp by remember(context) { mutableStateOf("Checking...") }
    DisposableEffect(context) {
        val handler = Handler(Looper.getMainLooper())
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val refresh = Runnable {
            localNet = runCatching { NetScanner.getLocalNet(context) }.getOrNull()
            activeTransport = runCatching {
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
    LaunchedEffect(activeLocalNet?.ip, activeLocalNet?.prefix, activeLocalNet?.gateway, activeLocalNet?.ifaceName) {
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
    Text("NETWORK OVERVIEW", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(18.dp)) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AppIcon("globe_book", "Overview", Modifier.size(30.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("Argos", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Network discovery and diagnostics", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                AppIcon(statusIcon, "Network status: $activeTransport", Modifier.size(20.dp),
                    if (isNetworkConnected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
                Spacer(Modifier.width(8.dp))
                Text(if (isNetworkConnected) "$activeTransport connected" else "No active network",
                    color = if (isNetworkConnected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error)
            }
            if (activeLocalNet != null) {
                Text("${NetLogic.fmt(activeLocalNet.ip)}/${activeLocalNet.prefix}", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
                Text("Gateway  ${activeLocalNet.gateway?.let { NetLogic.fmt(it) } ?: "Unavailable"}", style = MaterialTheme.typography.bodySmall)
                Text("Public IP  $publicIp", style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                if (activeLocalNet.type.equals("Wi-Fi", ignoreCase = true)) {
                    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? android.net.wifi.WifiManager
                    @Suppress("DEPRECATION")
                    val info = runCatching { wifi?.connectionInfo }.getOrNull()
                    val rssi = info?.rssi?.takeIf { it in -100..0 }
                    val level = rssi?.let { android.net.wifi.WifiManager.calculateSignalLevel(it, 5) }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider()
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        AppIcon("wifi", "Wi-Fi connection", Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("WI-FI CONNECTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Text("Signal  ${rssi?.let { "$it dBm · ${level}/4" } ?: "Unavailable"}", style = MaterialTheme.typography.bodyMedium)
                    Text("Link speed  ${info?.linkSpeed?.takeIf { it > 0 }?.let { "$it Mbps" } ?: "Unavailable"}", style = MaterialTheme.typography.bodySmall)
                    Text("Frequency  ${info?.frequency?.takeIf { it > 0 }?.let { "$it MHz" } ?: "Unavailable"}", style = MaterialTheme.typography.bodySmall)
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
    Text("TOOL CATEGORIES", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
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
        }
        Spacer(Modifier.height(10.dp))
    }
    Spacer(Modifier.height(16.dp))
    Text("DEVICE INFORMATION", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
    Spacer(Modifier.height(8.dp))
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
    Card(modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = accent)
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun QuickToolCard(title: String, subtitle: String, modifier: Modifier, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val cardColor by animateColorAsState(
        targetValue = if (pressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
        label = "quickToolPressed"
    )
    Card(onClick = onClick, modifier = modifier.heightIn(min = 124.dp), interactionSource = interactionSource, colors = CardDefaults.cardColors(containerColor = cardColor)) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            AppIcon(appIconForTool(title), title, Modifier.size(34.dp))
            Spacer(Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(title, content))
                Toast.makeText(context, "Results copied", Toast.LENGTH_SHORT).show()
            }) { AppIcon("content_copy", "Copy", Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Copy") }
            TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Argos · $title")
                    putExtra(Intent.EXTRA_TEXT, content)
                }
                context.startActivity(Intent.createChooser(intent, "Share $title"))
            }) { AppIcon("share", "Share", Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Share") }
        }
    }
}

@Composable
fun Result(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, fontFamily = FontFamily.Monospace)
}

@Composable
private fun SubnetMetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    value,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace
                )
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText(label, value))
                        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    AppIcon("content_copy", "Copy $label", Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ExpandableSubnetResults(title: String, content: String) {
    val sections = content.split("\n\n").filter { it.trim().startsWith("#") || it.contains("\n#") }
    val summaryLines = content.lines().takeWhile { !it.trim().startsWith("#") && !it.contains("\n#") }
    Column(Modifier.fillMaxWidth()) {
        val summaryRows = summaryLines.mapNotNull { line ->
            val split = line.indexOf(':')
            if (split > 0) line.substring(0, split).trim() to line.substring(split + 1).trim() else null
        }
        if (summaryRows.isNotEmpty()) {
            InfoTableCard(summaryRows)
            Spacer(Modifier.height(8.dp))
        }
        Text("Calculated Subnet(s)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        sections.forEachIndexed { index, section ->
            var expanded by remember(section) { mutableStateOf(false) }
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text("Subnet ${index + 1}", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Collapse" else "Expand") }
                    }
                    if (expanded) Text(section, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        ShareableResult(title, content)
    }
}

@Composable
fun SubnetScreen() {
    val context = LocalContext.current
    var address by remember { mutableStateOf("10.10.10.10") }
    var prefixText by remember { mutableStateOf("24") }
    var result by remember { mutableStateOf<String?>(null) }
    var savedInputs by remember(context) {
        mutableStateOf(
            context.getSharedPreferences("subnet_calculator", Context.MODE_PRIVATE)
                .getString("saved_inputs", "").orEmpty().split('\n').filter { it.isNotBlank() }
        )
    }
    val prefix = prefixText.toIntOrNull()?.takeIf { it in 0..32 }
    val calculation = if (prefix != null) NetLogic.subnetInfo("$address/$prefix") else "Invalid prefix. Enter a value from 0 to 32."
    val values = remember(calculation) {
        calculation.lines().mapNotNull { line ->
            val split = line.indexOf(':')
            if (split in 1..48) line.substring(0, split).trim() to line.substring(split + 1).trim() else null
        }.toMap()
    }
    Column(Modifier.fillMaxWidth()) {
        Text("Subnetting Calculator", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(address, { address = it; result = null }, label = { Text("IP Address") },
                placeholder = { Text("10.10.10.10") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(3f))
            OutlinedTextField(prefixText, { prefixText = it.filter(Char::isDigit).take(2); result = null },
                label = { Text("Prefix") }, placeholder = { Text("24") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        if (prefix != null && NetLogic.parseIp(address) != null) {
            val preview = NetLogic.subnetInfo("$address/$prefix").lines().mapNotNull { line ->
                val split = line.indexOf(':')
                if (split > 0) line.substring(0, split).trim() to line.substring(split + 1).trim() else null
            }.toMap()
            Text("Subnet Mask: " + (preview["Subnet Mask"] ?: "—"), style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Monospace)
            Spacer(Modifier.height(8.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text("Network Bits: $prefix", color = MaterialTheme.colorScheme.primary)
                        Text("Networks: ${1L shl prefix}", color = MaterialTheme.colorScheme.primary)
                    }
                    Column(Modifier.weight(1f)) {
                        Text("Host Bits: ${32 - prefix}", color = MaterialTheme.colorScheme.primary)
                        Text("Hosts: ${preview["Usable Hosts"] ?: "—"}", color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Prefix Length: /$prefix", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Slider(value = prefix.toFloat(), onValueChange = { prefixText = it.toInt().toString(); result = null }, valueRange = 0f..32f, steps = 31)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("/0", style = MaterialTheme.typography.labelSmall)
                Text("/32", style = MaterialTheme.typography.labelSmall)
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = { result = calculation }, enabled = prefix != null && NetLogic.parseIp(address) != null,
            modifier = Modifier.fillMaxWidth()) { Text("CALCULATE") }
        if (savedInputs.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("SAVED CALCULATIONS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
            savedInputs.forEach { saved ->
                TextButton(onClick = {
                    address = saved.substringBefore("/")
                    prefixText = saved.substringAfter("/", "24")
                    result = null
                }) { Text(saved) }
            }
        }
        result?.let { output ->
            Spacer(Modifier.height(12.dp))
            if (output.startsWith("Invalid")) {
                Text(output, color = MaterialTheme.colorScheme.error)
            } else {
                val summaryKeys = listOf("Network", "Subnet Mask", "Broadcast", "First Host", "Last Host", "Wildcard", "Total Addresses", "Usable Hosts", "Host Bits")
                summaryKeys.forEach { key ->
                    val value = values[key] ?: return@forEach
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(key, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(value, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                    HorizontalDivider()
                }
                TextButton(onClick = {
                    val saved = "$address/$prefix"
                    val updated = (listOf(saved) + savedInputs.filterNot { it == saved }).take(8)
                    savedInputs = updated
                    context.getSharedPreferences("subnet_calculator", Context.MODE_PRIVATE)
                        .edit().putString("saved_inputs", updated.joinToString("\n")).apply()
                }) { Text("Save Calculation") }
                ShareableResult("Subnet Calculator", output)
            }
        }
    }
}

@Composable
fun ClassScreen() {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Text("IP Class Detector", style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(input, { input = it; result = null }, label = { Text("IP Address") },
            placeholder = { Text("192.168.1.10") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = { result = NetLogic.classInfo(input) }, enabled = NetLogic.parseIp(input) != null,
            modifier = Modifier.fillMaxWidth()) { Text("CALCULATE") }
        result?.let { Spacer(Modifier.height(10.dp)); ShareableResult("IP Class Detector", it) }
    }
}

@Composable
fun BaseScreen() {
    var ipMode by remember { mutableStateOf(false) }
    var binary by remember { mutableStateOf("") }
    var octal by remember { mutableStateOf("") }
    var decimal by remember { mutableStateOf("") }
    var hexadecimal by remember { mutableStateOf("") }
    var ipInput by remember { mutableStateOf("") }
    var ipResult by remember { mutableStateOf("IP to Binary Conversion Result") }

    fun convertFrom(value: String, sourceBase: Int) {
        if (value.isBlank()) {
            binary = ""; octal = ""; decimal = ""; hexadecimal = ""
            return
        }
        val converted = NetLogic.convert(value, sourceBase)
        if (converted.startsWith("Invalid")) {
            binary = if (sourceBase == 2) value else ""
            octal = if (sourceBase == 8) value else ""
            decimal = if (sourceBase == 10) value else ""
            hexadecimal = if (sourceBase == 16) value else ""
            return
        }
        val values = converted.lines().mapNotNull { line ->
            val split = line.indexOf(':')
            if (split > 0) line.substring(0, split).trim() to line.substring(split + 1).trim() else null
        }.toMap()
        binary = values["Binary (2)"].orEmpty()
        octal = values["Octal (8)"].orEmpty()
        decimal = values["Decimal (10)"].orEmpty()
        hexadecimal = values["Hex (16)"].orEmpty()
    }

    Column(Modifier.fillMaxWidth()) {
        Text("Base Converter", style = MaterialTheme.typography.titleLarge)
        TabRow(selectedTabIndex = if (ipMode) 1 else 0) {
            Tab(selected = !ipMode, onClick = { ipMode = false }, text = { Text("Base Converter") })
            Tab(selected = ipMode, onClick = { ipMode = true }, text = { Text("IP to Binary") })
        }
        if (!ipMode) {
            Text("BASE CONVERTER", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(binary, { convertFrom(it, 2) }, label = { Text("Binary (Base 2)") },
                placeholder = { Text("E.g. 11001") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(octal, { convertFrom(it, 8) }, label = { Text("Octal (Base 8)") },
                placeholder = { Text("E.g. 31") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(decimal, { convertFrom(it, 10) }, label = { Text("Decimal (Base 10)") },
                placeholder = { Text("E.g. 25") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(hexadecimal, { convertFrom(it, 16) }, label = { Text("Hexadecimal (Base 16)") },
                placeholder = { Text("E.g. 19") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth())
        } else {
            Text("IP TO BINARY CONVERSION", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(ipInput, { ipInput = it; ipResult = "IP to Binary Conversion Result" },
                label = { Text("IP Address") }, placeholder = { Text("E.g. 192.168.10.20") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Text(ipResult, Modifier.fillMaxWidth().padding(16.dp), fontFamily = FontFamily.Monospace)
            }
            Spacer(Modifier.height(10.dp))
            Button(onClick = {
                val ip = NetLogic.parseIp(ipInput)
                ipResult = if (ip == null) "Invalid IPv4 address." else NetLogic.bin(ip)
            }, enabled = NetLogic.parseIp(ipInput) != null, modifier = Modifier.fillMaxWidth()) { Text("CONVERT") }
        }
    }
}

@Composable
fun FlsmScreen() {
    var address by remember { mutableStateOf("192.168.1.1") }
    var prefix by remember { mutableStateOf("22") }
    var byHosts by remember { mutableStateOf(false) }
    var value by remember { mutableStateOf("5") }
    var result by remember { mutableStateOf<String?>(null) }
    val networkValid = NetLogic.parseIp(address) != null && (prefix.toIntOrNull()?.let { it in 0..32 } == true)
    Column(Modifier.fillMaxWidth()) {
        Text("FLSM Calculator", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(address, { address = it; result = null }, label = { Text("Major IP Address") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(3f))
            OutlinedTextField(prefix, { prefix = it.filter(Char::isDigit).take(2); result = null },
                label = { Text("Prefix") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(value, { value = it.filter(Char::isDigit); result = null },
            label = { Text("Number of subnets required") },
            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(10.dp))
        Button(onClick = { result = NetLogic.flsm("$address/$prefix", byHosts, value) },
            enabled = networkValid && value.toLongOrNull()?.let { it > 0 } == true,
            modifier = Modifier.fillMaxWidth()) { Text("CALCULATE") }
        result?.let { Spacer(Modifier.height(10.dp)); ExpandableSubnetResults("FLSM Calculator", it) }
    }
}

@Composable
fun VlsmScreen() {
    var address by remember { mutableStateOf("192.168.1.1") }
    var prefix by remember { mutableStateOf("22") }
    var requirements by remember { mutableStateOf(listOf("")) }
    var result by remember { mutableStateOf<String?>(null) }
    val validNetwork = NetLogic.parseIp(address) != null && (prefix.toIntOrNull()?.let { it in 0..32 } == true)
    Column(Modifier.fillMaxWidth()) {
        Text("VLSM Calculator", style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(address, { address = it; result = null }, label = { Text("Major IP Address") },
                singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.weight(3f))
            OutlinedTextField(prefix, { prefix = it.filter(Char::isDigit).take(2); result = null },
                label = { Text("Prefix") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(12.dp))
        Text("ADD SUBNET", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        requirements.forEachIndexed { index, hosts ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                OutlinedTextField(hosts, { value -> requirements = requirements.toMutableList().also { it[index] = value.filter(Char::isDigit) }; result = null },
                    label = { Text("Number of hosts required") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                IconButton(onClick = { requirements = requirements.toMutableList().also { it.removeAt(index) }; result = null }) { AppIcon("delete", "Remove subnet", Modifier.size(20.dp)) }
            }
        }
        TextButton(onClick = { requirements = requirements + ""; result = null }) { Text("+ Add Subnet") }
        if (requirements.any { it.isNotBlank() }) {
            Text("REQUIRED SUBNETS", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                requirements.filter { it.isNotBlank() }.forEachIndexed { index, hosts ->
                    AssistChip(onClick = {}, label = { Text("Subnet ${index + 1}: $hosts") })
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = { result = NetLogic.vlsm("$address/$prefix", requirements.joinToString(",")) },
            enabled = validNetwork && requirements.isNotEmpty() && requirements.all { it.toLongOrNull()?.let { n -> n > 0 } == true },
            modifier = Modifier.fillMaxWidth()) { Text("CALCULATE") }
        result?.let { output ->
            Spacer(Modifier.height(10.dp))
            val usageMatch = Regex("Used: ([0-9]+) of ([0-9]+) addresses").find(output)
            val used = usageMatch?.groupValues?.getOrNull(1)?.toLongOrNull()
            val total = usageMatch?.groupValues?.getOrNull(2)?.toLongOrNull()
            if (used != null && total != null && total > 0) {
                val ratio = (used.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Text("VLSM Summary", style = MaterialTheme.typography.titleMedium)
                        Text("Approximate Space Usage", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                        LinearProgressIndicator(progress = ratio, modifier = Modifier.fillMaxWidth())
                        Text("${(ratio * 100).toInt()}% · $used of $total addresses", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            ExpandableSubnetResults("VLSM Calculator", output)
        }
    }
}

@Composable
fun SummaryScreen() {
    val context = LocalContext.current
    var entry by remember { mutableStateOf("") }
    var networks by remember { mutableStateOf(listOf<String>()) }
    var result by remember { mutableStateOf<String?>(null) }
    Column(Modifier.fillMaxWidth()) {
        Text("Route Summarization", style = MaterialTheme.typography.titleLarge)
        Text("Add IP Address", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        OutlinedTextField(entry, { entry = it; result = null }, label = { Text("IP Address") },
            placeholder = { Text("E.g. 192.168.10.10") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                val pasted = clipboard.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
                if (pasted.isNotBlank()) {
                    val additions = pasted.split(Regex("[,;\\s]+")).filter { it.isNotBlank() }
                    networks = (networks + additions).distinct()
                    result = null
                }
            }) { Text("Paste") }
            TextButton(onClick = {
                if (NetLogic.parseIp(entry.trim()) != null && entry.trim() !in networks) networks = networks + entry.trim()
                entry = ""
                result = null
            }, enabled = NetLogic.parseIp(entry.trim()) != null) { Text("+ Add IP Address") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("IP ADDRESSES LIST", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            Text("Swipe to Remove", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (networks.isEmpty()) Text("No IP addresses added.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        networks.forEachIndexed { index, network ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                var dragOffset by remember(network) { mutableFloatStateOf(0f) }
                Row(
                    Modifier.fillMaxWidth().graphicsLayer { translationX = dragOffset }
                        .pointerInput(network) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { _, amount -> dragOffset = (dragOffset + amount).coerceIn(-180f, 0f) },
                                onDragEnd = {
                                    if (dragOffset < -90f) {
                                        networks = networks.filterIndexed { itemIndex, _ -> itemIndex != index }
                                        result = null
                                    }
                                    dragOffset = 0f
                                }
                            )
                        }.padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("IP ${index + 1}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        Text(network, fontFamily = FontFamily.Monospace)
                        NetLogic.parseIp(network)?.let { ip ->
                            Text(NetLogic.bin(ip), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    IconButton(onClick = { networks = networks.toMutableList().also { it.removeAt(index) }; result = null }) {
                        AppIcon("close", "Remove $network", Modifier.size(18.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Button(onClick = { result = NetLogic.summarize(networks.joinToString("\n")) },
            enabled = networks.isNotEmpty(), modifier = Modifier.fillMaxWidth()) { Text("CALCULATE") }
        result?.let { Spacer(Modifier.height(10.dp)); ShareableResult("Route Summarization", it) }
    }
}

@Composable
fun ScanHistoryScreen() {
    val context = LocalContext.current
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
            appendLine("Devices: ${record.devices.size}")
            record.durationMs?.let { appendLine("Duration: ${formatScanDuration(it)}") }
            record.hostsChecked?.let { appendLine("Hosts checked: $it") }
            record.scanMode?.let { appendLine("Scan mode: $it") }
            record.devices.forEach { device ->
                appendLine("- ${NetLogic.fmt(device.ip)} | ${device.hostname ?: device.type} | MAC: ${device.mac ?: "Unavailable"} | Ports: ${device.openPorts.ifEmpty { listOf() }.joinToString().ifBlank { "None detected" }}")
            }
        }
        if (comparisonAvailable) {
            appendLine()
            appendLine("Changes since previous scan:")
            appendLine("New: ${added.size}")
            added.forEach { appendLine("+ ${NetLogic.fmt(it.ip)} | ${it.hostname ?: it.type}") }
            appendLine("Missing: ${missing.size}")
            missing.forEach { appendLine("- ${NetLogic.fmt(it.ip)} | ${it.hostname ?: it.type}") }
        }
    }

    fun csvCell(value: String): String {
        val safe = if (value.firstOrNull()?.let { it in listOf('=', '+', '-', '@') } == true) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }

    fun csvReport(): String = buildString {
        appendLine(listOf("Scan date", "Network", "Custom name", "IP address", "MAC address", "Hostname", "Manufacturer", "Model", "Device type", "Trust", "Gateway", "Open ports", "Scan duration", "Hosts checked", "Scan mode").joinToString(",") { csvCell(it) })
        records.take(5).forEach { record ->
            val scanDate = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.US).format(java.util.Date(record.timestamp))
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

    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text("Scan History", style = MaterialTheme.typography.titleLarge)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            IconButton(onClick = { records = ScanHistory.load(context) }) { AppIcon("refresh", contentDescription = "Refresh scan history", modifier = Modifier.size(24.dp), tint = Color(0xFFE53935)) }
            IconButton(onClick = { ScanHistory.clear(context); records = emptyList() }, enabled = records.isNotEmpty()) { AppIcon("delete", contentDescription = "Delete scan history", modifier = Modifier.size(24.dp), tint = Color(0xFFE53935)) }
            IconButton(onClick = {
                if (records.isNotEmpty()) {
                    val intent = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "Argos Network Scan Report"); putExtra(Intent.EXTRA_TEXT, reportText()) }
                    context.startActivity(Intent.createChooser(intent, "Share scan report"))
                }
            }, enabled = records.isNotEmpty()) { AppIcon("share", contentDescription = "Share scan report", modifier = Modifier.size(24.dp), tint = Color(0xFFE53935)) }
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
            }, enabled = records.isNotEmpty()) { AppIcon("download", contentDescription = "Export CSV", modifier = Modifier.size(24.dp), tint = Color(0xFFE53935)) }
        }
    }
    Spacer(Modifier.height(4.dp))
    Text("Saved locally on this device. Latest 30 scans are kept.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Spacer(Modifier.height(8.dp))
    if (records.isEmpty()) {
        Result("No saved scans yet. Open Network Scanner and tap Scan Network.")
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
                        Text(added.size.toString(), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Card(Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("MISSING", style = MaterialTheme.typography.labelSmall)
                        Text(missing.size.toString(), style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Card(Modifier.weight(1f)) {
                    Column(Modifier.padding(12.dp)) {
                        Text("CURRENT", style = MaterialTheme.typography.labelSmall)
                        Text(latest!!.devices.size.toString(), style = MaterialTheme.typography.headlineMedium)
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
                            Text("Devices found: ${record.devices.size}", style = MaterialTheme.typography.bodySmall)
                            record.durationMs?.let { Text("Duration: ${formatScanDuration(it)}", style = MaterialTheme.typography.bodySmall) }
                            record.hostsChecked?.let { Text("Hosts checked: $it", style = MaterialTheme.typography.bodySmall) }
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