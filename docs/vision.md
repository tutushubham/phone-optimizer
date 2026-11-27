# Phone Optimizer: Vision and MVP Recommendation

Author: Product & Research. Date: 2026-11-27. Based on `research/feasibility.md` and `research/monetization-and-policy.md` (read those for sources and `[K]` unverified tags). This is a recommendation; scope is the owner's decision.

## Owner decisions (2026-11-27, latest; supersede conflicting text below and in earlier docs)
- **Scope:** build every technically possible feature (build order = tiers below, not a ship/not-ship split). Personal sideload on the owner's phone first.
- **Libraries first :** reusable modules are built now as standalone, independently tested libraries; the pilot consumes them and finds their bugs. Replaces "monorepo, extract later" .
- **Play is a later decision, but structure must be ready:** every feature and permission is classified Play-safe or Play-problematic; problematic ones are removable from a `play` flavor (code, manifest, resources). The `play` flavor will carry ads (seam proven now, AdMob SDK added later after vetting and an account).
- **Foldable support from the start:** posture-aware layouts; tested later on an emulator and a real foldable (emulator install needs approval).
- **Approved:** Shizuku as a spike-only dependency; minSdk 31.
- **Still holds:** no fake "boost" or "clean X GB" claims. This applies on ad-supported screens too.
- Earlier working defaults superseded: "no ads" now applies to the `full` (personal) flavor only; the Play-only work (developer account, closed test, Data safety, listing, billing) stays deferred.
- Unanswered, defaults kept: one-off read-only cycle-count check in a debug build allowed; working title kept; About details later.

## Positioning
An honest, offline, ad-light "device care" app: it shows what the phone actually reports and shortcuts you to the system screens that matter. It does not pretend to speed up or clean the phone. Honesty is the differentiator in a category full of fake boosters, and it is also what Play review requires.

## What research changed from the brief
- Third-party apps cannot clear other apps' caches or stop other apps on Android 14+. A one-tap "RAM boost" or "clear all caches" cannot be honest on the Play build.
- Battery health: public API gives level, temperature, voltage, health class, charge counter and (API 34+) cycle count; no state-of-health percentage. On the owner's phone `dumpsys` showed no cycle count; whether the app can read one is untested.
- Whole-storage junk scans and installed-app inventories hit Play restricted permissions (All files access, QUERY_ALL_PACKAGES) that cleaner apps are not listed for.
- AdSense is not the in-app product; AdMob is (AdSense point rests on background knowledge).

## Recommended scope

### MVP (Play build, permission-light)
| Order | Feature | Truthful claim | Permissions |
|---|---|---|---|
| 1 | Battery health screen | "Shows what your phone reports: level, temperature, voltage, health status, charge counter, cycle count if available." Any capacity estimate labelled as an estimate. | none |
| 2 | Optimizer shortcuts | "One tap to the settings that save power": display (refresh rate, auto-brightness), battery saver, app battery and app lists. | none (deep links) |
| 3 | Home-screen widget | Battery status plus shortcut buttons (battery saver, display settings, open app). No "boost" button. | none |
| 4 | Cache and storage helper (guided) | "Shows your biggest apps and takes you to each one's storage screen to clear its cache." Guided one-by-one queue. | launcher-intent package query; usage access only if cache sizes prove necessary |
| 5 | Brightness presets (auto-brightness off, 20%) | User-initiated and reversible. | WRITE_SETTINGS (special, requested in onboarding) |
| 6 | Memory info (replaces "RAM booster") | "Shows RAM in use and free." No kill button. | none |

### Next (after MVP, decide per Play review outcome)
- Photo finder (duplicates, large photos): needs `READ_MEDIA_IMAGES` with declaration, approval uncertain; photo-picker mode is the fallback. Ship picker mode first, broad mode only if the declaration is accepted.

### Advanced build (not on Play; owner's own phone, Shizuku or adb)
Batch cache clear, force-stop background apps, junk/leftover scan. Separate build flavor sharing the same modules. Only if the owner accepts the support and maintenance cost.

### Do not build
"RAM booster" claims, fake scan results or warnings, accessibility-automated cleaning, anything labelled "boost" or "clean X GB" without measured numbers.

## Business path (summary)
Free app, AdMob behind an `Ads` abstraction with UMP consent, later a Play Billing subscription for premium (behind a `Billing` abstraction). No ads on widget or at launch. Needs: US$25 developer account (owner-only), 12 testers for 14 days of closed testing, privacy policy and Data safety form before first closed test, targetSdk 36.

## Decisions needed from the owner
1. **MVP scope:** approve items 1 to 6 above, or reorder/cut? (Recommend approving 1 to 3 as the firm core and 4 to 6 as included.)
2. **Advanced build:** do you want a sideload-only advanced build (Shizuku or adb) for batch cache clear and force-stop on your own phone, now, later, or never?
3. **Photo finder:** include in MVP with picker mode only, defer to after MVP, or drop?
4. **Honest-claims rule:** confirm the app will never use "boost/speed up/clean N GB" copy unless measured.
5. **Cycle count and design capacity:** confirm the Nothing Phone (1) design capacity; OK to run a one-off test build on your phone to see if cycle count is populated (this is a later engineering task)?
6. **Ads timing:** ads in v1 or after launch? (Recommendation: launch without ads, add after the first stable release, to keep the closed-test and review path simple.)
7. **Play account:** are you willing to create the developer account yourself (fee, ID, device verification) and recruit 12 testers? Needed before the Play track starts.
8. **Name and About:** final app name direction and personal details for About (owner supplies; trademark check later).
9. **Repo strategy input:** none needed from you now; the Architect issue (ai-factory#21) proposes it.

## Open items to close before the PRD (not blocking the scope decision)
Cycle-count populated on A063; design capacity; package-visibility and usage-access details; getRunningAppProcesses behavior on API 35; widget update limits; Play fee table; Deceptive Behavior wording for boosters; 2027 target API. See the `[K]` and UNVERIFIED tags in the research files.
