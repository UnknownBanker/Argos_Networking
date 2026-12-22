# Manual Testing Checklist

Use this checklist on a real Android device after installing the Debug APK. Record the device model, Android version, app version and any failures. A source review or successful CI run is not a substitute for device testing.

## Install and app lifecycle

- [ ] Install the Debug APK with application ID `com.argos.networking`.
- [ ] Confirm an in-place Debug APK update preserves app data when signed with the same debug key.
- [ ] Launch the app and verify its displayed name, version and launcher icon.
- [ ] Home category tiles and tool navigation open the expected screens.
- [ ] Back navigation returns to the expected parent screen.
- [ ] Dark and light themes render legibly and the selected theme persists after restart.
- [ ] Swipe-down refresh and pressed-state feedback work where supported.

## Network discovery and scanning

- [ ] Home starts a Deep Scan automatically when Wi-Fi or Ethernet LAN is active.
- [ ] On mobile data, LAN scanning is not started.
- [ ] Scan progress and results remain available while navigating between app screens.
- [ ] Changing networks restarts scanning for the new supported LAN.
- [ ] Quick Scan, manual Deep Scan and cancellation behave correctly.
- [ ] Device cards, custom names, trust labels and copy/share actions work.
- [ ] Manufacturer lookup handles MA-L, MA-M and MA-S prefixes and randomized MAC addresses.
- [ ] Network Map search/filtering and PDF export work.
- [ ] Scan History compares scans from the same network safely.
- [ ] Network Security Scanner presents detected services as informational findings, not proof of vulnerabilities.

## Diagnostics and Network Utilities

- [ ] Network Health Check and Wi-Fi Monitoring handle unavailable values without crashing.
- [ ] Bluetooth Scanner and Saved Devices handle permissions and unavailable Bluetooth hardware.
- [ ] Device Monitoring, Network Change Monitor and Network Quality Monitor behave as described in the Feature Guide.
- [ ] Speed Test handles success, no internet and interrupted requests.
- [ ] Ping, Traceroute and DNS Lookup handle invalid input and timeouts.
- [ ] Wake on LAN rejects malformed MAC addresses and reports send errors.
- [ ] Wi-Fi Signal Strength and Wi-Fi Channel Analyzer handle unavailable or restricted Android data.
- [ ] DNS Benchmark handles invalid hostnames and partial resolver failures.
- [ ] SSL/TLS Checker handles trusted, expired, mismatched and untrusted certificates.

## IP and subnet tools

- [ ] IPv4 Subnet Calculator validates malformed addresses and prefix lengths.
- [ ] Classful network, borrowed bits and sibling-subnet information are correct for representative prefixes.
- [ ] Special prefixes /0, /31 and /32 show correct notes and host counts.
- [ ] FLSM distinguishes requested and generated subnet counts.
- [ ] VLSM allocates fitting requests, reports unallocated requests and displays free CIDR blocks.
- [ ] VLSM Add Subnet control accepts valid host requests and preserves validation behavior.
- [ ] Route Summarization handles overlapping and duplicate ranges correctly.
- [ ] IPv6 Calculator handles valid and invalid addresses/prefixes.
- [ ] Base Converter handles supported binary, octal, decimal and hexadecimal conversions.
- [ ] IP Addresses List accepts valid IPv4 addresses, rejects invalid/duplicate entries, and supports copy/remove/clear/share.
- [ ] Subnet Design creates allocations using the VLSM calculation logic.
- [ ] Copy and Share actions work on applicable calculator results.

## Permissions, privacy and stability

- [ ] Denying optional permissions does not crash the app; affected features explain unavailable data.
- [ ] Scan history, device profiles and preferences remain app-local.
- [ ] PDF/text/CSV sharing is user-initiated; review reports before sharing.
- [ ] Major screens remain responsive and do not trigger unexpected repeated network activity.
- [ ] Background and resume behavior matches the documented process-lifetime limitations.

## Automated regression tests

- [ ] Run `gradle test --no-daemon` successfully.
- [ ] Argos Quality Checks passes unit tests, Kotlin compilation and Android lint.
- [ ] Regression coverage includes IPv4 parsing, subnet calculations, FLSM, VLSM, route summarization and address classification.
- [ ] Scanner, Bluetooth, device-monitoring and Speed Test logic tests pass.

## Debug APK workflow

- [ ] Run **Argos Debug APK** with `integration/argos-next` selected.
- [ ] Confirm the workflow completes successfully and verifies the APK signature.
- [ ] Download the `Argos-Debug-APK` artifact.
- [ ] Verify the installed app reports the expected version name and versionCode `1`.

Do not run the legacy signed Release workflow for development or debugging.
