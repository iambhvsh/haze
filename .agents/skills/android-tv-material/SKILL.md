---
name: android-tv-material
description: Guardrails for the 10 Android TV screens using androidx.tv:tv-material alongside phone Compose UI. Use when editing presentation/tv/ or presentation/player/components/TvPlayerControls.kt.
---

# Android TV (`androidx.tv:tv-material`) Guardrails

## Keep TV and Phone Material Separate
- Files under `presentation/tv/` and `TvPlayerControls.kt` target 10-foot D-pad devices using `androidx.tv.material3.*` (`tv-material`).
- Do **not** blindly substitute phone `androidx.compose.material3.*` components into TV screens — focus indication, scaling, card borders, and surface behavior differ.
- Pair this skill with `compose-focus-navigation` for `FocusRequester`, `focusProperties`, and initial focus handling.

## D-pad & 10-Foot UX
- Every interactive control must be reachable and clearly visibly focused via D-pad (up/down/left/right/center) and handle Back predictably.
- Keep focus order predictable across horizontal carousels and grids; avoid focus traps or disappearing focus when list items update.
- Use generous TV spacing and readable typography from across a room; respect overscan-safe margins.
- Do not depend on touch gestures (swipe-to-dismiss, pinch, long-press-only actions) without a D-pad equivalent.
