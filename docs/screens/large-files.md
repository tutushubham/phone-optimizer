# Screen: Large files (Wave B, F11)
Req: F11.1, F11.2 | Access: READ_MEDIA_*, All-files (optional) | Route: Tools > Advanced > Large files
## Purpose
List the biggest files so the user can open or delete them.
## Layout
Filter chips (Media, Downloads, Other folders (needs All-files)); `LazyColumn` sorted by size (thumbnail/icon, name, path, size, date); top bar select mode. Medium+: list/detail panes with file info. Actions per file: Open (system viewer), Delete.
## Access states
| State | Behavior |
|---|---|
| Media allowed | Media list via MediaStore |
| Media denied | Downloads only plus `Allow photos and videos` card; media chip locked with reason |
| All-files off | "Other folders" chip locked: "Needs all files access" with Allow |
| Limited photo access | "Some photos only" banner |
## States
| State | Behavior |
|---|---|
| Empty | "No files over <threshold> found in <scope>." (threshold default 100 MB, adjustable) |
| Delete confirm | "Delete 3 files (1.8 GB)? Cannot be undone." media uses system trash where available |
| File vanished | Row removed with note |
| Open fails | "No app on this phone opens this file type" |
## Copy
Sizes as reported; no "clean N GB". Result "Deleted 3 files, 1.8 GB (reported size)".
## A11y checks (A1-A6 plus)
Row label "Name, size, folder, date"; select mode announced; delete button description includes count and size.
## Events
Local history: count, size.
## Acceptance
Sorted by size with paths (M); confirm required (I).

## Posture, flavor and ads (ai-factory#60)
- Posture: Medium+ and book: list left, totals and `Review` right. Tabletop: totals and progress on top, list in the bottom half; `ConfirmSheet` limited to the bottom half, scrollable, nothing under the fold; Cancel during progress sits in the bottom half.
- Kept on fold: selection, expanded categories, scroll, scan progress, open ConfirmSheet; an action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play` (no route, Help entry, filter or string).
- Ads: none (destructive flow, results).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
