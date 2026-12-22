# Argos Networking Utility Feature Guide

This guide describes the app's user-facing tools and the limits users should understand when interpreting results.

## Home and navigation

Home is organized into Network Discovery, Network Diagnostics, Monitoring & Security, IP & Subnet Tools, and Network Utilities categories. The Home overview displays the active Wi-Fi, Ethernet or mobile-data connection. Wi-Fi signal strength (RSSI), link speed and frequency appear when available. The Home icon is compact, text sizing is slightly increased, and quick tool cards show a visible pressed state. Swipe down on practical scrollable screens to refresh their visible state. The navigation drawer groups the same tools. Back navigation returns from Network Map, Scan History, or Network Security Scanner to Network Scanner; Back from Network Scanner returns to Home.

## Network Discovery

### Network Scanner and automatic scan

When Home is visible and an active Wi-Fi or Ethernet LAN is available, Argos Networking Utility starts a Deep Scan automatically. Mobile-data connections are not scanned. The scan is owned by an app-lifetime coroutine manager, so it can continue while the user navigates to another Argos Networking Utility screen. Returning to Network Scanner shows the shared progress and results.

This is an **in-app, process-lifetime** scan, not an Android foreground service. It stops if Android terminates the app process. A network change triggers a scan restart for a supported Wi-Fi or Ethernet LAN. Mobile-data networks are excluded by both the scan manager and scanner engine. Manual Quick and Deep Scan controls remain available.

The scanner uses a fixed worker pool (up to 16 active host probes) to limit simultaneous coroutine and socket activity. Cancellation is checked between hosts. It scans a bounded portion of the current IPv4 subnet and uses supported local discovery sources.

The scan may show:
- IP address and, when available, hostname
- MAC address and manufacturer, when discoverable
- Device type/model hints
- Common TCP ports that accepted a connection
- Gateway and this-device labels
- Progress, completion time, duration and scan summary

**Limitations:** discovery is best-effort. Firewalls, client isolation, sleep states, VPNs, Android restrictions and device-specific behavior can hide devices. A device not listed is not necessarily offline. MAC/manufacturer and device-type values may be unavailable or inferred. Manufacturer lookup uses a bundled offline IEEE MA-L/MA-M/MA-S assignment snapshot, matching the most-specific prefix first. Randomized/local MAC addresses do not identify a registered vendor; the registrant is not necessarily the device brand. The scanner caps large networks to a smaller scan range to avoid excessive probing.

### Bluetooth Scanner and Saved Devices

Bluetooth Scanner is a separate screen for time-limited nearby-device discovery. Saved Devices is a separate screen listing devices already paired with the phone. Bluetooth radio details are shown under Connectivity. Bluetooth hardware is optional, and Android permissions and device policy can limit names or device details.

### Tethering / Hotspot information

Shows detected Wi-Fi hotspot, USB tethering and Bluetooth tethering interfaces and their local IPv4 network details. It does not discover or count tethering clients; LAN scans remain limited to Wi-Fi and Ethernet connections.

### Network Map, PDF and Scan History

Network Map displays discovered devices grouped by detected type. Search and trust filters can be used together. Selecting a node opens device details. The map includes a user-initiated PDF export/share action. The PDF may contain network identifiers, device names, IP addresses, manufacturer/model hints and open-port information; review it before sharing.

The map is a visualization of scan results, not an authoritative router topology. Android cannot identify the exact switch or access point a device uses.

Scan History keeps up to 30 local scan records, compares recent scans on the same network, and shares text/CSV reports.

### Network Security Scanner

Highlights selected commonly exposed services for review, including FTP, Telnet, SMB, Remote Desktop, VNC and TR-069 when those ports are detected. An open port indicates a reachable service endpoint; it does not prove that the service is vulnerable, misconfigured or compromised. Coverage is limited to ports the scanner checks.

The screen can start a scan again directly and provides a separate Go to Network Scanner action.

## Network Diagnostics and Monitoring

### Network Health Check and Wi-Fi Monitoring

Network Health Check reports Android's validated internet-connectivity signal, best-effort gateway reachability, DNS resolution and connection details. Wi-Fi Monitoring displays details available from Android. SSID, BSSID, signal, frequency or link speed may be hidden depending on Android version, device vendor, permission state and system settings.

### Device Monitoring

Users can add discovered devices to a local watchlist. Reachability checks run while the monitoring screen is active. Online status uses a teal indicator; Offline uses red. A missed probe is not proof that a device is powered off. Monitoring is not an always-on background service.

### Network Change Monitor

Stores a baseline and records differences when the user checks the network. It retains a limited local history. It does not continuously monitor in the background and does not send notifications.

### Network Quality Monitor

Collects repeated HTTPS response-time samples to a Cloudflare endpoint while the screen is open. It reports average, best/worst latency and sample success rate. This is an HTTPS reachability indicator, not an ICMP ping or a guaranteed Wi-Fi quality score. Monitoring stops when the screen is left.

### Network Speed Test, Ping, Traceroute and DNS Lookup

These tools run user-initiated diagnostics. Speed Test contacts Cloudflare's public speed-test service and transfers test data. The speedometer receives live download-throughput samples during the download phase and continues to show the final measured result after completion. Ping uses ICMP reachability where Android permits it and a TCP 443 fallback; a blocked probe does not prove a host is offline. Traceroute hops may be hidden by routers/firewalls or unsupported by the Android build. DNS Lookup displays A/AAAA address results and available reverse names.

## Network Utilities

### Wake on LAN

Sends a standard 102-byte Wake-on-LAN magic packet to the entered MAC address and broadcast destination on UDP port 9. Successful sending confirms only that the packet was handed to the network socket; it does not confirm the target woke. The target must support Wake-on-LAN and have it enabled. Routers may block broadcast packets, and cross-subnet wake-up is not guaranteed.

### Wi-Fi Signal Strength

Displays the connected Wi-Fi network's RSSI in dBm, qualitative signal level, link speed and frequency. Values refresh while the screen is open. It reads the active connection only and does not scan nearby access points. Android/device restrictions can make some values unavailable.

### Wi-Fi Channel Analyzer

Reads Android Wi-Fi scan results and displays nearby SSID/BSSID, frequency band, channel and signal strength. Location and, on Android 13+, Nearby Wi-Fi permissions may be required. Android scan throttling, location settings, device vendors and system policy can return cached or incomplete results.

### DNS Benchmark

Compares three resolver paths: Android's configured system resolver, Cloudflare DNS-over-HTTPS and Google DNS-over-HTTPS. It measures three requests per path and reports average response time. System DNS results may be cached. DoH results measure HTTPS access to public endpoints and are not the same as querying the network's configured DNS server directly.

### SSL / TLS Checker

Connects to the specified HTTPS host and port using Android's default trusted HTTPS stack. It reports certificate subject, issuer, validity window, days until expiry, signature algorithm, TLS cipher and chain length. Certificate trust and hostname validation are not bypassed. Private/self-signed certificates or hostname mismatches may fail the check.

## IP & Subnet Tools

- **IPv4 Subnet Calculator:** network, mask, wildcard, first/last host, broadcast, usable host count, address scope, classful network, borrowed bits, parent-subnet count and sibling-subnet position.
- **IPv4 Class Detector:** legacy class range and address category information.
- **Base Converter:** supported binary, octal, decimal and hexadecimal conversions.
- **FLSM Calculator:** fixed-length subnet allocations with requested versus generated subnet counts.
- **VLSM Calculator:** variable-length allocations, spare host capacity, requests that do not fit, and remaining free CIDR blocks.
- **Route Summarization:** combines IPv4 network ranges, counts overlapping/duplicate addresses only once in the unique total, and reports any extra address space covered by the summary route.
- **IPv6 Calculator:** compressed/expanded form, prefix, network/last address, address type, address count, /64 subnet count and reverse DNS.

Calculator outputs are mathematical results based on entered values; they do not query or configure the user's router. Copy and Share actions are available for calculator results.

## Device inventory profiles

Custom device names and trust labels (Trusted, Untrusted, Unknown) are stored locally. Profiles are intended as user annotations, not automatic security verdicts. Where a MAC address is unavailable, an IP-based key may be used and can change when the network assigns a new address.
