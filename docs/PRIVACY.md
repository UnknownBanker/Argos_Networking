# Privacy and Android Permissions

This document describes the app's current behavior. It is not a substitute for reviewing Android permission prompts or the privacy practices of services you choose to contact or apps you share reports with.

## Local data storage

Argos Networking Utility stores user-facing records in Android app-private preferences, including:
- Scan history and scan summaries
- Custom device names and Trusted/Untrusted/Unknown labels
- Device-monitoring watchlist and status history
- Network-change baseline and history
- Theme/display preferences
- Most recent speed-test result

These records are stored in the app's private data area. The app does not implement cloud synchronization for these records. Android Auto Backup is disabled for the app (`android:allowBackup="false"`), and explicit cloud-backup and device-transfer exclusions are defined in `res/xml/data_extraction_rules.xml`. These records and preferences are not automatically copied to an Android cloud/device backup or restored by that mechanism. Clearing app data or uninstalling the app can remove them. A normal in-place APK update should preserve app data.

## Network activity and external services

Network operations occur when the user opens or runs a relevant tool. The Home screen also automatically starts LAN discovery when connected through Wi-Fi or Ethernet, and checks the public IP address while a network is connected by requesting `https://api.ipify.org`. This sends the request to ipify, which can observe the public source IP address and normal request metadata. The public-IP request is separate from local network discovery. LAN discovery is not started over mobile-data connections.

Depending on the selected feature, network activity can also include:
- Local IPv4 subnet discovery, TCP connection probes, SSDP/UPnP discovery and device reachability checks (LAN discovery is limited to Wi-Fi and Ethernet; mobile-data connections are not scanned)
- DNS lookups and ping/traceroute-style probes
- Network Health Check gateway reachability and resolution of `example.com`
- Device Monitoring reachability probes for user-added devices
- Speed-test latency, download and upload requests to `https://speed.cloudflare.com`
- Network Quality Monitor HTTPS requests to Cloudflare
- DNS Benchmark requests to Android's system resolver, Cloudflare DoH and Google DoH
- SSL/TLS Checker HTTPS connections to the hostname and port entered by the user
- Wake-on-LAN UDP broadcast packets on the local network
- Connected Wi-Fi signal reads (RSSI, link speed and frequency) while the Wi-Fi Signal Strength screen is visible
- Wi-Fi scan requests and reads of Android's nearby Wi-Fi scan results

Network requests expose usual connection metadata to the destination and network provider (for example, source IP address and request timing). Speed tests transfer test data to/from Cloudflare. DNS Benchmark sends the entered hostname to the selected resolver endpoints. TLS Checker connects to the host the user enters. Local discovery and Wake-on-LAN traffic are sent on the connected local network. Use these features only on networks and devices you own or are authorized to assess.

App-wide cleartext HTTP traffic is disabled by the Android manifest. The app's internet-facing speed-test and network-quality requests use HTTPS. Local discovery protocols may use raw TCP/UDP or other protocol-specific traffic on the LAN; do not assume every local-network exchange is encrypted.

## Sharing and exported reports

Text reports and calculator results are shared only after the user selects Copy or Share. Network Map PDF export creates a temporary file in the app cache and shares it through Android FileProvider with temporary read permission. CSV exports also use temporary app-cache files. These files are not written to public shared storage by the export implementations. After a receiving app accepts a share intent, that app's own handling, storage and retention practices apply.

Reports can contain IP addresses, hostnames, MAC addresses, device names, manufacturer/model hints, detected ports, trust labels and network configuration details. Review reports before sharing them.

## Android permissions

The manifest declares permissions for:
- **Internet and network state:** network diagnostics and current connectivity information.
- **Wi-Fi state and change:** Wi-Fi information, scan operations and local discovery.
- **Nearby Wi-Fi devices:** Wi-Fi scan features on Android 13 and later.
- **Multicast Wi-Fi:** local discovery protocols that use multicast.
- **Location (coarse/fine):** Android compatibility and access to Wi-Fi identifiers/scan results on platform versions that restrict them. Argos Networking Utility does not use this permission to provide a location-tracking feature.
- **Phone state:** optional mobile-network information shown by the Mobile Network section.
- **Bluetooth scan/connect:** nearby and paired Bluetooth device information in the Bluetooth section. Bluetooth hardware is optional.

The Wi-Fi Signal Strength screen reads the active connection's signal/link information and does not initiate nearby-network scans. Android versions and device vendors may restrict identifiers or connection details even when a permission is granted. Some values may remain unavailable. Grant optional permissions only if you intend to use the corresponding feature.

## Security and interpretation

- Device discovery and common-port checks are informational, best-effort diagnostics.
- An open port is not proof of a vulnerability.
- A missing device or probe response is not proof that a device is offline.
- Wake-on-LAN sending does not confirm that the target woke.
- DNS Benchmark compares different resolver paths; caching and endpoint distance affect timing.
- TLS Checker uses Android's trusted TLS stack and does not bypass certificate or hostname validation.
- Trust labels are user-maintained annotations, not automated trust decisions.
- Do not publish reports if they contain network identifiers or device details you consider private.
- Only scan networks and devices you own or are authorized to assess.
