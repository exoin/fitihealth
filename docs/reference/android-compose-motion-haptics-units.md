# Android Developers Reference Notes: Compose Motion, Haptics, Units, Fonts

- **Accessed:** 2026-11-29 (updated in M1b Step 0)
- **Sources:**
  - Compose Animation Overview: https://developer.android.com/develop/ui/compose/animation/introduction
  - Customize Compose Animations (`spring`, `tween`, `snap`): https://developer.android.com/develop/ui/compose/animation/customize
  - `MotionDurationScale` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale
  - `Settings.Global.ANIMATOR_DURATION_SCALE` API: https://developer.android.com/reference/android/provider/Settings.Global#ANIMATOR_DURATION_SCALE
  - `HapticFeedbackType` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/hapticfeedback/HapticFeedbackType
  - `LocalHapticFeedback` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/platform/LocalHapticFeedback
  - `HapticFeedbackConstants` API (`SEGMENT_TICK`, API 34): https://developer.android.com/reference/android/view/HapticFeedbackConstants
  - `Dp` & `Dp.Hairline` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/unit/Dp
  - Fonts in Compose (`FontFamily`): https://developer.android.com/develop/ui/compose/text/fonts

## Key Takeaways for FiTi Health

1. **Spring & Tween Specs:** `spring(dampingRatio, stiffness)` preserves velocity across mid-flight interruptions; `Spring.DampingRatioNoBouncy` (`1.0f`) prevents playful overshoot. Use `tween(durationMillis, easing)` for opacity transitions and `snap()` (`0ms`) when reduced motion is active.
2. **System Reduce-Motion Support:** `MotionDurationScale` scales Compose animation durations, and `Settings.Global.ANIMATOR_DURATION_SCALE` stores the system animator scale (`0.0f` disables animations). Because automatic OEM toggle wiring via `WindowRecomposer` across API 31–37 is `UNVERIFIED` from public docs alone, FiTi Health explicitly reads `Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)` with a `ContentObserver` (unregistered in `DisposableEffect`) and exposes `LocalReducedMotion` so every animation passes `snap()` when `ANIMATOR_DURATION_SCALE == 0f`.
3. **Built-in Compose Haptics (SegmentTick Only):** Access via `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.SegmentTick)` on the Daily check-in five-step segmented selector only (no custom vibrator API and no `android.permission.VIBRATE` permission). `HapticFeedbackConstants.SEGMENT_TICK` was added in API level 34 (Android 14). Verified in `androidx.compose.ui:ui-android:1.13.0` (`androidMain/androidx/compose/ui/hapticfeedback/PlatformHapticFeedback.android.kt`, lines 39 & 46) and `androidx.core:core:1.19.0` (`androidx/core/view/ViewCompat.java`, lines 1515–1524; `androidx/core/view/HapticFeedbackConstantsCompat.java`, lines 235–241 & 326–335): on `Build.VERSION.SDK_INT < 34` (API 31–33), `SEGMENT_TICK` automatically falls back to `CONTEXT_CLICK` (not a no-op).
4. **1px Hairline Borders:** `Dp.Hairline` draws a single physical pixel regardless of screen density and consumes zero layout space, avoiding sub-pixel anti-aliasing artifacts from fractional `dp` strokes.
5. **Typography Decision (Approved Option A):** `FontFamily.SansSerif` resolves to Android's system sans-serif (Roboto on AOSP) at 0 KB APK cost and zero bundled font assets.
