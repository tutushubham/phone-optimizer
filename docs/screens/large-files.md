# Screen: Large files (Wave B, F11)
Req: F11.1, F11.2 | Access: READ_MEDIA_*, All-files (optional) | Route: Tools > Advanced > Large files
## Purpose
List the biggest files so the user can open or delete them.
## Layout
Title, one source chip (Photos and videos, Chosen folder, Downloads and other folders), one size chip (10, 50, 100, 500 MB; default 100 MB), a status line, then the list sorted by size: checkbox, name, "size, folder, date" and `Open`. Below (compact) or beside (medium+) the list: selected count and size, `Review`, `Look again` (folder and Downloads). A chip that cannot list is still selectable and shows why, with what turns it on.

## Access states
| State | Behavior |
|---|---|
| Media allowed | Photos and videos from MediaStore, updated as they change |
| Media denied | "Photos and videos are not allowed" card: `Allow photos and videos` and `Choose a folder` (system folder picker; Android does not allow picking the storage root or the whole Download folder) |
| All-files off | Downloads chip shows "Needs all files access" with `Allow all files access`. Without it other apps' downloads are listed only if they are photos or videos, or are in a picked folder |
| Limited photo access | "Some photos only" line with `Change what is allowed` |

Downloads and other folders lists all of shared storage except `Android/` (apps' own folders) and what is in the system trash or still being written. A picked folder must be on the phone's storage or its card.

## States
| State | Behavior |
|---|---|
| Looking | Progress line, `Cancel` |
| Empty | "No files of <size> or more found in <source>." |
| Delete confirm | "Delete 3 files", count and reported size, "Cannot be undone." Photos and videos: "Move 3 files to trash", they use space until the trash is emptied; Android then asks too. An answer counts 0.7 s after the question shows |
| Open confirm | "Open this file?", then the system viewer with read access to that one file |
| File vanished | Row removed with "A file is no longer there" |
| Open fails | "No app on this phone opens this file type." |
| Removing | Progress; `Stop` for files. It runs to its end if the screen is left |

## Copy
Sizes as reported; no "clean N GB". Result "Deleted 3 files, 1.8 GB (reported size)." or "Moved 3 files, 1.8 GB, to the trash. Space is freed when the trash is emptied."

## Posture, flavor and ads
- Posture and kept state: list-and-totals screens, see `ux-flows.md` 6.4 and 6.5: list left, totals and `Review` right; in tabletop title, filters and totals on top, list and `Review` in the bottom half, the confirmation and `Stop` in the bottom half. An action in flight keeps running and the result is restored (and is in History).
- Flavor: `full` only; absent from `play` (no route, Help entry, filter or string).
- Ads: none (destructive flow, results).
- A11y: the row is one checkbox read as name, size, folder, date; `Open` is named "Open <file>"; the confirmation names count and size; results are a polite live region. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Local history: count, size.
## Acceptance
Sorted by size with paths (M); confirm required (I).
