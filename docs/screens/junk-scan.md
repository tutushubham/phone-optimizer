# Screen: Junk scan (Wave B, F9)
Req: F9.1-F9.4 | Access: L1 (All-files) and/or L2; fallback SAF folder | Route: Tools > Advanced > Junk scan
## Purpose
Find real junk files: own cache/temp, empty folders, known temp/log patterns, leftovers where visible. Delete only after preview and confirm.
## Layout
Scope card (what will be scanned, which access is on) + `Scan` button. During scan: real counters ("Checked 12,400 files, found 37"), Cancel. Results: categories (Own cache, Empty folders, Temp and log files, Thumbnail caches, Installer files, Leftovers of removed apps if visible), each collapsible, per-item and per-category checkbox, path and size on every row, nothing preselected. `Review` -> `ConfirmSheet`.
## Access states
| State | Behavior |
|---|---|
| All-files off, L2 off | Scope = own cache + one user-picked folder (SAF). Button `Pick a folder`; card `Allow all files access` |
| All-files on | Scope = shared storage minus protected paths |
| L2 on | Adds app-leftover category only where reachable |
| Leftovers not reachable | Category hidden (F9.2) with line "Not searched: leftovers of removed apps (needs elevated mode)" |
| Access revoked mid-scan | Scan stops: "Stopped: access was turned off", partial results kept |
## States
| State | Behavior |
|---|---|
| Nothing found | "Searched <scope>: 0 files matched. Not searched: <list>." Never "clean bill of health" or a score |
| Results | As layout; totals labelled "Estimate" until deletion |
| Confirm | "Delete 37 files (48 MB)? Cannot be undone. Not deleted: media, other apps' private data" |
| Done | "Deleted 35 of 37, freed 46 MB (measured). 2 failed" with failures list |
| Cancelled | Keeps partial results, nothing deleted |
## Copy
Never "junk-free", "deep clean". Category names are literal ("Temp files (.tmp)").
## Posture, flavor and ads
- Posture and kept state: list-and-totals screens, see `ux-flows.md` 6.4 and 6.5: list left, totals and `Review` right; in tabletop totals and progress on top, list in the bottom half, `ConfirmSheet` and Cancel during progress in the bottom half. An action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play`.
- Ads: none (destructive flow, results).
- A11y: counters via polite live region at most every 5 s; long paths wrap, copyable; per-category state announced "3 of 12 selected". Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Local history: scope, counts, measured freed.
## Acceptance
Findings are real files with path and size (M); no deletion without confirm (I); path allow-list enforced (U, F9.4).
## Open questions
The feasibility spike on A063 is pending (scope reachable per access level).
