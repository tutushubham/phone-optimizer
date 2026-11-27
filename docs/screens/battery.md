# Screen: Battery
Req: F1.1-F1.4 | Access: L0 | Route: Home > Battery
## Purpose
Show exactly what the phone reports about the battery; explain limits.
## Layout
- Header: level (large), status ("Charging", "Discharging", "Full", "Not charging"), plug type (AC/USB/wireless) with icon and text.
- Rows (label, value, `ProvenanceLabel` "Reported by phone"): Temperature (°C), Voltage (mV), Health (Good, Overheat, Dead, Over voltage, Failure, Cold, Unknown), Technology, Charge counter (mAh), Cycle count.
- Section "Capacity estimate" (see states). Section "About these numbers" (expandable, 3 lines).
- Medium: rows left, explainer right. Expanded: header + two columns. Tabletop: header above hinge, rows below.
## Components
`MediumTopAppBar`, `ListItem`, `ProvenanceLabel`, `Card`, expandable section (`ListItem` + `AnimatedVisibility`).
## States
| State | Behavior |
|---|---|
| Normal | Live updates while visible (F1.4) |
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
## A11y checks (A1-A6 plus)
Each row one focus item ("Temperature, 38 degrees Celsius, reported by phone"). Ring has text equivalent. Status never by color alone. Announce only level steps of 5% or status changes, at most every 5 s.
## Events
None.
## Acceptance
Values match `dumpsys battery` within drift (M, F1.1); no number when the API returns none (U, M); no health percentage without labelled method (U); updates in 5 s after plug/unplug (I).
## Questions
Owner to confirm A063 design capacity (brief says 4500 mAh, unverified) and whether an estimate is wanted. Default: hidden.

## Posture, flavor and ads (ai-factory#60)
- Posture: book: header + rows left, explainer right. Tabletop: level/status header above the fold, rows below. Replaces the one-line "Tabletop" note in Layout.
- Kept on fold: scroll, expanded "About these numbers".
- Flavor and ads: identical in both flavors; no ad (measured values).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
- Acceptance: simulated tabletop screenshot has nothing across the fold (U).
