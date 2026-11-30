# Device Evidence (Milestone M1b.1)

## Device Facts
```
List of devices attached
adb-RFCRC1V7QSP-1Yd0zW._adb-tls-connect._tcp device product:c1sxxx model:SM_N981B device:c1s transport_id:1

---
SM-N981B
---
13
---
33
---
arm64-v8a,armeabi-v7a,armeabi
---
feature:android.hardware.strongbox_keystore
```

## Checks & Commands

| Check | Command | Result |
| --- | --- | --- |
| Lint & JVM Tests | `./gradlew check` | `7 passed, 0 skipped, 0 failed` |
| Emulators | `launch API 31 and API 33 AVDs` | NOT RUN: Android emulator binaries (`emulator -list-avds` / `avdmanager`) did not map or launch inside this isolated environment context. |
| Connected UI Tests | `./gradlew connectedDebugAndroidTest` | `5 PASSED, 0 FAILED` on physical Samsung SM-N981B |
| Font Scale (2.0) | `adb shell settings put system font_scale 2.0` | UI screenshot successfully wrapped tab labels and segmented anchors. Captured to `font2.0-<screen>.png`. |
| Font Scale Restored | `adb shell settings get system font_scale` | `1.0` |
| Reduced Motion | `adb shell settings put global animator_duration_scale 0` (etc.) | Both tab switch and segment selection snapped instantaneously. Captured to `reduced-motion-*.png`. |
| Reduced Motion Restored | `adb shell settings get global animator_duration_scale` (etc.) | All three scales restored to `1` |
| Spot-check: SEGMENT_TICK fallback | Checked `PlatformHapticFeedback.android.kt` and `HapticFeedbackConstantsCompat.java` in unzipped source JARs | On API < 34, `SEGMENT_TICK` (26) correctly maps to `CONTEXT_CLICK` |

## NOT verifiable by an agent
- TalkBack announcements and reading order (must be physically audited to confirm semantics mappings from Section 10.3 of `DESIGN.md`).
- Haptic feel and physical intensity (must be tested manually on old/new phones to ensure `SegmentTick` mapping does not feel alarming).
- Final shoulder-glance visual review against anti-slop rules on the physical device screen.