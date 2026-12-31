# Phone Optimizer: modules

Status: the owner approved the layout and the plan. Layers, dependency rules, flavors, ads seam and the adaptive layer: `architecture.md`. Two repos: the **library repo** (`android-libs`, artifacts below, Maven group `io.github.tutushubham`) and the **app repo** (`phone-optimizer`). Modules are created just before their first consumer; tiny modules stay under about 300 lines each. Status: **built** = on the repo's `main`; **planned** = not there yet, created when a feature card needs it (`architecture.md` section 1). Test types: U = JVM unit, UI = Robolectric/Compose on JVM, S = screenshot, C = contract suite, I = instrumented on A063, M = manual on A063 (via the `catalog` app for libraries). Every library module also has a README of its contract (L1) and a catalog screen.

Package convention: public contracts in the root package or `api`, implementation `internal` (`explicitApi()`). Libraries are DI-agnostic (no Hilt/Koin); the app wires them.

## A. Library repo (reusable; must not know this app; each independently versioned and tested)
| Artifact | Status | Layer | Responsibility / public API | Depends on (project modules; key external) | Tests |
|---|---|---|---|---|---|
| `model` (pure Kotlin) | built | L0 | `AccessId` (WriteSettings, UsageAccess, Media, AllFiles, Elevated), `AccessState`, `FeatureId`, `Measurement` (value + source + timestamp), `ActionResult`, `HistoryEntry` | none | U |
| `designsystem` | built | L1 | Design language: `design-system.md`. API (section 11.3 there): `DsTheme`; tokens (color, type, shape, spacing, motion, status roles); components `StateCard`, `SelectableList`, `ConfirmSheet`, `ResultCard`, `SourceLabel`, `LockedBadge`, `EmptyState`, `AdSlotFrame`. Adaptive layer (`architecture.md` 7.1; `design-system.md` 13): `AdaptiveInfo`, `rememberAdaptiveInfo()`, `LocalFoldProvider`, `AdaptiveScaffold`, `navigationFor`, `HingeSafe`, `TwoPane`, `TabletopLayout`. List-detail navigation is not a component: the app uses Navigation 3 scene strategies. Wraps Jetpack WindowManager and the Material 3 navigation suite | model; material3, `window`, `material3-adaptive-navigation-suite` | UI, U, S (in `catalog`) |
| `prefs` | built | L1 | Typed `SettingsRepository` on DataStore: theme mode, haptics on/off, sound on/off, onboarding state, ads consent-shown flag | none | U |
| `device` | built | L1 | Read-only device info behind interfaces: `BatteryReader`, `MemoryReader`, `DisplayInfoReader`, `SystemScreens` (resolves settings intents; "not available" instead of crash) | model | U (fakes), M |
| `feature-api` | built | L1 | `FeatureEntry` (id, title, icon, tier, `requiredAccess`, `premiumCapable`, **`distributionClass` PS/PC/PP**, nav contribution, home-card slot, help entries, optional widget action), `FeatureRegistry(entries)`, `Entitlements` + no-op | model; Navigation 3 runtime, Compose runtime | U |
| `scan` (pure Kotlin) | built | L1 | Cancellable `Scanner` contract (Flow of `ScanEvent`), `FileTreeScanner`, `PathPolicy` allow-list (never other apps' private data), `formatBytes` | none | U |
| `ads-api` (pure Kotlin) | planned | L1 | Ads and consent contracts, NoOp providers, `AdsProviderContract` (test fixtures); `architecture.md` 6.1. No SDK, no manifest entries | none | U, C |
| `haptics` | built | L2 | `Haptics` (toggle, confirm, reject, segment tick, long press) and `Sound` (completion); honors Settings and system settings | prefs | U, M |
| `access` | built | L2 | `AccessProvider` contract (`id`, `state`, `refresh()`, `request()`), `AccessManager(providers)`, L1 providers needing no restricted permission: WRITE_SETTINGS, usage access | model, device | U, C, M |
| `disclosure` | built | L2 | Prominent disclosure sheet shown before an access is requested: `rememberDisclosureRequester`, `DisclosureSheet`. One access at a time, so it is not `onboarding` (the whole flow), and it asks for consent, not confirmation of an action (`ConfirmSheet`). Holds no text | access, designsystem | U, UI |
| `safety` | built | L2 | X10 pipeline: `PlannedAction` -> `Preview` -> `Confirmation` -> execute -> `HistoryStore`; `ProtectedList`; confirm/preview UI (the history screen is in `:app`) | model, designsystem, prefs, haptics | U (no execute without confirm), UI, S |
| `media` | built | L2 | Albums, the largest photos and videos, and removal through the system dialog (trash or delete) with a verified outcome | model, safety | U |
| `widgetkit` | built | L2 | Glance helpers: colour bridge, status-and-buttons layout, periodic refresh, `WidgetAction` extension point | none (takes the app's `ColorScheme`); Glance, WorkManager | U, UI, M |
| `ads-ui` | planned | L2 | `AdSlot`, local providers, `AdRenderer`, "Ad" label and spacing rules; frame via `AdSlotFrame`, geometry via the adaptive scaffold; `architecture.md` 6.1 | designsystem, ads-api | UI, S |
| `ads-fake` | planned | L2 | `FakeAdsProvider`, `FakeConsentProvider` (scriptable, labelled "Test ad"); `architecture.md` 6.1 | ads-ui | U, S |
| `onboarding` | planned | L3 | Onboarding flow and Permission Manager (X1, X2) driven by registered providers and each feature's `requiredAccess`; skip supported; re-prompt at first use; consent step slot. Until then a feature asks at first use (`disclosure`) | access, designsystem, prefs, feature-api | UI, S, M |
| `settings` | built | L3 | Settings, Help, About (X3, X4, X5) and the privacy-options entry; content supplied by the app (`AboutInfo`, help from `FeatureEntry`) | prefs, designsystem, haptics, access, feature-api, ads-api | UI, S |
| `ads-admob` | planned, later | L3 | AdMob adapter, UMP consent, `AdRenderer`; `architecture.md` 6.1 and 6.4. Consumed only by the app's `playImplementation` | ads-ui, AdMob/UMP SDKs | C (contract suite with test ad units) |
| `testing` (test-only) | built | n/a | Fakes, fixtures, `screenSizeMatrix`, `adaptiveMatrix` (size x posture), `@PreviewAdaptive` (compact, medium, expanded) | model, designsystem, haptics, device, access, prefs | U |
| `catalog` (sample app, not published) | built | n/a | One isolated screen per library using only its public API; manual test and screenshot gallery on A063; NoOp/Fake ads toggle once ads exist | the built libraries | S, M |
| `build-logic` / `bom` | built / planned | n/a | Convention plugins (library, compose, publish, explicit API, test), guard tasks; `bom` platform once 5 or more modules are stable | | |

Open-source comparisons of the library modules are recorded in `android-libs` `docs/research/`.

There is no Billing module until a paywall exists; `Entitlements` in `feature-api` covers feature gating.

## B. App repo (`phone-optimizer`; feature code and app identity only)
### B1. Features (Play-safe; depend on libraries only)
| Module | Status | Req | Notes | Depends on | Tests |
|---|---|---|---|---|---|
| `:feature:battery` | built | F1 | `BatteryReader`; capacity estimate hidden without a known design capacity and labelled "estimate"; cycle count only when reported (API 34 guard) | device, designsystem, feature-api | U (no invented numbers), UI, S, M |
| `:feature:shortcuts` | built | F2 | Buttons via `SystemScreens`; fallback message when unresolved | device, designsystem, feature-api | U (null resolver), UI |
| `:feature:memory` | built | F6 | `MemoryReader`; no kill button | device, designsystem, feature-api | U, UI |
| `:feature:brightness` | built | F5 | Presets, previous values stored, WRITE_SETTINGS declared here and asked through `access` and `disclosure`; removable from `play` in one line | access, designsystem, device, disclosure, safety, feature-api | U (20% mapping, restore), UI, M |
| `:feature:cache-helper` | built | F4 (`play` only) | Launcher-intent app list (`<queries>` here, not QUERY_ALL_PACKAGES), optional usage-access sizes, guided queue, list-detail on medium+ | access, device, designsystem, disclosure, feature-api | U (queue order), I, M |
| `:feature:widget` | built | F3 | Battery widget + shortcut buttons on `widgetkit`, same in both flavors. Buttons open `phoneoptimizer://widget/<id>`, handled by `:app`. Elevated actions would arrive through `WidgetAction` contributions (`full` only, none yet) | widgetkit, device | M, U (states, sizes, links) |
| `:feature:photo-finder` | planned | F10 | Picker mode (PS): hashing, similar labelling, compare, system delete request | scan, designsystem, safety, feature-api | U, M |

### B2. Advanced layer (`advanced/*`: PC or PP, `fullImplementation` only, never in `play`)
`restricted-access`, `clear-cache`, `junk-scan` and `large-files` are built, the others planned. Nothing outside `advanced/*` and `:app` may depend on these. They plug in via `@IntoSet`. Manifest entries live in the module's own manifest and merge only into `full`. Promotion of a PC module to `play`: `architecture.md` 5.1.

| Module | Class | Responsibility | Manifest (merged only in `full`) | Depends on | Tests |
|---|---|---|---|---|---|
| `:advanced:elevated` | PP | `ElevatedShell` contract with **typed commands** (`TrimCaches`, `ForceStop`, ...; no free-form strings, `pm clear` impossible); Shizuku-backed impl (internal); `ElevatedAccessProvider` | Shizuku `ShizukuProvider` | model, access | U (allow-list, fake shell), I, M |
| `:advanced:restricted-access` | PP | Providers and `FileSource` impls for All-files, installed-app inventory | `MANAGE_EXTERNAL_STORAGE`, `QUERY_ALL_PACKAGES` | model, scan, access | U, I |
| `:advanced:media-access` | PC | `READ_MEDIA_*` providers and MediaStore `FileSource`; library-wide photo scan. Created with the photo finder; until then `large-files` declares the permissions and lists through the `media` library | `READ_MEDIA_IMAGES/VIDEO` | model, scan, access | U, I |
| `:advanced:batch-cache` | PP | F7 | | elevated, restricted-access, safety, scan | U (blocks data-clearing commands), I, M |
| `:advanced:stop-apps` | PP | F8; protected list | | elevated, safety | U (protected apps never offered), M |
| `:advanced:clear-cache` | PP | F4 in `full`: confirmation, Android's clear-cache dialog, measured result, History | | restricted-access, access, designsystem, disclosure, feature-api, safety, scan | U |
| `:advanced:junk-scan` | PP | F9; `JunkRules` path allow-list, scan and delete over files or a picked folder | | restricted-access, access, designsystem, disclosure, feature-api, scan, safety | U (path policy, real files), I, M |
| `:advanced:large-files` | PC (media/Downloads) + PP (All-files part) | F11; declares `READ_MEDIA_*` and a read-only file provider | restricted-access, access, designsystem, disclosure, feature-api, media, scan, safety | U (real files, media fakes), I, M |

### B3. Shell
| Module | Responsibility |
|---|---|
| `:app` | Application id and package `io.github.tutushubham.phoneoptimizer`; Application, `MainActivity` (resizable, no orientation lock), nav host, Hilt root, home from `FeatureRegistry`, supplies `AboutInfo`, the History screen and Home's latest action over `safety`'s `HistoryStore` (X10; `screens/history.md`), flavors `full`/`play`, `FlavorAccess.kt` in `src/full` and `src/play` for flavor-only accesses, base manifest with no `INTERNET` and no sensitive permission |
| `build-logic` | The guard tasks driven by the `distribution-policy` file (the library repo's `build-logic` is separate; duplication of a few plugin lines is accepted until it hurts) |

## Requirement coverage
X1, X2 `onboarding`; X3-X5 `settings`; X6 `designsystem` adaptive tests; X7 `haptics`; X8 library manifest guard + per-flavor merged-manifest check in the app; X9 string lint in both repos; X10 `safety`; X11 library repo structure (L) and flavors with `advanced/*` (D); X12 `ads-*` and `Entitlements`; X13 `scan` + startup measurement in `:app`; D1-D5 `architecture.md` section 5 and app CI; L1-L5 library repo structure and publishing; FD1-FD6 `designsystem` adaptive layer and verification tiers in `architecture.md` section 7; AD1-AD8 `ads-*` and flavor bindings.
