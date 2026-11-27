# Screen: Stop apps (Wave B, F8) [spike pending]
Req: F8.0-F8.3 | Access: L2 | Route: Tools > Advanced > Stop apps
## Purpose
Force-stop chosen apps. Honest: stopped apps may restart; no promise of speed or free memory.
## Layout
`AccessStateCard`; list of candidate apps (icon, name, "last used" if usage access on) with checkboxes; locked rows for protected apps (system UI, launcher, keyboard, dialer, this app, user-defined) with `ProtectedBadge` and reason; "Protected apps" link to edit the user list; bottom `Review`.
## Elevated-access states
| State | Screen behavior |
|---|---|
| Not installed / not running / not allowed | Candidates shown; action replaced by "Open App Info" per app (system Force stop is one tap there, F8 fallback) |
| On | Normal flow |
| Spike failed | "Not possible on this phone"; App Info links only |
## States
| State | Behavior |
|---|---|
| No candidates | "No stoppable apps found. Searched: <source>" (honest empty) |
| Confirm | "Stop 5 apps? They may restart on their own. Unsaved work in those apps can be lost." |
| Done | "Stopped 5 apps. Available memory before 2.9 GB, after 3.1 GB (measured)" or "No measurable change"; apps that failed to stop listed |
| Restarted | Not tracked; text on the result says restarts are normal |
## Copy
No "free RAM" promise, no "speed up". Memory numbers shown only as measurement.
## A11y checks (A1-A6 plus)
Locked rows announce "Protected, cannot be selected, <reason>"; confirm dialog focus lands on the heading; warnings use icon + text.
## Events
Local history: apps stopped, measured memory before/after.
## Acceptance
Protected apps never selectable (U); preview and confirm required (I); copy review F8.3.
## Questions
How are candidates sourced (usage stats needs usage access; running list is limited since API 22)? Product to answer in the spike.

## Posture, flavor and ads (ai-factory#60)
- Posture: Medium+ and book: list left, totals and `Review` right. Tabletop: totals and progress on top, list in the bottom half; `ConfirmSheet` limited to the bottom half, scrollable, nothing under the fold; Cancel during progress sits in the bottom half.
- Kept on fold: selection, expanded categories, scroll, scan progress, open ConfirmSheet; an action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play`.
- Ads: none (destructive flow, results).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
