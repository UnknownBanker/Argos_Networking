# Security Notes

## Signing-key incident response

A signing keystore and its credentials were committed to the repository while it was public. Treat that signing identity as compromised. Making the repository private and deleting the files from the current branch does not remove copies from Git history, forks, caches, or clones.

- Do not use the previously committed keystore or its credentials for future releases.
- Create a new signing key and keep its keystore backed up offline in a secure location.
- Store the new signing material only in GitHub Actions repository secrets:
  - `ANDROID_KEYSTORE_BASE64`
  - `ANDROID_KEYSTORE_PASSWORD`
  - `ANDROID_KEY_ALIAS`
  - `ANDROID_KEY_PASSWORD`
- The release workflow builds only the signed Release variant and never publishes a Debug APK as a release artifact.
- Never print signing secrets or encode them into source files.

## App update compatibility

Argos releases use the application ID `com.argos.networking` and the replacement release signing key. Future Argos updates must retain this application ID and be signed with the configured release key. Android treats applications with different application IDs as separate installations, and app-private data is not transferred automatically between them.

## Repository hygiene

Signing keystores, local Gradle configuration, and build outputs are ignored by Git. Dependabot checks Gradle and GitHub Actions dependencies weekly.

## Android platform controls

- App-wide cleartext HTTP is disabled in the Android manifest. Internet-facing speed-test and network-quality requests use HTTPS; protocol-specific local-network discovery traffic may still be unencrypted.
- Android Auto Backup is disabled with `android:allowBackup="false"`. App-private scan records, device profiles, watchlists, monitoring events and preferences are not automatically copied to or restored from Android backup.
- The AndroidX FileProvider is not exported and grants temporary read access only. Its configured shared path is limited to the app cache subdirectory `shared_reports/`; exported reports are created only after a user action.
- The launcher activity is the only exported application component. Bluetooth hardware is optional; runtime Bluetooth permissions are requested by the Bluetooth feature.
- Optional phone-state permission is requested from the Mobile Network feature rather than at app startup.

These controls reduce exposure but do not make local-network protocols or user-shared reports inherently confidential. Review report contents before sharing and use the app only on networks you are authorized to assess.
