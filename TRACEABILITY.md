# Traceability

## Requirements

| ID | statement | milestone | test or check | status |
| --- | --- | --- | --- | --- |
| R-001 | allowBackup is disabled | M0 | manifest check (`:app:verifyDebugM0ManifestRules`, `AppContextInstrumentedTest`) | passing (build check; device test pending phone run) |
| R-002 | no INTERNET permission before M12 | M0 | manifest guard (`:app:verifyDebugNoInternetPermission`) | passing |
| R-003 | Merged manifest requests no permissions except the androidx.core signature-level DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION self-permission. | M0 | manifest check (`:app:verifyDebugM0ManifestRules`) | passing |
| R-004 | four screens exist and are reachable | M1b | UI tests (`FiTiHealthUiTest`, `FiTiFontScaleUiTest`) | compiled (device run pending attached phone) |
| R-005 | tokens match DESIGN.md and meet contrast minimums | M1b | unit tests (`DesignTokensUnitTest`, `WcagContrastUnitTest`) | passing |
| R-006 | no new permissions added in M1b | M1b | existing manifest guard (`:app:verifyDebugM0ManifestRules`, `:app:verifyDebugNoInternetPermission`) | passing |
| R-007 | no fake or simulated data in the UI | M1b | M1b design review table | passing (static review; device visual check pending phone) |
| R-008 | no color/dimension literals or gradient/blur/shadow APIs outside the theme | M1b | Gradle guard (`:app:verifyDesignSystemGuards`) | passing |

## Research claims

| ID | claim | source URL | version/date | verified on device (yes/no/n.a.) |
| --- | --- | --- | --- | --- |
| RC-001 | `androidx.core:core` injects a signature-level `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` `<permission>` and `<uses-permission>` pair into the merged manifest to guard non-exported dynamic broadcast receivers on API < 33. | https://android.googlesource.com/platform/frameworks/support/+/androidx-main/core/core/src/main/AndroidManifest.xml | `androidx.core:core:1.19.0` / 2026-11-29 | no |
| RC-002 | `HapticFeedbackConstants.SEGMENT_TICK` was introduced in Android API level 34 (Android 14). | https://developer.android.com/reference/android/view/HapticFeedbackConstants | API 34 / 2026-11-29 | no |
| RC-003 | `Settings.Global.ANIMATOR_DURATION_SCALE` stores Android's global animator duration scale float (`0.0f` disables animations) and `MotionDurationScale` multiplies Compose animation durations. | https://developer.android.com/reference/android/provider/Settings.Global#ANIMATOR_DURATION_SCALE ; https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale | API 31+ / 2026-11-29 | no |
| RC-004 | In `androidx.compose.ui:ui-android:1.13.0` (`PlatformHapticFeedback.android.kt` lines 39 & 46) delegating to `androidx.core:core:1.19.0` (`ViewCompat.java` lines 1515–1524; `HapticFeedbackConstantsCompat.java` lines 235–241 & 326–335), `HapticFeedbackType.SegmentTick` maps to `HapticFeedbackConstantsCompat.SEGMENT_TICK` and automatically falls back to `CONTEXT_CLICK` on API < 34 (API 31–33). | https://dl.google.com/dl/android/maven2/androidx/compose/ui/ui-android/1.13.0/ui-android-1.13.0-sources.jar ; https://dl.google.com/dl/android/maven2/androidx/core/core/1.19.0/core-1.19.0-sources.jar | `ui-android:1.13.0`, `core:1.19.0` / 2026-11-29 | no |

## Pitch statements

| statement | requirement IDs it depends on | passing (yes/no) |
| --- | --- | --- |
| No raw data can leave the device | R-002 | no |
