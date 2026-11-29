# Traceability

## Requirements

| ID | statement | milestone | test or check | status |
| --- | --- | --- | --- | --- |
| R-001 | allowBackup is disabled | M0 | manifest check (`:app:verifyDebugM0ManifestRules`, `AppContextInstrumentedTest`) | passing (build check and device test verified on physical device) |
| R-002 | no INTERNET permission before M12 | M0 | manifest guard (`:app:verifyDebugNoInternetPermission`) | passing |
| R-003 | Merged manifest requests no permissions except the androidx.core signature-level DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION self-permission. | M0 | manifest check (`:app:verifyDebugM0ManifestRules`) | passing |

## Research claims

| ID | claim | source URL | version/date | verified on device (yes/no/n.a.) |
| --- | --- | --- | --- | --- |
| RC-001 | `androidx.core:core` injects a signature-level `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` `<permission>` and `<uses-permission>` pair into the merged manifest to guard non-exported dynamic broadcast receivers on API < 33. | https://android.googlesource.com/platform/frameworks/support/+/androidx-main/core/core/src/main/AndroidManifest.xml | `androidx.core:core:1.19.0` / 2026-11-29 | yes |

## Pitch statements

| statement | requirement IDs it depends on | passing (yes/no) |
| --- | --- | --- |
| No raw data can leave the device | R-002 | no |
