# Screen: Large files (Wave B, F11)
Req: F11.1, F11.2 | Access: READ_MEDIA_*, All-files (optional) | Route: Tools > Advanced > Large files
## Purpose
List the biggest files so the user can open or delete them.
## Layout
Filter chips (Media, Chosen folder, Downloads and other folders (needs All-files)); `LazyColumn` sorted by size (thumbnail/icon, name, path, size, date); top bar select mode. Medium+: list/detail panes with file info. Actions per file: Open (system viewer), Delete.
## Access states
| State | Behavior |
|---|---|
| Media allowed | Media list via MediaStore |
| Media denied | `Allow photos and videos` card and `Choose a folder` (system folder picker; Android does not allow picking the storage root or the whole Download folder); media chip locked with reason |
| All-files off | "Downloads and other folders" chip locked: "Needs all files access" with Allow |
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
## Posture, flavor and ads
- Posture and kept state: list-and-totals screens, see `ux-flows.md` 6.4 and 6.5: list left, totals and `Review` right; in tabletop totals and progress on top, list in the bottom half, `ConfirmSheet` and Cancel during progress in the bottom half. An action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play` (no route, Help entry, filter or string).
- Ads: none (destructive flow, results).
- A11y: row label "Name, size, folder, date"; select mode announced; delete button description includes count and size. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Local history: count, size.
## Acceptance
Sorted by size with paths (M); confirm required (I).
