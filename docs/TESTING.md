# Manual Testing Checklist

Use this checklist on a real Android device after installing the final Argos APK. Record device model, Android version, build version and any failures.

## Install and app lifecycle

- [ ] Argos installs as a separate app with application ID `com.argos.networking`.
- [ ] Confirm Argos app data remains available after an app update signed with the configured Argos release key.
- [ ] Launch Argos and verify its displayed name, version and supplied brain/circuit launcher icon.
- [ ] Home category tiles open the correct category hubs.
- [ ] Home network overview shows the active Wi-Fi, Ethernet or mobile-data connection; Wi-Fi RSSI, link speed and frequency appear when connected to Wi-Fi.
- [ ] Swipe-down refresh works on practical scrollable screens.
- [ ] Quick tool cards show visible pressed-state feedback.
- [ ] Back from category tools returns to the category; Back from Network Map, Scan History and Security Scanner returns to Network Scanner; Back from Network Scanner returns to Home.
- [ ] Drawer expands the group containing the selected tool.
- [ ] Dark and light themes both render legibly and selection persists after restart.

## Network discovery and scanning

- [ ] Home starts a Deep Scan automatically when Wi-Fi or Ethernet LAN is active.
- [ ] On mobile data, automatic LAN scanning is not started and the Network Scan button is disabled with an explanation.
- [ ] The scanner engine rejects mobile-data networks even if called outside the normal UI flow.
- [ ] Scan continues while navigating between Argos screens and progress/results remain visible when returning.
- [ ] Changing networks restarts the scan for the new network and clears stale results.
- [ ] Quick Scan and manual Deep Scan complete and report the selected mode.
- [ ] SSDP/UPnP devices retain any discovered SERVER/LOCATION information when an individual device description request times out; one slow device must not erase other scan results.
- [ ] Cancel Scan stops the operation and displays cancellation status.
- [ ] Device cards open; custom name and trust changes save and persist.
- [ ] Offline IEEE vendor lookup resolves MA-L (24-bit), MA-M (28-bit) and MA-S (36-bit) assignments using the most-specific prefix first.
- [ ] Locally administered/randomized MAC addresses display as private rather than being attributed to a registered vendor.
- [ ] Manufacturer lookup works without internet access and displays Unknown when no assignment is found.
- [ ] Copy IP, copy MAC (when available) and share device details work.
- [ ] Device Inventory counts, trust filter and port-count sorting are consistent.
- [ ] Network Map search and trust filtering work together.
- [ ] Network Map PDF export opens the Android share sheet and the PDF includes current network/device details.
- [ ] Network Map Go to Network Scanner button works.
- [ ] Security Scanner starts a scan when needed; Scan Network Again runs directly; Go to Network Scanner navigates separately.
- [ ] Scan History compares records on the same network and safely handles scans from different networks.

## Diagnostics and Network Utilities

- [ ] Wi-Fi, Mobile Network, Bluetooth and Tethering section tiles open the right details and display recognizable icons.
- [ ] Bluetooth Scanner and Saved Devices open as separate screens; Saved Devices lists already-paired devices, and Bluetooth radio details remain under Connectivity.
- [ ] Tethering / Hotspot shows detected interface details and clearly explains that tethering interfaces are not scanned for clients.
- [ ] Network information tiles show accurate CIDR/subnet/network/broadcast details and mark DHCP as unknown when Android does not expose it.
- [ ] Network Health Check and Wi-Fi Monitoring handle unavailable values without crashing.
- [ ] Device Monitoring teal Online/red Offline indicators and red Offline cards render correctly; missed probes are not interpreted as definitive offline proof.
- [ ] Network Change Monitor baseline and history can be refreshed and cleared.
- [ ] Network Quality Monitor collects samples, stops when disabled or leaving the screen, and handles no internet.
- [ ] Speed Test handles success, no internet and interrupted requests; live speedometer needle responds during download and matches the final result.
- [ ] Ping, Traceroute and DNS Lookup display separate result cards and handle invalid input/timeouts.
- [ ] Traceroute hop numbers display as 1, 2, 3... rather than a literal `$ttl` placeholder.
- [ ] Wake on LAN rejects malformed MAC addresses and reports packet-send errors.
- [ ] Wi-Fi Signal Strength refreshes connected-network RSSI, link speed and frequency while visible and handles unavailable values.
- [ ] Wi-Fi Channel Analyzer requests required permissions and handles empty/cached scan results.
- [ ] DNS Benchmark handles valid/invalid hostnames and partial resolver failures.
- [ ] SSL/TLS Checker reports trusted certificates and gracefully handles expired, mismatched or untrusted certificates.

## IP and subnet tools

- [ ] IPv4 subnet calculator validates malformed addresses and prefix lengths.
- [ ] Classful network, borrowed bits and sibling-subnet position are consistent for representative /8, /16, /24, /26 and /32 cases.
- [ ] Classful parent subnet counts are correct at class A, B and C default boundaries.
- [ ] Special prefixes /0, /31 and /32 display correct explanatory notes and host counts.
- [ ] VLSM allocates fitting requests, lists requests that do not fit, reports spare host capacity and free CIDR blocks.
- [ ] IPv6 calculator handles valid and invalid addresses/prefixes.
- [ ] Base and FLSM handle valid input and invalid/edge cases; FLSM distinguishes requested from generated subnet counts.
- [ ] Route summarization counts overlapping/duplicate ranges once and reports extra addresses covered by the summary route.
- [ ] Copy and Share work for IPv4, VLSM, FLSM, route-summary and IPv6 results.

## Permissions, privacy and stability

- [ ] Denying optional permissions does not crash the app; affected data is unavailable with an explanation.
- [ ] Wi-Fi Channel Analyzer permission flow works on Android 12 and Android 13+.
- [ ] Scan history, device profiles and preferences remain app-local.
- [ ] PDF/text/CSV sharing is user-initiated and reports are reviewed before sending.
- [ ] Leave each major screen open briefly and check for unexpected repeated network activity or UI freezes.
- [ ] Background the app and resume during a scan; verify the scan continues while the app process remains alive.

## Automated regression tests

- [ ] Unit-test workflow passes on the final main branch.
- [ ] `gradle test --no-daemon` completes successfully without generating an APK.
- [ ] Regression coverage includes IPv4 parsing, /24 and /31 subnet calculations, classful parent subnet counts, FLSM, VLSM, duplicate/overlapping route ranges and summary-route extra space.
- [ ] Speed Test logic covers odd/even latency medians, invalid measurements, Mbps conversion and gauge bounds.
- [ ] Bluetooth logic covers Classic, BLE and Dual transport types, major device classes and name-based category fallback.
- [ ] Device Monitoring logic covers first scans, unchanged snapshots, newly detected devices and missing devices.
- [ ] Scanner classification covers MAC validation, randomized/local-admin MACs, 24/28/36-bit vendor-prefix precedence, vendor fallback and device type precedence.
- [ ] LAN discovery policy allows Wi-Fi/Ethernet and rejects mobile data.

## CI release checks

- [ ] Argos Signing Key Verification workflow completes successfully.
- [ ] Final Android Build workflow run on `main` completes successfully.
- [ ] Signed APK artifact `Argos-Signed-Release-APK` is present and downloadable.
- [ ] Verify final APK version is 4.0.1 / versionCode 49.
- [ ] Install the final artifact and repeat install/lifecycle checks.

A checklist item is not considered passed until it has been tested on a device or verified from the final build output. A source review alone is not a substitute for device testing.
