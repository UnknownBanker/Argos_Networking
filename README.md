# Argos Networking Utility

**Argos Networking Utility** is an Android network discovery, diagnostics, monitoring, and IP/subnet utility app built with Kotlin, Jetpack Compose, and Material 3.

It helps users inspect their current network, discover devices on an authorized local network, review commonly exposed services, monitor connectivity, analyze Wi-Fi and DNS behavior, inspect TLS certificates, and calculate IPv4/IPv6 subnet information.

## Current version

- App name: **Argos Networking Utility**
- App version: **4.0.1** (release build)
- Version code: **49**
- Android application ID: `com.argos.networking`
- Android namespace (source package): `com.argos.networking`
- Minimum Android version: Android 7.0 (API 24)
- Target SDK: Android 17 (API 37)
- Build stack: Kotlin, Jetpack Compose, Material 3, JDK 25, Gradle 9.6

## Features

### Network discovery
- **Home network overview** — current Wi-Fi, Ethernet or mobile-data connection details; Wi-Fi signal (RSSI), link speed and frequency when available. Home and practical tool screens support swipe-down refresh.
- **Network Scanner** — current LAN details, automatic Deep Scan on Wi-Fi/Ethernet while Home is open, Quick/Deep manual scans, progress, device inventory and device details. LAN discovery is not run over mobile data.
- **Persistent in-app scanning** — scan work continues while navigating between app screens; it is not an Android foreground/background service and stops if the app process is terminated.
- **Network Map** — visual device map, search, trust filters, device detail cards, PDF export and share.
- **Scan History** — local scan records, comparisons, text and CSV reports.
- **Bluetooth Scanner and Saved Devices** — separate screens for nearby Bluetooth discovery and already-paired devices; Bluetooth radio information appears under Connectivity.
- **Network Security Scanner** — flags selected commonly exposed services for review. An open port alone does not prove a vulnerability.

### Network diagnostics and monitoring
- Network Health Check
- Wi-Fi Network Monitoring
- Device Monitoring with teal Online and red Offline cards (best-effort while the screen is active)
- Network Change Monitor
- Network Quality Monitor (HTTPS response-time samples while the screen is open)
- Network Speed Test with a live download speedometer gauge
- Ping / Reachability, Traceroute and DNS Lookup with structured result cards

### Network Utilities
- **Wake on LAN** — sends a standard magic packet to a MAC address and broadcast destination.
- **Wi-Fi Signal Strength** — live connected-network RSSI, signal quality, link speed and frequency.
- **Wi-Fi Channel Analyzer** — nearby SSID/BSSID, band, channel and signal data, subject to Android permissions and scan throttling.
- **DNS Benchmark** — compares Android's system resolver with Cloudflare and Google DNS-over-HTTPS endpoints.
- **SSL / TLS Checker** — inspects the certificate presented by an HTTPS endpoint using Android's trusted TLS stack and hostname verification.

### IP and subnet tools
- IPv4 Subnet Calculator with classful network, borrowed-bit and sibling-subnet insights
- IPv4 Class Detector
- Base Converter
- FLSM and VLSM Calculators, including unallocated requests and free CIDR blocks
- Overlap-aware Route Summarization with duplicate-range accounting
- IPv6 Calculator
- Copy and Share results for calculator tools

For full behavior, permissions, and limitations, see [Feature Guide](docs/FEATURES.md), [Privacy and Permissions](docs/PRIVACY.md), [Architecture](docs/ARCHITECTURE.md), and [Offline OUI Database](docs/OUI_DATABASE.md).
For branch organization and GitHub Actions workflow purposes, see [Development Branches and Workflows](docs/DEVELOPMENT_BRANCHES_AND_WORKFLOWS.md).

## Install the APK

The signed release APK is produced by the final Android Build workflow on `main`. After that workflow succeeds:

1. Open [GitHub Actions → Android Build](https://github.com/UnknownBanker/Argos_Networking/actions/workflows/build.yml).
2. Open the successful release run on `main`.
3. Download the `Argos-Signed-Release-APK` artifact and extract the ZIP.
4. Install the APK and complete the device checklist in [Testing Checklist](docs/TESTING.md).

Argos uses the Android application ID `com.argos.networking`. Android treats apps with different application IDs as separate installations, and their private data is not transferred automatically. An existing installation signed with a different release key may need to be uninstalled before installing this release; uninstalling can erase that app's data.

## Build from source

Requirements:
- JDK 25
- Gradle 9.6
- Android SDK Platform 37.2 and compatible build tools
- Internet access for Gradle dependency resolution

Build a local debug APK:

```bash
gradle assembleDebug --no-daemon
```

Output:

```
app/build/outputs/apk/debug/app-debug.apk
```

See [Build Guide](docs/BUILD.md) and [Testing Checklist](docs/TESTING.md).

## Privacy and permissions

Argos Networking Utility uses Android network, Wi-Fi, Bluetooth, phone-state, and location-related permissions for the tools that need them. Some data such as SSID/BSSID may be restricted by Android or the device vendor. Scan history, device profiles, watchlists, preferences, and monitoring history are stored in app-private local storage. The Home screen automatically checks the public IP through `https://api.ipify.org`. Other diagnostics contact public endpoints, including Cloudflare and Google DNS-over-HTTPS services.

Read [Privacy and Permissions](docs/PRIVACY.md) before use. Only scan networks and devices you own or are authorized to assess.

## Project structure

```
.
├── app/
│   ├── src/main/java/com/argos/networking/   # Kotlin application source package
│   ├── src/main/res/                   # Android resources
│   ├── src/test/java/com/argos/networking/   # JVM regression tests
│   └── build.gradle.kts                # Android app configuration
├── docs/
│   ├── ARCHITECTURE.md
│   ├── BUILD.md
│   ├── FEATURES.md
│   ├── PRIVACY.md
│   ├── RELEASE_NOTES.md
│   ├── DEVELOPMENT_BRANCHES_AND_WORKFLOWS.md
│   └── TESTING.md
├── .github/workflows/
│   ├── build.yml                       # Gated signed release build
│   ├── verify-signing.yml               # Manual signing-secret verification; no APK
│   ├── debug-apk.yml                   # Debug APK build for integration branch
│   └── unit-tests.yml                  # Tests, Kotlin compile and Android lint; no APK
├── LICENSE
└── README.md
```

## CI workflows

- **Android Build** — gated signed release APK build; it does not run for ordinary commits.
- **Argos Signing Key Verification** — manually dispatched validation of the release keystore and credentials; it does not build an APK.
- **Argos Quality Checks** — pull-request tests, Kotlin compilation and Android lint; no APK is produced.
- **Argos Debug APK** — manually dispatched final development APK build from `integration/argos-next`; run it after code changes and quality checks are complete.

[View Android Build workflow](.github/workflows/build.yml) · [View Debug APK workflow](.github/workflows/debug-apk.yml) · [View Quality Checks workflow](.github/workflows/unit-tests.yml).

## License

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).
