# Offline IEEE MAC vendor-prefix database

## Data and matching

Argos bundles a compact offline snapshot of the `oui-data` dataset (version 2.1.81), based on the IEEE Registration Authority's public MA-L, MA-M and MA-S assignment registries.

- Snapshot imported: 2026-12-18.
- Records: 54,799 prefix assignments.
- Prefix widths: 24-bit MA-L (6 hexadecimal characters), 28-bit MA-M (7 characters), and 36-bit MA-S (9 characters).
- The bundled TSV stores only the assignment prefix and the first line of the registrant name. Postal addresses are intentionally omitted.
- Lookup checks 9, then 7, then 6 hexadecimal characters so narrower assignments take precedence.
- Locally administered/randomized MAC addresses are labelled private and are not attributed to a vendor.
- Lookup is performed locally from app assets; no MAC address is sent to a remote service.

An IEEE assignment identifies the registrant of an address block. It does not guarantee that the registrant manufactured the finished device or that the detected device is currently owned by that organization. Android may hide or randomize MAC addresses, so vendor results are best-effort.

## Files

- `app/src/main/assets/oui-1.tsv`
- `app/src/main/assets/oui-2.tsv`

Each line is `HEX_PREFIX<TAB>REGISTRANT_NAME`. The records are split into two assets to keep each repository upload manageable; the app loads both into one in-memory map.

## Updating the snapshot

1. Obtain a fresh `index.json` from the upstream `silverwind/oui-data` project, which is built from IEEE MA-L, MA-M and MA-S public listings.
2. Preserve all 6-, 7- and 9-character hexadecimal prefixes. For each record, retain only the first line of the registrant value.
3. Sort by prefix and split into UTF-8 TSV shards sized for the repository's file-upload limit.
4. Update both assets together, update the version/date/count here, and run `gradle test`, `:app:compileDebugKotlin` and `:app:lintDebug`.
5. Preserve the BSD-2-Clause notice in `THIRD_PARTY_NOTICES.md`.

## Upstream references

- IEEE Registration Authority public listings: https://standards.ieee.org/products-programs/regauth/
- Dataset package: https://github.com/silverwind/oui-data
- Imported package version: 2.1.81
- Upstream commit: `86a1f41a9972c7aaf9bd43d16afb06c79173147b`
- The BSD-2-Clause license is also bundled inside the APK at `app/src/main/assets/oui-data-license.txt`.
