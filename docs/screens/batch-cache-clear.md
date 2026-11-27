# Screen: Batch cache clear (Wave B, F7) [spike pending]
Req: F7.0-F7.3 | Access: L2 (Shizuku) | Route: Tools > Advanced > Batch cache clear
## Purpose
Clear caches of many apps at once, with real before/after measurement. Never clears app data.
## Layout
`AccessStateCard` on top (elevated states); list as in Cache helper (apps, sizes, checkboxes) with `Select largest 10` button (convenience, not preselected); bottom bar "Selected 6, about 1.2 GB (estimate)" + `Review`. `ConfirmSheet` -> progress -> `MeasuredResult`.
## Elevated-access states
| State | Screen behavior |
|---|---|
| Not installed / not running | List and selection are shown read-only dimmed; card with Show steps; primary changed to `Use guided clearing` (opens Cache helper queue, F7 fallback) |
| Running, not allowed | Card with `Allow`; same fallback |
| On | Normal flow |
| Interrupted | Partial result, history "Interrupted" |
| Spike failed on A063 | Whole screen replaced by "Not possible on this phone" + `Use guided clearing`; no fake action |
## States
| State | Behavior |
|---|---|
| Sizes unavailable | No sizes; `Select largest` hidden; confirm sheet says "sizes unknown" |
| Review | Preview list with protected apps locked; per-app deselect |
| Confirm | Sheet: "Clear cache for 6 apps (estimate 1.2 GB). Their data and logins are not touched. Cannot be undone." |
| Running | Determinate by app count, Cancel |
| Done | `MeasuredResult`: "Freed 312 MB (measured)" or "No measurable change"; failures listed |
## Copy
Never "Boost", "Clean now". Button: `Review 6 apps`, confirm: `Clear 6 caches`.
## A11y checks (A1-A6 plus)
Progress announced per app (polite, throttled); confirm button not first in focus order; result is readable text, not only a chart.
## Events
Local history entry with measured result.
## Acceptance
No action without confirm (I); no data-clearing command can be issued (U, F7.3); measured not estimated result (M).

## Posture, flavor and ads (ai-factory#60)
- Posture: Medium+ and book: list left, totals and `Review` right. Tabletop: totals and progress on top, list in the bottom half; `ConfirmSheet` limited to the bottom half, scrollable, nothing under the fold; Cancel during progress sits in the bottom half.
- Kept on fold: selection, expanded categories, scroll, scan progress, open ConfirmSheet; an action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play`.
- Ads: none (destructive flow, results).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
