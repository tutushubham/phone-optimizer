# Phone Optimizer: modules

Status: the owner approved the layout and the plan. Layers, dependency rules, flavors, ads seam and the adaptive layer: `architecture.md`. Two repos: the **library repo** (`android-libs`, artifacts below, Maven group `io.github.tutushubham`) and the **app repo** (`phone-optimizer`). Modules are created just before their first consumer; tiny modules stay under about 300 lines each. Deferred until a feature card needs them, after v0.1 is in use (`architecture.md` section 1): `scan`, `ads-api`, `ads-ui`, `ads-fake`, `widgetkit`, `onboarding` and the access disclosure. Test types: U = JVM unit, UI = Robolectric/Compose on JVM, S = screenshot, C = contract suite, I = instrumented on A063, M = manual on A063 (via the `catalog` app for libraries). Every library module also has a README of its contract (L1) and a catalog screen.

Package convention: public contracts in the root package or `api`, implementation `internal` (`explicitApi()`), Compose in `ui`. Libraries are DI-agnostic (no Hilt/Koin); the app wires them.

## A. Library repo (reusable; must not know this app; each independently versioned and tested)
| Artifact | Layer | Responsibility / public API | Depends on | Tests |
|---|---|---|---|---|
| `model` (pure Kotlin) | L0 | `AccessId` (WriteSettings, UsageAccess, Media, AllFiles, Elevated), `AccessState`, `FeatureId`, `Measurement` (value + source + timestamp), `ActionResult`, `HistoryEntry` | none | U |
| `designsystem` | L1 | Design language: `design-system.md`. API (section 11.3 there): `DsTheme`; tokens (color, type, shape, spacing, motion, status roles); components `StateCard`, `SelectableList`, `ConfirmSheet`, `ResultCard`, `SourceLabel`, `LockedBadge`, `EmptyState`, `AdSlotFrame`; preview annotations. **Package `adaptive`** (`architecture.md` 7.1; `design-system.md` 13): `AdaptiveInfo`, `rememberAdaptiveInfo()`, `LocalAdaptiveInfo`/`ProvideAdaptiveInfo`, `AdaptiveScaffold`, `HingeSafe`, `TwoPane`, `TabletopLayout`. List-detail navigation is not a component: the app uses Navigation 3 scene strategies. Wraps Compose Material 3 Adaptive and Jetpack WindowManager so screens never touch them directly | model, `window`, `material3-adaptive` | UI, S (size x posture matrix), U (`layoutFor`) |
| `prefs` | L1 | Typed `SettingsRepository` on DataStore: theme mode, haptics on/off, sound on/off, onboarding state, ads consent-shown flag | model | U |
| `device` | L1 | Read-only device info behind interfaces: `BatteryReader`, `MemoryReader`, `DisplayInfoReader`, `SystemScreens` (resolves settings intents; "not available" instead of crash) | model | U (fakes), I |
| `feature-api` | L1 | `FeatureEntry` (id, title, icon, tier, `requiredAccess`, `premiumCapable`, **`distributionClass` PS/PC/PP**, nav contribution, home-card slot, help entries, optional widget action), `FeatureRegistry(entries)`, `Entitlements` + no-op | model | U |
| `scan` (pure Kotlin) | L1 | **Deferred.** Cancellable `Scanner` contract (Flow of progress), dispatcher rules, `PathPolicy` allow-list (never other apps' private data), byte formatting | model | U |
| `ads-api` (pure Kotlin) | L1 | **Deferred.** Ads and consent contracts, NoOp providers, `AdsProviderContract` (test fixtures); `architecture.md` 6.1. No SDK, no manifest entries | none | U, C |
| `haptics` | L2 | `Haptics` (toggle, confirm, reject, segment tick, long press) and `Sound` (completion); honors Settings and system settings | prefs | U, M |
| `access` | L2 | `AccessProvider` contract (`id`, `state: Flow`, request/guide), `AccessManager(providers)`, L1 providers needing no restricted permission: WRITE_SETTINGS, usage access | model, device | U, C, I |
| `safety` | L2 | X10 pipeline: `PlannedAction` -> `Preview` -> `Confirmation` -> execute -> `HistoryStore`; `ProtectedList`; history screen, confirm/preview UI | model, designsystem, prefs, haptics | U (no execute without confirm), UI, S |
| `widgetkit` | L2 | **Deferred.** Glance helpers: token bridge, standard layouts, update scheduling, deep-link action helper, `WidgetAction` extension point | designsystem (tokens), device | UI/S where possible, M |
| `ads-ui` | L2 | **Deferred.** `AdSlot`, local providers, `AdRenderer`, "Ad" label and spacing rules; frame via `AdSlotFrame`, geometry via the adaptive scaffold; `architecture.md` 6.1 | designsystem, ads-api | UI, S |
| `ads-fake` | L2 | **Deferred.** `FakeAdsProvider`, `FakeConsentProvider` (scriptable, labelled "Test ad"); `architecture.md` 6.1 | ads-ui | U, S |
| `onboarding` | L3 | **Deferred**; until then a feature asks for its access at first use. Onboarding flow and Permission Manager (X1, X2) driven by registered providers and each feature's `requiredAccess`; skip supported; re-prompt at first use; consent step slot | access, designsystem, prefs, feature-api | UI, S, M |
| `settings` | L3 | Settings, Help, About (X3, X4, X5) and the privacy-options entry; content supplied by the app (`AboutInfo`, help from `FeatureEntry`) | prefs, designsystem, haptics, access, feature-api, ads-api | UI, S |
| `ads-admob` | L3, **later** | AdMob adapter, UMP consent, `AdRenderer`; `architecture.md` 6.1 and 6.4. Consumed only by the app's `playImplementation`. Not created yet | ads-ui, AdMob/UMP SDKs | C (contract suite with test ad units) |
| `testing` (test-only) | n/a | Fakes, rules, `AdaptiveInfo` size x posture matrix, screenshot setup, `@PreviewAdaptive` | model, designsystem | n/a |
| `catalog` (sample app, not published) | n/a | One isolated screen per library using only its public API; manual test and screenshot gallery on A063; NoOp/Fake ads toggle | all | M |
| `build-logic` / `bom` | n/a | Convention plugins (library, compose, publish, explicit API, test), guard tasks; `bom` platform once 5 or more modules are stable | | |

There is no Billing module until a paywall exists; `Entitlements` in `feature-api` covers feature gating.

## B. App repo (`phone-optimizer`; feature code and app identity only)
### B1. Features (Play-safe; depend on libraries only)
| Module | Req | Notes | Depends on | Tests |
|---|---|---|---|---|
| `:feature:battery` | F1 | `BatteryReader`; capacity estimate hidden without a known design capacity and labelled "estimate"; cycle count only when reported (API 34 guard) | device, designsystem, feature-api | U (no invented numbers), UI, S, M |
| `:feature:shortcuts` | F2 | Buttons via `SystemScreens`; fallback message when unresolved | device, designsystem, feature-api | U (null resolver), UI |
| `:feature:memory` | F6 | `MemoryReader`; no kill button | device, designsystem, feature-api | U, UI |
| `:feature:brightness` | F5 | Presets, previous values stored, WRITE_SETTINGS via `AccessManager`; removable from `play` in one line | access, device, designsystem | U (20% mapping, restore), M |
| `:feature:cache-helper` | F4 | Launcher-intent app list (`<queries>` here, not QUERY_ALL_PACKAGES), optional usage-access sizes, guided queue, list-detail on medium+ | access, device, designsystem | U (queue order), I, M |
| `:feature:widget` | F3 | Battery widget + shortcut buttons using `widgetkit`; elevated actions arrive through `WidgetAction` contributions (`full` only) | widgetkit, device, feature-api | M, U (state mapping) |
| `:feature:photo-finder` | F10 | Picker mode (PS): hashing, similar labelling, compare, system delete request | scan, designsystem, safety | U, M |

### B2. Advanced layer (`advanced/*`: PC or PP, `fullImplementation` only, never in `play`)
Nothing outside `advanced/*` and `:app` may depend on these. They plug in via `@IntoSet`. Manifest entries live in the module's own manifest and merge only into `full`. Promotion of a PC module to `play`: `architecture.md` 5.1.

| Module | Class | Responsibility | Manifest (merged only in `full`) | Depends on | Tests |
|---|---|---|---|---|---|
| `:advanced:elevated` | PP | `ElevatedShell` contract with **typed commands** (`TrimCaches`, `ForceStop`, ...; no free-form strings, `pm clear` impossible); Shizuku-backed impl (internal); `ElevatedAccessProvider` | Shizuku `ShizukuProvider` | model, access | U (allow-list, fake shell), I, M |
| `:advanced:restricted-access` | PP | Providers and `FileSource` impls for All-files, installed-app inventory | `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES` | model, scan, access | U, I |
| `:advanced:media-access` | PC | `READ_MEDIA_*` providers and MediaStore `FileSource`; library-wide photo scan and media listing parts | `READ_MEDIA_IMAGES/VIDEO` | model, scan, access | U, I |
| `:advanced:batch-cache` | PP | F7 | | elevated, restricted-access, safety, scan | U (blocks data-clearing commands), I, M |
| `:advanced:stop-apps` | PP | F8; protected list | | elevated, safety | U (protected apps never offered), M |
| `:advanced:junk-scan` | PP | F9; path allow-list | | restricted-access, elevated (optional), scan, safety | U (path policy), I, M |
| `:advanced:large-files` | PC (media/Downloads) + PP (All-files part) | F11 | | media-access, restricted-access, scan, safety | U, I |

### B3. Shell
| Module | Responsibility |
|---|---|
| `:app` | Application id and package `io.github.tutushubham.phoneoptimizer`; Application, `MainActivity` (resizable, no orientation lock), nav host, Hilt root, home from `FeatureRegistry`, supplies `AboutInfo`, flavors `full`/`play`, `src/full/FullBindings` (advanced modules, NoOp ads), `src/play/PlayBindings` (ads binding), base manifest with no `INTERNET` and no sensitive permission, signing config for personal sideload (no secrets in repo) |
| `build-logic` | Small convention plugins for the app and the guard tasks driven by the `distribution-policy` file (the library repo's `build-logic` is separate; duplication of a few plugin lines is accepted until it hurts) |

## Requirement coverage
X1, X2 `onboarding`; X3-X5 `settings`; X6 `designsystem` adaptive tests; X7 `haptics`; X8 library manifest guard + per-flavor merged-manifest check in the app; X9 string lint in both repos; X10 `safety`; X11 library repo structure (L) and flavors with `advanced/*` (D); X12 `ads-*` and `Entitlements`; X13 `scan` + startup measurement in `:app`; D1-D5 `architecture.md` section 5 and app CI; L1-L5 library repo structure and publishing; FD1-FD6 `designsystem` adaptive layer and verification tiers in `architecture.md` section 7; AD1-AD8 `ads-*` and flavor bindings.
