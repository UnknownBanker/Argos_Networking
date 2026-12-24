package com.argos.networking

/**
 * Single source of truth for the tool navigation groups and their screen routes.
 * Keeping this catalog outside the composable makes route integrity testable on the JVM.
 */
internal object AppNavigationCatalog {
    val groups = listOf(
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
}
