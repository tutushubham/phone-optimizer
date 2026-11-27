# Screen: Home-screen widget
Req: F3.1-F3.3 | Access: L0 | Surface: app widget (Glance vs RemoteViews decided in ai-factory#21)
## Purpose
Battery level/status at a glance plus shortcut buttons: Battery saver screen, Display settings, Open app. No "boost" or "clean" control.
## Layout
- Resizable, default 4x2 cells; min 2x1 [A]. 4x2: level + status text + temperature, row of 3 icon buttons with labels. 2x1: level + status, one button (Open app). 4x1: level and 3 icon-only buttons.
- Colors follow wallpaper (dynamic color, Android 12+) with a static fallback; rounded corners from system widget radius; text from system font scale.
- Wave B actions may be added only when the feature is available and L2 is active (F3.2). Default: none.
## States
| State | Behavior |
|---|---|
| Normal | Level and status from last update |
| Stale data | Widget updates are limited by the system; shows "Updated 10:42" text so the age is honest [U on update limits] |
| Charging/Full | Icon + text, not color only |
| Target missing | Button opens the app with the fallback message |
| After reboot / app update | Widget re-renders on first update (F3.3) |
| Loading / first add | Placeholder with real last-known value or "Open the app once to start" |
| Elevated mode off | No difference; Wave B buttons absent |
## Interaction and motion
No animation. Tap = `PendingIntent`; no haptic from widget (system provides).
## Copy
Button labels: "Battery saver", "Display", "Open". Never "Boost", "Clean".
## A11y checks (A1-A6 plus)
Buttons 48dp minimum at all sizes (drop labels, not targets); each button has a content description with destination; contrast against any wallpaper uses system-provided container colors; text honors font scale up to the widget's size limit and truncates only the label, not the level.
## Events
None.
## Acceptance
Added on A063 home screen, buttons work, survives reboot and app update (M); copy review F3.2.
## Questions
Widget configuration screen needed? Default no.

## Posture, flavor and ads (ai-factory#60)
- Posture: not affected; the launcher may recreate it on fold/unfold or when moved between the cover and inner display, so the widget re-renders from its last known data and never shows a blank frame (F3.3).
- Flavor: identical in `full` and `play`; Wave B buttons only exist in `full` with elevated mode on. No wording about removed features.
- **Ads: never.** No ad, no consent UI, no ad label on the widget (banned context).
- Acceptance: added on both displays of a foldable later (M, not verified now).
