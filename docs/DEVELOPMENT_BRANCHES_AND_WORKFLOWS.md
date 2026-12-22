# Development Branches and GitHub Actions

This document explains where development work lives and what each workflow does. It describes the proposed integration branch; it does not authorize merging anything into `main`.

## Branch roles

| Branch | Purpose | Current handling |
|---|---|---|
| `main` | Stable baseline / release source | Protected working baseline; do not change as part of this reorganization |
| `integration/argos-next` | Consolidated next-version work | Primary development branch and single integration PR |
| `feature/remove-universal-reset-button` | Previous cumulative working branch; includes the work previously stacked through PRs #83–#86 | Superseded by `integration/argos-next`; retain as a safety copy |
| `feature/android-device-identification-wifi-channel` | Android device identification and Wi-Fi channel work | Included in the consolidated integration history; retain |
| `feature/network-scan-public-ip-diagnostics` | Network Scan tile and Public IP changes | Included in the consolidated integration history; retain |
| `feature/scan-history-header-actions` | Scan History layout/actions | Included in the consolidated integration history; retain |
| `feature/skeleton-loading-all-scan-screens` | Skeleton loading work (PR #82) | Integrated into `integration/argos-next`; retain as a safety branch |
| `fix/status-bar-light-mode` | Status-bar contrast fix (PR #81) | Integrated into `integration/argos-next`; retain as a safety branch |

Older feature/fix branches are superseded by `integration/argos-next`. Keep `main` and `integration/argos-next` as the active branches; remove superseded branches only after preserving the consolidated branch and verifying no open PR depends on them.

## Pull request layout

- Use one integration PR from `integration/argos-next` to `main` for the cumulative scanner/connectivity/history changes.
- Do not stack multiple open PRs on top of one another for changes that are already part of the integration branch.
- Skeleton loading and status-bar contrast are now integrated into `integration/argos-next`; superseded PRs #81 and #82 are closed. Their original branches remain as safety copies until branch deletion can be performed.
- Closing a superseded PR is not the same as deleting its branch. Branches are retained for recovery.
- No PR is to be merged into `main` without explicit approval.

## GitHub Actions workflows

| Workflow file / display name | Trigger | Purpose | Produces APK? |
|---|---|---|---|
| `.github/workflows/unit-tests.yml` — Argos Quality Checks | PRs targeting `main`, pushes to `main`, or manual | Unit tests, Kotlin debug compilation, Android lint | No |
| `.github/workflows/debug-apk.yml` — Argos Debug APK | Manual dispatch only, at final validation | `assembleDebug` and upload `Argos-Debug-APK` artifact | Yes, debug APK |
| `.github/workflows/build.yml` — Android Build | Manual, or qualifying release commit on `main` | Validate release signing secrets, build and verify signed release APK | Yes, signed release APK |
| `.github/workflows/verify-signing.yml` — Argos Signing Key Verification | Manual only | Verify release keystore, alias and passwords | No |

### Which workflow should be used?

- For pull-request code review: **Argos Quality Checks** runs unit tests, Kotlin compilation and Android lint.
- Build the final development APK only when ready: manually dispatch **Argos Debug APK** from the Actions tab with `integration/argos-next` selected; download the `Argos-Debug-APK` artifact from the successful run.
- The workflows are intentionally separated: quality checks do not build or upload an APK, and the APK workflow does not repeat the test/lint job.
- For an actual signed release: **Android Build**, only after the release signing secrets and key have been verified.
- To check release credentials without building the app: **Argos Signing Key Verification**.

A successful Kotlin compile is not the same as a completed APK build. The debug artifact is available only after the Debug APK workflow succeeds and uploads it.

## Safety rules

1. `main` remains untouched during development consolidation.
2. Do not merge PRs automatically.
3. Keep old branches until their contents and PR history are confirmed redundant.
4. Do not use the signed Release workflow for ordinary debugging.
5. Confirm the latest workflow run and artifact before announcing an APK is ready.
