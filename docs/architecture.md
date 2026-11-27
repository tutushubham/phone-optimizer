# Phone Optimizer: architecture

Author: Android Architect. Status: layout and plan approved by the owner; repo and Maven group names open. Inputs: `requirements.md` (F, X, D, L, FD, AD), `vision.md`, `research/feasibility.md`. Companions: `modules.md`, `tech-stack.md`. The design language and the `designsystem` API belong to ai-factory#60 and are reconciled in DOC-1; here the design system is only a library boundary.

## 1. Shape (proposed)
Two repos plus the factory repo. Libraries are built and tested first, then consumed by the app.

```
factory-android-libs  (name TBD; one repo, many independently versioned artifacts)
  model  feature-api  designsystem(+adaptive)  prefs  device  haptics  access  onboarding
  safety  settings  widgetkit  ads-api  ads-ui  ads-fake  scan(WB)  ads-admob(later)  testing
  catalog (sample app, not published)   build-logic   [bom after the first stable set]
        |  composite build in development, published artifacts in CI
        v
phone-optimizer  (app repo; flavors full | play)
  :app (shell + app identity)   feature/*  (Play-safe features)   advanced/*  (Play-problematic or conditional, `full` only)
```
Inside a module: public API in the module root package or `api`, implementation `internal` (Kotlin `explicitApi()` on all libraries), Compose in `ui`. State is hoisted to ViewModels (`StateFlow`); screens are stateless composables that read `LocalAdaptiveInfo` (section 7), so tests and previews can inject any size or posture.

## 2. Layout decision (open: owner decides before any repo is created)
### 2.1 Options
| Option | Standalone test | Independent version | Solo cost | Cross-module change | Verdict |
|---|---|---|---|---|---|
| **A. One library repo, many modules, per-module versions and tags** | per-module CI job (`:mod:check`); catalog app | yes: per-module `version`, tag `<module>/vX.Y.Z` | 1 clone, 1 CI file, 1 publish workflow | one PR, atomic | **Recommended** |
| B. One repo per module (about 14) | strongest isolation | yes | 14 CIs, 14 publish workflows, 14 READMEs, version skew | N PRs; owner or agent juggles releases | Rejected: overhead out of proportion |
| C. A few repos by domain (`ui-libs`, `platform-libs`, `ads-libs`) | good | partly | 3 CIs; `designsystem` <-> `ads-ui` <-> `access` couple across repos | PRs per domain | Not now; a split point if one domain needs a different release rhythm or owner |
| D. Monorepo with the app  | by rule only | no | cheapest | atomic | Rejected by the owner (decision 3) |

Why A: lowest process cost that still gives physical reuse. Modules are separate Gradle projects with their own tests, version and published artifact, so the second app consumes only what it needs. B's isolation is already enforced in A by per-module CI jobs (each module builds with only its declared dependencies) and the dependency-direction guard. A can be split into C or B later with history (`git subtree split`) because modules are already independent artifacts. Honest cost of A: independent versions mean per-module tags and a small release workflow (LIB-7); until 1.0 we keep it simple (lockstep bumps are allowed, see 2.4).

### 2.2 How the app consumes the libraries
| Stage | Mechanism | Notes |
|---|---|---|
| Development | **Composite build**: app `settings.gradle.kts` `includeBuild("../factory-android-libs")`; Gradle substitutes `group:module` coordinates automatically. Enabled by a user-level Gradle property (`factoryLibs.local=true` in `~/.gradle/gradle.properties`), off in CI | One IDE session edits both repos; a bug found in the app is fixed in the library and verified immediately; no publishing, no token |
| CI and releases | **Published artifacts**, pinned in the app's `libs.versions.toml` | Reproducible; enforces the compatibility policy; app CI cannot silently see unreleased library code |
| Verification of a publication | `publishToMavenLocal` on this PC | Local check of POM and resolution only (not a distribution channel) |

Rule: a library fix needed by the app lands as a library PR with a regression test (L4), a patch release, then the app bumps the pin. In development the composite build makes this one session.

### 2.3 Publishing channel
| Option | Cost | Token handling | Fit |
|---|---|---|---|
| **GitHub Packages (Maven)** | $0 for a few MB of AARs within the plan's storage/transfer quota [K: Free plan 500 MB storage, 1 GB transfer per month; verify at LIB-7] | **Writing:** library CI uses the workflow `GITHUB_TOKEN` (`packages: write`), no stored secret. **Reading in app CI:** `GITHUB_TOKEN` works when the package grants the app repo Actions access (package settings, owner action) [K], else a fine-grained PAT (read packages) the owner stores as an Actions secret. **Reading locally** (only when not using the composite build): `gpr.user`/`gpr.key` in `~/.gradle/gradle.properties`, never in a repo. Maven reads need authentication even for same-owner private packages [K]. Agents never read or print any token | **Recommended**: same host as the code and CI, no new service, no signing |
| Nexus (self-hosted) | Server hosting plus upkeep (Community Edition is free software, not free to run) | Own credentials and TLS | Rejected: a service to run for one owner |
| mavenLocal | $0 | none | Only for the local publication check; cannot serve CI or a second machine |
| JitPack / Maven Central | JitPack free for public repos [K]; Central needs namespace and GPG signing | Signing keys | Later only if the libraries go public |

### 2.4 Versioning and compatibility policy
| Topic | Policy |
|---|---|
| Scheme | SemVer per artifact. Maven coordinates `<group>:<module>:<version>` (group name is an owner decision). `0.x` until the pilot's first release consumes the module; then `1.0.0` after an API review |
| `0.x` | Minor may break; patch is fixes only. Lockstep bumps allowed for foundation modules (`model`, `designsystem`, `feature-api`) |
| `>= 1.0` | Breaking change = major; additive = minor; fix = patch. Deprecate for one minor before removal. Binary-compatibility check in CI (Kotlin ABI validation or `binary-compatibility-validator` [K, vet at LIB-7]) |
| Inter-module deps | Published as `api`/`implementation` on the sibling's version at release; app resolves highest. A dependent module re-releases when a dependency's major changes |
| Toolchain | Libraries and app share one `compileSdk`/AGP/Kotlin/Compose-BOM line (recorded in each library `README` compat table); library bumps it in a minor while `0.x`, a major after 1.0. minSdk 31 |
| Release | Tag `<module>/vX.Y.Z` triggers publish of that module; a `bom` platform artifact lists the latest compatible set once 5 or more modules are stable (app pins one BOM version instead of N) |
| Changelog | One `CHANGELOG.md` per module, written at release |

### 2.5 Standalone tests and the catalog app
- Each module: JVM unit tests, Robolectric Compose tests where it has UI, screenshot tests for UI modules, and an API/contract test suite where it defines a contract (`AdsProvider`, `AccessProvider`). CI job per module runs `:module:check` with only that module's dependencies on the classpath (matrix generated from `./gradlew projects`).
- **`catalog`**: one installable app in the library repo, one isolated screen per library using only that library's public API (plus `designsystem`). It is the manual (M) test on the phone and the screenshot gallery. If it grows past about 15 screens, split into per-library samples. Owner confirms "one catalog app" satisfies "a sample app per library".
- Foundation gate: no library is consumed by the app until its unit tests, screenshot tests and catalog screen are green and it is published.

## 3. Dependency rules (enforced in CI, section 8)
| # | Rule |
|---|---|
| LR1 | Libraries never depend on the app repo and contain no app identity (name, About or help copy, app package). Root package is the library's own |
| LR2 | Libraries are **DI-agnostic**: no Hilt/Koin dependency; contracts take interfaces and lists in constructors. The app does the wiring. (Keeps catalog and tests simple and any consumer free to choose DI) |
| LR3 | Layers inside libraries, lower never depends on higher. L0 `model`. L1 `designsystem`, `prefs`, `device`, `scan`, `feature-api`, `ads-api`. L2 `haptics`, `access`, `safety`, `widgetkit`, `ads-ui`, `ads-fake`. L3 `onboarding`, `settings`, `ads-admob` (optional). `testing` is test-only |
| LR4 | Public API explicit (`explicitApi()`); implementation `internal` |
| LR5 | No library manifest declares a Play-problematic permission. `INTERNET` and `AD_ID` appear only in `ads-admob` (later). Restricted code is not in the library repo (it stays in the app repo `advanced/*`) |
| LR6 | Every module builds and tests alone (per-module CI job) |
| AR1 | Direction: `:app` -> `feature/*`, `advanced/*` -> libraries. Never upward |
| AR2 | `feature/*` depend on libraries only; no feature-to-feature dependency. Shared logic that two features need goes to a library via a library issue |
| AR3 | `advanced/*` may depend on libraries and other `advanced/*`. Only `:app` may depend on them, as `fullImplementation` (never `implementation`/`playImplementation`) |
| AR4 | The shell never names a concrete feature; wiring is by Hilt `@IntoSet` (`FeatureEntry`, `AccessProvider`, `WidgetAction`) collected into the library registries |
| AR5 | The app contains feature code and identity only; no copies of library code (L5) |

## 4. Feature registry and access flow
1. Each feature module contributes a `FeatureEntry` (route/nav contribution, home card, help text, `requiredAccess`, `tier`, `premiumCapable`, **`distributionClass` PS/PC/PP**) with `@IntoSet` (app side). `:app` builds `FeatureRegistry(entries)` from the library and renders home and navigation. A module missing from a flavor contributes nothing, so Help, onboarding and the widget list shrink without `if` checks in Play-safe code (D2, D4).
2. `access` (library) has L1 providers that need no restricted permission (WRITE_SETTINGS, usage access). `advanced/*` contribute Shizuku, All-files, READ_MEDIA and installed-apps providers the same way. `onboarding` and the Permission Manager list whatever providers exist.
3. A feature with a missing or skipped access shows the prompt at first use (X1) and the fallback from `requirements.md` (deep link, picker mode, guided queue).
4. `Entitlements.isEnabled(featureId)` with a no-op returning true lives in `feature-api` (X12); no billing module until a paywall exists.

## 5. Flavor strategy (D1 to D5)
Product flavor dimension `distribution` in the **app repo**: `full` (owner build) and `play`. Same code base, two assemblies.

### 5.1 Classification to location
| Item | Class | Lives in | `full` | `play` |
|---|---|---|---|---|
| F1 battery, F2 shortcuts, F3 widget (status and shortcuts), F6 memory | PS | `feature/*` | yes | yes |
| F4 cache helper (launcher-intent list; usage-access sizes optional) | PS | `feature:cache-helper` | yes | yes |
| F5 brightness presets (WRITE_SETTINGS) | PS, declaration check pending | `feature:brightness` | yes | yes, removable in one line |
| F10 photo finder, picker mode | PS | `feature:photo-finder` | yes | yes |
| F10 whole-library scan, F11 media/Downloads (`READ_MEDIA_*`) | PC | `advanced:media-access` + feature parts under `advanced/*` | yes | no (promote by changing one `fullImplementation` line and removing its permission from the banned list, after a Play declaration) |
| F11 All-files part, F9 junk scan, F7 batch cache, F8 stop apps, `QUERY_ALL_PACKAGES`, Shizuku | PP | `advanced:*` (`elevated`, `restricted-access`, ...) | yes | never |
| Accessibility automation | PP | not built | n/a | n/a |
| Ads (AdMob adapter) | `play` only | `ads-admob` library, consumed `playImplementation` | no | yes (later) |

### 5.2 Physical exclusion
| Mechanism | Detail |
|---|---|
| Dependencies | `advanced/*` and `ads-admob` are reachable only through `fullImplementation(...)` / `playImplementation(...)` in `:app`. `play` runtime classpath has no `:advanced:` project |
| Manifest | Restricted permissions, the Shizuku provider and ad meta-data live in the manifests of the excluded modules, so they merge only into the flavor that includes them. Base `:app` manifest declares no sensitive permission and no `INTERNET`. Optional defense-in-depth: `tools:node="remove"` lines in `src/play` for the banned list (CI still fails first; the removal must not hide a bug) |
| Resources and strings | Strings, drawables, help copy and onboarding text for removed features are inside the excluded modules (or come from their `FeatureEntry`), never in shared modules |
| Wiring | `src/full/.../FullBindings` installs the advanced Hilt modules and the NoOp ads binding. `src/play/.../PlayBindings` installs the `play` ads binding. Shared code never references either |
| Degradation | Play-safe fallbacks (photo picker, SAF folder pick, deep links, guided queue) are in shared feature code, so `play` stays useful without the excluded modules |

### 5.3 CI guards (see section 8)
A single policy file `distribution-policy` (banned permissions per flavor, banned classpath prefixes, banned words) drives all checks, so promoting a PC item is a one-line, reviewed change.

## 6. Ads seam (AD1 to AD8; no ad SDK now)
### 6.1 Modules and contracts (library repo)
| Module | Contents | Platform deps |
|---|---|---|
| `ads-api` (pure Kotlin) | `AdsProvider` (state flow: Uninitialized, Ready, Disabled; `initialize()` only when consent allows; `request(placement, sizeHint)` returns a flow of Loading, Loaded(handle), NoFill, Failed, Hidden), `AdHandle`, `AdPlacement` (id, type banner/native placeholder, allowed `AdContext`), `AdContext` (Browse, List, Detail, Settings plus banned Widget, OnboardingPermission, DestructiveConfirm, ActionProgress, ActionResult, Launch), `AdSlotPolicy` (allow-list of slots; banned contexts refused), `ConsentProvider` (state flow Unknown, Required, NotRequired, Obtained(canRequestAds); `requestIfRequired(host)`, `privacyOptionsAvailable`, `showPrivacyOptions(host)`), `ConsentHost` (abstracts the Activity), **`NoOpAdsProvider` and `NoOpConsentProvider`** (Disabled; slots measure zero size, no reserved gap), `AdsProviderContract` test suite (test fixtures) | none |
| `ads-ui` | `AdSlot(placement)` composable; `LocalAdsProvider`, `LocalAdRenderer`, `LocalAdContext`; `AdRenderer` (providers supply how a handle is drawn, so `ads-ui` has no SDK); "Ad" label and spacing from controls (AD4); slot geometry through the design-system scaffold (6.2) | `designsystem`, `ads-api` |
| `ads-fake` | `FakeAdsProvider` (scriptable load delay, fail, no-fill; draws a clearly labelled "Test ad" box in banner/native sizes), `FakeConsentProvider` (scriptable Required -> Obtained) | `ads-ui` |
| `ads-admob` (**later**, after vetting and an account) | AdMob adapter: `AdMobAdsProvider`, UMP-backed `ConsentProvider`, `AdRenderer`; manifest: `INTERNET`, `AD_ID`, AdMob app-id meta-data. Must pass `AdsProviderContract` with test ad unit ids | AdMob and UMP SDKs |

### 6.2 Adaptive slot placement
Screens never position ads. The `designsystem` scaffold exposes ad areas and chooses geometry from `AdaptiveInfo`:
| Situation | Slot placement |
|---|---|
| Compact, portrait | One anchored adaptive banner above the bottom bar, only on List/Browse contexts, with spacing from controls |
| Medium/expanded, list-detail | Footer of the list pane or end of the list; never in the rail, never across panes |
| Book (vertical fold) | Inside one pane footer; nothing across the hinge (FD4) |
| Tabletop (horizontal fold) | Collapsed (no slot): the lower half holds controls; ad spacing rule cannot be met |
| Any posture, banned `AdContext` | `AdSlot` renders nothing; in debug it throws, so a test fails (AD3) |

### 6.3 Proving the swap without an SDK
1. Feature code uses only `AdSlot(placement)`. Providers are chosen in the app's flavor source sets: `src/full` binds NoOp; `src/play` binds NoOp now (nothing ships) and `FakeAdsProvider` in `playDebug` only.
2. Tests: the same feature screen is rendered with NoOp, Fake and a failing Fake; screenshots show no gap, a labelled test ad, and a collapsed slot. `AdsProviderContract` runs against NoOp and Fake now and against `ads-admob` later. A banned-context test fails on an ad in a banned place. Consent test: no `request` before `canRequestAds`.
3. Catalog screen toggles NoOp <-> Fake live on the phone.

### 6.4 Where the AdMob adapter plugs in later
New library module `ads-admob` (no existing module changes) -> app `build.gradle` adds `playImplementation(<group>:ads-admob:x.y.z)` -> `src/play/.../PlayBindings` binds `AdsProvider`, `ConsentProvider` and `AdRenderer` to it -> the `play` merged manifest then contains `INTERNET` and `AD_ID` from that module and nothing else of its own; the guard's allow-list for `play` changes in the same PR. Unverified: the AdMob SDK may also add `ACCESS_NETWORK_STATE`; the allow-list is fixed when the SDK is vetted. Adding the adapter also needs: AdMob account, UMP consent message, Play Console ads declaration and data-safety update, privacy policy (owner and later issues).

## 7. Adaptive and foldable architecture (FD1 to FD6)
### 7.1 The adaptive layer (in `designsystem`, package `adaptive`)
| Piece | Purpose |
|---|---|
| `AdaptiveInfo` (plain data) | `sizeClass` (window size class), `posture` (Standard, Book, Tabletop), `hinge` (bounds, orientation, `isSeparating`, occlusion; null if none) |
| `rememberAdaptiveInfo()` | Builds it from Compose Material 3 Adaptive (`currentWindowAdaptiveInfo`, `collectFoldingFeaturesAsState()`, which read Jetpack WindowManager `WindowInfoTracker`). Verified in official docs 2026-11-27: `FoldingFeature` gives state (FLAT, HALF_OPENED), orientation, occlusion type, `isSeparating`, bounds; it does **not** give the hinge angle. Tabletop = HALF_OPENED + HORIZONTAL; book = HALF_OPENED + VERTICAL; dual-screen devices count as separating even when FLAT |
| `LocalAdaptiveInfo` + `ProvideAdaptiveInfo(fake)` | Screens read it; tests, previews and screenshot tests inject any combination without hardware. This is what makes foldable behavior verifiable now |
| `AdaptiveScaffold` | Nav bar (compact) -> rail (medium and up) (`NavigationSuiteScaffold`); ad areas (6.2); insets |
| `ListDetailLayout` | Wraps the official `ListDetailPaneScaffold` (hinge-aware pane directive [K, verify in LIB-4]); single pane on compact; two panes on medium and up and in book posture (one pane each side of the hinge) |
| `TabletopLayout(content, controls)` | Content above the hinge, controls below, **placed by hinge bounds, never a 50/50 split** (per the official tabletop guidance); falls back to the standard layout otherwise |
| Rules | Nothing important across `hinge.bounds` when separating; essential controls reachable in every posture; state in ViewModel or `rememberSaveable` so rotation, fold and unfold keep selection, scroll position, running scan and open dialog (FD3); manifest keeps the activity resizable and adds no orientation lock (targetSdk 36 apps are expected to ignore such locks on large screens [K, verify]) |
| Not used | The new `mediaQuery`/`UiMediaScope` posture API is behind an experimental flag (`ComposeUiFlags.isMediaQueryIntegrationEnabled`) in the docs read today; do not depend on it. The wrapper isolates this: switching later touches only `designsystem` |

Verified versions on Google Maven (2026-11-27): `androidx.window:window` 1.5.1 stable (1.6.0-alpha05 exists), Compose Material 3 Adaptive 1.3.0 stable (1.4.0-alpha03 exists), `material3-window-size-class` 1.5.0 stable. Which stable release contains `collectFoldingFeaturesAsState` and `currentWindowAdaptiveInfoV2` is **unverified**; LIB-4 checks.

### 7.2 Verification plan by tier
| Tier | Technique | Covers | Cannot cover |
|---|---|---|---|
| T0 now | Pure unit tests of `layoutFor(adaptiveInfo)` over a size x posture matrix | Layout choice, ad-slot policy per posture | Rendering |
| T1 now | Multi-preview annotations (`@PreviewAdaptive`: compact 360 dp, medium, expanded, book, tabletop via fake `AdaptiveInfo`; `@Preview(device=...)` for window size only). `android preview list/render` renders `@Preview` to PNG without a device or IDE (command exists in the installed CLI 2026-11-27; behavior on our AGP 9.5.3 project is **unverified**, spiked in LIB-2) | Visual review in the agent loop | Real posture events |
| T2 now | Screenshot tests: official Compose Preview Screenshot Testing (AGP test suites, supported on AGP >= 9.5.0-alpha03 per the `testing-setup` skill; template is on 9.5.3), fallback Roborazzi, then Paparazzi (max 3 attempts total). Matrix: 3 widths x 3 postures x dark x font scale 1.3 for key screens | Clipping, overlap, ad-slot geometry, hinge avoidance (simulated bounds) | Real hinge behavior, device cutouts |
| T3 now | Robolectric + Compose tests with `@Config` size qualifiers; `androidx.window:window-testing` publisher rule and `FoldingFeature` test factories [K, verify in LIB-4] to drive the real `WindowInfoTracker` path | Posture changes recompose correctly, state restoration across recreation | Manufacturer behavior |
| T4 now | A063 (not foldable, API 35): instrumented activity-recreation test (FD3); `adb shell wm size` / `wm density` to widen dp width toward medium/expanded [K, confirm in WA-6]; always restore afterwards | Real rendering at larger dp widths, performance | Hinge, posture |
| T5 later (**owner approval**) | Emulator with a foldable/resizable image and fold-posture controls. Needs the `emulator` package and a system image, about 1-2 GB, through `android sdk` / `android emulator` (both gated by `skills/android-cli.md`); the current machine deliberately has neither (`knowledge/dev-machine.md`) | Live fold/unfold, posture transitions, multi-window, resize | Real hardware quirks |
| T6 later | Real foldable (borrowed or bought by the owner) | Everything above on hardware, hinge, cutouts, thermal and performance | n/a |
Acceptance mapping: FD1/FD2/FD4/FD5 -> T0-T3; FD3 -> T3, T4, then T5/T6; FD6 -> `testing-strategy.md` (DOC-2). Residual risk recorded as accepted until T5/T6 are done.

## 8. CI guards (small Gradle tasks and scripts; no new tooling unless a rule outgrows them)
| Repo | Check | Covers |
|---|---|---|
| Libraries | Per-module `:module:check` matrix; ktlint; Android Lint; ABI check from 1.0 | L2, LR6 |
| Libraries | Merged/library manifests: no banned permission anywhere; `INTERNET`/`AD_ID` only in `ads-admob` | LR5, X8, AD6 |
| Libraries | Dependency report: layer rules LR3, no ad/billing SDK artifact except in `ads-admob`, no Hilt/Koin | LR2, X12 |
| Libraries | Banned-word grep over library string resources, allow-list for measured templates | X9 |
| App | Merged manifest per flavor (`processFull*`/`processPlay*` outputs): `full` has no `INTERNET`, no `AD_ID`; `play` has none of the banned list; each guard has a deliberate-violation test | D3, X8 |
| App | Dependency report: no `:advanced:` or `ads-admob` in the wrong runtime classpath; features do not depend on features or advanced; no ad SDK now | D2, AR1-AR3, AD6 |
| App | Registry test: every `FeatureEntry` has a `distributionClass`; the `play` registry has no PP entries and no PC entry until promoted | D5 |
| App | Resource check: `play` merged resources do not mention removed features (Shizuku, All-files, junk, ...) | D4 |
| App | `./gradlew build test lint ktlintCheck` for `full` and `play` | all |

## 9. Threading, errors, offline
Scans and shell calls on injected dispatchers (never main), cancellable, progress as `Flow`. Network is absent in `full`; in `play` it exists only inside `ads-admob` once added. Results carry the measurement source; the UI never shows a number without one (X9, F1.2, F1.3).

## 10. Spike plan (Wave A unknowns and Wave B)
Spike code lives on throwaway branches `spike/<issue>-<name>` in the app repo (a debug-only screen in `fullDebug`), never merged; the durable output is a result comment on the issue. Order: (1) F1.2 cycle count inside WA-1; (2) F4.2 cache sizes inside WA-4; (3) WB-0 Shizuku on A063 (spike only: install manager, wireless-debug start, bind, permission, one harmless command; client size; `UserService` need); (4) F8.0 force-stop; (5) F7.0 cache trim route; (6) F9.0 All-files scan; (7) F10.0 hashing speed (decides Room). Tooling spikes: LIB-2 (screenshot tool and `android preview` on AGP 9.5.3), LIB-4 (hinge-aware list-detail and `window-testing`), LIB-7 (GitHub Packages access from app CI), APP-1 (Hilt on AGP 9, fallback Koin; Navigation 3 vs Navigation Compose).

## 11. Re-plan (proposed; the Director creates these only after owner approval)
Estimates are tool calls; one working day = about 40 to 60 calls (50 used for days). Old issues ai-factory#34 to ai-factory#55 were written for the monorepo; none of them starts. Order rule (recommended, "gated libs-first"): a first foundation set of libraries is built and published (**Gate G1**), then the app starts, and each remaining library is built just before its first consumer, so pilot bugs surface early and are fixed in the library. Strict alternative: all libraries before any app work (same total; more speculative API risk).

| ID | Title | Repo | Depends | Est. | Approval | `required_skills` | Replaces |
|---|---|---|---|---|---|---|---|
| DOC-1 | Reconcile `designsystem` API in `modules.md` with `design-system.md` (ai-factory#60 output) | factory | ai-factory#60 | 6 | no | `adaptive` | part of ai-factory#38 |
| DOC-2 | `testing-strategy.md` (tiers T0-T6, per-module and per-flavor plan, FD6) | factory | ai-factory#59 | 10 | no | `testing-setup` | part of ai-factory#37 |
| LIB-0 | Create library repo; Gradle multi-module skeleton, `build-logic` (library, compose, publish, explicit API), `model`, `testing` stub, `catalog` shell, CI (build, test, lint, per-module matrix) | libs | owner approves layout and creation; DOC-2 | 30 | **owner (repo creation)** | `android-cli`, `testing-setup` | ai-factory#34 (library half) |
| LIB-1 | Library CI guards: manifest permissions, layer rules, no DI/ad SDKs, banned words (with violation tests) | libs | LIB-0 | 10 | no | `android-permissions-security` | ai-factory#36 (library half) |
| LIB-2 | Test stack: screenshot tool (official first), Robolectric + Compose, `testing` adaptive helpers stub, `android preview` spike, first screenshot | libs | LIB-0 | 20 | no | `testing-setup`, `android-cli`, `adaptive` | ai-factory#37 |
| LIB-3 | `designsystem` core: tokens, theme, components per ai-factory#60, previews, catalog screen | libs | LIB-2, DOC-1 | 25 | no | `edge-to-edge`, `adaptive` | ai-factory#38 (tokens, theme) |
| LIB-4 | `designsystem` adaptive/foldable layer: `AdaptiveInfo`, scaffold, `ListDetailLayout`, `TabletopLayout`, size x posture matrix in `testing`, screenshots, fold tests | libs | LIB-3 | 25 | no | `adaptive`, `edge-to-edge`, `testing-setup` | ai-factory#38 (adaptive scaffold) + new |
| LIB-5 | `prefs`, `device`, `haptics` with tests and catalog screens | libs | LIB-3 | 22 | no | `testing-setup` | ai-factory#39 |
| LIB-6 | `feature-api` (`FeatureEntry`, `FeatureRegistry`, `distributionClass`, `Entitlements` no-op) | libs | LIB-0 | 10 | no | `navigation-3` | ai-factory#35 (contract half), ai-factory#42 (entitlements) |
| LIB-7 | Publishing: GitHub Packages, tag-driven release workflow, ABI check, `publishToMavenLocal` check, composite-build check from a scratch consumer, tokens set up by the owner | libs | LIB-2..LIB-6 | 18 | **owner (package settings, token or secret entry)** | `android-cli` | new |
| **G1** | **Gate: foundation published (LIB-0 to LIB-7, DOC-1, DOC-2)** | | | 176 | owner review | | |
| APP-0 | Create app repo; flavors `full`/`play`; composite build switch; pinned artifacts; minSdk 31; template baseline; CI | app | G1 | 25 | **owner (repo creation)** | `android-cli` | ai-factory#34 (app half) |
| APP-1 | DI (Hilt on AGP 9, fallback Koin), nav shell (Navigation 3 vs Navigation Compose decision), home from registry | app | APP-0 | 22 | no | `navigation-3`, `adaptive`, `edge-to-edge` | ai-factory#35 |
| APP-2 | App CI guards: flavor manifests, classpaths, registry test, resource check, policy file, violation tests | app | APP-1, LIB-1 | 14 | no | `android-permissions-security`, `play-policy-insights` | ai-factory#36 (app half) |
| LIB-8 | `access` + `onboarding` + Permission Manager | libs | LIB-4, LIB-5 | 30 | no | `android-permissions-security`, `adaptive`, `edge-to-edge` | ai-factory#40 |
| LIB-9 | `safety` + `settings` (settings, help, about, privacy-options slot) | libs | LIB-5, LIB-8 | 32 | no | `android-permissions-security`, `adaptive` | ai-factory#41 |
| WA-1 | F1 battery health + cycle-count spike | app | APP-1, LIB-5 | 20 | no | `adaptive`, `edge-to-edge` | ai-factory#43 |
| WA-2 | F2 shortcuts + F6 memory | app | APP-1, LIB-5 | 15 | no | `adaptive`, `edge-to-edge` | ai-factory#44 |
| LIB-10 | Ads seam: `ads-api`, `ads-ui`, `ads-fake`, contract tests, banned-context tests, catalog toggle | libs | LIB-4 | 28 | no (no SDK) | `adaptive`, `play-policy-insights`, `android-permissions-security` | ai-factory#42 (ads half) |
| APP-3 | Ads wiring: flavor bindings (NoOp, Fake in `playDebug`), slots in layouts per ai-factory#60, `play` consent step with fake consent, slot registry tests | app | APP-2, LIB-8, LIB-10 | 15 | no | `adaptive`, `play-policy-insights`, `android-permissions-security` | new |
| WA-3 | F5 brightness presets | app | LIB-8, LIB-9 | 15 | no | `android-permissions-security`, `adaptive` | ai-factory#45 |
| WA-4 | F4 guided cache helper + F4.2 spike (list-detail) | app | LIB-8 | 25 | no | `adaptive`, `android-permissions-security`, `jetpack-compose-performance` | ai-factory#46 |
| LIB-11 | `widgetkit` (Glance helpers, token bridge, update scheduling, `WidgetAction`) | libs | LIB-3, LIB-5 | 15 | no | `glance-canonical-layouts`, `glance-appwidget-updates-and-memory` | ai-factory#47 (library half) |
| WA-5 | F3 home-screen widget (update-limit check) | app | LIB-11, WA-1 | 12 | no | `glance-canonical-layouts`, `glance-appwidget-updates-and-memory` | ai-factory#47 (app half) |
| WA-6 | Wave A integration: X1 flow, signing for sideload, run on A063, `play` build check, size x posture screenshot sweep, `wm size` check, startup measurement | app | WA-1..5, APP-3 | 25 | owner (install on phone) | `play-policy-insights`, `android-permissions-security`, `android-profiler`, `r8-analyzer`, `jetpack-compose-performance` | ai-factory#48 |
| WB-0 | Shizuku spike (spike-only; vetting in `tech-stack.md`; check client size and transitive deps) | app | WA-6 | 15 | dependency approved in principle 2026-11-27; owner confirms any extra transitive dependency | `android-permissions-security`, `android-cli` | ai-factory#49 |
| LIB-12 | `scan` (cancellable scanner contract, `PathPolicy`, byte formatting) | libs | LIB-0 | 12 | no | `testing-setup` | part of ai-factory#52 |
| WB-1 | F8.0 spike, then `advanced:elevated` + F8 stop apps | app | WB-0, LIB-9 | 40 | no | `android-permissions-security`, `android-intent-security` | ai-factory#50 |
| WB-2 | F7.0 spike, then F7 batch cache clear | app | WB-1 | 30 | no | `android-permissions-security` | ai-factory#51 |
| WB-3 | `advanced:restricted-access` + F9.0 spike + F9 junk scan | app | LIB-9, LIB-12 | 45 | owner (All-files grant on device) | `android-permissions-security`, `anr-audit-and-fix`, `play-policy-insights` | ai-factory#52 |
| WB-4 | F10.0 spike + F10 photo finder (Room only if needed; picker mode in `feature`, library mode in `advanced`) | app | WB-3 | 40 | no | `jetpack-compose-performance`, `anr-audit-and-fix`, `adaptive` | ai-factory#53 |
| WB-5 | F11 large files | app | WB-3 | 15 | no | `adaptive` | ai-factory#54 |
| WB-6 | Registry entries per library and the app, retro, split-point review (layout revisit triggers) | factory | WB-5 | 12 | no | none | ai-factory#55 |
| VER-1 | Foldable emulator verification and real-foldable plan (T5/T6) | app | WA-6 | 20 | **owner (emulator install about 1-2 GB)** | `adaptive`, `testing-setup`, `android-cli` | new |
| LATER | `ads-admob` adapter (vet SDK and licence; AdMob account; UMP; Play declarations) | libs + app | owner decision to publish on Play | about 20 | **owner (account, SDK)** | `play-policy-insights`, `android-permissions-security` | new |

### 11.1 Totals reconciled with 40-60 calls per day
| Segment | Calls | Days at 50 (range 60 to 40 per day) |
|---|---|---|
| Docs (DOC-1, DOC-2) | 16 | 0.3 |
| Libraries to Gate G1 (LIB-0 to LIB-7) | 160 | 3.2 (2.7 to 4.0) |
| **Gate G1 total** | **176** | **3.5 (2.9 to 4.4)** |
| Later libraries for Wave A (LIB-8 to LIB-11) | 105 | 2.1 |
| App for Wave A (APP-0 to APP-3, WA-1 to WA-6) | 188 | 3.8 |
| **Wave A total (first sideload run on A063, WA-6)** | **469** | **9.4 (7.8 to 11.7)** |
| Wave B (WB-0 to WB-6, LIB-12) | 209 | 4.2 |
| **Plan total without VER-1 and LATER** | **678** | **13.6 (11.3 to 17.0)** |
| VER-1 (later) | 20 | 0.4 |

Comparison: the monorepo plan was 500 calls (S 190, A 115, B 195). The old text said "18 to 22 working days", which did not match its own call totals (500 calls is about 10 days); this plan reports days as calls divided by 50. The increase (about 180 calls) is the price of the owner's decisions: library publishing and catalog (about 50), adaptive/foldable layer (25), ads seam and wiring (43), split guards, DOC issues and per-library tests. Every issue is at most 45 calls (under a day). Estimates exclude owner waiting time and CI queue time; a one-time overrun risk sits in LIB-2 (tooling on AGP 9.5.3), LIB-7 (package access) and APP-1 (Hilt on AGP 9).

### 11.2 Skills per repo (install per repo, only these, after the repo exists)
Library repo: `android-cli`, `testing-setup`, `adaptive`, `edge-to-edge`, `android-permissions-security`, `navigation-3`, `glance-canonical-layouts`, `glance-appwidget-updates-and-memory`, `play-policy-insights`. App repo: `android-cli`, `testing-setup`, `adaptive`, `edge-to-edge`, `navigation-3`, `android-permissions-security`, `android-intent-security`, `play-policy-insights`, `jetpack-compose-performance`, `anr-audit-and-fix`, `android-profiler`, `r8-analyzer`, glance skills. Rule from `registry/android-skills.md`: read each SKILL.md once at install; install in a PR; record in `tech-stack.md`. `agp-9-upgrade` and `play-billing-library-version-upgrade` are not needed.

## 12. Registry entries (as each library matures: tests green, published, used by the app on A063)
One entry per published library (owned by the library repo, not by the pilot): `designsystem`, `access` (+ `onboarding`), `safety`, `settings`, `haptics`, `widgetkit`, `ads-*`, `device`, `prefs`, `feature-api`, `scan`; format as `registry/android-template.md`; maturity starts experimental, "validated" needs a second consumer or one week of use.

## 13. Open points for the owner
1. Layout A (recommended), B or C; naming of the library repo, the app repo and the Maven group.
2. Order: gated libs-first (G1 then interleave, recommended) or strict libs-before-app.
3. GitHub Packages as the channel; owner sets package access and tokens at LIB-7.
4. One `catalog` app instead of an app per library.
5. Confirm minSdk 31 and Shizuku spike-only (already approved); PC items stay out of `play` until a Play declaration is decided.
6. VER-1: emulator install (about 1-2 GB) when foldable verification starts.

## 14. Unverified
Stable release containing `collectFoldingFeaturesAsState`/`currentWindowAdaptiveInfoV2`; `android preview render` on our project; official screenshot testing with AGP 9.5.3 in practice; `window-testing` APIs; hinge-aware behavior of `ListDetailPaneScaffold`; GitHub Packages quotas and the Actions-access setting; ABI validator for Android libraries; large-screen orientation-lock behavior at targetSdk 36; whether the AdMob SDK adds `ACCESS_NETWORK_STATE`; Hilt on AGP 9.5.3; Navigation 3 stability.
