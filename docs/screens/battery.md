# Screen: Battery
Req: F1.1-F1.4 | Access: L0 | Route: Home > Battery
## Purpose
Show exactly what the phone reports about the battery; explain limits.
## Layout
- Header: a battery-shaped fill cell whose level is the real level, with the level as the large number, status ("Charging", "Discharging", "Full", "Not charging") and plug type (AC/USB/wireless) with icon and text; the surface ripples only while charging.
- Temperature tile: value and a line of the readings since the screen opened.
- Rows (label, value, `ProvenanceLabel` "Reported by phone"): Temperature (°C), Voltage (mV), Health (Good, Overheat, Dead, Over voltage, Failure, Cold, Unknown), Technology, Charge counter (mAh), Cycle count.
- Section "Capacity estimate" (see states). Section "About these numbers" (expandable, 3 lines).
- Medium: rows left, explainer right. Expanded: header + two columns.
## Components
Headline title (as Memory), plain rows (label above value, then `SourceLabel`, the library's `ProvenanceLabel`), `StateCard` for the health caution, `OutlinedCard` with a clickable heading and `AnimatedVisibility` for the explainer. A missing value has no source label.
## States
| State | Behavior |
|---|---|
| Normal | Live updates while visible (F1.4) |
| Loading | "Reading the battery" and the explainer; no values, no "Not reported" before the first reading |
| Cycle count not populated | "Cycle count: Not reported by this phone" (F1.2); never 0 |
| Cycle count populated | Number + "Reported by phone" |
| Design capacity unknown | Estimate section absent; one line "Capacity estimate is hidden because this phone does not report its design capacity" (F1.3). No percentage anywhere |
| Design capacity known (owner-supplied value) | "Estimate" section: value in mAh, `ProvenanceLabel` "Estimate", method text ("Charge counter divided by level; assumes a calibrated counter"), "May be wrong". No grade, no color verdict |
| Health overheat/cold/dead/over voltage/failure | `statusCaution` card with the phone's own word, icon and text, "This is what Android reports" |
| Unknown value | "Unknown" (health) or "Not reported" |
## Interaction and motion
Value changes crossfade. Level ring is static (level is real); no sweep animation.
## Copy
Units always. "Charge counter: 2,962 mAh (reported). This is the charge left, not the battery's capacity." Never "battery health 66%".
## Posture, flavor and ads
- Posture: book: header + rows left, explainer right. Tabletop: level/status header above the fold, rows below. Kept on fold: scroll, expanded "About these numbers".
- Flavor and ads: identical in both flavors; no ad (measured values).
- A11y: each row one focus item ("Temperature, 38 degrees Celsius, reported by phone"). Ring has text equivalent. Status never by color alone. Announce only level steps of 5% or status changes, at most every 5 s. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None.
## Acceptance
Values match `dumpsys battery` within drift (M, F1.1); no number when the API returns none (U, M); no health percentage without labelled method (U); updates in 5 s after plug/unplug (I); simulated tabletop screenshot has nothing across the fold (U).
## Open questions
Owner to confirm the A063 design capacity (the brief says 4500 mAh, unverified) and whether an estimate is wanted. Default: hidden.
