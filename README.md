# Argos Networking Utility

Argos Networking Utility is an Android application for network discovery, diagnostics, monitoring, and IP/subnet calculations. It is built with Kotlin, Jetpack Compose, and Material 3.

## Current app configuration

- App name: **Argos Networking Utility**
- Application ID / namespace: `com.argos.networking`
- Current version name: `1.0.5`
- Version code: `1`
- Minimum Android version: Android 7.0 (API 24)
- Target SDK: Android 17 (API 37)
- Compile SDK: Android 17 (API 37, extension 2)
- Build stack: Kotlin, Jetpack Compose, Material 3, JDK 25, Gradle 9.6

## Features

### Network discovery and monitoring
- Home network overview and connection details
- Wi-Fi/Ethernet LAN scanner, device inventory and device details
- Network Map, Scan History and Network Security Scanner
- Bluetooth Scanner and Saved Devices
- Device Monitoring, Network Change Monitor and Network Quality Monitor

### Network diagnostics and utilities
- Network Health Check, Speed Test, Ping, Traceroute and DNS Lookup
- Wake on LAN, Wi-Fi Signal Strength and Wi-Fi Channel Analyzer
- DNS Benchmark and SSL/TLS Checker

### IP and subnet tools
- IPv4 Subnet Calculator and IPv4 Class Detector
- Base Converter, FLSM and VLSM Calculators
- Route Summarization and IPv6 Calculator
- IP Addresses List and Subnet Design
- Copy/share support in applicable tools

Feature behavior, permission requirements and known limitations are described in [Feature Guide](docs/FEATURES.md) and [Privacy and Permissions](docs/PRIVACY.md).

## Build a Debug APK

Only the Debug APK workflow is part of the normal development and testing process. Do not run the signed Release workflow.

### Local build

Requirements:
- JDK 25
- Gradle 9.6
- Android SDK Platform 37 and compatible build tools
- Internet access for dependency resolution

From the repository root:

```bash
gradle :app:assembleDebug --no-daemon
```

APK output:

```
app/build/outputs/apk/debug/app-debug.apk
```

Run unit tests separately (this does not create an APK):

```bash
gradle test --no-daemon
```

### GitHub Actions Debug APK

1. Open [Argos Debug APK workflow](https://github.com/UnknownBanker/Argos_Networking/actions/workflows/debug-apk.yml).
2. Select the `integration/argos-next` branch.
3. Choose **Run workflow**.
4. After the run succeeds, download the `Argos-Debug-APK` artifact.

The workflow builds and verifies a Debug APK. It does not create a signed Release APK. See [Build Guide](docs/BUILD.md) and [Testing Checklist](docs/TESTING.md).

## Privacy and responsible use

Some tools use Android network, Wi-Fi, Bluetooth or location-related permissions. Local scan history, device profiles, watchlists and preferences are stored in app-private storage. Network diagnostics may contact public services as described in [Privacy and Permissions](docs/PRIVACY.md).

Only scan networks and devices that you own or are authorized to assess. Review exported reports before sharing because they can contain network identifiers and device details.

## Project structure

```
.
├── app/
│   ├── src/main/java/com/argos/networking/  # Kotlin application source
│   ├── src/main/res/                        # Android resources
│   ├── src/test/java/com/argos/networking/  # JVM regression tests
│   └── build.gradle.kts                     # Android app configuration
├── docs/
│   ├── ARCHITECTURE.md
│   ├── BUILD.md
│   ├── FEATURES.md
│   ├── PRIVACY.md
│   ├── RELEASE_NOTES.md
│   ├── DEVELOPMENT_BRANCHES_AND_WORKFLOWS.md
│   └── TESTING.md
└── README.md
```

## Quality checks

The **Argos Quality Checks** workflow runs JVM unit tests, Kotlin compilation and Android lint. It does not produce an APK. The **Argos Debug APK** workflow is run separately when a development APK is required.

## License

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).
