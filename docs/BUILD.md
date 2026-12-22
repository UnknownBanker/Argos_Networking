# Build Guide

## Requirements

- JDK 25
- Gradle 9.6
- Android SDK Platform 37 (extension 2)
- Android build tools compatible with SDK 37
- Network access for dependency downloads

The Android application uses Kotlin, Android Gradle Plugin, Jetpack Compose and Material 3. CI installs Gradle directly; the repository does not use a Gradle wrapper.

## Local Debug APK

From the repository root:

```bash
gradle :app:assembleDebug --no-daemon
```

Output:

```
app/build/outputs/apk/debug/app-debug.apk
```

The standard Android debug signing configuration is used locally. Do not create or distribute a signed Release APK as part of routine development.

## Unit tests

Run JVM tests without building an APK:

```bash
gradle test --no-daemon
```

## GitHub Actions

### Argos Quality Checks

Workflow: `.github/workflows/unit-tests.yml`

Runs JVM unit tests, Android debug Kotlin compilation and Android lint. It does not run `assembleDebug` and does not produce an APK.

### Argos Debug APK

Workflow: `.github/workflows/debug-apk.yml`

Manually dispatch this workflow with `integration/argos-next` selected. It:

1. Checks out the selected branch.
2. Sets up Temurin JDK 25 and Gradle 9.6.
3. Builds ` :app:assembleDebug `.
4. Verifies the APK signature.
5. Uploads the `Argos-Debug-APK` artifact (14-day retention).

The Debug APK workflow does not run the unit-test/lint job; run **Argos Quality Checks** separately before requesting the APK.

### Legacy signed Release workflow

The repository still contains `.github/workflows/build.yml`, which can build a signed Release APK when manually dispatched or when its configured main-branch condition is met. This is a legacy workflow and is **not part of the approved development process**. Do not dispatch it, do not use its signing secrets, and do not create a Signed Release APK. Routine builds must use **Argos Debug APK** only.

## Versioning and package identity

- App display name: **Argos Networking Utility**
- Application ID: `com.argos.networking`
- Source namespace: `com.argos.networking`
- Minimum SDK: 24
- Target SDK: 37
- Current version name: `1.0.5`
- Version code: `1`

For each subsequently approved Debug APK build, increment the version name by one patch step and keep versionCode at `1`.

## Build verification

A Debug APK is ready only after the Debug APK workflow completes successfully and the `Argos-Debug-APK` artifact is available. A successful Kotlin compile or quality-check run alone does not produce an APK. Device behavior must be checked using the [Manual Testing Checklist](TESTING.md).
