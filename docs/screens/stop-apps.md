# Screen: Stop apps (Wave B, F8)
Req: F8.0-F8.3 | Access: L2 | Route: Tools > Advanced > Stop apps
The list source is set by spike F8.0 (`requirements.md`) and named on screen; do not call it "running apps" unless the source shows running processes.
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
## Posture, flavor and ads
- Posture and kept state: list-and-totals screens, see `ux-flows.md` 6.4 and 6.5: list left, totals and `Review` right; in tabletop totals and progress on top, list in the bottom half, `ConfirmSheet` and Cancel during progress in the bottom half. An action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play`.
- Ads: none (destructive flow, results).
- A11y: locked rows announce "Protected, cannot be selected, <reason>"; confirm dialog focus lands on the heading; warnings use icon + text. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Local history: apps stopped, measured memory before/after.
## Acceptance
Protected apps never selectable (U); preview and confirm required (I); copy review F8.3.
## Open questions
- How candidates are sourced (usage stats needs usage access; the running list is limited since API 22): Product to answer in the spike.
- The feasibility spike on A063 is pending; until it passes, the screen shows the "Not possible on this phone" state.
