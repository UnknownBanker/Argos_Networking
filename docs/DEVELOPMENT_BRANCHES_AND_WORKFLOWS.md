# Development Branches and GitHub Actions

This document describes the development branch and CI workflow responsibilities. It does not authorize merging changes into `main`.

## Branch roles

| Branch | Purpose | Current handling |
|---|---|---|
| `main` | Stable baseline | Do not modify during current development |
| `integration/argos-next` | Active Argos development branch | Primary branch for approved work, quality checks and Debug APK builds |

Do not switch development changes to `main`. Do not merge or rebase into `main` without explicit approval.

## GitHub Actions workflows

| Workflow | Trigger | Purpose | APK output |
|---|---|---|---|
| `.github/workflows/unit-tests.yml` — Argos Quality Checks | Pull request, configured push, or manual dispatch | JVM tests, Kotlin compilation and Android lint | None |
| `.github/workflows/debug-apk.yml` — Argos Debug APK | Manual dispatch | Build, verify and upload the Debug APK | Debug APK |
| `.github/workflows/build.yml` — Android Build (legacy) | Manual dispatch or configured main-branch push | Legacy signed Release build | Signed Release APK; do not run |
| `.github/workflows/verify-signing.yml` — Argos Signing Key Verification (legacy) | Manual dispatch | Validate release-signing credentials | None; do not run for normal development |

## Approved development flow

1. Make approved changes only on `integration/argos-next`.
2. Run **Argos Quality Checks** to validate unit tests, Kotlin compilation and Android lint.
3. When explicitly requested, manually dispatch **Argos Debug APK** with `integration/argos-next` selected.
4. Confirm the workflow succeeds and uploads `Argos-Debug-APK` before reporting that the APK is ready.
5. Never create a Signed Release APK as part of this development flow.

Quality checks and APK generation are separate workflows. A successful compile does not mean an APK artifact exists.

## Versioning

- Current version name: `1.0.5`.
- Keep Android `versionCode` at `1`.
- For each subsequently approved Debug APK build, increment `versionName` by one patch step.

## Safety rules

1. Keep `main` untouched unless explicitly authorized.
2. Do not merge pull requests automatically.
3. Do not dispatch the legacy signed Release workflow.
4. Do not use release signing secrets for development builds.
5. Verify the latest workflow run and artifact before announcing a Debug APK is ready.
