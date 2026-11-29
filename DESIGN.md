# FiTi Health — Design System Specification (Milestone M1a.1)

**Status:** Revised specification (`M1a.1`) incorporating owner review decisions before M1b implementation.  
**Scope:** Design system, tokens, component specs, four screen wireframes, copy, and accessibility rules for FiTi Health. No Kotlin code, dependencies, or binary assets are introduced in M1a.1.  
**Platform:** Android (minSdk 31 / Android 12+, Jetpack Compose).

---

## 1. Design Principles

1. **Calm, discreet neutrality** — The interface must look quiet, ordinary, and non-alarming if glanced at over a shoulder in an unsafe situation.
   - *How we will know:* Every screen passes a 2-second shoulder-glance review with zero urgent colors, zero alarming language, and a monochrome layout resembling system settings.
2. **Honest restraint over false reassurance** — Never claim privacy, security, or encryption guarantees that are not yet backed by passing automated tests in `TRACEABILITY.md`, and never display static labels claiming runtime facts the app does not actually read.
   - *How we will know:* Zero unproven privacy statements, shield/lock graphics, fake badges, or hardcoded runtime-status rows appear anywhere in the UI.
3. **Start-aligned hierarchy, never decorative centering** — Every screen leads with a start-aligned large title, clear section headings, and grouped inset lists so eyes scan predictably down the leading edge.
   - *How we will know:* All titles, section labels, list rows, button labels, body paragraphs, and empty states are start-aligned; nothing is centered by default.
4. **Strict three-color discipline** — Pure black (`#000000`), graphite (`#1C1C1E`), off-white (`#F5F5F7`) with measured opacity steps, and 1px hairlines carry all visual structure.
   - *How we will know:* Token audit and grep checks confirm zero extra hues, zero gradients, zero drop shadows, zero blur surfaces, and zero color/dimension literals outside the theme file.
5. **Precision motion, zero decoration** — Motion exists solely to confirm direct input or maintain spatial continuity and collapses instantly under reduced motion.
   - *How we will know:* Every animation maps to a user action, uses zero idle/looping motion, and snaps to `0ms` when `ANIMATOR_DURATION_SCALE = 0`.
6. **Quiet, purposeful haptics** — Built-in Compose haptics are reserved strictly for the Daily check-in five-step segmented selector without rattling the handset in a quiet room.
   - *How we will know:* Only the five-step segmented selector invokes `LocalHapticFeedback` (`HapticFeedbackType.SegmentTick`), with zero `VIBRATE` permission added.
7. **Accessible at 200% scale and under TalkBack** — High contrast (including disabled text), `48dp` touch targets, `sp`-driven reflow, and clean semantics are non-negotiable structural constraints.
   - *How we will know:* Every text pair—including `inkDisabled`—scores `>= 4.5:1` contrast on both `#000000` and `#1C1C1E`, every interactive control is `>= 48dp x 48dp`, and all four screens remain unclipped at `200%` font scale with logical TalkBack traversal.

---

## 2. Design Tokens

### 2.1 Color Tokens (Fixed 3-Color Palette + Opacity Steps — Approved)

Base palette (fixed):
- **Black:** `#000000`
- **Graphite:** `#1C1C1E`
- **White:** `#F5F5F7`

| Token | Value | Effective Hex (over `#000000` / `#1C1C1E`) | Usage |
| --- | --- | --- | --- |
| `surfaceCanvas` | `#000000` | `#000000` | Root screen background |
| `surfaceGrouped` | `#1C1C1E` | `#1C1C1E` | Grouped inset list containers, segmented selector track, disabled button fill, bottom tab bar surface |
| `surfacePressed` | `#F5F5F7` @ `12%` | `#1D1D1E` / `#363638` | Pressed overlay on interactive rows, tabs, and controls |
| `inkPrimary` | `#F5F5F7` @ `100%` | `#F5F5F7` | Screen titles, primary row labels, body copy, active tab/segment fill, enabled primary button fill |
| `inkOnInverted` | `#000000` @ `100%` | `#000000` | Text on `#F5F5F7` fills (selected segment label, enabled primary button label, on-switch thumb) |
| `inkSecondary` | `#F5F5F7` @ `72%` | `#B0B0B2` / `#B8B8BA` | Row subtitles, section headers, trailing status values, inactive tab labels, empty-state body |
| `inkTertiary` | `#F5F5F7` @ `56%` | `#89898A` / `#969698` | Footnotes, helper captions, anchor labels, timestamps |
| `inkDisabled` | `#F5F5F7` @ `48%` | `#767677` / `#848486` | Disabled button text, disabled row/control foreground (`4.63:1` on `#000000`, `4.56:1` on `#1C1C1E`) |
| `borderSubtle` | `#F5F5F7` @ `16%` | `#272728` / `#3F3F41` | 1px structural borders on grouped containers, inset dividers, bottom tab bar top rule |
| `borderControl` | `#F5F5F7` @ `38%` | `#5D5D5E` / `#6E6E70` | Interactive control outlines (off-state switch track, disabled button outline, segmented track) — meets WCAG 2.1 SC 1.4.11 `>= 3.0:1` |
| `focusRing` | `#F5F5F7` @ `100%` | `#F5F5F7` | Keyboard / switch-access focus outline (`2dp` stroke, `2dp` inset/offset) |

### 2.2 Spacing Scale (`4dp` Base — Approved)

| Token | Value | Usage |
| --- | --- | --- |
| `space1` | `4dp` | Micro gap (segmented inner track inset, label-to-subtitle gap) |
| `space2` | `8dp` | Section header to container gap, compact vertical separation |
| `space3` | `12dp` | Row vertical padding, button-to-button and button-to-caption gap |
| `space4` | `16dp` | Screen horizontal margins, container internal horizontal padding, standard vertical rhythm |
| `space5` | `20dp` | Generous container padding (consent body box, empty-state container) |
| `space6` | `24dp` | Vertical gap between distinct grouped sections |
| `space8` | `32dp` | Top breathing room above large-title header (below status bar inset) |
| `space12` | `48dp` | Minimum interactive touch target (`48dp x 48dp`) |

### 2.3 Corner Radius Rules (2 Values — Approved)

| Token | Value | Usage |
| --- | --- | --- |
| `radiusContainer` | `12dp` | Grouped inset list containers, buttons (enabled and disabled), five-step segmented selector outer track, empty-state container |
| `radiusControl` | `8dp` | Inner selected thumb inside the five-step segmented selector (`12dp - 4dp` inset = concentric `8dp` corners) |

*Note on switches:* The Switch uses full capsule (`CircleShape`) track and circular thumb geometry, which is standard binary-toggle affordance rather than an arbitrary third corner radius.

### 2.4 Type Scale (All Sizes in `sp` — Approved, `topBarTitle` Removed)

| Token | Size | Weight | Line Height | Tracking | Usage |
| --- | --- | --- | --- | --- | --- |
| `largeTitle` | `32sp` | `SemiBold` (600) | `38sp` | `-0.5sp` | Primary screen header (`heading()`); scrolls with content |
| `sectionHeader` | `13sp` | `Medium` (500) | `18sp` | `+0.2sp` | Sentence-case label above a grouped inset list (`heading()`) |
| `bodyEmphasis` | `16sp` | `Medium` (500) | `24sp` | `-0.1sp` | List row titles, button labels, active segment digits, empty-state title |
| `body` | `16sp` | `Regular` (400) | `24sp` | `0sp` | Consent body text, empty-state body, trailing values |
| `caption` | `14sp` | `Regular` (400) | `20sp` | `0sp` | Row subtitles, helper captions, segmented selector anchors, Audit Log timestamps |
| `tabLabel` | `12sp` | `Medium` (500) | `16sp` | `+0.1sp` | Bottom tab bar labels |

### 2.5 Minimum Touch Targets

- Every interactive control (list row, switch, each of the 5 segmented-selector steps, button, back control, bottom tab) must enforce a minimum touch area of **`48dp x 48dp`** (`Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)`), per Android accessibility guidelines (`https://developer.android.com/guide/topics/ui/accessibility/apps`).

### 2.6 Border System (Approved)

- **Structural borders:** **`Dp.Hairline`** (`androidx.compose.ui.unit.Dp.Hairline`, 1 physical pixel; `https://developer.android.com/reference/kotlin/androidx/compose/ui/unit/Dp`) with `borderSubtle` (`#F5F5F7` @ `16%`) for grouped inset container outlines, inset row dividers, and the bottom tab bar top border.
  - *Justification:* `Dp.Hairline` literally implements the fixed palette's **1px borders** requirement across all screen densities (`xhdpi`–`xxxhdpi`), occupies zero layout space, and avoids fractional-`dp` anti-aliasing blur.
- **Interactive control boundaries:** **`1.dp`** with `borderControl` (`#F5F5F7` @ `38%`) for off-state switch tracks, segmented selector outer track, and disabled button outlines, meeting WCAG 2.1 SC 1.4.11 (`>= 3.0:1`) even on `xxxhdpi` (`4.0x`) displays.
- **Focus ring:** **`2.dp`** with `focusRing` (`#F5F5F7` @ `100%`) for keyboard and switch-access focus visibility.

---

## 3. Typography Decision (Approved: Option A)

Apple system fonts (San Francisco / SF Pro) are excluded. **Option A is approved for FiTi Health:**

| Criterion | Option A (Approved): System Sans-Serif (`FontFamily.SansSerif`) | Option B (Not selected): `Inter` (Single Variable TTF) |
| --- | --- | --- |
| **Typeface** | Android system default sans-serif (Roboto on AOSP; OEM sans-serif on vendor ROMs) | Inter Variable (`wght` axis, weights 400–600) |
| **License** | Built into Android OS (AOSP Roboto is Apache 2.0; zero bundled license overhead) | SIL Open Font License 1.1 (OFL-1.1) |
| **Source** | Built into Android framework / Compose `FontFamily.SansSerif` (`https://developer.android.com/develop/ui/compose/text/fonts`) | Official Inter release (`https://github.com/rsms/inter` — not downloaded) |
| **APK Size Cost** | **0 KB** | ~300–800 KB full variable TTF; ~100–250 KB Latin-subsetted (`UNVERIFIED` exact byte count) |
| **New Dependencies** | None | None (bundled in `res/font/`, plus OFL notice) |
| **Discretion / Safety** | Blends naturally with Android System Settings if glimpsed | Distinct neo-grotesque geometry; consistent across OEMs |
| **Script Coverage** | Complete OS-level Unicode and fallback coverage | Latin/Greek/Cyrillic; other scripts fall back to system font |

---

## 4. Motion

All animations use Jetpack Compose's built-in `androidx.compose.animation` APIs (`https://developer.android.com/develop/ui/compose/animation/customize`).

### 4.1 Motion Tokens

| Token | Spec | Parameters | Usage |
| --- | --- | --- | --- |
| `springSnappy` | `spring` | `dampingRatio = Spring.DampingRatioNoBouncy` (`1.0f`), `stiffness = Spring.StiffnessMedium` (`1500f`) | Five-step segmented selector thumb glide, switch thumb translation (once switches are enabled in later milestones) |
| `durationFast` | `tween` | `150ms`, `FastOutSlowInEasing` | Press state overlay fade, focus ring fade |
| `durationStandard` | `tween` | `180ms`, `FastOutSlowInEasing` | Bottom tab content crossfade (opacity only; no horizontal slide) |
| `durationInstant` | `snap` | `0ms` | Fallback animation spec when system `ANIMATOR_DURATION_SCALE == 0f` |

Zero bounce (`DampingRatioNoBouncy`) is mandatory across the entire app: FiTi Health should feel calm and mechanical, never playful or springy.

### 4.2 Which Interactions Animate (and Which Do Not)

- **Animate:**
  1. Five-step segmented selector thumb glide (signature interaction, `springSnappy`).
  2. Switch thumb slide and track fill transition (`springSnappy`, once enabled in later milestones).
  3. Interactive press highlight on enabled list rows, tabs, back control, and enabled buttons (`durationFast`).
  4. Bottom tab screen swap (`durationStandard` opacity crossfade only).
- **Do NOT animate:**
  - Screen large titles (titles simply scroll with screen content; no collapsing header animation).
  - Screen-entry item staggers or list row cascades.
  - Idle/breathing pulses, shimmer loaders, or empty-state motion.
  - Lateral push/pop bounce overshoots or floating badge effects.

### 4.3 Reduce-Motion Behavior

- **What `developer.android.com` documents:**
  - `MotionDurationScale` (`https://developer.android.com/reference/kotlin/androidx/compose/ui/MotionDurationScale`) is a `CoroutineContext.Element` whose `scaleFactor` multiplies Compose animation durations (`0f` causes animations to finish immediately on the next frame).
  - `Settings.Global.ANIMATOR_DURATION_SCALE` (`https://developer.android.com/reference/android/provider/Settings.Global#ANIMATOR_DURATION_SCALE`) stores Android's global animator duration scale float (`"animator_duration_scale"`, default `1.0f`, `0.0f` disables animations).
- **What is `UNVERIFIED`:** Whether Compose's internal Android `WindowRecomposer` wiring between `Settings.Global.ANIMATOR_DURATION_SCALE` and `MotionDurationScale` covers every OEM's Accessibility "Remove animations" toggle across API 31–37 is **`UNVERIFIED`** from public `developer.android.com` API contracts alone.
- **Required explicit fallback (M1b implementation rule):**
  - Read `Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)` (`https://developer.android.com/reference/android/provider/Settings.Global#ANIMATOR_DURATION_SCALE`) and observe live updates via `ContentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)` (unregistered in `DisposableEffect.onDispose`).
  - Expose a `LocalReducedMotion` boolean (`animatorDurationScale == 0f`) in the theme layer. When `true`, every animated transition in FiTi Health explicitly passes `snap()` (`durationInstant`, `0ms`) instead of `springSnappy`, `durationFast`, or `durationStandard`.
  - Under reduced motion, tab switching swaps immediately without crossfade, and the five-step segmented selector thumb snaps directly to the chosen step while keeping its `SegmentTick` haptic call.

### 4.4 Signature Interaction (Approved — Exactly One): Tactile Detent Glide

- **Where:** Five-step segmented selector on the **Daily check-in** screen.
- **Behavior:** A single `#F5F5F7` thumb (`8dp` concentric corner radius) sits inside the `#1C1C1E` `12dp`-radius track. When the user taps a step (`1`–`5`) or drags horizontally across steps, the thumb glides along the track using `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)` while the active digit smoothly inverts from `#F5F5F7` to `#000000`. Crossing each step boundary invokes `HapticFeedbackType.SegmentTick`. Under reduced motion (`ANIMATOR_DURATION_SCALE == 0f`), the thumb snaps directly to the chosen step (`snap()`).

---

## 5. Haptics

Haptics use **Jetpack Compose's built-in APIs only** — `LocalHapticFeedback` and `HapticFeedbackType` (`https://developer.android.com/reference/kotlin/androidx/compose/ui/platform/LocalHapticFeedback` and `https://developer.android.com/reference/kotlin/androidx/compose/ui/hapticfeedback/HapticFeedbackType`). No custom `Vibrator` service and no `android.permission.VIBRATE` manifest permission are used.

| Interaction | Screen | Compose API Constant | Underlying Platform Constant & Min API | Behavior on API 31–33 (Android 12–13) | Trigger Condition |
| --- | --- | --- | --- | --- | --- |
| Segmented selector step change | Daily check-in | `HapticFeedbackType.SegmentTick` | `HapticFeedbackConstants.SEGMENT_TICK` — **API level 34 (Android 14)** (`https://developer.android.com/reference/android/view/HapticFeedbackConstants`) | **Source-verified (untested on API 31–33 hardware):** `androidx.compose.ui:ui-android:1.13.0` (`PlatformHapticFeedback.android.kt`, lines 39 & 46) maps `SegmentTick` to `HapticFeedbackConstantsCompat.SEGMENT_TICK` and calls `ViewCompat.performHapticFeedback`. `androidx.core:core:1.19.0` (`ViewCompat.java`, lines 1515–1524; `HapticFeedbackConstantsCompat.java`, lines 235–241 & 326–335) maps `SEGMENT_TICK` to `CONTEXT_CLICK` when `Build.VERSION.SDK_INT < 34`, so API 31–33 receives `CONTEXT_CLICK` automatically without custom fallback code. | Only when selected step index changes (tap or drag across boundary); never repeats if tapping the already-selected step |

**Explicitly silent (zero haptics):** Consent screen, Privacy Hub switches (disabled in M1) and navigation rows, disabled buttons, bottom tab bar switching, scrolling, and Audit Log.

---

## 6. Component Specifications

### 6.1 Large-Title Header

- **Anatomy:** Start-aligned screen title (`largeTitle`, `32sp SemiBold`, `inkPrimary`) on `surfaceCanvas` (`#000000`) placed as the first item inside the screen's scrollable container so it scrolls naturally with the content. On pushed secondary screens (such as **Consent** opened from Privacy Hub), a compact start-aligned `"Back"` control (`bodyEmphasis`, `inkSecondary`, minimal geometric back chevron drawn in Compose Canvas, `48dp x 48dp` min touch target) sits directly above the title.
- **States:**
  - `default`: `#000000` background, `largeTitle` in `inkPrimary`, no divider, no pinned or collapsed bar.
  - `pressed`: Title itself is non-interactive; on pushed screens, the optional `"Back"` control shows `surfacePressed` (`#1D1D1E`, `durationFast`).
  - `focused`: Title receives TalkBack focus as heading; optional `"Back"` control displays `2dp` `focusRing` (`#F5F5F7`).
  - `disabled`: N/A.
- **Dimensions:** Top padding `32dp` (below status bar inset; `16dp` when preceded by `"Back"` control), bottom padding `16dp`, horizontal padding `16dp`, `wrapContentHeight()`. Optional `"Back"` control: `minWidth = 48dp`, `minHeight = 48dp`, horizontal padding `16dp`.
- **Semantics:** Title uses `Modifier.semantics { heading() }`; label matches visible title text (e.g., `"Privacy"`). Optional `"Back"` control uses `Role.Button` with `contentDescription = "Back to Privacy"`.

### 6.2 Grouped Inset List

- **Anatomy:** Optional start-aligned `sectionHeader` (`inkSecondary`, `sectionHeader` style) positioned `8dp` above a rounded container (`surfaceGrouped` `#1C1C1E`, `radiusContainer` `12dp`, `Dp.Hairline` border in `borderSubtle`). Child rows stack vertically inside, separated by inset `Dp.Hairline` dividers (`borderSubtle`) indented `16dp` from the start edge and `0dp` from the end edge.
- **States:**
  - `default`: `#1C1C1E` fill, `Dp.Hairline` `#F5F5F7` @ `16%` outer border.
  - `pressed` / `focused` / `disabled`: Handled per child row (container itself is non-interactive).
- **Dimensions:** Outer horizontal screen margin `16dp`; container corner radius `12dp`; gap above container `8dp` (from section header); vertical gap between consecutive groups `24dp`.
- **Semantics:** Section header uses `Modifier.semantics { heading() }`. Container uses `Modifier.semantics { isTraversalGroup = true }` so TalkBack reads the entire group cohesively before moving to the next section.

### 6.3 List Row

- **Anatomy:** Full-width horizontal slot inside a Grouped Inset List containing:
  - Leading text column (`weight(1f)`): `title` (`bodyEmphasis`) and optional `subtitle` (`caption`, `4dp` below title).
  - Optional trailing slot (`12dp` start gap): trailing status text (`body`, `inkSecondary`), disclosure chevron (`16dp`, `inkTertiary`, minimal geometric vector drawn in Compose Canvas — no stock icon pack), or an embedded `Switch`.
- **States:**
  - `default` (enabled): Transparent over parent `surfaceGrouped` (`#1C1C1E`), `inkPrimary` title, `inkSecondary` subtitle/trailing text.
  - `pressed` (interactive rows only): `surfacePressed` (`#F5F5F7` @ `12%`, effective `#363638`) overlay clipped to row bounds (`durationFast`).
  - `focused`: `2dp` `focusRing` (`#F5F5F7`) inset outline.
  - `disabled`: Non-clickable; title and subtitle render in `inkDisabled` (`#F5F5F7` @ `48%`, `4.56:1` on `#1C1C1E`).
- **Dimensions:** `minHeight = 56dp` (exceeds `48dp` minimum), horizontal padding `16dp`, vertical padding `12dp`. At high font scale (`>= 1.5x`), trailing value or control reflows below the text column (`8dp` vertical gap, start-aligned) to prevent text clipping.
- **Semantics:**
  - Navigational row: `Role.Button`, `onClickLabel = "Open Consent"`, `mergeDescendants = true` (e.g., `"Consent record, Button, Double tap to open Consent"`).
  - Row containing a Switch: whole row acts as the toggleable surface (`Modifier.toggleable(value = ..., enabled = ..., role = Role.Switch, ...)`), merging label, subtitle, `ToggleableState`, and `disabled()` when inactive into one TalkBack focus stop.

### 6.4 Switch

- **Anatomy:** Binary capsule track (`CircleShape`) containing a circular thumb that translates horizontally between start (off) and end (on) using `springSnappy` when enabled.
- **States:**
  - `default` (Off, enabled): Track fill `#1C1C1E` with `1dp` `borderControl` (`#F5F5F7` @ `38%`); thumb fill `#F5F5F7` @ `72%` (`22dp` diameter, `4dp` inset).
  - `default` (On, enabled): Track fill `#F5F5F7` @ `100%`; thumb fill `#000000` (`24dp` diameter, `3dp` inset).
  - `pressed` (enabled): Thumb widens slightly along travel axis (`+2dp`, `springSnappy`); no change when disabled.
  - `focused`: `2dp` `focusRing` (`#F5F5F7`) surrounding the `48dp` interactive bounds.
  - `disabled` (Off — M1 Privacy Hub state): Track fill `#1C1C1E`, `1dp` `borderControl` (`#F5F5F7` @ `38%`), thumb fill `inkDisabled` (`#F5F5F7` @ `48%`, `22dp` diameter, `4dp` inset).
  - `disabled` (On): Track fill `inkDisabled` (`#F5F5F7` @ `48%`), thumb fill `#000000`.
- **Dimensions:** Visual track `50dp x 30dp`; interactive touch wrapper minimum `48dp x 48dp` (or full-row toggle target `>= 56dp` tall).
- **Semantics:** `Role.Switch`, `toggleableState = ToggleableState.Off / On`, `disabled()` when non-interactive, merged into parent row (e.g., `"Screen and sleep, Not available yet, Switch, Off, Disabled"`).

### 6.5 Five-Step Segmented Selector

- **Anatomy:** Horizontal container (`surfaceGrouped` `#1C1C1E`, `radiusContainer` `12dp`, `1dp` `borderControl` `#F5F5F7` @ `38%`) divided into 5 equal-width segments labeled `1`, `2`, `3`, `4`, `5`, separated by `Dp.Hairline` vertical ticks (`borderSubtle`, hidden adjacent to the active thumb). A single sliding `#F5F5F7` thumb (`radiusControl` `8dp`) highlights the selected step once chosen (starts unselected until tapped). Below the track (`8dp` gap), a start/end anchor row displays `1 Not well` and `5 Well and connected` (`caption`, `inkTertiary`).
- **States:**
  - `default` (Unselected): No active thumb; all 5 labels in `inkPrimary` (`bodyEmphasis`).
  - `default` (Selected step `n`): `#F5F5F7` thumb behind step `n` with `inkOnInverted` (`#000000`) label; remaining steps in `inkSecondary` (`#F5F5F7` @ `72%`).
  - `pressed`: Pressed segment shows `surfacePressed` (`#F5F5F7` @ `12%`) inside its `8dp` inset bounds; dragging glides thumb continuously across boundaries invoking `HapticFeedbackType.SegmentTick`.
  - `focused`: `2dp` `focusRing` (`#F5F5F7`) around the focused individual segment (`8dp` radius).
  - `disabled`: Container border remains `1dp` `borderControl` (`38%`), all labels in `inkDisabled` (`48%`), thumb (if any) in `inkDisabled` (`48%`).
- **Dimensions:** Track outer height `minHeight = 56dp` (`4dp` inner padding around `48dp`-tall segments); on a `360dp` screen with `16dp` outer margins (`328dp` track width), each segment is `~64dp x 48dp`, exceeding `48dp x 48dp` minimum touch targets.
- **Semantics:** Outer container uses `Modifier.semantics { selectableGroup() }`. Each segment uses `Modifier.selectable(selected = ..., role = Role.RadioButton)` with `contentDescription`:
  - Step 1: `"1 of 5, Not well"`
  - Steps 2–4: `"$n of 5"`
  - Step 5: `"5 of 5, Well and connected"`

### 6.6 Disabled Button (and Enabled Primary Button Contrast Baseline)

- **Anatomy:** Full-width rounded rectangle (`radiusContainer` `12dp`) with a start-aligned label (`bodyEmphasis`, `16dp` leading padding) to uphold start-aligned hierarchy without decorative centering.
- **States:**
  - `disabled` (M1 state for `Pause collection`, `Delete local data`, and `Save check-in`): Fill `surfaceGrouped` (`#1C1C1E`), `1dp` outline `borderControl` (`#F5F5F7` @ `38%`), label in `inkDisabled` (`#F5F5F7` @ `48%`, `4.56:1` contrast). Non-clickable, zero press overlay, zero haptics.
  - `default` (enabled, future milestones): Fill `inkPrimary` (`#F5F5F7`), no border, label in `inkOnInverted` (`#000000`).
  - `pressed` (enabled): Fill `#F5F5F7` @ `88%` (`durationFast`).
  - `focused`: `2dp` `focusRing` (`#F5F5F7`) with `2dp` outer offset (disabled buttons remain focusable by TalkBack so users can discover unavailable controls while not activating on tap).
- **Dimensions:** Full width within `16dp` screen horizontal margins, `minHeight = 52dp` (exceeds `48dp` minimum), horizontal padding `16dp`, vertical padding `14dp`, corner radius `12dp`. Vertical gap between stacked buttons: `12dp` (`space3`).
- **Semantics:** `Role.Button`, `disabled()` when inactive, label matching visible text (e.g., `"Pause collection"`), plus `stateDescription = "Disabled"` when inactive.

### 6.7 Empty State

- **Anatomy:** Start-aligned container (`surfaceGrouped` `#1C1C1E`, `radiusContainer` `12dp`, `Dp.Hairline` border in `borderSubtle`) placed below the screen's Large-Title Header (`16dp` margins). Contains only a short title (`bodyEmphasis`, `inkPrimary`) and a 1–2 sentence plain explanation (`body`, `inkSecondary`, `8dp` gap). Zero decorative icons, zero illustrations, zero centered layouts. Shown dynamically when the backing list/collection is empty at runtime.
- **States:**
  - `default`: `#1C1C1E` surface, `Dp.Hairline` `borderSubtle`, `inkPrimary` title, `inkSecondary` body.
  - `pressed` / `focused` / `disabled`: N/A (informational, non-interactive).
- **Dimensions:** Full width within `16dp` horizontal margins, internal padding `20dp` (`space5`), corner radius `12dp`, `wrapContentHeight()`.
- **Semantics:** `Modifier.semantics(mergeDescendants = true) {}` so TalkBack reads title and explanation cleanly in one pause.

### 6.8 Bottom Tab Bar (Approved)

- **Anatomy:** Full-width bottom navigation bar (`surfaceGrouped` `#1C1C1E`) bounded along the top edge by a full-bleed `Dp.Hairline` (`borderSubtle`), sitting above `navigationBarsPadding()`. Contains **3 equal-width text-only tabs** (`Privacy`, `Check-in`, `Audit`) with a `2dp`-tall top active indicator bar (`inkPrimary` `#F5F5F7`, `32dp` wide, start-aligned to the tab's text leading edge). Text-only tabs avoid decorative stock icons and stay visually discreet.
- **States:**
  - `default` (Selected): Label in `inkPrimary` (`#F5F5F7`, `tabLabel`, `SemiBold` 600); `2dp` `#F5F5F7` indicator rule along top edge of tab slot.
  - `default` (Unselected): Label in `inkSecondary` (`#F5F5F7` @ `72%`, `tabLabel`, `Medium` 500); no top indicator.
  - `pressed`: `surfacePressed` (`#F5F5F7` @ `12%`) across the tab slot (`durationFast`).
  - `focused`: `2dp` `focusRing` (`#F5F5F7`) inset within tab slot.
  - `disabled`: Label in `inkDisabled` (`#F5F5F7` @ `48%`), non-selectable.
- **Dimensions:** `minHeight = 56dp` (above system navigation bar inset), each tab `>= 120dp x 56dp` on a `360dp` screen (`>= 48dp x 48dp` minimum), horizontal tab padding `16dp`, label start-aligned within each tab slot. Dynamically expands vertically (`wrapContentHeight()`) at 200% font scale so labels never clip.
- **Semantics:** Container uses `Modifier.semantics { selectableGroup(); isTraversalGroup = true }`. Each tab uses `Modifier.selectable(selected = ..., role = Role.Tab)` with label `"Privacy"`, `"Check-in"`, or `"Audit"`.

---

## 7. ASCII Wireframes (Four Screens)

Target baseline viewport: `360dp x 800dp` portrait (`16dp` outer margins). App launches on **Privacy Hub** (Tab 1).

### 7.1 Screen 1: Consent (Read-Only — Reached from Privacy > Consent record, No Bottom Tab Bar)

```text
+------------------------------------------+
| 9:41                                     |
|                                          |
| < Back                                   |  <- 48dp min target, Role.Button -> Privacy
|                                          |
| Consent                                  |  <- largeTitle (32sp SemiBold, scrolls)
|                                          |
| Study information                        |  <- sectionHeader (13sp, #F5F5F7 @ 72%)
| +--------------------------------------+ |  <- surfaceGrouped (#1C1C1E), 12dp radius,
| | [DRAFT consent text, to be written   | |     1px border (#F5F5F7 @ 16%), 20dp pad
| | with NGO and ethics input]           | |  <- body (16sp, #F5F5F7)
| +--------------------------------------+ |
|                                          |
|                                          |
|                                          |
|                                          |
|                                          |
+------------------------------------------+
```

### 7.2 Screen 2: Privacy Hub (Tab 1 — App Start Screen)

```text
+------------------------------------------+
| 9:41                                     |
|                                          |
| Privacy                                  |  <- largeTitle (32sp SemiBold, scrolls)
|                                          |
| Collection                               |  <- sectionHeader
| +--------------------------------------+ |
| | Screen and sleep               (o  ) | |  <- Disabled switch row (off)
| | Not available yet                    | |  <- inkDisabled (48%, 4.56:1 on #1C1C1E)
| | ------------------------------------ | |  <- 1px inset divider (16dp start inset)
| | Location                       (o  ) | |  <- Disabled switch row (off)
| | Not available yet                    | |
| | ------------------------------------ | |
| | Activity                       (o  ) | |  <- Disabled switch row (off)
| | Not available yet                    | |
| | ------------------------------------ | |
| | Interaction                    (o  ) | |  <- Disabled switch row (off)
| | Not available yet                    | |
| +--------------------------------------+ |
|                                          |
| Study                                    |  <- sectionHeader
| +--------------------------------------+ |
| | Consent record                     > | |  <- Navigational row (chevron only) -> Consent
| +--------------------------------------+ |
|                                          |
| Controls                                 |  <- sectionHeader
| +--------------------------------------+ |
| | Pause collection                     | |  <- Disabled button (48% text, 38% 1dp)
| +--------------------------------------+ |
| +--------------------------------------+ |  <- 12dp vertical gap
| | Delete local data                    | |  <- Disabled button (48% text, 38% 1dp)
| +--------------------------------------+ |
|                                          |
|==========================================|  <- 1px top border (#F5F5F7 @ 16%)
| ====                                     |  <- 2dp active indicator (#F5F5F7)
| Privacy       Check-in       Audit       |  <- Bottom tab bar (#1C1C1E)
+------------------------------------------+
```

### 7.3 Screen 3: Daily Check-in (Tab 2)

```text
+------------------------------------------+
| 9:41                                     |
|                                          |
| Check-in                                 |  <- largeTitle (32sp SemiBold, scrolls)
|                                          |
| Today                                    |  <- sectionHeader
| +--------------------------------------+ |
| | How are you feeling today?           | |  <- bodyEmphasis (placeholder pending NGO/
| |                                      | |     clinician input)
| | +------+------+------+------+------+ | |  <- Five-step segmented selector
| | |  1   |  2   |[ 3 ] |  4   |  5   | | |     ([ 3 ] = #F5F5F7 8dp thumb, #000000
| | +------+------+------+------+------+ | |      text; Tactile Detent Glide + SegmentTick)
| | 1 Not well        5 Well and connected| |  <- caption (14sp, #F5F5F7 @ 56%)
| +--------------------------------------+ |
|                                          |
| +--------------------------------------+ |
| | Save check-in                        | |  <- Disabled button (48% text, 38% 1dp)
| +--------------------------------------+ |
| Saving is not available yet.             |  <- caption (14sp, #F5F5F7 @ 56%)
|                                          |
|                                          |
|==========================================|
|               ====                       |
| Privacy       Check-in       Audit       |
+------------------------------------------+
```

### 7.4 Screen 4: Audit Log (Tab 3)

```text
+------------------------------------------+
| 9:41                                     |
|                                          |
| Audit log                                |  <- largeTitle (32sp SemiBold, scrolls)
|                                          |
| +--------------------------------------+ |  <- Empty state container (#1C1C1E,
| | No entries yet                       | |     12dp radius, 1px border, 20dp pad;
| |                                      | |     rendered when entries.isEmpty())
| | Events will appear here once local   | |  <- body (#F5F5F7 @ 72%)
| | recording is added.                  | |
| +--------------------------------------+ |
|                                          |
|                                          |
|                                          |
|                                          |
|                                          |
|==========================================|
|                              ====        |
| Privacy       Check-in       Audit       |
+------------------------------------------+
```

---

## 8. Copy Rules and Screen Copy

### 8.1 Copy Rules

1. **Plain, neutral language:** Short sentences, concrete verbs, 6th–8th grade reading level.
2. **Calm and non-alarming:** Avoid words that draw attention or cause stress if seen by another person (no "safety", "crisis", "victim", "emergency", "surveillance", "tracking", "monitor").
3. **Sentence case everywhere:** Never use ALL CAPS headers or Title Case sentences.
4. **No emoji, no exclamation marks:** End statements with periods or leave short UI labels unpunctuated.
5. **No unproven privacy/security claims and no static unverified runtime facts:** Never write "No raw data leaves your device", "Encrypted", "Private by design", or hardcode any status row (such as backup state or storage emptiness) that the app does not read from runtime state or Android APIs.
6. **Placeholder discipline:** Keep the consent body verbatim until NGO and ethics review is complete, and treat the Daily check-in prompt/anchors as explicit placeholders pending NGO and clinician input.

### 8.2 Exact Screen Copy

#### Consent (Read-Only)
- **Back control:** `Back`
- **Large title:** `Consent`
- **Section header:** `Study information`
- **Consent body:** `[DRAFT consent text, to be written with NGO and ethics input]`

#### Privacy Hub (App Start)
- **Large title:** `Privacy`
- **Section header 1:** `Collection`
- **Row 1 title / subtitle:** `Screen and sleep` / `Not available yet`
- **Row 2 title / subtitle:** `Location` / `Not available yet`
- **Row 3 title / subtitle:** `Activity` / `Not available yet`
- **Row 4 title / subtitle:** `Interaction` / `Not available yet`
- **Section header 2:** `Study`
- **Row 5 title:** `Consent record` (chevron only; no trailing static status label)
- **Section header 3:** `Controls`
- **Disabled button 1:** `Pause collection`
- **Disabled button 2:** `Delete local data`

#### Daily Check-in
- **Large title:** `Check-in`
- **Section header:** `Today`
- **Prompt *(placeholder pending NGO/clinician input)*:** `How are you feeling today?`
- **Segmented selector steps:** `1`, `2`, `3`, `4`, `5`
- **Anchor captions *(placeholder pending NGO/clinician input; 5 = well and connected)*:** `1 Not well` (start) and `5 Well and connected` (end)
- **Disabled button:** `Save check-in`
- **Helper caption:** `Saving is not available yet.`

#### Audit Log
- **Large title:** `Audit log`
- **Empty state title *(shown when runtime entry list is empty)*:** `No entries yet`
- **Empty state body:** `Events will appear here once local recording is added.`

#### Bottom Tab Bar
- **Tab 1:** `Privacy`
- **Tab 2:** `Check-in`
- **Tab 3:** `Audit`

---

## 9. Anti-Slop Checklist

Every PR in M1b and later UI milestones must pass all 9 checks before merge:

- [ ] **No gradients, glow, blur panels, or neon:** Zero `Brush.linearGradient`/`radialGradient`, zero `Modifier.blur()`, zero colored shadows, zero hues outside `#000000`, `#1C1C1E`, and `#F5F5F7` (with approved opacity tokens).
- [ ] **No emoji or decorative stock icons:** Zero emoji characters anywhere in strings or UI; zero shield, lock, heart, brain, sparkle, or checkmark-ribbon graphics used as decoration.
- [ ] **No fake data, fake charts, fake progress, or fake secure badges:** Zero placeholder graphs, zero hardcoded mock audit rows, zero progress rings/streaks, zero "Protected" / "Encrypted" / "Private" pill badges.
- [ ] **No stacks of identical shadowed cards:** Related rows live inside one flat Grouped Inset List with `Dp.Hairline` dividers; elevation shadows are `0dp` everywhere.
- [ ] **No decorative animation:** Zero entrance cascades, idle pulses, shimmer placeholders, or bouncy spring overshoots (`dampingRatio < 1.0f`).
- [ ] **No marketing copy:** Zero exclamation marks, zero hype adjectives, zero unproven privacy/security promises.
- [ ] **Nothing centered by default:** Screen titles, section headers, list rows, button labels, empty states, and tab labels are start-aligned.
- [ ] **No color or dimension literals outside the theme file:** Zero inline `Color(0x...)`, `.dp`, or `.sp` literals in UI composables outside the dedicated theme/tokens file except `0.dp` and `Dp.Hairline` (enforced via Gradle guard across `app/src/main/java/...`).
- [ ] **No static row or label stating a fact the app does not read at runtime:** Any displayed status value or factual runtime claim must come from an actual runtime query or state source rather than hardcoded copy.

---

## 10. Accessibility

### 10.1 Computed Contrast Ratios (WCAG 2.1 Relative Luminance)

Thresholds per Android accessibility guidance (`https://developer.android.com/guide/topics/ui/accessibility/apps`):
- Normal text (`< 18sp` regular or `< 14sp` bold): **`>= 4.5:1`** (AA), **`>= 7.0:1`** (AAA).
- Large text (`>= 18sp` regular or `>= 14sp` bold) & non-text UI control boundaries (WCAG 2.1 SC 1.4.11): **`>= 3.0:1`**.
- **FiTi Health strict rule:** Disabled text (`inkDisabled`, raised to `#F5F5F7` @ `48%`) also meets **`>= 4.5:1`** on both `#000000` and `#1C1C1E`.

| Foreground | Background | Effective FG Hex | Contrast Ratio | WCAG Status |
| --- | --- | --- | --- | --- |
| `inkPrimary` (`#F5F5F7` @ 100%) | `surfaceCanvas` (`#000000`) | `#F5F5F7` | **19.29:1** | Pass (AAA) |
| `inkPrimary` (`#F5F5F7` @ 100%) | `surfaceGrouped` (`#1C1C1E`) | `#F5F5F7` | **15.63:1** | Pass (AAA) |
| `inkPrimary` (`#F5F5F7` @ 100%) | `surfacePressed` on Black (`#1D1D1E`) | `#F5F5F7` | **15.47:1** | Pass (AAA) |
| `inkPrimary` (`#F5F5F7` @ 100%) | `surfacePressed` on Graphite (`#363638`) | `#F5F5F7` | **11.07:1** | Pass (AAA) |
| `inkOnInverted` (`#000000` @ 100%) | `inkPrimary` fill (`#F5F5F7`) | `#000000` | **19.29:1** | Pass (AAA) |
| `inkSecondary` (`#F5F5F7` @ 72%) | `surfaceCanvas` (`#000000`) | `#B0B0B2` | **9.70:1** | Pass (AAA) |
| `inkSecondary` (`#F5F5F7` @ 72%) | `surfaceGrouped` (`#1C1C1E`) | `#B8B8BA` | **8.59:1** | Pass (AAA) |
| `inkSecondary` (`#F5F5F7` @ 72%) | `surfacePressed` on Black (`#1D1D1E`) | `#B9B9BA` | **8.59:1** | Pass (AAA) |
| `inkSecondary` (`#F5F5F7` @ 72%) | `surfacePressed` on Graphite (`#363638`) | `#C0C0C2` | **6.64:1** | Pass (AA) |
| `inkTertiary` (`#F5F5F7` @ 56%) | `surfaceCanvas` (`#000000`) | `#89898A` | **6.01:1** | Pass (AA) |
| `inkTertiary` (`#F5F5F7` @ 56%) | `surfaceGrouped` (`#1C1C1E`) | `#969698` | **5.76:1** | Pass (AA) |
| `inkTertiary` (`#F5F5F7` @ 56%) | `surfacePressed` on Black (`#1D1D1E`) | `#969698` | **5.71:1** | Pass (AA) |
| `inkTertiary` (`#F5F5F7` @ 56%) | `surfacePressed` on Graphite (`#363638`) | `#A1A1A3` | **4.68:1** | Pass (AA) |
| `inkDisabled` (`#F5F5F7` @ 48%) | `surfaceCanvas` (`#000000`) | `#767677` | **4.63:1** | Pass (AA `>= 4.5:1`) |
| `inkDisabled` (`#F5F5F7` @ 48%) | `surfaceGrouped` (`#1C1C1E`) | `#848486` | **4.56:1** | Pass (AA `>= 4.5:1`) |
| `borderControl` (`#F5F5F7` @ 38%) | `surfaceCanvas` (`#000000`) | `#5D5D5E` | **3.19:1** | Pass SC 1.4.11 (`>= 3.0:1`) |
| `borderControl` (`#F5F5F7` @ 38%) | `surfaceGrouped` (`#1C1C1E`) | `#6E6E70` | **3.34:1** | Pass SC 1.4.11 (`>= 3.0:1`) |
| `focusRing` (`#F5F5F7` @ 100%) | `surfaceCanvas` / `surfaceGrouped` | `#F5F5F7` | **19.29:1 / 15.63:1** | Pass SC 1.4.11 |

*Non-text structural note:* `surfaceGrouped` (`#1C1C1E`) on `surfaceCanvas` (`#000000`) is `1.23:1`, and `borderSubtle` (`#F5F5F7` @ `16%`) is `1.41:1` on `#000000` / `1.62:1` on `#1C1C1E`. These are decorative/structural grouping cues only; every interactive control boundary uses `borderControl` (`>= 3.19:1`) or solid `#F5F5F7` fills (`19.29:1`). Disabled controls never enter a pressed state, so `inkDisabled` only appears over `#000000` and `#1C1C1E`.

### 10.2 200% Font Scale Behavior (`fontScale = 2.0f`)

- **Scrollable roots:** All four screens use vertical scrolling (`LazyColumn` or `verticalScroll`) so scaled content is never clipped off-screen.
- **No fixed text heights:** Every row, button, segmented track, and bottom tab bar uses `heightIn(min = ...)` and `wrapContentHeight()` rather than fixed `height(...)`.
- **Large-title header:** `32sp` scales cleanly (including Android 14+ non-linear font scaling) and wraps to up to 2 lines with zero ellipsis, scrolling smoothly with content.
- **List rows:** When `LocalDensity.current.fontScale >= 1.5f`, rows with trailing text or a Switch stack vertically (title + subtitle on top, trailing value or Switch `8dp` below, start-aligned) so neither label nor value truncates.
- **Five-step segmented selector:** Single-digit labels (`1`–`5`) scale inside `~64dp`-wide columns without wrapping; the anchor caption row (`1 Not well` / `5 Well and connected`) stacks onto two start-aligned lines when `fontScale >= 1.5f` so the two labels never collide or clip.
- **Bottom tab bar:** Uses 3 short labels (`Privacy`, `Check-in`, `Audit`), `heightIn(min = 56.dp)`, `4dp` horizontal padding when `fontScale >= 1.5f`, and allows wrapping to `maxLines = 2` so no label truncates at `200%` on a `360dp` screen.

### 10.3 TalkBack Reading Order

All screens follow strict top-to-bottom, start-to-end traversal (`isTraversalGroup = true` on each Grouped Inset List and on the Bottom Tab Bar; `heading()` on screen titles and section headers):

1. **Consent (Read-Only):**
   1. `"Back to Privacy, Button"`
   2. `"Consent, Heading"`
   3. `"Study information, Heading"`
   4. `"[DRAFT consent text, to be written with NGO and ethics input]"`
2. **Privacy Hub (App Start):**
   1. `"Privacy, Heading"`
   2. `"Collection, Heading"`
   3. `"Screen and sleep, Not available yet, Switch, Off, Disabled"`
   4. `"Location, Not available yet, Switch, Off, Disabled"`
   5. `"Activity, Not available yet, Switch, Off, Disabled"`
   6. `"Interaction, Not available yet, Switch, Off, Disabled"`
   7. `"Study, Heading"`
   8. `"Consent record, Button, Double tap to open Consent"`
   9. `"Controls, Heading"`
   10. `"Pause collection, Button, Disabled"`
   11. `"Delete local data, Button, Disabled"`
   12. Bottom Tab Bar group: `"Privacy, Tab, Selected"` → `"Check-in, Tab"` → `"Audit, Tab"`
3. **Daily Check-in:**
   1. `"Check-in, Heading"`
   2. `"Today, Heading"`
   3. `"How are you feeling today?"`
   4. Segmented selector group: `"1 of 5, Not well, Radio button"` → `"2 of 5, Radio button"` → `"3 of 5, Radio button"` → `"4 of 5, Radio button"` → `"5 of 5, Well and connected, Radio button"` (with `", Selected"` on active item)
   5. `"Save check-in, Button, Disabled"`
   6. `"Saving is not available yet."`
   7. Bottom Tab Bar group: `"Privacy, Tab"` → `"Check-in, Tab, Selected"` → `"Audit, Tab"`
4. **Audit Log:**
   1. `"Audit log, Heading"`
   2. `"No entries yet. Events will appear here once local recording is added."`
   3. Bottom Tab Bar group: `"Privacy, Tab"` → `"Check-in, Tab"` → `"Audit, Tab, Selected"`
