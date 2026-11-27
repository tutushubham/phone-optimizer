# Phone Optimizer: feasibility research (ai-factory#25, parent ai-factory#19)

Author: Product & Research. Date and source-access date for every URL: 2026-11-27. Target: Android 15 (API 35) device, targetSdk 36.
Tags: **[V]** = read on the cited page this session. **[K]** = background knowledge, NOT verified this session; confirm before any PRD or app-copy promise. Nothing here is a legal opinion on Play review outcomes.

Permission classes used: normal (manifest only) / special (user toggles in Settings) / declared (Play Console declaration) / shell (adb or Shizuku-style, advanced mode) / impossible.

## 1. Verdict summary

| # | Feature | Verdict | One-line reason |
|---|---|---|---|
| 1 | Per-app cache clearing | **With limits** (Play); batch only **advanced-only** | No public API clears another app's cache; Play build can only deep-link to App Info per app |
| 2 | RAM booster / stop background apps | **Do not build as "RAM booster"**; kill-others is **advanced-only** | Since Android 14 a third-party app can only kill its own processes; Play bans misleading performance claims |
| 3 | Battery health | **MVP** | Public API exposes level, temp, voltage, health class, charge counter, cycle count (API 34); no public state-of-health % |
| 4 | Optimizer settings shortcuts | **MVP** (deep links) + **with limits** (brightness) | Deep links need no permission; brightness needs the WRITE_SETTINGS special permission; battery saver and refresh rate are not settable |
| 5 | Duplicate / large photo finder | **With limits** | Needs READ_MEDIA_IMAGES with Play declaration, or photo-picker-only (weaker); deletion needs user confirm dialogs |
| 6 | Junk / temp file scan | **Advanced-only** (Play build: tiny scoped version) | Needs All-files access, which Play does not list for cleaners; Android/data of other apps is not reachable |
| 7 | Home-screen widget | **MVP** (as shortcut/status widget) | No permission; can only do what the app itself may do |

Recommended MVP candidates for owner scope decision: 3, 4, 7 (honest, permission-light), then 5 (with limits), then 1 (deep-link flow). Defer 2 and 6 to an advanced/sideload build.

## 2. Per-feature detail

### 2.1 Per-app cache clearing
| Aspect | Finding |
|---|---|
| Approaches | (a) Deep link per app: `Settings.ACTION_APPLICATION_DETAILS_SETTINGS` with `package:<name>`; user then taps Storage then Clear cache. (b) Clear only the app's own cache (`cacheDir`), trivial. (c) Advanced: Shizuku/adb-privileged call that trims or deletes other apps' caches. (d) Accessibility automation that taps through App Info: possible but see Play risk. |
| Permissions | (a) normal, none; guard for missing activity [V]. (b) none. (c) shell [K]. (d) special (accessibility service on). Showing other apps' cache sizes needs usage-access special permission plus package visibility [K]. |
| Cache clearing API | No documented public API for other apps; the privileged clear-cache permissions are not for third-party apps [K]. |
| Play risk | (a) low. Listing all installed apps: `QUERY_ALL_PACKAGES` is for core-purpose apps (device search, antivirus, file managers, browsers named) and needs a declaration; a cleaner is not named, and "a less broad method" works is an invalid use [V]. Launcher-intent `<queries>` visibility for launchable apps avoids it [K]. (d) high: AccessibilityService policy lists cleaners as ineligible for the accessibility-tool flag, requires in-app prominent disclosure, bans autonomous action, and needs a declaration with video [V]. |
| User-visible | Per app: open App Info, 3 to 4 taps, return. No "clear all in one go" on Play build. Cache regrows; freed space is small and temporary (explain honestly). |
| Verdict | With limits in Play build (guided one-by-one queue, largest apps first if sizes are available). Batch clear: advanced-only. Do not use accessibility automation. |

Sources: [Settings intents](https://developer.android.com/reference/android/provider/Settings) [V]; [QUERY_ALL_PACKAGES policy](https://support.google.com/googleplay/android-developer/answer/10158779) [V]; [AccessibilityService policy](https://support.google.com/googleplay/android-developer/answer/10964491) [V].

### 2.2 RAM booster / stop background apps
| Aspect | Finding |
|---|---|
| Approaches | (a) `ActivityManager.killBackgroundProcesses(pkg)` with `KILL_BACKGROUND_PROCESSES`. (b) Show memory info (`ActivityManager.getMemoryInfo`) read-only. (c) Advanced: `am force-stop` via adb/Shizuku [K]. (d) Deep link to App Info "Force stop" per app. |
| Permissions | (a) normal permission, but "On devices that run Android 14 or higher, third party applications can only use this API to kill their own processes" [V]. So on the target device it cannot stop other apps. (b) none. (c) shell [K]. |
| Listing running apps | `getRunningServices` is "no longer available to third party applications" since API 26 (returns caller's own only) [V]; `getRunningAppProcesses` is documented as intended for "building a user-facing process management UI" but other-app visibility has been limited since API 22 [K]. Usage-stats based "recent apps" needs the usage-access special permission [K]. |
| Play risk | Medium to high for any "RAM boost" claim. Policy: apps must not claim functions they cannot perform; must not imitate OS warnings; device-setting changes need user consent and reversibility [V]. The page does not name boosters; the application to them is our inference. |
| User-visible | Honest outcome: little or none on stock Android 15; killed apps restart and may cost battery [K]. Android already kills background processes under memory pressure (the doc describes the API as "the same as the kernel killing those processes to reclaim memory") [V]. |
| Verdict | Do not build a "RAM booster" claim. Possible honest alternative: a "Memory and background apps" info screen (RAM used/free, own process) plus per-app deep links to App Info; advanced-only kill via shell in a non-Play build. |

Sources: [ActivityManager](https://developer.android.com/reference/android/app/ActivityManager) [V]; [Play Deceptive Behavior](https://support.google.com/googleplay/android-developer/answer/9888077) [V].

### 2.3 Battery health
| Aspect | Finding |
|---|---|
| Approaches | Sticky `ACTION_BATTERY_CHANGED` broadcast plus `BatteryManager.getIntProperty/getLongProperty`. No receiver registration needed for a one-shot read. |
| Permissions | None (normal app) for everything below [K for "none"; the BatteryManager page lists no permission]. |
| Play risk | Low. Do not present an estimate as manufacturer-grade "health %". |
| Verdict | MVP. Show what the phone reports; label derived figures as estimates. |

Public API on the BatteryManager reference page [V] (https://developer.android.com/reference/android/os/BatteryManager):

| Item | API level | Notes |
|---|---|---|
| `EXTRA_HEALTH` | 1 | Health class constant (good, overheat, dead, etc.). |
| `EXTRA_TEMPERATURE`, `EXTRA_VOLTAGE`, `EXTRA_TECHNOLOGY`, `EXTRA_PRESENT`, level, plugged, status | 1 | Standard extras. |
| `BATTERY_PROPERTY_CHARGE_COUNTER` | 21 | "Battery capacity in microampere-hours." |
| `BATTERY_PROPERTY_CAPACITY`, `CURRENT_NOW`, `CURRENT_AVERAGE`, `ENERGY_COUNTER` | 21 | `getLongProperty` returns Long.MIN_VALUE if the platform does not provide it [V]. |
| `EXTRA_CYCLE_COUNT` | 34 | "Int value representing the battery charging cycle count." Whether the device populates it is OEM-dependent [K]. |
| `EXTRA_CHARGING_STATUS` | 34 [K for level] | Charging status extra; present on the page [V]. |
| State-of-health % | not found | No such constant appears in the fetched reference page [V]. A charging-policy value shows in `dumpsys` on this phone but is not in the public reference [V]; treat as non-public. |
| `BATTERY_CAPACITY_LEVEL_CRITICAL` | 36 | Newer constants exist at API 36; not needed for MVP. |

Owner's phone (Nothing Phone (1), model A063, Android 15, API 35) via read-only `adb shell dumpsys battery`, 2026-11-27, connected over USB. Battery facts only:

| Field | Value | Meaning | Normal-app route |
|---|---|---|---|
| level / scale | 99 / 100 | 99 % | `EXTRA_LEVEL` / `BATTERY_PROPERTY_CAPACITY` |
| status | 2 | Charging | `EXTRA_STATUS` |
| health | 2 | BATTERY_HEALTH_GOOD (class only, not a percentage) | `EXTRA_HEALTH` |
| present / technology | true / Li-ion | | `EXTRA_PRESENT`, `EXTRA_TECHNOLOGY` |
| voltage | 4489 mV | at 99 % while charging | `EXTRA_VOLTAGE` |
| temperature | 290 (tenths of degC) = 29.0 degC | | `EXTRA_TEMPERATURE` |
| charge counter | 2,962,064 uAh (about 2962 mAh) | remaining charge at 99 % | `BATTERY_PROPERTY_CHARGE_COUNTER` |
| max charging current / voltage | 1,600,000 uA / 5,000,000 uV | charger limits reported by the system | not in public API [K] |
| AC / USB / wireless powered | true / false / false | dumpsys reports "AC" while on the PC cable; unclear why | `EXTRA_PLUGGED` (device-reported) |
| Charging state / charging policy | 0 / 0 | Not public API | adb only |
| cycle count | **not shown** in dumpsys output | Unknown whether the API 34 extra is populated on this phone | Needs a test in a real app build |
| state of health | **not shown** | | no public API |
| `/sys/class/power_supply/battery/*` (cycle_count, charge_full, charge_full_design, etc.) | **Permission denied** for adb shell | cannot read capacity or design capacity | not available to normal apps either |

Interpretation (inference, unverified): remaining charge 2962 mAh at 99 % implies roughly 3.0 Ah full capacity. The Nothing Phone (1) design capacity is commonly quoted as 4500 mAh [K, not sourced], which would suggest about two thirds of design. This is a crude estimate: charge counter may be uncalibrated, and no design capacity is exposed, so the app must not state it as a health percentage without a calibrated method (for example a full discharge/charge session measurement as popular battery apps do [K]). Owner confirmation of design capacity needed. Re-check cycle count by a real app run on the phone (a later task; not done here per hard rules).

### 2.4 Optimizer settings shortcuts
| Setting (owner's list) | Route | Permission | Verdict |
|---|---|---|---|
| Display settings (refresh rate, auto-brightness) | `Settings.ACTION_DISPLAY_SETTINGS` deep link (API 1) [V] | none | MVP. Refresh-rate keys are not a documented public API (could not confirm; the visible Settings.System page had no mention) [K], so cannot be set by app. User toggles in system screen. |
| Auto-brightness off | `Settings.System.SCREEN_BRIGHTNESS_MODE` set to MANUAL (0) [V] | `WRITE_SETTINGS` special permission; app must declare it and the user must grant it via `ACTION_MANAGE_WRITE_SETTINGS` [V] | With limits. Needs an explicit onboarding step. |
| Brightness 20 % | `SCREEN_BRIGHTNESS` range 1 to 255 (20 % is about 51) [V]. Docs prefer `WindowManager.LayoutParams.screenBrightness` for per-window brightness [V] | `WRITE_SETTINGS` | With limits. System-wide value set; must be reversible and user-initiated (Play device-settings rule [V]). |
| Battery saver on | `Settings.ACTION_BATTERY_SAVER_SETTINGS` (API 22) opens the screen [V]. Enabling it programmatically is a system-only permission [K] | none for the deep link | MVP as deep link; read state with `PowerManager.isPowerSaveMode` [K]. |
| Which background apps run / can be stopped | No public list of other apps' processes (see 2.2); deep link to `ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS` (API 9) [V] and `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` (API 23) [V] | none | With limits: link out only. |
| Ignore battery optimization for own app | `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` needs a permission and the doc says most apps should not use it [V] | | Do not use. |

Play risk: low for deep links; a guard is needed because "a matching Activity may not exist on every device" [V]. OEM screens differ (Nothing OS), so test on the owner's phone.
Sources: [Settings](https://developer.android.com/reference/android/provider/Settings) [V]; [Settings.System](https://developer.android.com/reference/android/provider/Settings.System) [V]; [Play Deceptive Behavior](https://support.google.com/googleplay/android-developer/answer/9888077) [V].

### 2.5 Duplicate and large photo finder
| Aspect | Finding |
|---|---|
| Approaches | (a) MediaStore query over the user's images (needs READ_MEDIA_IMAGES); hash or perceptual-hash on device; group duplicates; user confirms delete via system delete-request dialog [K]. (b) Photo picker only: user selects images, app compares them; no broad permission. (c) Large files: MediaStore size sort (media) and Downloads via MediaStore. |
| Permissions | (a) `READ_MEDIA_IMAGES`/`READ_MEDIA_VIDEO` runtime permission (API 33+), Play declaration. Android 14 adds partial selected-photos access [K]. (b) none. |
| Play risk | Apps targeting API 33+ "may request READ_MEDIA_IMAGES and READ_MEDIA_VIDEO only when system pickers" cannot provide core functionality; gallery-style apps managing the whole library qualify; a declaration is required; compliance was mandatory from 2025-05-28 [V]. Whether a duplicate finder qualifies is an inference: it resembles a gallery-management use but must justify why the picker is insufficient, and review outcome is uncertain [V for the rule, inference for the outcome]. Photos are personal and sensitive data under User Data policy: privacy policy and on-device processing (offline) needed [V]. Fallback if denied: picker-based mode "if a user declines broad access, make a reasonable effort to keep the feature working" [V]. |
| User-visible | Scan time grows with library size; false positives for similar shots (bursts); must preview before delete; recoverable trash behavior is better than hard delete [K]. |
| Verdict | With limits: ship with READ_MEDIA_IMAGES only if the declaration is accepted; otherwise picker mode. No all-files access for this feature. |

Source: [Photo and video permissions policy](https://support.google.com/googleplay/android-developer/answer/14115180) [V].

### 2.6 Junk / temp file scan
| Aspect | Finding |
|---|---|
| Approaches | (a) Own app storage only (cache, temp). (b) SAF directory pick (`ACTION_OPEN_DOCUMENT_TREE`): user grants one folder; Android 11+ blocks root and Android/data subtrees [K]. (c) All-files access (`MANAGE_EXTERNAL_STORAGE`) scanning shared storage for logs, `.tmp`, empty folders, leftovers. (d) Advanced: shell access reaching other apps' data dirs [K]. |
| Permissions | (a) none. (b) user-granted per folder. (c) special permission + Play declaration. (d) shell. |
| Play risk | (c) high. Permitted core uses: file management, backup/restore, anti-virus, document management, on-device search, encryption, device migration. Cleaner/optimizer is not on the list; media access and user-selected file access are named invalid uses; MediaStore and SAF are the recommended alternatives [V]. Treat (c) as unlikely to be approved. |
| User-visible | On Play build, the scan can only find junk in folders the user picks or in MediaStore-visible files, so "leftovers of uninstalled apps" (corpse-finder style) is not reachable. Results will look thin; do not fake scan results (Play: no misleading claims, no imitating system warnings [V]). |
| Verdict | Advanced-only (non-Play build with all-files or shell). Play build: reduced "large files and Downloads" tool via SAF/MediaStore, or merge into 2.5. |

Source: [All files access policy](https://support.google.com/googleplay/android-developer/answer/10467955) [V].

### 2.7 Home-screen widget
| Aspect | Finding |
|---|---|
| Approaches | App widget via RemoteViews or Jetpack Glance (Compose-style) [V]. Widgets are "at-a-glance" views, gestures limited to touch and vertical swipe [V]. Control-widget type exists ("trigger them from the home screen without opening the app") [V]. Tap action = PendingIntent to open an app screen, a deep link into system Settings, or a broadcast to the app. |
| Permissions | None to provide a widget [K; not stated on the fetched overview page]. Actions inherit the limits of features 1 to 4: "clear RAM" or "clear cache" cannot be honest on a Play build (see 2.1, 2.2). |
| Play risk | Low for shortcut/status widget; same misleading-claims risk if a button is labeled "Boost". |
| User-visible | Battery level/health, shortcut buttons (battery saver screen, display settings, open app). Update frequency of the system-driven refresh is limited (about 30 minutes minimum for `updatePeriodMillis` [K]); real-time battery needs a broadcast-driven refresh [K]. |
| Verdict | MVP as a shortcut/status widget. One-tap clear actions only in advanced build. |

Source: [Widgets overview](https://developer.android.com/develop/ui/views/appwidgets/overview) [V]; [Glance](https://developer.android.com/develop/ui/compose/glance) [linked from page, not read].

## 3. Advanced mode (adb / Shizuku style)
| Item | Finding |
|---|---|
| Shizuku | "Lets normal apps call Android system APIs with adb or root privileges"; the server process must be started by root or adb (wireless debugging on Android 11+ [K]). License Apache-2.0; app name, icon and app ID are restricted. About 34.8k GitHub stars, active repo [V]. Source: https://github.com/RikkaApps/Shizuku |
| What it unlocks | Force-stop other apps, trim caches, batch cache clear, broader file scans [K, shell capability]. Not usable on Play without disclosure; apps that depend on it must still follow Play policy and not claim unshipped functions. |
| Cost | Restart after reboot, user setup friction, support burden. Recommended only as a separately built flavor for the owner's own phone if the owner accepts (open question in brief). |

## 4. Reference landscape (references only, no code copying)
| App | License | What to learn | Notes |
|---|---|---|---|
| SD Maid SE (d4rken-org) | GPL-3.0 [V] | Corpse finder, app cleaner, system cleaner filters, deduplicator; supports Root and ADB (Porter or Shizuku). On Play with a paid Pro upgrade; also F-Droid/GitHub [V]. https://github.com/d4rken-org/sdmaid-se | GPL-3.0: do not copy code into a closed or differently licensed app. Shows an honest tiered-access model. About 8.3k stars. |
| Shizuku (RikkaApps) | Apache-2.0 [V] | Privileged-access pattern, onboarding for adb start | See section 3. |
| Files by Google | Proprietary [K] | Play-compliant cleanup suggestions (junk, large files, duplicates) with system-granted access; Google-published | Not verified this session. |
| AccuBattery and similar battery apps | Proprietary [K] | Estimating capacity from charge sessions, charge-cycle stats | Not verified; do not copy claims. |
| Canta, App Manager (open source, Shizuku/adb users) | [K] likely GPL-3.0; not verified | Advanced app management UX | Verify licence and maintenance before any look. |

## 5. Risks and unverified items to close before the PRD
1. Whether `EXTRA_CYCLE_COUNT` is populated on A063 (needs a real-app test; adb gave no value).
2. Nothing Phone (1) design capacity (4500 mAh from memory) and whether any calibrated health figure is possible.
3. Refresh-rate keys and battery-saver toggling: confirmed only as "deep link" routes; programmatic setting [K].
4. Package visibility details (`<queries>`, `PACKAGE_USAGE_STATS`, StorageStatsManager for other apps' cache sizes): [K], not fetched.
5. Photo-library declaration acceptance for a duplicate finder: policy text fetched, outcome unknown.
6. `getRunningAppProcesses` exact behavior for other apps on API 35: [K].
7. Widget `updatePeriodMillis` minimum and "no permission needed": [K].
8. Not covered here (belongs to later research): ads/AdMob/consent, billing, new personal developer account testing requirements, store listing requirements.

## 6. Source list (accessed 2026-11-27)
- https://developer.android.com/reference/android/os/BatteryManager
- https://developer.android.com/reference/android/app/ActivityManager
- https://developer.android.com/reference/android/provider/Settings
- https://developer.android.com/reference/android/provider/Settings.System
- https://developer.android.com/develop/ui/views/appwidgets/overview
- https://support.google.com/googleplay/android-developer/answer/10158779 (QUERY_ALL_PACKAGES)
- https://support.google.com/googleplay/android-developer/answer/10467955 (All files access)
- https://support.google.com/googleplay/android-developer/answer/10964491 (AccessibilityService API)
- https://support.google.com/googleplay/android-developer/answer/14115180 (Photo and video permissions)
- https://support.google.com/googleplay/android-developer/answer/9888077 (Deceptive behavior, device settings)
- https://github.com/RikkaApps/Shizuku
- https://github.com/d4rken-org/sdmaid-se
- Owner's phone: read-only `adb shell dumpsys battery`, 2026-11-27 (no identifiers recorded).
