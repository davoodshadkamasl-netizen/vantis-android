# VANTIS network connection audit

Audit baseline: branch `dev` at the time this document was prepared. This is a static source review of the Android application layer, not a packet capture and not a complete audit of native dependencies.

## Findings

| Flow | Source evidence | Trigger / data source | Treatment |
|---|---|---|---|
| Startup release check | `MainActivity.kt` previously read `Settings.checkUpdateEnabled` and called `Vendor.checkUpdateAsync()`. | App startup; release metadata lookup. | Removed in this PR. |
| First-run release-check prompt | `MainActivity.kt` previously displayed a prompt and enabled `checkUpdateEnabled`. | First launch. | Removed in this PR. |
| Settings manual release check | `AppSettingsScreen.kt` previously invoked `Vendor.checkUpdateAsync()`. | Explicit user tap. | Removed in this PR. |
| GitHub release metadata | `app/src/github/java/io/nekohasekai/sfa/vendor/GitHubUpdateChecker.kt:17,28-42,74-80`. | Release checker; fixed GitHub API URL. | No longer reachable through `Vendor.checkUpdateAsync`; separate `UpdateWorker` path remains when its distinct auto-update setting is enabled. |
| F-Droid release metadata | `app/src/main/java/io/nekohasekai/sfa/update/FDroidUpdateChecker.kt:7-23`; mirror setting in `database/Settings.kt:67`. | Update checker through libbox; configurable mirror. | No longer reachable through `Vendor.checkUpdateAsync`; separate auto-update worker can still invoke it when enabled. |
| Remote profile refresh | `bg/UpdateProfileWork.kt:36-50,58-86`; `utils/HTTPClient.kt:29-32`. | Only remote profiles with their own auto-update flag; destination is the profile's configured `remoteURL`. | Retained as user-configured profile functionality. |
| Remote-control connection | `utils/RemoteControlManager.kt:44-79,133-143`; `database/RemoteServer.kt`. | Only when a saved remote server is selected; endpoint is user-configured. | Retained as explicit remote-control functionality. |
| External documentation / project links | `compose/screen/settings/SettingsScreen.kt:299,334,369`. | Opened by a user action in the system browser. | No background request initiated by these UI declarations. |
| Internet permission | `app/src/main/AndroidManifest.xml:14`. | Grants app network access; does not identify a destination by itself. | Retained because VPN, profiles, remote control and other network features require it. |
| VPN / Tailscale / libbox traffic | Service and native engine integration. | Depends on the active user profile, enabled tools and service configuration. | Not removed; native engine and AARs are outside this PR's scope. |

## Important boundary

This review identifies application-layer request paths and their triggers. It does not prove that the complete APK has no other network traffic. The libbox/sing-box native engine and Tailscale dependencies require a separate dependency-source review and runtime packet capture to enumerate every destination and verify actual traffic. No claim of zero telemetry or zero third-party traffic is made here.

## Changes in this PR

- Remove `Settings.checkUpdateEnabled` and its persisted key.
- Remove the first-run prompt, startup check, and manual settings action that called `Vendor.checkUpdateAsync()`.
- Remove `Vendor.checkUpdateAsync()` from the vendor interface and Android vendor implementations.
- Do not change VPN engine, AARs, remote profile updates, remote control, or VPN connection logic.
