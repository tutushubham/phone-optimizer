# Phone Optimizer: Requirements

Companion to `prd.md`. IDs are stable; each requirement is testable. "Denied" = the user declined or has not granted the access. Test types: U = unit, I = instrumented/on-device, M = manual on A063.
Evidence and sources: `research/feasibility.md` and `research/monetization-and-policy.md`. Mechanisms tagged **[spike]** are unproven on A063 and are proven by a spike before the feature is built.

## Access levels
| Level | Meaning |
|---|---|
| L0 | No permission |
| L1 | Normal/runtime or special permission granted in Settings (WRITE_SETTINGS, usage access, READ_MEDIA_IMAGES, All-files) |
| L2 | Elevated mode: Shizuku (or adb) running and permission granted to the app |

## F1 Battery health (Wave A, L0)
Story: as the owner, I see what my phone reports about its battery.
- F1.1 Shows level, charging status, temperature, voltage, health class, technology, charge counter. AC: values match `dumpsys battery` within normal drift on A063 (M).
- F1.2 Shows cycle count if `EXTRA_CYCLE_COUNT` is populated; otherwise "Not reported by this phone". AC: no number is shown when the API returns no value (U, M). [spike]
- F1.3 Any capacity estimate is labelled "estimate", explains how it is derived, and is hidden unless a design capacity is known. AC: no "health %" without a labelled method (U).
- F1.4 Refreshes while the screen is open. AC: updates within 5 s of a plug/unplug event (I).
- Permissions: none. Denied: n/a.

## F2 Optimizer shortcuts (Wave A, L0)
Story: one tap to the system screens that save power.
- F2.1 Buttons open: Display settings, Battery saver, All apps list, App battery usage/optimization list. AC: each opens the matching system screen on A063 or shows "not available on this phone" (M).
- F2.2 Missing target activity never crashes. AC: unit test with resolver returning null shows the fallback message (U).
- F2.3 Shows current state where readable without permission (battery saver on/off). AC: matches system state (M).
- F2.4 Does not claim to change refresh rate or battery saver itself. AC: copy review.
- Permissions: none. Denied: n/a.

## F3 Home-screen widget (Wave A, L0)
- F3.1 Widget shows battery level/status and shortcut buttons (battery saver screen, display settings, open app). AC: added on A063 home screen, buttons work (M).
- F3.2 Widget never shows "boost" or "clean" labels; Wave B actions may be added only when the underlying feature is available and L2 is active. AC: copy review.
- F3.3 Widget survives reboot and app update. AC: M.
- Permissions: none. Denied: n/a.

## F4 Cache (Wave A)
Story: clear cache with as little tapping as the phone allows.
In `full` (All files access; usage access optional):
- F4.5 One "Clear cache" action opens Android's `ACTION_CLEAR_APP_CACHE` dialog, only after a confirmation in the app that says cached files of other apps are removed. AC: no dialog without it (U).
- F4.6 Freed space is the measured drop in the shared-storage cache Android reports, never a free-space difference; without usage access it is "not measured". No promise of clearing all caches. AC: (U), copy review.
- F4.7 One History entry per run. AC: (U).

In `play`, the guided helper (L0 plus optional usage access):
- F4.1 Lists apps (launchable apps via launcher-intent query; no `QUERY_ALL_PACKAGES` in Wave A). AC: list matches the launcher on A063 (M).
- F4.2 Shows cache size per app only if available (usage access + storage stats); otherwise lists apps without sizes. AC: no size shown when unavailable (U). [spike]
- F4.3 Select apps, then a guided queue opens each app's App Info screen one by one with a "Next" action. AC: queue order respects selection; back/skip works (I, M).
- F4.4 Copy states honestly: "Opens each app's storage screen. You tap Clear cache." AC: copy review.
- Permissions (`play`): usage access (special, optional). Denied: list without sizes; queue still works.

## F5 Brightness presets (Wave A, L1)
- F5.1 Preset buttons: auto-brightness off, brightness 20 %, restore previous values. AC: values set and restored on A063 (M, U for mapping 20 % to the 1..255 range).
- F5.2 Stores the previous brightness and mode before changing; "Restore" returns them. AC: U.
- F5.3 Requests WRITE_SETTINGS in onboarding or on first use with an explanation; if denied, the button opens the grant screen. AC: M.
- Permissions: WRITE_SETTINGS (special). Denied: button deep-links to Display settings instead.

## F6 Memory info (Wave A, L0)
- F6.1 Shows total/available RAM from `ActivityManager.getMemoryInfo` and low-memory flag. AC: plausible vs `/proc/meminfo` via adb (M).
- F6.2 No kill/boost button on this screen; text explains Android manages memory itself. AC: copy review.
- Permissions: none.

## F7 Batch cache clear (Wave B, L2) [spike]
Story: clear caches of many apps in one go.
- F7.0 Spike: determine on A063 which shell route clears other apps' caches (candidate: package-manager cache trim), **whether it works per app or only for all apps at once**, and that it never deletes user data. Output: result recorded in the issue.
- F7.1 User selects apps (or "all by size"); a preview shows apps and estimated sizes; confirmation required. If F7.0 finds only an all-apps trim, there is no per-app selection: preview the total, confirm, trim all, and the owner is told before it is built. AC: no action without confirm (I).
- F7.2 Reports the measured freed space (before/after), not an estimate. AC: M.
- F7.3 Never uses any command that clears app data (not just cache). AC: code review plus test that blocks such commands (U).
- Permissions: Shizuku permission (L2). Denied/not running: show setup guide and fall back to the F4 guided queue.

## F8 Stop background apps (Wave B, L2) [spike]
- F8.0 Spike: confirm force-stop via elevated shell works on A063 and what restarts, and which list of apps can be shown (running processes through the shell, or recently used apps through usage access) and what that list can honestly be called.
- F8.1 Lists candidate apps (from the source F8.0 proves, named on screen), excludes a protected list (system UI, launcher, keyboard, phone/dialer, this app, and user-defined). AC: protected apps never offered (U).
- F8.2 Preview, confirm, then stop; shows which apps were stopped and a note that they may restart. AC: M.
- F8.3 Copy never promises faster performance or more free RAM; may show before/after available RAM as a measurement. AC: copy review.
- Permissions: L2. Denied: deep-link to the app's App Info (Force stop is one tap there).

## F9 Junk scan (Wave B, L1 or L2) [spike]
- F9.0 Spike: confirm what an All-files scan can see on A063 and which categories are real.
- F9.1 Scans: own cache/temp, empty folders, known temp/log patterns (.tmp, .log, thumbnails caches, leftover installer files) in shared storage. AC: findings are real files, each listed with path and size (M).
- F9.2 Uninstalled-app leftovers only where L2 or All-files access can see them; otherwise the category is hidden. AC: no empty "0 files found" claims presented as a clean bill of health (U).
- F9.3 Preview grouped by category, per-item or per-category deselect, confirmation before delete. AC: no deletion without confirm (I).
- F9.4 Never deletes inside other apps' private data; never deletes user media. AC: path allow-list test (U).
- Permissions: All-files access (special) and/or L2. Denied: reduced scan on a user-picked folder (SAF).

## F10 Photo finder (Wave B, L1)
- F10.0 Spike: measure hashing speed on A063; decides whether a persistent index (Room) is needed. [spike]
- F10.1 Finds exact duplicates (hash) and large photos/videos via MediaStore. AC: finds seeded duplicates on A063 (M, U for hashing).
- F10.2 Optionally detects near-duplicates (similar shots) and labels them "similar", never "identical". AC: copy review.
- F10.3 Compare view; user picks which to keep; delete uses the system delete-request dialog (trash where available). AC: no deletion without the system dialog (I).
- F10.4 Runs entirely on device; scan can be cancelled; handles large libraries without ANR. AC: scan of at least 5,000 images does not freeze the UI (M).
- Permissions: READ_MEDIA_IMAGES (and VIDEO for large videos). Denied: photo-picker mode (user selects a set to compare).

## F11 Large files (Wave B, L1)
- F11.1 Lists largest files (media via MediaStore; a folder the user picks; with All-files access, Downloads and other folders). Without All-files access an app does not see other apps' downloads ([media store](https://developer.android.com/training/data-storage/shared/media)). AC: sorted by size, paths shown (M).
- F11.2 Delete or open-in-system-viewer with confirmation. AC: confirm required (I).
- Permissions: READ_MEDIA_*, All-files (optional). All-files denied: media and a picked folder only. Media denied too: a picked folder only.

## X Cross-cutting
- X1 Onboarding: explains each access (what, why, what stops working if skipped), requests it there, can be skipped; a feature that needs a skipped access asks again at first use. AC: skip then use feature shows the prompt (I, M).
- X2 Permission manager screen in Settings: per-access state (granted/denied/not running for Shizuku), jump to system settings, and a guide to start Shizuku. AC: states match system (M).
- X3 Settings: dark mode (system/light/dark), haptics on/off, sound on/off, permission shortcuts. AC: persists across restart (I).
- X4 Help: what each feature does and its limits in plain language. AC: every feature has a Help entry (U).
- X5 About: app name, version, "Made by Shubham Bhattacharyya", contact details supplied by the owner. AC: shown; contact field filled before first install of a release build.
- X6 Design: Material 3 Expressive, minimal; adaptive layout using window size classes (compact, medium, expanded). AC: no clipped content at 360 dp and at 840 dp emulated widths (M). Foldable specifics are in section FD.
- X7 Haptics and sound: tasteful haptic on key confirmations and completion, optional sound; both respect Settings and system haptic setting. AC: M.
- X8 Offline and private: `full` flavor manifest has no `INTERNET` and no `AD_ID`; no analytics or network SDKs in any flavor. `play` flavor declares `INTERNET` and `AD_ID` only through the ads module, and no other network code exists. AC: merged-manifest check per flavor in CI (U).
- X9 Honest copy: all user-facing text avoids "boost", "speed up", "optimize performance", "clean N GB" unless tied to a measured value from this run. AC: a lint/grep check on string resources plus review (U).
- X10 Safety: every destructive or stopping action has preview, confirmation and a protected list; actions log a local history entry (what, when, result). AC: history screen lists the last actions (I).
- X11 Modularity: reusable modules follow section L; distribution splits follow section D.
- X12 Monetization hooks: ads follow section AD. Billing stays an interface plus a feature-entitlement flag with a no-op implementation; no billing dependency. AC: dependency check (U).
- X13 Performance: cold start under 1.5 s on A063; scans run off the main thread. AC: M plus a startup measurement.

## D Distribution flavors (owner decision 2026-11-27)
Classes: **PS** Play-safe (no restricted permission, expected to pass review); **PC** Play-conditional (needs a Play declaration, outcome uncertain: treat as removable); **PP** Play-problematic (likely rejected: `full` only). Classification is a working view from `research/`; Play review outcomes are not guaranteed. Location of each item in the code: `architecture.md` 5.1.

| Item | Class | Why (source in research) | In `play` flavor |
|---|---|---|---|
| F1 battery health | PS | public BatteryManager, no permission | yes |
| F2 shortcuts (deep links) | PS | no permission | yes |
| F3 widget (status/shortcuts) | PS | no permission | yes, no Wave B actions |
| F4 guided cache helper (launcher-intent query), `play` | PS | no QUERY_ALL_PACKAGES; usage access optional | yes (treat sizes as optional) |
| F4 clear cache (Android's dialog), `full` | PP | MANAGE_EXTERNAL_STORAGE | no |
| F5 brightness presets (WRITE_SETTINGS) | PS | user-granted special permission | yes, removable (declaration check open) |
| F6 memory info | PS | no permission | yes |
| F10 photo finder, picker mode | PS | Photo Picker, no broad permission | yes |
| F10 photo finder, whole library (READ_MEDIA_IMAGES) | PC | declaration must show picker is insufficient | removable |
| F11 large files, media and picked folder only | PC | READ_MEDIA_* | removable |
| F11 large files, All-files part | PP | MANAGE_EXTERNAL_STORAGE | no |
| F7 batch cache clear (Shizuku) | PP | elevated shell | no |
| F8 stop background apps (Shizuku) | PP | elevated shell, performance-claim risk | no |
| F9 junk scan (All-files or Shizuku) | PP | cleaner not a permitted All-files use | no |
| QUERY_ALL_PACKAGES, accessibility automation | PP | policy | never used |

- D1 Two flavors, `full` and `play`, built from the same code. AC: both assemble in CI (I).
- D2 All PP and PC code, manifest entries, resources and strings live in modules that the `play` flavor does not depend on; Play-safe features work with those modules absent (features degrade via the feature registry, not via `if` checks in Play-safe code). AC: `play` build compiles and runs Wave A with PP/PC modules excluded (I).
- D3 CI checks the merged `play` manifest and runtime classpath for banned permissions (`MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, `READ_MEDIA_*`, accessibility service, Shizuku) and fails on a hit. AC: CI job with a deliberate-violation test (U).
- D4 Strings in `play` contain no copy that mentions removed features (Help, onboarding, widget). AC: resource check (U).
- D5 The classification table is kept up to date when a feature or permission is added; a feature with no class fails CI. AC: registry test (U).

## L Libraries first
- L1 Each reusable module is an independently consumable library with its own artifact, public API vs internal split, and a README of its contract. AC: a sample app depends on the module without the pilot (I).
- L2 Each module has its own unit and UI tests and passes them standalone in CI, before the pilot uses it. AC: standalone CI job per module (I).
- L3 Modules are small and driven by feature needs; no module without a consumer in the pilot's first waves. AC: review against the build plan.
- L4 Defects found through the pilot are fixed in the module with a regression test in the module, not patched in the app. AC: PR checklist plus a module test per fix.
- L5 The pilot contains feature code and app identity only (no copies of module code). AC: dependency/duplication check (U).
- Repo layout and publishing (composite build, versions): `architecture.md` section 2.

## FD Foldable support (beyond window size classes)
- FD1 Posture-aware layouts: closed (phone), open flat (book/two-pane on medium and expanded widths), tabletop/half-opened (content on top, controls below) where relevant. AC: previews and screenshot tests for each posture on key screens (U).
- FD2 Two-pane (list-detail) for list-heavy screens (cache helper, junk scan, photo finder, large files, history) at medium and wider widths. AC: screenshot tests (U).
- FD3 State continuity across fold/unfold and rotation: selection, scroll position, in-progress scan, open dialog survive configuration and posture change. AC: instrumented test recreating the activity (I) and manual check on the emulator or foldable later (M).
- FD4 Nothing is placed across the hinge/fold area; essential controls stay reachable in every posture. AC: design spec review plus screenshots with a simulated fold (U).
- FD5 Ad slots (section AD) adapt to posture and width without shifting controls. AC: screenshots (U).
- FD6 Test plan: previews, screenshot tests and window-size tests on A063, and an emulator with a foldable profile; later a real foldable. The plan lists what each tier cannot cover. AC: plan in `testing-strategy.md` (owner of the doc: QA/Architect); tiers in `architecture.md` 7.2.

## AD Ads-ready
Applies to the `play` flavor; `full` shows no ads and has no ad code path.
- AD1 `Ads` contract in a library module (init-after-consent, load, show for slot types banner/native placeholder), with a no-op provider and a fake provider that renders a clearly labelled test ad. AC: swapping providers needs no change to feature code (U).
- AD2 Ad-slot composables with explicit slot positions in layouts, adapting to size and posture. AC: screenshots with fake provider (U).
- AD3 Placement rules enforced in code and tests: no ads on the widget, onboarding permission pages, destructive confirmations or progress/result screens of actions, or at launch; no interstitial before a first-time screen. AC: a registry of allowed slots; test fails on an ad in a banned context (U).
- AD4 No deceptive ads: slots are labelled "Ad", never styled as app controls or system warnings, spaced from tappable controls. AC: design review and screenshot test (U).
- AD5 Consent: a UMP-style consent step in `play` onboarding before any ad request; privacy-options entry in Settings. AC: ads never requested before consent state allows it (U with fake consent provider).
- AD6 `INTERNET` and `AD_ID` appear only in the ads module of `play` (see X8). The AdMob SDK is not added until vetted and an account exists; adding it touches only a new adapter module. AC: dependency check (U).
- AD7 Honest-claims rules (X9) cover ad-supported screens: ad copy sits outside the app's result figures; ads never appear inside or adjacent to a measured result in a way that implies endorsement. AC: design review.
- AD8 Settings explains ads plainly (what is shown, why, how to change consent). AC: copy review.

## Access summary
| Access | Features | Denied behavior |
|---|---|---|
| None | F1, F2, F3, F6 | n/a |
| WRITE_SETTINGS | F5 | Deep link to Display settings |
| Usage access (optional) | F4 sizes | List without sizes |
| Shizuku / adb (L2) | F7, F8, F9 (part) | Guide plus guided queue or App Info link |
| All-files access | F9, F11 (part) | SAF folder pick, media-only |
| READ_MEDIA_IMAGES/VIDEO | F10, F11 | Photo-picker mode, media-limited |

## Honest-claims reference
Allowed: "Shows what your phone reports", "Opens the system screen", "Freed 312 MB (measured)". Not allowed: "Boosts speed", "Frees RAM" as a promise, "Deep clean", "Your phone is at risk".

## Open questions
- Spikes (the [spike] items): F1.2 cycle count populated on A063; F4.2 cache sizes via usage access; F7.0 cache-trim shell route; F8.0 force-stop; F9.0 All-files scan scope; F10.0 hashing speed.
- X5: the owner's contact details are still to be supplied.
- Play review outcomes for PC items (READ_MEDIA_* declaration) and the Play stance on WRITE_SETTINGS (F5) and usage access (F4 sizes).
