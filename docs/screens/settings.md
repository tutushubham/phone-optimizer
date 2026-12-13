# Screen: Settings (incl. Permission manager)
Req: X2, X3, X7, X10 | Access: L0 | Route: Settings tab
## Purpose
Appearance, haptics/sound, access management, history, help, about.
## Layout
Grouped `ListItem` list with section headers: **Appearance** (Theme: System/Light/Dark as radio sheet; "Use wallpaper colors" switch, Android 12+ only; needs a field that `prefs` `Settings` does not have yet), **Feedback** (Haptics switch, Sound switch; supporting text "Also follows your phone's touch feedback setting"), **Access** (Permission manager), **Data** (History, Clear history), **Info** (Help, About).
Medium+: list-detail layout (`ux-flows.md` 6.2): list left, detail right. Settings persist across restart (X3).
## Permission manager (sub-screen)
One `AccessStateCard` per access, ordered by need: Display settings access, Usage access, Elevated mode (Shizuku), Photos and videos, All files access. Each shows state, what it enables, what depends on it (feature names), actions, and system link.
| Access | States shown | Actions |
|---|---|---|
| Display settings (WRITE_SETTINGS) | On / Off | Open system screen; "What it does" |
| Usage access | On / Off (optional) | Open system screen |
| Elevated mode | Not installed / Installed, not running / Running, not allowed / On / Allowed but interrupted | Open Shizuku, Show steps, Allow, Check again |
| Photos and videos | All / Some photos only / Not allowed / Not allowed, Android won't ask again | Allow, Allow all, Open app settings |
| All files access | On / Off | Open system screen |
Each card is a `StateCard`: the card state picks colour and icon, the state label is the column "States shown", and the actions depend on the label. `AccessState` keeps its four values; the elevated and media providers, which live in the app, tell the finer cases apart.
| State shown | `AccessState` |
|---|---|
| On, All | Granted |
| Off, Not allowed, Some photos only, Installed but not running, Running but not allowed | Needed |
| Not installed | Unavailable |
| Allowed but interrupted, Android won't ask again | Blocked |

Top of screen: summary "3 of 5 on". Footer: `Run setup again`. Re-read on every resume; a revoked access shows "Turned off in system settings".
## States
| State | Behavior |
|---|---|
| Dynamic color unavailable (API under 31) | Switch hidden |
| Haptics switch off | No app haptics; system setting still honored when on |
| Sound switch on while system touch sounds off | Supporting text "Your phone's touch sounds are off, so nothing will play" |
| Advanced layer excluded from build | Elevated, Photos and All files cards absent |
| History cleared | Snackbar "History cleared" (no undo; stated in confirm dialog) |
| Shizuku API unavailable/crash | Card "Cannot check elevated mode" + Check again |
| Consent provider unavailable or offline (`play`) | `Ad choices` row shows "Could not load. Try again" and stays usable; ads stay off |
## Copy
Confirm clear history: "Delete the list of past actions? This cannot be undone. It does not change anything on your phone."
## Posture, flavor and ads
- Posture: tabletop: title and summary on top, list at the bottom. Kept: open section and scroll (also after process death); permission states re-read on resume.
- **Flavor `play`:** group **Privacy and ads** between Access and Data: `Ad choices` (opens the consent provider's privacy options form; if none is required in the region, a short sheet says so, see `ad-consent.md`) and `About ads` (plain text: what ads are shown, why they exist, how to change consent; AD8). The Permission manager lists only Display settings access and Usage access ("1 of 2 on"). `full` has no such group and no mention of ads.
- Ads: none in Settings (consent surface).
- A11y: switches have labels and state; radio group labelled; each card heading is a heading; buttons descriptive ("Open usage access settings"); state not by color alone; `Ad choices` and `About ads` are normal list rows with descriptive labels. Fold rules: `ux-flows.md` 6.3 (H5, H6) and 6.5.
## Events
None.
## Acceptance
Persist after restart (I, X3); permission states match system (M, X2); every state in the table is reachable by fake input in a screenshot test (U/I); `play` Settings reaches Ad choices in 2 taps (M); `full` Settings has no ad strings (U).
