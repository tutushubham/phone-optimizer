# Screen: History (local action log)
Req: X10 | Access: L0 | Route: Settings > History; latest entry on Home
An entry with a count of 0 (the clear-cache dialog cannot say how many) shows no count: only the measured value, "No measurable change" or the status.

## Purpose
Show what the app did and what the result was: what, when, how many, result. Local only.
## Layout
`LazyColumn` of entries grouped by day: icon, title ("Batch cache clear"), result line ("8 items, 312 MB (measured)", "(reported)" when the phone only gave the sizes, or "8 items, No measurable change"; the log keeps no unit: the value is always the bytes an action freed, shown in SI units), time. Tap opens entry detail: feature, date and time, status, count, and the measured value when there is one. Item names and failures are not stored: a result screen lists its failures from the run it has just made. Medium+: list and detail panes. Filter chips by feature.
## States
| State | Behavior |
|---|---|
| Empty | "Nothing here yet. Actions that change things appear here." |
| Interrupted entry | "Interrupted: 3 items" (the log keeps no total) |
| Unverified entry | "Not verified: at least 2 items" (the action may have done more than was confirmed) |
| Undone | Entry shows "Restored" if the action was undone |
| Retention reached | Oldest dropped silently beyond 200 entries or 90 days; stated in the header text |
| Clear history | Settings > Data > Clear history: confirm dialog; entries gone, nothing else touched; a failure is said |
## Posture, flavor and ads
- Posture: tabletop: entry summary on top, list at the bottom. Kept: scroll, filter chips, selected entry (also after process death).
- Flavor: filter chips only for features present in the build.
- Ads: none (results).
- A11y: each entry one focus item with day, time, result; time in locale format; filter chips with selected state announced. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Defines the local entry fields: feature, timestamp, count, result (measured value or "No measurable change"), status (done, partial, interrupted, cancelled, undone, unverified).
## Acceptance
Last actions listed (I, X10); the log holds no file or app names, and entries stay on the device.
