# Android Developers Reference Notes: Compose Motion, Haptics, Units, Fonts

- **Accessed:** 2026-11-29
- **Sources:**
  - Compose Animation Overview: https://developer.android.com/develop/ui/compose/animation/introduction
  - Customize Compose Animations (`spring`, `tween`): https://developer.android.com/develop/ui/compose/animation/customize
  - `HapticFeedbackType` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/hapticfeedback/HapticFeedbackType
  - `LocalHapticFeedback` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/platform/LocalHapticFeedback
  - `Dp` & `Dp.Hairline` API: https://developer.android.com/reference/kotlin/androidx/compose/ui/unit/Dp
  - Fonts in Compose (`FontFamily`, variable fonts): https://developer.android.com/develop/ui/compose/text/fonts

## Key Takeaways for FiTi Health

1. **Spring & Tween Specs:** `spring(dampingRatio, stiffness)` preserves velocity across mid-flight interruptions; `Spring.DampingRatioNoBouncy` (`1.0f`) prevents playful overshoot. Use `tween(durationMillis, easing)` for simple opacity transitions.
2. **System Reduce-Motion Support:** Compose animations respect Android's system `Settings.Global.ANIMATOR_DURATION_SCALE` automatically through `MotionDurationScale`. When the user turns animations off (`0f`), animations finish on the next frame.
3. **Built-in Compose Haptics:** Access via `LocalHapticFeedback.current.performHapticFeedback(...)`. Built-in `HapticFeedbackType` constants relevant to FiTi Health include `ToggleOn`, `ToggleOff`, `SegmentTick`, and `Confirm` (no custom vibrator API or `VIBRATE` permission required).
4. **1px Hairline Borders:** `Dp.Hairline` draws a single physical pixel regardless of screen density and consumes zero layout space, avoiding sub-pixel anti-aliasing artifacts from fractional `dp` strokes.
5. **Typography Options:** `FontFamily.SansSerif` resolves to Android's system sans-serif (Roboto on AOSP) at 0 KB APK cost. Variable TTF fonts can be bundled under `res/font/` via `Font(..., variationSettings = FontVariation.Settings(...))` if an open-licensed font is explicitly approved.
