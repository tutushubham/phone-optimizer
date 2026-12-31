# Screen: Home (dashboard)
Req: F1.4, F2.3, F6, X2, X10 | Access: L0 | Route: start destination
## Purpose
At a glance: what the phone reports now, fastest shortcuts, access state, latest action. No score, no health grade.
## Layout
- Compact: `MediumTopAppBar` over the gradient background, then (0) hero: three concentric rings for storage used (`StatFs`), memory used and battery level, storage free as the large number, a legend with the percentages; (1) Battery and (2) Memory tiles side by side (one above the other below 300dp or above 1.3 font scale), each with a sparkline of what was seen since the app opened, once there are two readings (tap -> its screen), (3) Shortcuts (4 buttons: Display, Battery saver, All apps, App battery), (4) Access summary only if something optional is off ("2 optional features are off", tap -> Permission manager), (5) Latest action from History if any.
- The hero leads across the width in every column count. A number the phone does not report draws no ring and reads "Not reported". Storage is the volume that holds apps' data.
- Medium: 2 columns (Battery | Memory; Shortcuts full width). Expanded: 3 columns; Battery detail may open in a side pane.
- `Card`/`ElevatedCard`, shape L. Big numbers `displaySmall`.
## Components
`Card`, `ProvenanceLabel`, `Button`/`ButtonGroup`, `AccessStateCard` (compact), `ListItem`.
## States
| State | Behavior |
|---|---|
| Loading | Values render in the first frame (battery sticky broadcast, memory info are instant); no skeleton animation |
| Normal | Live battery refresh (F1.4); memory on resume and every 10 s while visible |
| Battery saver on | "Battery saver is on" (F2.3) |
| Value unavailable | "Not reported by this phone", never blank or 0 |
| Charging | "Charging, 38 °C" icon + text |
| Hot (health class overheat) | `statusCaution` container + icon + "Phone reports overheating"; no advice beyond "Let it cool" |
| Elevated mode on | Chip "Elevated mode on" in top bar (tap -> Permission manager) |
| Empty history | Latest action card absent |
| No features in the build | "No features in this build yet." under the title (shell only, until the feature cards land) |
## Interaction and motion
Card tap uses container transform (fade with reduced motion). Live numbers crossfade; no count-up. No pull-to-refresh (data is live).
## Copy
Titles "Battery", "Memory", "Shortcuts". "2.9 GB available of 7.4 GB (reported)". Never "optimize" or "boost".
## Posture, flavor and ads
- Posture: `ux-flows.md` 6.4. Book: hero, Battery and Memory left, Shortcuts + Latest action right. Tabletop: hero on top, under a short app bar; at font scale 1.0 or below a slightly tall hero is drawn smaller to end above the fold; the rest scrolls in the bottom half. Kept on fold: scroll, open side pane; values are re-read.
- Flavor: `play` has the same cards; Access summary counts only existing accesses; no "Elevated mode on" chip.
- Ads: none on Home (banned, D13).
- A11y: each card is one focus target with a combined label ("Battery, 82 percent, charging, 38 degrees Celsius"); polite live region at most every 5 s; shortcuts are separate targets; at 200% cards grow vertically with no truncated values. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None (X8).
## Acceptance
Values equal Battery/Memory screens at the same moment (M); updates within 5 s of plug/unplug (I); no banned copy (U lint); no clipping at 360dp and 840dp at font scale 2.0 (M); previews for closed, flat, book, tabletop with simulated fold (U); no control in the safe zone (U); `play` Home has no elevated chip (U).
## Open questions
Show Wave B shortcuts on Home when L2 is on? Current default: no (Tools holds them).
