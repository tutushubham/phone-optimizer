# Screen: Home-screen widget
Req: F3.1-F3.3 | Access: L0 | Surface: Jetpack Glance app widget
## Purpose
Battery level/status at a glance plus shortcut buttons: Battery saver screen, Display settings, Open app. No "boost" or "clean" control.
## Layout
- Resizable, default 4x2 cells; min 2x1. 4x2: level, then `<state> · <temperature>` and `Updated <time>`, row of 3 icon buttons with labels. 2x1: level, state line, one button (Open app). 4x1: level and 3 icon-only buttons (no state or time). The layout is widgetkit's `StatusWidgetContent`; large text drops lines, then labels, before buttons.
- Colors follow the app palette, or the wallpaper when "Use wallpaper colors" is on; rounded corners from system widget radius; text from system font scale.
- Wave B actions may be added only when the feature is available and L2 is active (F3.2). Default: none.
## States
| State | Behavior |
|---|---|
| Normal | Level and status from last update |
| Stale data | Widget updates are limited by the system; shows "Updated 10:42" text so the age is honest |
| Charging/Full | In words: `Charging`, `Full`, `Not charging`, `On battery`; never color only |
| Target missing | The app opens and says `This phone does not have that settings screen.` |
| After reboot / app update | Widget re-renders on first update (F3.3) |
| Loading / first add | System loading layout, then the current values (the battery is readable without opening the app) |
| Value not reported | Left out; no level: `—` and `Battery level not available` |
| Elevated mode off | No difference; Wave B buttons absent |
## Interaction and motion
No animation. Tap = `PendingIntent`; no haptic from widget (system provides).
## Copy
Button labels: "Battery saver", "Display", "Open"; spoken: "Open battery saver settings", "Open display settings", "Open Phone Optimizer". Never "Boost", "Clean".
## Posture, flavor and ads
- Posture: not affected; the launcher may recreate it on fold/unfold or when moved between the cover and inner display, so the widget re-renders from its last known data and never shows a blank frame (F3.3).
- Flavor: identical in `full` and `play`; Wave B buttons only exist in `full` with elevated mode on. No wording about removed features.
- **Ads: never.** No ad, no consent UI, no ad label on the widget (banned context).
- A11y: buttons 48dp minimum at all sizes (drop labels, not targets); each button has a content description with destination; contrast against any wallpaper uses system-provided container colors; text honors font scale up to the widget's size limit and truncates only the label, not the level.
## Events
None.
## Acceptance
Added on A063 home screen, buttons work, survives reboot and app update (M); copy review F3.2; added on both displays of a foldable (M, later).
## Open questions
- Update limits (platform documentation, 2026-12-13): `updatePeriodMillis` is never under 30 minutes and WorkManager periodic work never under 15; Doze and app standby buckets may delay either. The widget asks every 30 minutes (widgetkit default) and shows when the level was read. Actual delay on A063 is not measured (M).
- Is a widget configuration screen needed? Current default: no.
