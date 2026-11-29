# Android Developers Reference Notes: Accessibility & Compose Semantics

- **Accessed:** 2026-11-29
- **Sources:**
  - Make Apps More Accessible (contrast & 48dp targets): https://developer.android.com/guide/topics/ui/accessibility/apps
  - Key Accessibility Steps in Compose: https://developer.android.com/develop/ui/compose/accessibility/key-steps
  - Semantics in Compose: https://developer.android.com/develop/ui/compose/accessibility/semantics
  - Traversal Order in Compose: https://developer.android.com/develop/ui/compose/accessibility/traversal

## Key Takeaways for FiTi Health

1. **Contrast Ratios:** Android accessibility guidance requires at least **4.5:1** contrast for normal text (`< 18sp` regular or `< 14sp` bold) and at least **3.0:1** for large text (`>= 18sp` regular or `>= 14sp` bold).
2. **Minimum Touch Targets:** Every interactive UI control must have a minimum focusable/touchable area of **48dp x 48dp** (enforced via `Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` or Compose interactive sizing).
3. **Font Scaling (200%+):** Always define text in `sp` units and avoid fixed-height containers around text so layouts reflow cleanly at 200% system font scale without clipping or overlapping.
4. **Semantics & TalkBack Order:**
   - Assign explicit `Role` (`Role.Button`, `Role.Switch`, `Role.Tab`, `Role.RadioButton`) to custom interactive controls.
   - Mark screen and section headings with `Modifier.semantics { heading() }`.
   - Use `stateDescription`, `toggleableState`, and `disabled()` so TalkBack announces accurate state without ambiguity.
   - Group multi-part rows with `mergeDescendants = true` so TalkBack reads label, subtitle, and state as one focus stop, and use `isTraversalGroup = true` / `traversalIndex` when visual layout needs explicit reading-order guarantees.
