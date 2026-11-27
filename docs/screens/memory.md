# Screen: Memory
Req: F6.1, F6.2 | Access: L0 | Route: Home > Memory
## Purpose
Show total and available RAM and the low-memory flag; explain that Android manages memory.
## Layout
Header "2.9 GB available of 7.4 GB (reported)" with a plain `LinearProgressIndicator` for used share (real value). Rows: Total, Available, Low-memory state, Threshold (`ActivityManager.getMemoryInfo`). Explainer card: "Android keeps apps in memory so they open fast and frees them when needed. Memory that looks used is usually cache released on demand." Medium: values left, explainer right.
## States
| State | Behavior |
|---|---|
| Normal | Refresh on resume and every 10 s while visible |
| Low-memory flag true | "Low memory: Yes (reported)" with `statusCaution` + icon + text; no action button |
| Value unavailable | "Not reported" |
No kill/boost/clean button on this screen (F6.2).
## Posture, flavor and ads
- Posture: book: values left, explainer right; tabletop: header above the fold, rows and explainer below.
- Flavor and ads: identical; no ad.
- A11y: progress bar text equivalent "Used 4.5 GB of 7.4 GB". No live announcements for the 10 s refresh; announce only low-memory changes. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None.
## Acceptance
Plausible vs `/proc/meminfo` via adb (M); copy review F6.2.
