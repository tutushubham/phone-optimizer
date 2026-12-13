# Phone Optimizer: PRD

Author: Product & Research. Inputs: `brief.md`, `research/`. Detailed testable requirements: `requirements.md`. Status: scope and principles approved by the owner.

## Product
A personal, offline-first Android device-care app for the owner's Nothing Phone (1) (Android 15, API 35), sideloaded first. Google Play is a later decision, but the structure must allow a Play flavor (without Play-problematic features, with ads) at no rewrite cost. Working title: Phone Optimizer. It shows what the phone really reports, shortcuts to the system settings that save power, and does cleanup actions that are technically possible, using elevated access (Shizuku or adb) where the OS requires it.

## Positioning
An honest, offline, ad-light "device care" app: it shows what the phone actually reports and shortcuts you to the system screens that matter. It does not pretend to speed up or clean the phone. Honesty is the differentiator in a category full of fake boosters, and it is what Play review requires.

## What the research established
- Third-party apps cannot clear other apps' caches or stop other apps on Android 14+ without elevated access; a one-tap "RAM boost" or "clear all caches" cannot be honest on the Play build.
- Battery health: the public API gives level, temperature, voltage, health class, charge counter and (API 34+) cycle count; there is no state-of-health percentage. `dumpsys` on the owner's phone showed no cycle count.
- Whole-storage junk scans and installed-app inventories need Play restricted permissions (All files access, `QUERY_ALL_PACKAGES`) that cleaner apps are not listed for.
- AdMob, not AdSense, is the in-app ad product.
Sources and unverified items: `research/feasibility.md`, `research/monetization-and-policy.md`.

## User
One user (the owner). Technical, wants control, wants every possible feature, accepts setup steps (such as starting Shizuku). Success is the app being useful on this phone every week, not store metrics.

## Principles
1. **Honest.** Numbers come from the device. No fake scan results, fake warnings, or "boost" claims. Where a feature cannot work, the app says so and offers the system screen instead.
2. **Tiered access.** Core features need no special access. Advanced features need a visible, user-enabled elevated mode and show their state clearly.
3. **Safe by default.** Anything that deletes or stops something previews first, asks for confirmation, protects critical apps/files, and is reversible where Android allows.
4. **Distribution flavors.** Two flavors: `full` (personal, all features, no network) and `play` (Play-safe features only, ads). Every feature and permission is classified (see `requirements.md` section D); Play-problematic ones are removable without touching Play-safe features.
5. **Libraries first.** Reusable modules (design system, access/onboarding, settings/help/about, haptics/sound, safety/scan, widget kit, ads and consent contracts, and similar) exist as standalone, independently tested libraries before the app uses them. The pilot is the consumer that finds module bugs; fixes go into the modules. Modules stay small and are driven by what the features need.
6. **Foldable from the start.** Layouts are posture-aware (not only window size classes); state survives fold/unfold.
7. **Ads-ready.** The `play` flavor will show ads. The seam (contract, slots, consent flow, placement rules) is built and proven now with no ad SDK.

## Scope (build order; all in scope)
| Wave | Feature | Access |
|---|---|---|
| A (no special access) | F1 Battery health, F2 Optimizer shortcuts, F3 Home-screen widget, F4 Guided cache helper, F5 Brightness presets, F6 Memory info | none, or WRITE_SETTINGS for F5 |
| B (advanced layer) | F7 Batch cache clear, F8 Stop background apps, F9 Junk scan, F10 Photo finder (duplicates, large), F11 Large files | Shizuku/adb, All-files access, READ_MEDIA_IMAGES |
| Cross-cutting | Onboarding, permission manager, Settings, Help, About, haptics/sound, foldable-ready adaptive layout, ad seam | n/a |

What the user sees in F8 depends on spike F8.0: Android gives no public list of other apps' processes, so until the spike proves a source there is no promise of a "running in the background" list. The screen names where its list comes from.

Flavor classification of each feature: `requirements.md` section D. In short: F1, F2, F3, F4, F6 and F10 (picker mode) are Play-safe; F5 is Play-safe pending a declaration check; F7, F8, F9, F11 broad access and F10 broad library access are Play-problematic or Play-conditional and live only in `full` (or are removable).

Wave B mechanisms are not proven on this phone yet. Each Wave B feature starts with a short spike (feasible / not feasible on A063) before full build; a failed spike is recorded and the feature is dropped or reduced, not faked.

## Non-goals
- Publishing on Google Play now (store listing, Data safety form, closed test, developer account). It stays a later decision; the structure must be ready.
- Adding an ad or billing SDK now (the AdMob adapter comes later, after vetting and an account). The ad seam is in scope; accounts, cloud sync, analytics and crash-reporting SDKs are not.
- Root-only features; features needing a custom ROM.
- Any "RAM boost", "speed up", "clean X GB" claim without a measured figure.
- Cloning or copying code/UI of reference apps (SD Maid SE is GPL-3.0).
- Support for other devices as a goal (it should not crash on them, but only A063 is verified).

## Success metrics (single-user, measurable)
- Every F-feature has a recorded result on A063: works / works with limits / spike failed.
- Wave A runs with zero special access (except F5's WRITE_SETTINGS).
- Cold start under 1.5 s on A063 (template app was about 1 s).
- `full` flavor manifest has no `INTERNET` permission; in `play`, `INTERNET` and `AD_ID` appear only through the ads module.
- Every reusable module passes its own tests and runs in its sample app without the pilot.
- A `play` build compiles and runs the Play-safe features with all Play-problematic modules excluded, and CI proves it.
- Layouts pass foldable posture previews/screenshot tests now; emulator and real-foldable runs later.
- 0 crashes in a 1-week personal-use period after Wave A is installed.
- Every deletion/stop action shows a preview and requires confirmation (verified by test per requirement).

## Privacy and policy requirements
- `full` flavor: no `INTERNET` permission, no data leaves the device, no analytics. `play` flavor: network only for ads (consent first); still no analytics or accounts.
- Each permission is requested in context with an explanation (doubles as Play prominent disclosure if a Play flavor is built).
- Restricted permissions (`MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES`, `READ_MEDIA_IMAGES`, Shizuku) live in modules the `play` flavor does not include.
- App copy reviewed against `research/` (no claims beyond what the device reports).
- Privacy policy, Data safety form and UMP consent copy: deferred with Play publishing, but the consent flow and ad disclosure slots exist in onboarding now.

## Ads-ready and monetization (seam now, SDK later)
- `Ads` and consent contracts, ad-slot composables (adapt to window size and fold posture), a no-op provider and a fake provider that proves the swap. No ad SDK in any build yet.
- Placement rules (from `research/monetization-and-policy.md`): never on the widget, onboarding permission pages, destructive confirmations or at launch; no ad that imitates app UI or system warnings; ad-supported screens keep the honest-claims rules.
- UMP consent step in onboarding for `play`; `INTERNET` and `AD_ID` only in `play`.
- AdMob adapter added later, only to `play`, after SDK vetting and a developer/AdMob account (owner actions).
- Billing: interface and feature-entitlement flag only (no-op). Play Billing vs RevenueCat stays deferred.

## Risks
| Risk | Mitigation |
|---|---|
| Shizuku or shell cache/stop commands behave differently on Nothing OS | Spike first; fall back to system-screen deep links |
| Force-stop or delete harms the phone | Protected lists, preview, confirm, no `pm clear`-style data deletion ever |
| Cycle count not exposed by the phone | Show "not reported by this phone"; no invented figure |
| Foldable layouts unverifiable | Use window size classes; verification route proposed by Architect/QA |
| Shizuku adds third-party code | Spike-only dependency, approved by the owner; typed command allow-list; lives only in the removable advanced module |
| Libraries-first upfront cost before visible features | Keep modules small and feature-driven; no speculative modules; sample apps stay minimal |
| Ads change the calm, honest feel of the app | Placement and honest-claims rules apply to ad screens; ads only in `play` |
| Foldable behavior unverified until an emulator and a real foldable exist | Posture-aware design now, previews/screenshot tests now, device tests later |

## Open questions
Resolve in spikes: cycle-count availability on A063; design battery capacity; package visibility and cache-size access; `getRunningAppProcesses` behavior; widget update limits. Owner input: final app name (working title kept) and About details; whether a one-off read-only cycle-count check in a debug build is allowed (default: allowed).

## Owner approvals still needed
1. Emulator install when foldable verification starts (about 1-2 GB).
