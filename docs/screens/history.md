# Screen: History (local action log)
Req: X10 (not in the original screen list; added by design because X10 requires it) | Access: L0 | Route: Settings > History; latest entry on Home
## Purpose
Show what the app did and what the result was: what, when, how many, result. Local only.
## Layout
`LazyColumn` of entries grouped by day: icon, title ("Batch cache clear"), result line ("8 apps, freed 312 MB (measured)"), time. Tap opens entry detail (items, failures, source/tool). Medium+: list and detail panes. Filter chips by feature.
## States
| State | Behavior |
|---|---|
| Empty | "Nothing here yet. Actions that change things appear here." |
| Interrupted entry | "Interrupted: 3 of 8" |
| Undone | Entry shows "Restored" if the action was undone |
| Retention reached | Oldest dropped silently beyond 200 entries or 90 days [A]; stated in the header text |
| Clear history | Confirm dialog; entries gone |
## A11y checks (A1-A6 plus)
Each entry one focus item with day, time, result; time in locale format; filter chips with selected state announced.
## Events
Defines the local entry fields: feature, timestamp, count, result (measured value or "No measurable change"), status (done, partial, interrupted, cancelled, undone).
## Acceptance
Last actions listed (I, X10); no personal file names beyond paths the user selected, and entry details stay on the device.

## Posture, flavor and ads (ai-factory#60)
- Posture: list left, entry right (book and flat); tabletop: entry summary on top, list at the bottom. Kept: scroll, filter chips, selected entry (also after process death).
- Flavor: filter chips only for features present in the build.
- Ads: none (results).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
