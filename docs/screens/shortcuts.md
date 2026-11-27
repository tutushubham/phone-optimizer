# Screen: Shortcuts (optimizer shortcuts)
Req: F2.1-F2.4 | Access: L0 | Route: Home shortcuts row; top of Tools
## Purpose
One tap to the system screens that save power. The app opens screens; the user makes the change.
## Layout
4 large rows (`ListItem`: leading icon, headline, supporting text, trailing arrow): Display settings, Battery saver, All apps, App battery usage. Medium+: 2x2 grid. Battery saver row shows state "On"/"Off" where readable (F2.3). Display shows no extra claim (no refresh rate claim).
## States
| State | Behavior |
|---|---|
| Target available | Opens system screen |
| Target missing (resolver null) | Inline "This phone has no screen for this"; row disabled after first failed tap; no crash (F2.2) |
| State unreadable | No state text (not "unknown") |
| Back from system screen | State re-read on resume |
## Copy
"Opens Display settings. You choose the refresh rate." Do not say "set" or "enable". No "optimize".
## A11y checks (A1-A6 plus)
Label includes destination ("Open Battery saver settings"). State text read by TalkBack. Whole row tappable, 48dp minimum.
## Events
None.
## Acceptance
Each opens the matching screen on A063 or shows fallback (M); resolver-null unit test (U); copy review F2.4.

## Posture, flavor and ads (ai-factory#60)
- Posture: Medium+: 2x2 grid, one column per pane in book; tabletop: title and battery saver state on top, four targets in the bottom half.
- Kept on fold: scroll; "disabled after failed tap" state.
- Flavor and ads: identical; no ad (control-dense).
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
