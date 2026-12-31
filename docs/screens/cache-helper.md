# Screen: Clear cache (`full`) and Cache helper (`play`)
Req: F4 | Route: Tools > Clear cache (`full`) or Cache helper (`play`); both have the feature id `cache-helper`.

## Clear cache (`full`)
One button, no app list and no queue (#119). Access: All files access; usage access only to measure.
| State | Behavior |
|---|---|
| No All files access | "Allow all files access", after the shared disclosure |
| Ready | "Clear cache" opens a confirmation (cached files of other apps are removed, cannot be undone), then Android's own dialog (`ACTION_CLEAR_APP_CACHE`) |
| Usage access off | A second action allows it; clearing works without it |
| Running | Button disabled, indeterminate progress |
| Done | "X freed (measured)": the drop in the shared-storage cache Android reports, never a free-space difference, read until it settles (Android deletes after it answers, up to 6 s); "No measurable change"; or "Cleared. The amount could not be measured." |
| Cancelled in Android's dialog | "Cancelled. Nothing was deleted." |
| No such dialog | "This phone could not open the cache dialog." |

It reaches only the cache other apps keep in shared storage; private app caches stay. No amount is promised before a run.
History: one entry per run (measured, not verified, or cancelled).

## Cache helper (`play`)
## Purpose
Reduce tapping when clearing caches app by app. The app opens each App Info; the user taps Clear cache.
### Layout
- Compact: top app bar with search; sort `SegmentedButton` (A-Z / Size when available); `LazyColumn` of apps (icon, name, size if known, checkbox); sticky bottom bar "Selected 4" + primary `Start guided clearing`. Banner above list if sizes unavailable.
- Medium+: list-detail layout (`ux-flows.md` 6.2); list left, queue/instructions right. During the queue a persistent card: "App 2 of 4: <name>" with Next (opens the next app), Open storage screen (opens this one again), Skip (moves on without opening), Previous, Stop.
- Compact during the queue: the card takes the whole screen; its text scrolls, the buttons stay pinned at the bottom.
- Queue order is the order in which the apps were ticked.
### Components
`ListItem`, `Checkbox`, `SegmentedButton`, `AccessStateCard` (usage access), `Button`, `Snackbar`, `LinearProgressIndicator` (determinate queue position).
### States
| State | Behavior |
|---|---|
| Loading list | Real list from launcher query; indeterminate bar only after 400 ms |
| Sizes available | Size per app labelled "Reported"; Size sort enabled |
| Sizes unavailable | No size text; Size sort hidden; banner "Sizes need usage access" with Allow (F4.2); Allow shows the disclosure sheet first, Not now changes nothing |
| Nothing selected | Start disabled with hint text |
| Queue running | Each step opens App Info (`ACTION_APPLICATION_DETAILS_SETTINGS`); on return the card shows Next, Open storage screen, Skip, Previous and Stop and "Tap Storage, then Clear cache" |
| App uninstalled mid-queue | Auto-skipped with note |
| App Info cannot open | "Could not open the storage screen for <name>", Skip |
| Queue done | "Opened 4 of 4." No "freed" claim; with usage access, measured before/after per app labelled "Measured", otherwise nothing |
| L2 on (from the Batch cache clear card) | Banner "Batch clear is available" linking to Batch cache clear |
### Interaction and motion
Returning from system lands focus on the queue card. Haptic `Confirm` at queue completion. Only the determinate position bar animates.
### Copy
"Opens each app's storage screen. You tap Clear cache." Never "Clean" or "Boost". Space-freed text only if measured.
### Posture, flavor and ads
- Posture: tabletop: title, "Selected 4" and the current instruction on top; list, Start and Next/Skip/Stop in the bottom half. Never a row across the fold.
- Kept on fold: selection, search, sort, scroll, queue running, queue position, done and skipped apps. Kept after process death: selection and queue position (the user leaves for system screens).
- Flavor: in `play` the "Batch clear is available" banner does not exist; the usage-access banner stays (optional).
- Ads: none (checkbox list and action bar, banned).
- A11y: row is one target with checkbox state announced; search and sort labelled; Next/Skip/Stop reachable without scrolling; instruction text 200% safe. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
### Events
Local history, once the `safety` module exists: "Guided cache queue, N apps opened".
### Acceptance
List matches launcher (M); no size when unavailable (U); queue order, back, skip (I, M); copy review F4.4; instrumented recreate mid-queue keeps position (I); previews per posture (U).
### Open questions
Include system apps? Current default: yes, sorted after user apps.
