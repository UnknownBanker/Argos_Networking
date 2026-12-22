# Argos Networking Utility — Release Notes

## 4.0.1 — Final signed release

- Sets the release version to **4.0.1** (versionCode **49**).
- Completes the Argos-only documentation and package identity cleanup.
- Adds regression-tested Bluetooth and device-monitoring logic.
- Separates app screen routing and Bluetooth presentation into focused source files.
- Extracts scanner, IPv6 and Speed Test calculations into independently tested logic modules.
- Expands IPv4, IPv6, scanner, Bluetooth, device-monitoring and Speed Test unit-test coverage.
- Applies the Argos brain/circuit launcher icon and consistent scanner/tool tile sizing.
- Keeps release signing credentials in GitHub repository secrets and verifies the signed APK with `apksigner`.

## 4.0.0 — Final feature-complete release candidate

- Restores connected Wi-Fi RSSI, link speed and frequency details on Home.
- Adds a live Wi-Fi Signal Strength tool with signal quality, RSSI, link speed and frequency.
- Adds swipe-down refresh to practical scrollable app screens and visible pressed-state feedback to quick tool cards.
- Increases small/body typography slightly and reduces the Home navigation icon size.
- Moves Network Map PDF sharing to a red, icon-only control in the header.
- Highlights Offline monitored devices with a red-tinted card.
- Streams live download throughput into the Speed Test speedometer.
- Corrects IPv4 classful parent-subnet counts and improves FLSM/VLSM allocation details.
- Makes route summarization overlap-aware and reports unique address coverage and duplicate ranges.
- Adds IPv4 benchmarking-range classification and regression tests.
- Adds a unit-test workflow that does not build an APK.
- Renames the Android application to Argos Networking Utility and moves the application ID/source namespace to `com.argos.networking`.
- Replaces the compromised historical signing identity with a newly generated release key stored only in repository secrets.

## 3.0 — Wi-Fi insights and interaction improvements

- Restores Wi-Fi details to Home.
- Adds pull-to-refresh, visible quick-tool pressed feedback and small typography refinements.
- Adds Wi-Fi Signal Strength and live Speed Test speedometer behavior.
- Updates Network Map PDF share control and Offline device visual status.

## 2.22 — Earlier feature documentation baseline

- Consolidates feature, architecture, build, privacy and device-testing documentation for the complete feature set.
- Records the earlier candidate metadata: version 2.22 (versionCode 46).

## 2.21 — Scanner Icons and Back Navigation

- Replaces text glyphs with recognizable Wi-Fi, cellular, Bluetooth and tethering drawings.
- Adds predictable back-stack behavior for category hubs and tools.
- Back from Network Map, Scan History and Security Scanner returns to Network Scanner; Back from Network Scanner returns Home.

## 2.20 — New Network Utilities Suite

- Adds Wake on LAN magic-packet sender.
- Adds Network Quality Monitor with HTTPS latency and availability samples.
- Adds Wi-Fi Channel Analyzer with Android permission handling.
- Adds DNS Benchmark for system resolver, Cloudflare DoH and Google DoH.
- Adds SSL/TLS certificate checker using Android's trusted HTTPS stack and hostname verification.
- Adds Network Utilities category and navigation.

## 2.19 — IP Calculator Results and Sharing

- Adds structured result tiles and Copy/Share actions for IPv4 and subnet tools.
- Adds Copy/Share output to IPv6 Calculator.
- Adds classful network, borrowed subnet bits and sibling subnet position/count.
- Improves VLSM reporting with unallocated requests and remaining free CIDR blocks.

## 2.18 — Network Diagnostics UI Improvements

- Adds speedometer gauge for measured download speed.
- Adds teal Online and red Offline indicators in Device Monitoring.
- Organizes Ping, Traceroute and DNS results into separate cards.

## 2.17 — Network Map PDF and IPv4 Network Details

- Adds multi-page Network Map PDF export and Android share-sheet integration.
- Renames the map label to This Device and adds Go to Network Scanner.
- Expands network information with class, scope, subnet, network size, host range, broadcast and available DHCP details.

## 2.16 — Persistent Deep Network Scanning

- Starts Deep Scan automatically when Home is open on an active LAN.
- Keeps scanning while navigating between screens within the app process.
- Restarts scans when the active network changes.
- Adds direct rescan and separate scanner navigation to Network Security Scanner.

## 2.15 — Home Categories and Discovery Navigation

- Adds Home category tiles and category hub screens.
- Reorganizes the drawer into Discovery, Diagnostics, Monitoring & Security, and IP & Subnet groups.
- Moves Network Map and Scan History into Network Scanner shortcuts.

## 2.14 and earlier

- Release-readiness documentation, inventory, scanner reliability, network map search, security exposure insights and IPv4/subnet improvements are documented in the earlier release history.

## Release scope and limitations

- The final release workflow produces a signed APK artifact; it is not a Play Store release.
- Network discovery and diagnostics are best-effort and depend on Android, device and network behavior.
- In-app scanning is process-lifetime work, not an Android foreground service.
- Device-level manual testing and a successful final main-branch workflow run are required before calling the release verified.
