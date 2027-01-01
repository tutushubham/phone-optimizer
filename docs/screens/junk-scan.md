# Screen: Junk scan (Wave B, F9)
Req: F9.1-F9.4 | Access: L1 (All-files) and/or L2; fallback SAF folder | Route: Tools > Advanced > Junk scan
## Purpose
Find real junk files: own cache, empty folders, temp and log files, installer files. Delete only after preview and confirm.
## Layout
Scope card (what will be scanned, which access is on) + `Scan` button. During scan: real counters ("Checked 12,400 files, found 37"), Cancel. Results: a storage map, or the same findings as a list (below), in categories (This app's cache, Empty folders, Temp and log files (.tmp, .log), Installer files (.apk)), each collapsible, per-item and per-category checkbox, path and size on every row, nothing preselected. `Review` -> `ConfirmSheet`.

Thumbnail caches are not a category: `scan`'s `PathPolicy` protects them with the user's media (they are image files, most of them in media folders). Leftovers of removed apps are not one either: Android does not tell this build which apps are removed. Both are named in the "Not searched" line.
## Storage map
Results open as the library `Treemap`: one group per category with files in it, its area the summed size the scan read, with its size and file count ("2 files, estimate"). Tapping a group zooms in: one entry per file, with name, size and path. Empty folders have no size, so no area: they are rows under the map. `Show as list` / `Show as map` switches to the grouped list, which shows the path and size on every row. Above 1.3 font scale there is only the list. Selection is one set for both views; `Review`, the question and the deletion are the same from either. Back leaves the zoom, a fold change keeps it, a new scan starts at the top. In the map view "Not searched" is under the buttons.

## Access states
| State | Behavior |
|---|---|
| All-files off, L2 off | Scope = own cache + one user-picked folder (SAF). Button `Pick a folder`; card `Allow all files access`. Files only: Android deletes a picked document folder with everything in it, so empty folders are not searched. A folder on a card, in a cloud, for media or under `Android` is refused |
| All-files on | Scope = shared storage minus media folders and `Android`, which are not entered |
| L2 on | Adds app-leftover category only where reachable |
| Leftovers not reachable | Category hidden (F9.2) with line "Not searched: ... leftovers of removed apps (not possible in this version)" |
| Access revoked mid-scan | Scan stops: "Stopped: access was turned off", partial results kept. A folder counts as empty only if the access is still on after it was listed. Android ends the app's process when the user turns the access off, so usually the screen starts over |
## States
| State | Behavior |
|---|---|
| Nothing found | "Searched <scope>: 0 files matched. Not searched: <list>." Never "clean bill of health" or a score |
| Results | As layout; totals labelled "Estimate" until deletion |
| Confirm (an answer counts only after the question has been shown for 0.7 s, so a double tap on `Review` cannot give it) | "Delete 37 files (48 MB)? Cannot be undone. Not deleted: media, other apps' private data" |
| Done | "Deleted 35 of 37, freed 46 MB (measured). 2 failed" with failures list. The figure is the sum of the sizes of the files that were deleted, not the change in the phone's free space, which other apps also move. When files were deleted, the result moment follows it (below) |
| Cancelled | Keeps partial results, nothing deleted |
| Deleting | "Handled 12 of 37" with `Stop`, which ends it after the file in hand. It runs to its end if the user leaves the screen |

## Result moment
After a deletion that removed something and did not break off, a strip of blocks, one per deleted file with its width set by its size (the seven largest, then the rest together; none when only empty folders went), shrinks once into a card: "Free space before" and "Free space now", each "Reported by phone", and the line "Other apps also change free space, so these need not differ by what was deleted." The card never calls the difference freed space. It plays once per deletion, also across rotation and fold changes. With reduced motion there is no strip and the card fades in within 100 ms. The strip is silent to screen readers; each card row is one stop. No card when nothing was deleted, when the deletion broke off, or when the phone reports no free space.

## Deletion rules (F9.4)
- `JunkRules` is the allow-list and the `ProtectedList` of `safety`: a path that is in no category is protected. `PathPolicy` comes first; standard folders (`Download`, `Documents`), this app's own data outside its cache, lock files (`.lck`) in it and any path with `..` are protected on top of it.
- Each item is checked again right before it is deleted: the rules, the access, no symbolic link on the way, and the same size and time as in the scan. Otherwise it stays and is listed with the reason.
- A folder is deleted only if it is empty; nothing is deleted recursively.
## Copy
Never "junk-free", "deep clean". Category names are literal ("Temp files (.tmp)").
## Posture, flavor and ads
- Posture and kept state: list-and-totals screens, see `ux-flows.md` 6.4 and 6.5: list left, totals and `Review` right; in tabletop totals and progress on top, list in the bottom half, `ConfirmSheet` and Cancel during progress in the bottom half. An action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play`.
- Ads: none (destructive flow, results).
- A11y: counters via polite live region at most every 5 s; long paths wrap, copyable; per-category state announced "3 of 12 selected". Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5. After process death the screen starts over with nothing selected: a selection is only valid for the scan it was made on.
## Events
Local history: count and the summed size of the deleted files; the log has no field for the scope.
## Acceptance
Findings are real files with path and size (M); no deletion without confirm (I); path allow-list enforced (U, F9.4).
## Open questions
- The scan on A063 is pending: real content, scan time, the grant screen (#29). On the emulator the reach is as in the access states.
- Whether thumbnail caches should become deletable, which needs a change to `PathPolicy` in android-libs.
