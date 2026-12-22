# Argos Networking Utility Architecture Notes

## Application structure

- `MainActivity.kt` owns the Compose navigation drawer, category hubs, app theme, Home overview and tool routing.
- `ScannerUi.kt` coordinates scanner-screen state and navigation; `WifiTab.kt` renders LAN details, scan controls and inventory; `ScannerUiComponents.kt` contains the secondary scanner tabs and section icon; `NetworkScanManager.kt` owns shared scan state and the app-lifetime scan lifecycle; `DeviceCard.kt` renders device inventory cards and profile editing.
- `NetScanner.kt` discovers devices on Wi-Fi and Ethernet IPv4 LANs using bounded concurrent probes, supported local discovery protocols and the bundled offline IEEE MA-L/MA-M/MA-S vendor-prefix database. Mobile-data networks are excluded by the shared `ScannerLogic.supportsLanDiscovery` policy and a second guard in the scanner engine.
- `NetworkMap.kt` renders the discovered-device map and exports user-requested PDF reports through Android FileProvider.
- `DeviceTools.kt` and `DeviceMonitoring.kt` implement device profiles, security review and watchlist monitoring.
- `AdvancedTools.kt`, `NetLogic.kt` and `NewTools.kt` contain calculators, diagnostics and network utilities, including the live connected Wi-Fi signal screen.
- `ConnectivityObserver.kt` / `ConnectivityViewModel.kt` provide app connectivity state.

## Scan lifecycle

`NetworkScanManager` owns a `SupervisorJob` and main-dispatcher coroutine scope that outlives individual Compose screens. It shares scan progress/status through Compose state and publishes results to the app's device state. Home and Network Security Scanner ensure a deep scan exists for the active Wi-Fi or Ethernet LAN. The manager tracks the network identity and restarts work when that identity changes; cellular networks are never scanned. The app-level scroll container uses pull-to-refresh to recreate screen state and refresh visible data where supported.

This design preserves scanning across in-app navigation only. It is not a foreground service, does not promise execution after process termination, and does not bypass Android background-execution limits.

## Network tools

- Wake on LAN sends a standard UDP magic packet; it cannot confirm target wake-up.
- Network Quality Monitor measures HTTPS response timing to Cloudflare while visible.
- Wi-Fi Signal Strength reads the currently connected Wi-Fi RSSI, link speed and frequency while visible; it does not scan nearby access points.
- Wi-Fi Channel Analyzer reads Android Wi-Fi scan results and is subject to permission and scan-throttling policy.
- DNS Benchmark compares the Android system resolver with two public DoH endpoints.
- SSL/TLS Checker uses `HttpsURLConnection`, retaining platform certificate trust and hostname verification.
- Speed Test streams download throughput samples into the live speedometer while the transfer is in progress.

## IP and subnet calculation logic

`NetLogic.kt` contains pure IPv4 parsing, CIDR, FLSM, VLSM and route summarization functions. Route summarization merges overlapping/adjacent ranges for unique-address accounting while separately reporting raw listed address totals and overlaps. Regression tests live in `app/src/test/java/com/argos/networking/NetLogicTest.kt`.

## Data and sharing

Scan history, custom device profiles, watchlists, monitoring events and preferences are app-local. PDF/CSV exports use app cache and Android FileProvider or share intents. Users explicitly initiate sharing.

## Package identity and compatibility

- App display name: Argos Networking Utility
- Android application ID: `com.argos.networking`
- Android source namespace: `com.argos.networking`
- Minimum SDK: 24
- Target SDK: 37

Argos uses the application ID `com.argos.networking`. Android treats applications with different application IDs as separate installations; app-private data is not migrated automatically between them.
