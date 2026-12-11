# Screen: Shortcuts (optimizer shortcuts)
Req: F2.1-F2.4 | Access: L0 | Route: Home shortcuts row; top of Tools
## Purpose
One tap to the system screens that save power. The app opens screens; the user makes the change.
## Layout
Supporting text per row: Display "Opens Display settings. You choose the refresh rate.", Battery saver "Opens Battery saver settings", All apps "Opens the list of installed apps", App battery usage "Opens battery settings for each app". Home card: title "Shortcuts" with the four names, tap opens this screen.
4 large rows (`ListItem`: leading icon, headline, supporting text, trailing arrow): Display settings, Battery saver, All apps, App battery usage. Medium+: 2x2 grid. Battery saver row shows state "On"/"Off" where readable (F2.3). Display shows no extra claim (no refresh rate claim).
## States
| State | Behavior |
|---|---|
| Target available | Opens system screen |
| Target missing (open fails) | Supporting text becomes "Not available on this phone"; row disabled after the failed tap; no crash (F2.2) |
| State unreadable | No state text (not "unknown") |
| Back from system screen | State re-read on resume |
## Copy
"Opens Display settings. You choose the refresh rate." Do not say "set" or "enable". No "optimize".
## Posture, flavor and ads
- Posture: book: one column per pane (2x2 grid on Medium+); tabletop: title and battery saver state on top, four targets in the bottom half. Kept on fold: scroll; "disabled after failed tap" state.
- Flavor and ads: identical; no ad (control-dense).
- A11y: each row is one focus target whose merged text starts with the spoken words: headline, then state ("Battery saver, On, Opens Battery saver settings"), no parent contentDescription; after a failed tap it reads "Not available on this phone" and is announced disabled; whole row tappable, 48dp minimum. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None.
## Acceptance
Each opens the matching screen on A063 or shows fallback (M); resolver-null unit test (U); copy review F2.4.
