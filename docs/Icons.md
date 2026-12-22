# Argos Networking — Icon Guide

**Open the visual gallery:** [Icon Gallery](icons/gallery.html) — preview all 62 icon placements across 7 sections.

This document records the icon system, screen-by-screen icon assignments, shared interface actions, sizing rules and implementation status agreed during Argos Networking discussions.

## 1. Icon system

- Primary icon family: **Google Material Symbols Rounded**.
- Official catalogue: https://fonts.google.com/icons
- Use the exact icon name in `snake_case`.
- Keep the Rounded style consistent throughout the application.
- Use Material Symbols for standard interface actions instead of emoji, text glyphs or one-off drawings.
- Use Flaticon only when no suitable Material Symbol exists: https://www.flaticon.com/
- Check the Flaticon licence and attribution requirements before including an asset.
- Do not change the launcher icon or application branding as part of routine in-app icon updates.

## 2. Icon sizing and presentation

| Placement | Recommended size |
|---|---:|
| Home and tool cards | 34dp |
| Navigation drawer items | 20dp |
| Section headings | 22–24dp |
| Compact actions | 18–20dp |

- Use Material 3 theme colours and support both light and dark themes.
- Keep icon alignment, optical weight and padding consistent within equivalent components.
- Avoid assigning a unique hard-coded colour to each icon.
- Ensure touch targets remain accessible; icon artwork size is not a substitute for the component touch-target size.

## 3. Visual icon samples

The visual gallery displays all 62 placements across 7 sections using the named Google Material Symbols. Repeated glyphs are shown at each separate placement. The gallery distinguishes the Overview `globe_book` Outlined symbol from the Rounded symbols used elsewhere.

| Material Symbol | Sample | Material Symbol | Sample |
|---|---|---|---|
| `account_tree` | ![account_tree](icons/account_tree.svg) | `alt_route` | ![alt_route](icons/alt_route.svg) |
| `bluetooth` | ![bluetooth](icons/bluetooth.svg) | `bolt` | ![bolt](icons/bolt.svg) |
| `build` | ![build](icons/build.svg) | `calculate` | ![calculate](icons/calculate.svg) |
| `category` | ![category](icons/category.svg) | `dark_mode` | ![dark_mode](icons/dark_mode.svg) |
| `devices` | ![devices](icons/devices.svg) | `dns` | ![dns](icons/dns.svg) |
| `explore` | ![explore](icons/explore.svg) | `health_and_safety` | ![health_and_safety](icons/health_and_safety.svg) |
| `history` | ![history](icons/history.svg) | `home` | ![home](icons/home.svg) |
| `lan` | ![lan](icons/lan.svg) | `language` | ![language](icons/language.svg) |
| `light_mode` | ![light_mode](icons/light_mode.svg) | `lock` | ![lock](icons/lock.svg) |
| `menu` | ![menu](icons/menu.svg) | `monitor_heart` | ![monitor_heart](icons/monitor_heart.svg) |
| `network_ping` | ![network_ping](icons/network_ping.svg) | `network_wifi` | ![network_wifi](icons/network_wifi.svg) |
| `published_with_changes` | ![published_with_changes](icons/published_with_changes.svg) | `query_stats` | ![query_stats](icons/query_stats.svg) |
| `radar` | ![radar](icons/radar.svg) | `route` | ![route](icons/route.svg) |
| `schema` | ![schema](icons/schema.svg) | `security` | ![security](icons/security.svg) |
| `signal_cellular_alt` | ![signal_cellular_alt](icons/signal_cellular_alt.svg) | `speed` | ![speed](icons/speed.svg) |
| `troubleshoot` | ![troubleshoot](icons/troubleshoot.svg) | `wifi` | ![wifi](icons/wifi.svg) |
| `wifi_channel` | ![wifi_channel](icons/wifi_channel.svg) | `wifi_off` | ![wifi_off](icons/wifi_off.svg) |
| `wifi_tethering` | ![wifi_tethering](icons/wifi_tethering.svg) |  |  |

## 4. Home screen and overview

| UI element | Material Symbol | Purpose |
|---|---|---|
| Argos / Overview | `globe_book` (Outlined) | Main overview entry |
| Network Status — Wi-Fi | `wifi` | Active Wi-Fi transport |
| Network Status — Mobile Data | `signal_cellular_alt` | Active mobile transport |
| Network Status — Ethernet | `lan` | Active wired transport |
| Network Status — disconnected | `wifi_off` | No active network |
| Wi-Fi Connection | `wifi` | Wi-Fi details |
| Device Information | `devices` | Device details |
| Devices statistic | `devices` | Discovered device count |
| Open Ports statistic | `door_open` | Open-port count |
| Public IP | `public` | Public IP details |
| Refresh | `refresh` | Refresh displayed information |

## 5. Navigation and tool categories

| UI element | Material Symbol |
|---|---|
| Network Discovery | `radar` |
| Network Diagnostics | `troubleshoot` |
| Monitoring & Security | `monitor_heart` |
| Network Utilities | `build` |
| IP & Subnet Tools | `lan` |
| Drawer menu | `menu` |
| Home navigation | `home` |
| Settings | `settings` |
| Dark theme | `dark_mode` |
| Light theme | `light_mode` |

## 6. Network discovery

| Screen / element | Material Symbol | Purpose |
|---|---|---|
| Connectivity | `hub` | Connection status and interfaces |
| Network Scan | `radar` | LAN discovery |
| Scan History | `history` | Previous scan records |
| Network Map | `lan` | LAN topology and mapped devices |
| Bluetooth Scanner | `bluetooth_searching` | Nearby Bluetooth discovery |
| Saved / Paired Devices | `devices` | Stored device list |
| Tethering | `wifi_tethering` | Hotspot and tethering |
| Wi-Fi information | `wifi` | Wi-Fi details |
| Mobile Network | `signal_cellular_alt` | Mobile signal and network |
| Bluetooth information | `bluetooth` | Bluetooth status |

**User preference:** Network Map uses the `lan` icon. The application mapping in `materialSymbolForTool()` is set to `lan`; Network Map nodes now render Material Symbols rather than emoji.

## 7. Network diagnostics

| Screen | Material Symbol | Purpose |
|---|---|---|
| Network Speed Test | `speed` | Connection speed |
| Ping / Reachability | `network_ping` | Host reachability |
| Traceroute | `route` | Network path |
| DNS Lookup | `dns` | DNS records and resolution |
| Network Security Scanner | `security` | Security checks |

## 8. Monitoring and security

| Screen | Material Symbol | Purpose |
|---|---|---|
| Network Health Check | `health_and_safety` | Network health |
| Wi-Fi Network Monitoring | `wifi` | Wi-Fi monitoring |
| Device Monitoring | `devices` | Device activity |
| Network Change Monitor | `published_with_changes` | Network changes |
| Network Quality Monitor | `signal_cellular_alt` | Signal and quality |

## 9. Network utilities

| Screen | Material Symbol | Purpose |
|---|---|---|
| Wake on LAN | `bolt` | Wake a network device |
| Wi-Fi Channel Analyzer | `wifi_channel` | Channel analysis |
| Wi-Fi Signal Strength | `network_wifi` | Signal strength |
| DNS Benchmark | `query_stats` | DNS performance |
| SSL / TLS Checker | `lock` | Secure connection checks |

## 10. IP and subnet tools

| Screen | Material Symbol | Purpose |
|---|---|---|
| IPv6 Calculator | `language` | IPv6 information |
| Subnet Calculator | `lan` | Subnet calculations |
| IP Class Detector | `category` | IP address class |
| Base Converter | `calculate` | Number-base conversion |
| FLSM Calculator | `schema` | Fixed-length subnetting |
| VLSM Calculator | `schema` | Variable-length subnetting |
| Route Summarisation | `alt_route` | Route aggregation |

## 11. Common interface actions and states

| Action / state | Material Symbol |
|---|---|
| Search | `search` |
| Share | `share` |
| Delete | `delete` |
| Download / Export | `download` |
| Information | `info` |
| Warning | `warning` |
| Success | `check_circle` |
| Error | `error` |
| Back | `arrow_back` |

The gallery counts these nine placements. Other shared action symbols in the central vector map are reusable implementation assets, not additional gallery placements.

## 12. Existing vector mappings

The central `MaterialSymbols.kt` source map includes the following symbols and shared action glyphs: The gallery is a placement inventory; it does not claim that all 62 placements already have application vector mappings:

`explore`, `troubleshoot`, `monitor_heart`, `lan`, `build`, `radar`, `speed`, `network_ping`, `route`, `dns`, `security`, `health_and_safety`, `wifi_off`, `wifi`, `devices`, `published_with_changes`, `signal_cellular_alt`, `bolt`, `wifi_channel`, `network_wifi`, `query_stats`, `lock`, `language`, `account_tree`, `category`, `calculate`, `schema`, `alt_route`, `bluetooth`, `wifi_tethering`, `history`, `menu`, `home`, `dark_mode`, `light_mode`, `globe_book`, `door_open`, `public`, `refresh`, `settings`, `hub`, `bluetooth_searching`, `search`, `share`, `delete`, `download`, `info`, `warning`, `check_circle`, `error`, `arrow_back`, `more_vert`, `expand_more`, `expand_less`, `content_copy`, `close`, `add`, `filter_list`, `sort`, `picture_as_pdf`, `table_view`.

This is the current source-map inventory; repeated placements in the gallery intentionally reuse the same glyph.

## 13. Proposed names requiring verification

The following additional names are listed in the interface reference and should be added only when their corresponding UI placement is introduced:

`dashboard`, `door_open`, `public`, `refresh`, `settings`, `hub`, `bluetooth_searching`, `search`, `share`, `delete`, `download`, `info`, `warning`, `check_circle`, `error`, `arrow_back`, `more_vert`, `expand_more`, `expand_less`, `content_copy`, `close`, `add`, `filter_list`, `sort`, `picture_as_pdf`, `table_view`.

Before using any name not already mapped in source:
1. Verify the exact symbol in the official Google Fonts catalogue.
2. Confirm that the chosen glyph is available in the Rounded style.
3. Add its vector path to the application's central `MaterialSymbols.kt` map.
4. Confirm that the icon renders correctly in light and dark themes.
5. Check that no fallback or missing-glyph icon is displayed.

Do not assume that a catalogue name automatically exists in the application's vector map.

## 14. Implementation and review checklist

- [x] Use Material Symbols Rounded consistently, with the selected Overview `globe_book` Outlined symbol.
- [x] Keep Network Map assigned to `lan`.
- [x] Use `history` for Scan History.
- [x] Use `devices` for Device Information.
- [ ] Replace Unicode symbols and inconsistent custom icons where a suitable mapped Material Symbol exists.
- [ ] Verify every proposed symbol before adding it to the app.
- [ ] Keep all vector paths centralised in `MaterialSymbols.kt`.
- [ ] Check icon sizing and alignment on Home, drawer, tool cards and section headings.
- [ ] Check light and dark theme contrast.
- [ ] Preserve launcher branding unless a separate change is explicitly requested.
- [ ] Use Flaticon only as a licensed fallback when Material Symbols are unsuitable.

## 15. Official references

- Google Material Symbols: https://fonts.google.com/icons
- Google Fonts: https://fonts.google.com/
- Flaticon: https://www.flaticon.com/
