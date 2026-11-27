# Screen: Brightness presets
Req: F5.1-F5.3 | Access: WRITE_SETTINGS | Route: Tools > Brightness
## Purpose
Set auto-brightness off and brightness 20 percent in one tap; restore previous values.
## Layout
- State card: "Auto-brightness: On/Off", "Brightness: 64%" (reported), second line "Setting 51 of 255".
- `ButtonGroup`: `Auto off`, `20%`, `Restore`. Optional stepped `Slider` (5% steps).
- `AccessStateCard` at top when display settings access is not granted.
## States
| State | Behavior |
|---|---|
| Access granted | Presets apply; Restore enabled only if a saved previous value exists |
| Access not granted | Presets stay tappable; first tap shows rationale sheet, then `ACTION_MANAGE_WRITE_SETTINGS`; link "Open Display settings" as fallback (F5.3) |
| Applied | Snackbar "Brightness set to 20%. Previous: 64%, auto on." with Restore |
| Restore without saved value | Disabled, "Nothing to restore" |
| App killed after apply | Previous values persisted (F5.2); Restore still works |
| Mode changed externally | State re-read on resume; saved values kept until Restore or a newer apply |
| Auto on and preset applied | Auto turned off first, then level; both shown in the state card |
## Interaction
Haptic `SegmentTick` on slider steps, `Confirm` on apply. No sound by default.
## Copy
"This changes your screen brightness. Restore puts it back." No claim of battery saved on this screen.
## Posture, flavor and ads
- Posture: book: state card left, presets right; tabletop: state card on top, presets and slider at the bottom (reachable by thumb). Kept on fold: slider drag; previous values are already persisted (F5.2).
- Flavor: identical in `full` and `play`, unless the screen is dropped from `play` (O3); then Tools and Help drop it and Shortcuts "Display settings" remains.
- Ads: none.
- A11y: slider exposes value text and adjustable steps; ButtonGroup items labelled by result ("Set brightness to 20 percent"); layout stable so Restore does not move after Apply; screen stays readable at 20%. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
Local history: "Brightness 64% auto on -> 20% auto off".
## Acceptance
Values set and restored on A063 (M); 20% mapping unit test (U); denied path opens Display settings (M).
## Open questions
- Whether the optional slider ships.
- Whether the screen is present in `play` (O3).
