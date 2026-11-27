# Phone Optimizer: modules

Status: proposal. Layers, rules, flavors, ads seam and re-plan: `architecture.md`. Two repos: the **library repo** (`factory-android-libs`, name TBD, artifacts below) and the **app repo** (`phone-optimizer`). Modules are created just before their first consumer (build order in `architecture.md` section 11); tiny modules stay under about 300 lines each. Test types: U = JVM unit, UI = Robolectric/Compose on JVM, S = screenshot, C = contract suite, I = instrumented on A063, M = manual on A063 (via the `catalog` app for libraries). Every library module also has a README of its contract (L1) and a catalog screen.

Package convention: public contracts in the root package or `api`, implementation `internal` (`explicitApi()`), Compose in `ui`. Libraries are DI-agnostic (no Hilt/Koin); the app wires them.

## A. Library repo (reusable; must not know this app; each independently versioned and tested)
| Artifact | Layer | Responsibility / public API | Depends on | Tests | Plan |
|---|---|---|---|---|---|
| `model` (pure Kotlin) | L0 | `AccessId` (WriteSettings, UsageAccess, Media, AllFiles, Elevated), `AccessState`, `FeatureId`, `Measurement` (value + source + timestamp), `ActionResult`, `HistoryEntry` | none | U | LIB-0 |
| `designsystem` | L1 | **Boundary only; exact API reconciled with `design-system.md` in DOC-1.** `FactoryTheme`, tokens (color, type, shape, spacing, motion), components (cards, status row, permission card, empty state, meters, section header, preview list row, confirm dialog shell), preview annotations. **Package `adaptive`**: `AdaptiveInfo` (window size class + posture Standard/Book/Tabletop + hinge bounds/orientation/`isSeparating`), `rememberAdaptiveInfo()`, `LocalAdaptiveInfo`/`ProvideAdaptiveInfo`, `AdaptiveScaffold` (bar/rail, ad areas), `ListDetailLayout`, `TabletopLayout`, hinge-safe helpers. Wraps Compose Material 3 Adaptive and Jetpack WindowManager so screens never touch them directly | model, `window`, `material3-adaptive` | UI, S (size x posture matrix), U (`layoutFor`) | LIB-3, LIB-4 |
| `prefs` | L1 | Typed `SettingsRepository` on DataStore: theme mode, haptics on/off, sound on/off, onboarding state, ads consent-shown flag | model | U | LIB-5 |
| `device` | L1 | Read-only device info behind interfaces: `BatteryReader`, `MemoryReader`, `DisplayInfoReader`, `SystemScreens` (resolves settings intents; "not available" instead of crash) | model | U (fakes), I | LIB-5 |
| `feature-api` | L1 | `FeatureEntry` (id, title, icon, tier, `requiredAccess`, `premiumCapable`, **`distributionClass` PS/PC/PP**, nav contribution, home-card slot, help entries, optional widget action), `FeatureRegistry(entries)`, `Entitlements` + no-op | model | U | LIB-6 |
| `scan` (pure Kotlin) | L1 | Cancellable `Scanner` contract (Flow of progress), dispatcher rules, `PathPolicy` allow-list (never other apps' private data), byte formatting | model | U | LIB-12 (Wave B) |
| `ads-api` (pure Kotlin) | L1 | `AdsProvider`, `AdHandle`, `AdPlacement`, `AdContext`, `AdSlotPolicy`, `ConsentProvider`, `ConsentHost`, `NoOpAdsProvider`, `NoOpConsentProvider`, `AdsProviderContract` (test fixtures). No SDK, no manifest entries | none | U, C | LIB-10 |
| `haptics` | L2 | `Haptics` (confirm, success, warning) and `Sound`; honors Settings and system haptic setting | prefs | U, M | LIB-5 |
| `access` | L2 | `AccessProvider` contract (`id`, `state: Flow`, request/guide), `AccessManager(providers)`, L1 providers needing no restricted permission: WRITE_SETTINGS, usage access | model, device | U, C, I | LIB-8 |
| `safety` | L2 | X10 pipeline: `PlannedAction` -> `Preview` -> `Confirmation` -> execute -> `HistoryStore`; `ProtectedList`; history screen, confirm/preview UI | model, designsystem, prefs, haptics | U (no execute without confirm), UI, S | LIB-9 |
| `widgetkit` | L2 | Glance helpers: token bridge, standard layouts, update scheduling, deep-link action helper, `WidgetAction` extension point | designsystem (tokens), device | UI/S where possible, M | LIB-11 |
| `ads-ui` | L2 | `AdSlot`, `LocalAdsProvider`, `LocalAdRenderer`, `LocalAdContext`, `AdRenderer`, "Ad" label and spacing rules; geometry via the `designsystem` scaffold | designsystem, ads-api | UI, S | LIB-10 |
| `ads-fake` | L2 | `FakeAdsProvider`, `FakeConsentProvider` (scriptable, labelled "Test ad") | ads-ui | U, S | LIB-10 |
| `onboarding` | L3 | Onboarding flow and Permission Manager (X1, X2) driven by registered providers and each feature's `requiredAccess`; skip supported; re-prompt at first use; consent step slot | access, designsystem, prefs, feature-api | UI, S, M | LIB-8 |
| `settings` | L3 | Settings, Help, About (X3, X4, X5) and the privacy-options entry; content supplied by the app (`AboutInfo`, help from `FeatureEntry`) | prefs, designsystem, haptics, access, feature-api, ads-api | UI, S | LIB-9 |
| `ads-admob` | L3, **later** | AdMob adapter, UMP consent, `AdRenderer`. Manifest: `INTERNET`, `AD_ID`, app-id meta-data. Consumed only by the app's `playImplementation`. Not created now | ads-ui, AdMob/UMP SDKs | C (contract suite with test ad units) | LATER |
| `testing` (test-only) | n/a | Fakes, rules, `AdaptiveInfo` size x posture matrix, screenshot setup, `@PreviewAdaptive` | model, designsystem | n/a | LIB-0 stub, LIB-2, LIB-4 |
| `catalog` (sample app, not published) | n/a | One isolated screen per library using only its public API; manual test and screenshot gallery on A063; NoOp/Fake ads toggle | all | M | grows with each LIB issue |
| `build-logic` / `bom` | n/a | Convention plugins (library, compose, publish, explicit API, test), guard tasks; `bom` platform once 5 or more modules are stable | | | LIB-0, LIB-7 |

Removed or moved relative to the monorepo version: `core:monetization` is replaced by `ads-api`/`ads-ui`/`ads-fake` and `Entitlements` in `feature-api` (no Billing module until a paywall exists); `core:*` paths no longer exist (artifacts above); `:core:testing` is `testing`.

## B. App repo (`phone-optimizer`; feature code and app identity only)
### B1. Features (Wave A, Play-safe; depend on libraries only)
| Module | Req | Notes | Depends on | Tests | Plan |
|---|---|---|---|---|---|
| `:feature:battery` | F1 | `BatteryReader`; capacity estimate hidden without a known design capacity and labelled "estimate"; cycle count only when reported (API 34 guard) | device, designsystem, feature-api | U (no invented numbers), UI, S, M | WA-1 |
| `:feature:shortcuts` | F2 | Buttons via `SystemScreens`; fallback message when unresolved | device, designsystem, feature-api | U (null resolver), UI | WA-2 |
| `:feature:memory` | F6 | `MemoryReader`; no kill button | device, designsystem, feature-api | U, UI | WA-2 |
| `:feature:brightness` | F5 | Presets, previous values stored, WRITE_SETTINGS via `AccessManager`; removable from `play` in one line | access, device, safety, designsystem | U (20% mapping, restore), M | WA-3 |
| `:feature:cache-helper` | F4 | Launcher-intent app list (`<queries>` here, not QUERY_ALL_PACKAGES), optional usage-access sizes, guided queue, list-detail on medium+ | access, device, designsystem | U (queue order), I, M | WA-4 |
| `:feature:widget` | F3 | Battery widget + shortcut buttons using `widgetkit`; Wave B actions arrive through `WidgetAction` contributions (`full` only) | widgetkit, device, feature-api | M, U (state mapping) | WA-5 |
| `:feature:photo-finder` | F10 | Picker mode (PS): hashing, similar labelling, compare, system delete request | scan, designsystem, safety | U, M | WB-4 |

### B2. Advanced layer (`advanced/*`: PC or PP, `fullImplementation` only, never in `play`)
Nothing outside `advanced/*` and `:app` may depend on these. They plug in via `@IntoSet`. Manifest entries live in the module's own manifest and merge only into `full`. Promoting a PC module to `play` = change its `fullImplementation` to `implementation` and remove its permission from the banned list, after a Play declaration (owner decision).

| Module | Class | Responsibility | Manifest (merged only in `full`) | Depends on | Tests | Plan |
|---|---|---|---|---|---|---|
| `:advanced:elevated` | PP | `ElevatedShell` contract with **typed commands** (`TrimCaches`, `ForceStop`, ...; no free-form strings, `pm clear` impossible); Shizuku-backed impl (internal); `ElevatedAccessProvider` | Shizuku `ShizukuProvider` | model, access | U (allow-list, fake shell), I, M | WB-1 |
| `:advanced:restricted-access` | PP | Providers and `FileSource` impls for All-files, installed-app inventory | `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES` | model, scan, access | U, I | WB-3 |
| `:advanced:media-access` | PC | `READ_MEDIA_*` providers and MediaStore `FileSource`; library-wide photo scan and media listing parts | `READ_MEDIA_IMAGES/VIDEO` | model, scan, access | U, I | WB-4 |
| `:advanced:batch-cache` | PP | F7 | | elevated, restricted-access, safety, scan | U (blocks data-clearing commands), I, M | WB-2 |
| `:advanced:stop-apps` | PP | F8; protected list | | elevated, safety | U (protected apps never offered), M | WB-1 |
| `:advanced:junk-scan` | PP | F9; path allow-list | | restricted-access, elevated (optional), scan, safety | U (path policy), I, M | WB-3 |
| `:advanced:large-files` | PC (media/Downloads) + PP (All-files part) | F11 | | media-access, restricted-access, scan, safety | U, I | WB-5 |

### B3. Shell
| Module | Responsibility |
|---|---|
| `:app` | Application, `MainActivity` (resizable, no orientation lock), nav host, Hilt root, home from `FeatureRegistry`, supplies `AboutInfo`, flavors `full`/`play`, `src/full/FullBindings` (advanced modules, NoOp ads), `src/play/PlayBindings` (ads binding), base manifest with no `INTERNET` and no sensitive permission, signing config for personal sideload (no secrets in repo) |
| `build-logic` | Small convention plugins for the app and the guard tasks driven by the `distribution-policy` file (the library repo's `build-logic` is separate; duplication of a few plugin lines is accepted until it hurts) |

## Requirement coverage
X1, X2 `onboarding`; X3-X5 `settings`; X6 `designsystem` adaptive tests; X7 `haptics`; X8 library manifest guard + per-flavor merged-manifest check in the app; X9 string lint in both repos; X10 `safety`; X11 superseded by L and D (flavors, `advanced/*`); X12 superseded by AD (`ads-*`, `Entitlements`); X13 `scan` + startup measurement in `:app`; D1-D5 `architecture.md` section 5 and app CI; L1-L5 library repo structure and publishing; FD1-FD6 `designsystem` adaptive layer and verification tiers in `architecture.md` section 7; AD1-AD8 `ads-*` and flavor bindings.
