# Screen: Memory
Req: F6.1, F6.2 | Access: L0 | Route: Home > Memory
## Purpose
Show total and available RAM and the low-memory flag; explain that Android manages memory.
## Layout
On the app's screen background. Title, then the hero: a ring (memory colour) filled to the used share, the available amount as the large number with "available (reported)" inside it, and "Used 4.5 GB of 7.4 GB" under it. Then a tile with a line of the used memory since the screen opened, captioned "Since you opened this screen"; it appears from the second reading. Then a tile of rows: Total, Available, Low-memory state. Then the explainer card: "Android keeps apps in memory so they open fast and frees them when needed. Memory that looks used is usually cache released on demand." Medium and wider: hero, line and rows left, explainer right.
At 200% text the ring gives way to the number and a bar (the library gauge).
## States
| State | Behavior |
|---|---|
| Normal | Refresh on resume and every 10 s while visible |
| Low-memory flag true | "Low memory: Yes (reported)" with `statusCaution` + icon + text; no action button |
| Value unavailable | "Not reported"; no ring is drawn and no line |
No kill/boost/clean button on this screen (F6.2).
## Posture, flavor and ads
- Posture: book: values left, explainer right; tabletop: title and ring above the fold, line, rows and explainer below (one scrolling column if the ring does not fit above it).
- Flavor and ads: identical; no ad.
- A11y: the ring is one stop that reads "2.9 GB, available (reported), Used 4.5 GB of 7.4 GB"; the line is one stop that says its lowest, highest and latest value. No live announcements for the 10 s refresh; announce only low-memory changes. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None.
## Acceptance
Plausible vs `/proc/meminfo` via adb (M); copy review F6.2.
