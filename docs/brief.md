# Phone Optimizer: Owner's Brief (source of truth for requirements gathering)

Captured 2026-11-27 from the user's message. Wording kept close to the original. This is input for Product & Research, not a PRD. Working title only; final name and trademark check come later.

## What it is
A minimal, offline-capable Android utility app (device care: cache, memory, battery, settings shortcuts, photo and storage cleanup), built as the factory's first pilot. It must also produce the factory's first reusable modules (see "Modules first"). Target: publish on Google Play, later monetize.

## Wanted features (owner's list)
1. **Per-app cache clearing:** select one or many apps and clear their caches in one go (clearing app by app by hand is painful).
2. **RAM booster:** stop background apps, but only where that is safe.
3. **Battery health:** show whatever battery health information the phone provides (owner's battery is degraded).
4. **Optimizer shortcuts:** direct access to the phone's optimization settings, e.g. lower screen refresh rate, turn off auto-brightness, set brightness to 20%, battery saver on, see which background apps are running and which can be turned off.
5. **Photo optimization:** find duplicate photos, large files and large items.
6. **Junk files:** random temporary files, logs, data dumps and leftovers that are not any app's cache.
7. **Home-screen widget:** one-tap actions such as clear RAM or clear cache.

## Product and UX requirements
- Minimal. Material 3 Expressive look. Works offline.
- Help (what the app does and how), Settings (permissions on/off, dark mode, basics), About (made by Shubham Bhattacharyya, his details).
- **Onboarding:** explain each needed permission/access and request it there. If the user skips one and later uses a feature that needs it, that feature prompts again.
- Sound, haptic feedback and other Android-native delight where tasteful.
- Responsive, including foldables.
- Good icon, color scheme, and everything Play needs (privacy policy, store listing info).

## Business
- Publish on Google Play.
- Later: ads (owner named Google Ads, AdSense, Meta; research must determine what is valid for an Android app), then a subscription/paywall for premium features. Design the app so these can be added cleanly.

## Modules first (factory goal)
The pilot should build reusable modules first (design system, onboarding/permissions, settings/help/about, haptics/sound, ads and billing abstractions, etc.) and then assemble the app from them with little raw app code, so future apps reuse the modules. Architect to decide module boundaries and where they live (repo strategy), after checking the registry.

## Constraints
Factory rules apply: feature branches, user approves merges and anything that publishes or spends, no secrets in repos, vet every dependency and SDK (ads and billing SDKs especially), Claude Pro budget limits. Device for testing: owner's physical phone only (Nothing Phone (1), Android 15). No emulator: foldable layouts need another verification route (Architect/QA to propose).

## Feasibility flags (UNVERIFIED, from background knowledge; Product & Research must confirm with sources before any promise is made in the PRD or in app copy)
- Third-party apps generally cannot clear other apps' caches or force-stop them on modern Android without special privileges. Possible routes: deep links into system App Info screens (user taps), privileges granted via adb or Shizuku-style tools (advanced mode), accessibility automation (heavily restricted on Play).
- "RAM booster" benefit is usually marginal and Android manages memory itself. Play enforces against deceptive performance claims for boosters/cleaners.
- Changing system settings: brightness and auto-brightness need the Modify System Settings special permission; battery saver, refresh rate and some others usually cannot be set by a normal app (deep links instead).
- Battery health data varies by device; the Android APIs may expose cycle count, temperature, voltage, charge counter, and sometimes state of health. Verify what the owner's phone reports.
- Broad file access (all files, installed-app lists, photo/video libraries) is restricted on Play and needs permission declarations; the photo picker and scoped storage are the preferred routes. Junk-file scanning of arbitrary storage may not be allowed.
- AdSense is for websites; in-app ads normally mean AdMob. Meta Audience Network status must be checked. Ads need user consent handling in some regions.
- New personal Play developer accounts have extra requirements (verification, closed testing with a minimum number of testers before production). Verify current numbers.

## Open questions for the owner (ask only when research needs them)
- Is an "advanced mode" using adb-granted or Shizuku-style privileges acceptable for the owner's own use if it cannot ship on Play?
- Priority order of the features if MVP must be smaller.
- Name, branding direction, and the personal details to show in About.
- Numbered items 5, 7, 9, 11, 13, 15 to 19 in the original message were blank. Anything intended there is not captured.
