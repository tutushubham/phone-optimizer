# Screen: Cache helper (guided)
Req: F4.1-F4.4 | Access: L0, optional usage access | Route: Tools > Cache helper
## Purpose
Reduce tapping when clearing caches app by app. The app opens each App Info; the user taps Clear cache.
## Layout
- Compact: top app bar with search; sort `SegmentedButton` (A-Z / Size when available); `LazyColumn` of apps (icon, name, size if known, checkbox); sticky bottom bar "Selected 4" + primary `Start guided clearing`. Banner above list if sizes unavailable.
- Medium+: list-detail layout (see `ux-flows.md` 6.2; **superseded** scaffold name); list left, queue/instructions right. During the queue a persistent card: "App 2 of 4: <name>" with Next, Skip, Stop.
## Components
`ListItem`, `Checkbox`, `SegmentedButton`, `AccessStateCard` (usage access), `Button`, `Snackbar`, `LinearProgressIndicator` (determinate queue position).
## States
| State | Behavior |
|---|---|
| Loading list | Real list from launcher query; indeterminate bar only after 400 ms |
| Sizes available | Size per app labelled "Reported"; Size sort enabled |
| Sizes unavailable | No size text; Size sort hidden; banner "Sizes need usage access" with Allow (F4.2) |
| Nothing selected | Start disabled with hint text |
| Queue running | Each step opens App Info (`ACTION_APPLICATION_DETAILS_SETTINGS`); on return the card shows Next/Skip/Stop and "Tap Storage, then Clear cache" |
| App uninstalled mid-queue | Auto-skipped with note |
| App Info cannot open | "Could not open the storage screen for <name>", Skip |
| Queue done | "Opened 4 of 4." No "freed" claim; with usage access, measured before/after per app labelled "Measured", otherwise nothing |
| L2 on | Banner "Batch clear is available" linking to Batch cache clear |
## Interaction and motion
Returning from system lands focus on the queue card. Haptic `Confirm` at queue completion. Only the determinate position bar animates.
## Copy
"Opens each app's storage screen. You tap Clear cache." Never "Clean" or "Boost". Space-freed text only if measured.
## A11y checks (A1-A6 plus)
Row is one target with checkbox state announced; search and sort labelled; Next/Skip/Stop reachable without scrolling; instruction text 200% safe.
## Events
Local history: "Guided cache queue, N apps opened".
## Acceptance
List matches launcher (M); no size when unavailable (U); queue order, back, skip (I, M); copy review F4.4.
## Questions
Include system apps? Default yes, sorted after user apps [A].

## Posture, flavor and ads (ai-factory#60)
- Posture: Medium+ and book: list left, queue card and instructions right. Tabletop: title, "Selected 4" and the current instruction on top; list, Start and Next/Skip/Stop in the bottom half. Never a row across the fold.
- Kept on fold: selection, search, sort, scroll, queue running, queue position, done and skipped apps; kept after process death: selection and queue position (the user leaves for system screens).
- Flavor: in `play` the "Batch clear is available" banner does not exist; the usage-access banner stays (optional).
- Ads: none (checkbox list and action bar, banned).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
- Acceptance: instrumented recreate mid-queue keeps position (I); previews per posture (U).
