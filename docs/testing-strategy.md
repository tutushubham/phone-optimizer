# Phone Optimizer: testing strategy

Owner: QA Director with the Android Architect. Inputs: `requirements.md` (X, D, L, FD, AD), `architecture.md` (sections 7 and 8), `modules.md`, the official `testing-setup` and `adaptive` skills. Satisfies FD6.

## 1. Principles
- Verify at the cheapest tier that can catch the defect; move up a tier only for what the lower one cannot see (section 3).
- Libraries are tested standalone, in their own repo and CI, before the app uses them (L2). A defect found through the app is fixed in the library with a regression test there (L4).
- Every CI guard has a deliberate-violation test proving it fails when it should.
- Fakes first, mocks only where a fake is impossible (`mockk` is not installed unless clearly needed). Platform access sits behind small interfaces (`BatteryReader`, `SystemScreens`, `ElevatedShell`, `FileSource`) so logic runs on the JVM.
- Unit tests cover business logic only (view models, readers, scanners, policies, mappers). Composables, DI wiring and activities get no unit tests.
- A spike records its result (works / works with limits / failed) as an issue comment. A failed spike drops or reduces the feature; no test or screen fakes it.
- No number without a source is ever shown (X9). Tests assert "Not reported by this phone" when a reader returns nothing.

## 2. Test types
| Code | Type | Runs | Notes |
|---|---|---|---|
| U | JVM unit | `./gradlew test` | JUnit4, fakes, `Flow` assertions on injected dispatchers |
| UI | Compose behavior | JVM (Robolectric, `test` source set) | Semantic matchers first, `testTag` only if more than three matchers are needed; always verify state restoration |
| S | Screenshot | JVM | Compose Preview Screenshot Testing (official, experimental) through an AGP test suite. Applied to apps only: library UI is covered in `catalog`. Reference images are updated only after the owner has viewed the diffs |
| C | Contract suite | JVM | One reusable suite per contract (`AccessProvider`, `AdsProvider`, `ConsentProvider`, `FeatureEntry` registry) run against every implementation, fakes included |
| I | Instrumented | A063 or emulator | **Not in use yet**: no `androidTest` source exists. Until the first app feature that needs one adds it, every I check in this document is a manual check from the checklist on [#57](https://github.com/tutushubham/phone-optimizer/issues/57) |
| M | Manual | A063, `catalog` app for libraries | Checklist as a comment on the card; a check that has not run is listed there and the card stays in Testing. Used where no automated check exists (haptics, widget placement, system screens) |
| E2E | End to end | A063 | Manual until instrumented tests exist. Then about 5% of all tests: a few whole journeys; UI Automator only where system UI is involved |

Only the pure Kotlin library modules (`model`, `scan`) produce a JaCoCo coverage report. Android modules produce none, and coverage is not gated.

## 3. Verification tiers for layout, posture and fold (FD6)
| Tier | Technique | Covers | Cannot cover |
|---|---|---|---|
| T0 | Pure unit tests of `AdaptiveInfo.of` and `navigationFor(info)` over size x posture (`adaptiveMatrix`) | Width and height class, posture, bar or rail; ad-slot policy once ads exist | Rendering |
| T1 | Multi-preview `@PreviewAdaptive` (compact, medium, expanded; in `testing`). Postures are rendered by passing an `AdaptiveInfo` or fold provider. `android preview render` works but downloads about 340 MB on first use and no build step uses it | Visual review in the agent loop | Real posture events |
| T2 | Screenshot tests (S) with the matrix in section 4 | Clipping, overlap, ad-slot geometry, hinge avoidance with simulated bounds | Real hinge behavior, device cutouts |
| T3 | Robolectric + Compose tests with `@Config` size qualifiers and `DeviceConfigurationOverride`; `androidx.window:window-testing` `FoldingFeature` factories test the `FoldingFeature` to `Fold` mapping (`WindowFoldProviderTest`) and drive layouts through `MutableFoldProvider` | Posture changes recompose correctly, state restoration across recreation | The live path from `WindowInfoTracker` to `WindowFoldProvider` (the publisher rule does not work under Robolectric, #7; T5 covers it); manufacturer behavior |
| T4 | A063 (not foldable, API 35): instrumented activity-recreation test (FD3); `adb shell wm size` / `wm density` to widen the dp width toward medium and expanded, always restored afterwards | Real rendering at larger dp widths, performance | Hinge, posture |
| T5 | Emulator (allowed test target, owner 2026-12-22), API 35 `google_apis` x86_64, headless: AVD `factory-api35` (phone profile), and a Pixel Fold profile for posture (below) | Device checks over adb: permission grant and denial, system screens, `dumpsys battery` plug states, `wm size`, font scale, process death, widget placement, reboot and app update; on the foldable, the live fold path, Flat, Book, Tabletop and closed, and state across them | A physical hinge (angle, how a user holds it, crease), the fold bounds and posture mapping a real maker reports, vendor multi-window and cover-screen behavior, real timing and performance |
| T6 (later) | A real foldable, borrowed or bought by the owner (plan below) | All of the above on hardware: hinge, cutouts, thermal, performance | Other makers and form factors (a flip phone, a dual screen) than the one borrowed |

T0 to T5 need no new hardware; T6 comes later. Acceptance mapping: FD1, FD2, FD4, FD5 need T0 to T3, with the live posture path checked at T5 (results on VER-1 #33); FD3 needs T3 and T4, then T5 and T6; FD6 is this document. Residual risk is accepted until T5 and T6 are done.

**Foldable emulator.** Create the AVD from the `pixel_fold` device profile and delete it afterwards; it needs about 10 GB of free disk. Seen on API 35, 2026-12-23 (causes inferred):
- No folding feature is reported until `adb shell settings put global display_features 'fold-[1104,0,1104,1840]'` (the image's own bounds are 8 px taller than the display). Fold events then arrive some seconds after launch.
- Postures: `adb emu posture 1|2|3` with `adb emu sensor set hinge-angle0 0|90|180` (closed, half-opened, open); tabletop is half-opened with `user_rotation 1`.
- There are two displays, so `screencap` needs `-d <display id>` (`dumpsys SurfaceFlinger --display-id`).
- Do not use the generic "7.6in Foldable" profile: WindowManager stays Flat when the system is half-opened, so book and tabletop do not appear.

**Real foldable (T6).** One session on a borrowed or bought device, `fullDebug`, recording model, API level and commit:
1. Fold delivery: open, book, tabletop, closed, each reached without any setting changed, on first launch in that posture too.
2. Every screen in book and tabletop: nothing under the hinge or crease, essential controls reachable while the device stands on a table.
3. Move between the cover and inner displays with a selection, a scrolled list, an open confirmation, a running scan and a running guided queue (FD3).
4. Split screen and the maker's own multi-window modes; the widget on the cover screen if it offers one.
5. TalkBack reading order across two panes, start time, and touch near the hinge.

**Emulator or A063.** A check marked M or I may run on the emulator; its result names the target, API level and commit. It does not replace these, which still need the A063:
- battery, cycle-count, memory and cache values as this hardware reports them, and a real charger or cable;
- haptics, sound, and the brightness range and slider of the real panel;
- Nothing OS system screens behind shortcuts and permission requests, its launcher's widget and app list, and its background and battery restrictions on the widget;
- TalkBack, start time and performance.

A criterion that names the A063 stays open until the owner accepts the emulator result or it has run on the phone.

## 4. Screenshot matrix
Done now: `catalog` renders its library screens at 400, 610 and 900 dp wide, mostly one height each, with book and tabletop folds, and dark, RTL and font scale 2.0 variants of some; app screenshot tests exist for features that have a `screenshotTest` source set (battery, cache helper, memory, junk scan). Catalog screens that show live system values (device, access) have no reference images; Compose tests cover what they do. The rest of this section is the target for a screen or component when it is next touched.
The posture lab in the `catalog` app is the injection harness.
- Screen level, Standard posture: widths 400, 610, 900 dp x heights 400, 500, 1000 dp (the `testing-setup` matrix).
- Posture: book and tabletop at 610 and 900 dp wide, with simulated fold bounds and occlusion.
- Variations at 400 x 500: dark theme, font scale 2.0, RTL, and the `play` ad-slot states (fake creative, no creative, long label).
- Component level: each component in every state (default, disabled, locked, error, long text), in light and dark and at font scale 2.0 (design-system.md section 12, screens 3 to 6).
- Honest-claims and accessibility checks: the string lint (X9) over resources; touch targets of 48 dp; contrast table in the catalog (A1 to A6).

## 5. Plan per library module
Test types per module are in the Tests column of `modules.md`. Rules beyond that column:
| Module | Must be proven |
|---|---|
| `model`, `scan`, `feature-api` | U: value semantics, cancellation of a `Scanner`, `PathPolicy` never allows other apps' private data, registry requires a `distributionClass` |
| `designsystem` | S and UI for every component state; T0 matrix for `navigationFor`; the theme takes the app's color scheme, so no app branding is in the library; manifest has no permissions |
| `prefs`, `device` | U with fakes; `device` readers also I on A063; "not available" instead of a crash for unresolved settings intents |
| `haptics` | U for settings and system-haptic gating; M for feel |
| `access`, `onboarding` | C for `AccessProvider`; UI for skip and re-prompt at first use; consent step slot present only when supplied; I for WRITE_SETTINGS and usage-access state on A063 |
| `safety` | U: nothing executes without a confirmation, protected items never planned, history written once per action; UI and S for the preview and confirm sheet |
| `settings` | UI and S; Help content comes from registered entries; privacy-options entry hidden when no consent provider is present |
| `widgetkit` | U for state mapping; S where Glance previews allow; M for placement and the update-limit check |
| `ads-api`, `ads-ui`, `ads-fake` | C: every provider honors init-after-consent and never requests before consent allows (AD5); U and S: allowed-slot registry rejects the banned contexts (AD3); swapping NoOp and Fake needs no feature change (AD1) |
| `ads-admob` (later) | C with test ad units only; manifest diff shows `INTERNET` and `AD_ID` only here |
| `build-logic` | Each guard task has a passing and a deliberately violating fixture project |

## 6. Plan per app feature
| Feature | Required |
|---|---|
| F1 battery | U: no invented number, estimate hidden without design capacity and labelled when shown, cycle count only when reported (API 34 guard); S; M on A063 (spike F1.2) |
| F2 shortcuts, F6 memory | U with a null resolver and fake readers; UI |
| F3 widget | U state mapping; M on A063; update-limit check recorded |
| F4 cache helper | U for queue order; I for the launcher-intent list; UI at medium and wider widths for list-detail; spike F4.2 result recorded |
| F5 brightness | U for the 20% mapping and restore; M with the real WRITE_SETTINGS grant |
| F7 to F9 (spike first) | U: commands outside the typed allow-list do not compile or are rejected, `pm clear`-style data deletion impossible, protected apps never offered, path policy; I and M on A063 with Shizuku; spike result comment before any feature test |
| F10 photo finder | U for hashing and grouping, "similar" labelling; M on A063 for picker mode; Room I test only if Room is adopted |
| F11 large files | U, I with a seeded directory |
| Cross-cutting | UI for navigation (back goes to Home then exits, per-tab back stacks, no external deep links); E2E journeys: first launch to Home with every access skipped, battery, shortcut to a system screen, a cache-helper queue |

## 7. Plan per flavor
CI builds and tests both flavors on every change; a merged-manifest check per flavor runs after the Gradle merge.
| Check | `full` | `play` |
|---|---|---|
| `./gradlew build test lint ktlintCheck` | yes | yes |
| Manifest | no `INTERNET`, no `AD_ID`, no restricted permission outside `advanced/*` | none of the banned list; `INTERNET` and `AD_ID` only if `ads-admob` is present (later) |
| Runtime classpath | `advanced/*` present, NoOp ads | no `advanced/*`, no `ads-admob` until added, no ad SDK now |
| Feature registry test | every entry has a `distributionClass` | no PP entry; no PC entry until promoted |
| Resources | n/a | no mention of removed features (Shizuku, All-files, junk) |
| Ads and consent | none (NoOp) | fake provider and fake consent in `playDebug`: consent before any request, banned contexts reject slots, no shift of controls on posture change (FD5) |
| Device run on A063 | `fullDebug`: Wave A and Wave B journeys | `playDebug`: the Play-safe journeys and the consent step |
Each guard has a violation test (section 1).
