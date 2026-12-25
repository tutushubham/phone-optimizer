# Phone Optimizer: architecture

Author: Android Architect. Status: the owner approved the layout and the plan; the library repo is `android-libs` and the Maven group `io.github.tutushubham`. Inputs: `requirements.md` (F, X, D, L, FD, AD), `prd.md`, `research/feasibility.md`. Companions: `modules.md`, `tech-stack.md`. The design language is in `design-system.md`; here the design system is only a library boundary. The build plan lives on the project board.

## 1. Shape
Two repos plus the factory repo. Libraries are built and tested first, then consumed by the app, from source at a pinned commit until the first release (2.2).

```
android-libs  (one repo, many independently versioned artifacts)
  model  feature-api  designsystem(+adaptive)  prefs  device  haptics  access  disclosure  onboarding
  safety  settings  widgetkit  ads-api  ads-ui  ads-fake  scan  ads-admob(later)  testing
  catalog (sample app, not published)   build-logic   [bom after the first stable set]
        |  composite build from source at a pinned commit (local and CI); published artifacts from the first release
        v
phone-optimizer  (app repo; flavors full | play)
  :app (shell + app identity)   feature/*  (Play-safe features)   advanced/*  (Play-problematic or conditional, `full` only)
```
### v0.1: the first installable build
Owner decision (2026-12-10): the app comes first. v0.1 is the first build on the owner's phone and comes before any further library card.

| Card | Scope in v0.1 |
|---|---|
| APP-0 #11 | App repo skeleton, flavors `full`/`play`, minSdk 31, android-libs from source at a pinned commit (2.2), CI |
| APP-1 #12 (cut down) | DI (Hilt), Navigation 3 shell, home from `FeatureRegistry` |
| WA-1 #16 | F1 battery |
| WA-2 #17 | F2 shortcuts, F6 memory |

- Libraries: only built ones (`model`, `designsystem`, `feature-api`, `device`; `prefs` and `haptics` if the shell needs them). No new library module until the app consumes the existing ones.
- Delivery: `fullDebug`, debug-signed, installed on A063 with adb. Nothing is released or published.
- Deferred until v0.1 is in use, each built when its feature card is next: ads (`ads-api`, `ads-ui`, `ads-fake`: LIB-10 #18, APP-3 #19; `ads-admob` #34), `onboarding` (#52) and further fold and posture work (posture sweep in #24, VER-1 #33, per-screen posture previews). What is already built stays.
- After v0.1: F4 (needs only `access`) and F5 (needs `access` and `safety`, since it changes a system setting), then WA-6 integration. Optional access is asked at first use (X1); onboarding is not in Wave A.

Inside a module: public API in the module root package or `api`, implementation `internal` (Kotlin `explicitApi()` on all libraries), State is hoisted to ViewModels (`StateFlow`); screens are stateless composables that take an `info: AdaptiveInfo` parameter, defaulting to `rememberAdaptiveInfo()` (section 7), so tests and previews can inject any size or posture.

## 2. Layout decision
### 2.1 One library repo, many modules, plus an app repo
The library repo holds many Gradle modules, each with its own tests, `version` and published artifact (tag `<module>/vX.Y.Z`), so a second app consumes only what it needs. Cost: one clone, one CI file, one publish workflow; a cross-module change is one atomic PR. Each module builds with only its declared dependencies in its own CI job (`:mod:check`), and the dependency-direction guard enforces isolation. The repo can later be split by domain or per module with history (`git subtree split`) because modules are already independent artifacts. Honest cost: per-module tags and a small release workflow; until 1.0, lockstep bumps are allowed (2.4).

Rejected alternatives, one line each:
- One repo per module (about 14): 14 CIs, publish workflows and READMEs plus version skew, out of proportion for one owner; the isolation it gives is already enforced by per-module CI jobs.
- A few repos by domain (`ui-libs`, `platform-libs`, `ads-libs`): `designsystem`, `ads-ui` and `access` couple across repos; stays a split point if one domain needs a different release rhythm or owner.
- Monorepo with the app: reuse boundary enforced by rule only; rejected by the owner.

### 2.2 How the app consumes the libraries
| Stage | Mechanism | Notes |
|---|---|---|
| Local builds (until the first release) | **Composite build from source**: app `settings.gradle.kts` reads the Gradle property `factoryLibs.path` (absolute path of an android-libs clone, set in `~/.gradle/gradle.properties`) and calls `includeBuild(path)`; Gradle substitutes `group:module` coordinates automatically. An absolute path works from any checkout, including a git worktree under `<app>/.claude/worktrees/`. The build fails with a clear message when the property is missing | One IDE session edits both repos; a bug found in the app is fixed in the library and verified immediately; no publishing, no token. The clone is checked out at the pinned commit for a reproducible build |
| App CI (until the first release) | **Same composite build at a pinned commit**: the app repo records the android-libs commit (`factoryLibs.commit` in the app's `gradle.properties`); CI checks android-libs out at that commit into the workspace (`actions/checkout` with a read-only token for the private repo, stored by the owner as the Actions secret `ANDROID_LIBS_TOKEN`) and passes `-PfactoryLibs.path=<checkout>` | Reproducible: the app sees only the pinned library code. Bumping the pin is a reviewed app PR |
| Releases (from the first release tag) | **Published artifacts**, pinned in the app's `libs.versions.toml` | Gated by android-libs#31; nothing is released for v0.1 |
| Verification of a publication | `publishToMavenLocal` on this PC | Local check of POM and resolution only (not a distribution channel) |

Rule: a library fix needed by the app lands as a library PR with a regression test (L4); once merged, the app bumps the pinned commit (after the first release: a patch release and a version bump). In development the composite build makes this one session.

### 2.3 Publishing channel: GitHub Packages (Maven)
Used from the first release on (gated by android-libs#31); v0.1 needs none of it.
Cost $0 for a few MB of AARs within the plan's storage and transfer quota. Same host as the code and CI, no new service, no signing.
- **Writing:** library CI uses the workflow `GITHUB_TOKEN` (`packages: write`); no stored secret.
- **Reading in app CI:** `GITHUB_TOKEN` when the package grants the app repo Actions access (package settings, owner action), else a fine-grained PAT (read packages) the owner stores as an Actions secret.
- **Reading locally** (only when not using the composite build): `gpr.user`/`gpr.key` in `~/.gradle/gradle.properties`, never in a repo. Maven reads need authentication even for same-owner private packages.
- Agents never read or print any token.

Rejected: Nexus (a service to run for one owner); mavenLocal as a channel (local-only, cannot serve CI or a second machine; used only for the publication check); JitPack and Maven Central (public repos only, Central needs namespace and GPG signing; a later option if the libraries go public).

### 2.4 Versioning and compatibility policy
| Topic | Policy |
|---|---|
| Scheme | SemVer per artifact. Maven coordinates `io.github.tutushubham:<module>:<version>`. `0.x` until the pilot's first release consumes the module; then `1.0.0` after an API review |
| `0.x` | Minor may break; patch is fixes only. Lockstep bumps allowed for foundation modules (`model`, `designsystem`, `feature-api`) |
| `>= 1.0` | Breaking change = major; additive = minor; fix = patch. Deprecate for one minor before removal. Binary-compatibility check in CI (Kotlin ABI validation or `binary-compatibility-validator`) |
| Inter-module deps | Published as `api`/`implementation` on the sibling's version at release; app resolves highest. A dependent module re-releases when a dependency's major changes |
| Toolchain | Libraries and app share one `compileSdk`/AGP/Kotlin/Compose-BOM line (recorded in each library `README` compat table); a library bumps it in a minor while `0.x`, a major after 1.0. minSdk 31 |
| Release | Tag `<module>/vX.Y.Z` triggers publish of that module; a `bom` platform artifact lists the latest compatible set once 5 or more modules are stable (app pins one BOM version instead of N) |
| Changelog | One `CHANGELOG.md` per module, written at release |

### 2.5 Standalone tests and the catalog app
- Each module: JVM unit tests, Robolectric Compose tests where it has UI, screenshot tests of library UI in `catalog` (the screenshot plugin is applied to apps only), and an API/contract test suite where it defines a contract (`AdsProvider`, `AccessProvider`). CI job per module runs `:module:check` with only that module's dependencies on the classpath (matrix generated from `./gradlew listModules`).
- **`catalog`**: one installable app in the library repo, one isolated screen per library using only that library's public API (plus `designsystem`). It is the manual (M) test on the phone and the screenshot gallery, and serves as the sample app per library. If it grows past about 15 screens, split into per-library samples.
- Foundation gate: no library is consumed by the app until its unit tests, screenshot tests and catalog screen are green at the pinned commit. Publishing is required only before an app release.

## 3. Dependency rules (enforced in CI, section 8)
| # | Rule |
|---|---|
| LR1 | Libraries never depend on the app repo and contain no app identity (name, About or help copy, app package). Root package is the library's own |
| LR2 | Libraries are **DI-agnostic**: no Hilt/Koin dependency; contracts take interfaces and lists in constructors. The app does the wiring. (Keeps catalog and tests simple and any consumer free to choose DI) |
| LR3 | Layers inside libraries, lower never depends on higher. L0 `model`. L1 `designsystem`, `prefs`, `device`, `scan`, `feature-api`, `ads-api`. L2 `haptics`, `access`, `disclosure`, `safety`, `widgetkit`, `ads-ui`, `ads-fake`. L3 `onboarding`, `settings`, `ads-admob` (optional). `testing` is test-only |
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
2. `access` (library) has L1 providers that need no restricted permission (WRITE_SETTINGS, usage access). `advanced/*` contribute Shizuku, All-files, READ_MEDIA and installed-apps providers the same way. `onboarding` and the Permission Manager (deferred, section 1) list whatever providers exist.
3. A feature with a missing or skipped access shows the prompt at first use (X1) and the fallback from `requirements.md` (deep link, picker mode, guided queue).
4. `Entitlements.isEnabled(featureId)` with a no-op returning true lives in `feature-api` (X12); no billing module until a paywall exists.

## 5. Flavor strategy (D1 to D5)
Product flavor dimension `distribution` in the **app repo**: `full` (owner build) and `play`. Same code base, two assemblies. Classes (PS, PC, PP) and the reasons are in `requirements.md` section D.

### 5.1 Location per item
| Item | Lives in | `full` | `play` |
|---|---|---|---|
| F1 battery, F2 shortcuts, F3 widget (status and shortcuts), F6 memory | `feature/*` | yes | yes |
| F4 cache helper (launcher-intent list; usage-access sizes optional) | `feature:cache-helper` | no | yes |
| F4 clear cache (Android's dialog; All files access) | `advanced:clear-cache` | yes | no |
| F5 brightness presets (WRITE_SETTINGS) | `feature:brightness` | yes | yes, removable in one line |
| F10 photo finder, picker mode | `feature:photo-finder` | yes | yes |
| F10 whole-library scan, F11 media/Downloads (`READ_MEDIA_*`, PC) | `advanced:large-files` (F11), `advanced:media-access` (F10) and feature parts under `advanced/*` | yes | no (promote by changing one `fullImplementation` line and removing its permission from the banned list, after a Play declaration) |
| F11 All-files part, F9 junk scan, F7 batch cache, F8 stop apps, `QUERY_ALL_PACKAGES`, Shizuku (PP) | `advanced:*` (`elevated`, `restricted-access`, ...) | yes | never |
| Accessibility automation (PP) | not built | n/a | n/a |
| Ads (AdMob adapter) | `ads-admob` library, consumed `playImplementation` | no | yes (later) |

### 5.2 Physical exclusion
| Mechanism | Detail |
|---|---|
| Dependencies | `advanced/*` and `ads-admob` are reachable only through `fullImplementation(...)` / `playImplementation(...)` in `:app`. `play` runtime classpath has no `:advanced:` project |
| Manifest | Restricted permissions, the Shizuku provider and ad meta-data live in the manifests of the excluded modules, so they merge only into the flavor that includes them. Base `:app` manifest declares no sensitive permission and no `INTERNET`. Optional defense-in-depth: `tools:node="remove"` lines in `src/play` for the banned list (CI still fails first; the removal must not hide a bug) |
| Resources and strings | Strings, drawables, help copy and onboarding text for removed features are inside the excluded modules (or come from their `FeatureEntry`), never in shared modules |
| Wiring | `src/full/.../FullBindings` installs the advanced Hilt modules and the NoOp ads binding. `src/play/.../PlayBindings` installs the `play` ads binding. Shared code never references either |
| Degradation | Play-safe fallbacks (photo picker, SAF folder pick, deep links, guided queue) are in shared feature code, so `play` stays useful without the excluded modules |

### 5.3 CI guards
A single policy file `distribution-policy` at the repo root (allowed classes, banned permissions, components and classpath entries per flavor, banned words) drives all checks (section 8), so promoting a PC item is a one-line, reviewed change. The guard tasks live in the app's `build-logic` (`po.guards`); `./gradlew -p build-logic test` runs each against the real policy once passing and once on a deliberate violation. D5 is also enforced at runtime: the registry provider refuses a class the flavor does not allow.

## 6. Ads seam (AD1 to AD8; no ad SDK now)
### 6.1 Modules and contracts (library repo)
| Module | Contents | Platform deps |
|---|---|---|
| `ads-api` (pure Kotlin) | `AdsProvider` (state flow: Uninitialized, Ready, Disabled; `initialize()` only when consent allows; `request(placement, sizeHint)` returns a flow of Loading, Loaded(handle), NoFill, Failed, Hidden), `AdHandle`, `AdPlacement` (id, type banner/native placeholder, allowed `AdContext`), `AdContext` (Browse, List, Detail, Settings plus banned Widget, OnboardingPermission, DestructiveConfirm, ActionProgress, ActionResult, Launch), `AdSlotPolicy` (allow-list of slots; banned contexts refused), `ConsentProvider` (state flow Unknown, Required, NotRequired, Obtained(canRequestAds); `requestIfRequired(host)`, `privacyOptionsAvailable`, `showPrivacyOptions(host)`), `ConsentHost` (abstracts the Activity), **`NoOpAdsProvider` and `NoOpConsentProvider`** (Disabled; slots measure zero size, no reserved gap), `AdsProviderContract` test suite (test fixtures) | none |
| `ads-ui` | `AdSlot(placement)` composable; `LocalAdsProvider`, `LocalAdRenderer`, `LocalAdContext`; `AdRenderer` (providers supply how a handle is drawn, so `ads-ui` has no SDK); "Ad" label and spacing from controls (AD4); slot geometry through the design-system scaffold (6.2) | `designsystem`, `ads-api` |
| `ads-fake` | `FakeAdsProvider` (scriptable load delay, fail, no-fill; draws a clearly labelled "Test ad" box in banner/native sizes), `FakeConsentProvider` (scriptable Required -> Obtained) | `ads-ui` |
| `ads-admob` (**later**, after vetting and an account; not created yet) | AdMob adapter: `AdMobAdsProvider`, UMP-backed `ConsentProvider`, `AdRenderer`; manifest: `INTERNET`, `AD_ID`, AdMob app-id meta-data. Must pass `AdsProviderContract` with test ad unit ids | AdMob and UMP SDKs |

### 6.2 Adaptive slot placement
Screens never position ads. The `designsystem` scaffold has no ad areas yet; LIB-10 adds them, and they choose geometry from `AdaptiveInfo`:
| Situation | Slot placement |
|---|---|
| Compact, portrait | One anchored adaptive banner above the bottom bar, only on List/Browse contexts, with spacing from controls |
| Medium/expanded, list-detail | Footer of the list pane or end of the list; never in the rail, never across panes |
| Book (vertical fold) | Inside one pane footer; nothing across the hinge (FD4) |
| Tabletop (horizontal fold) | Collapsed (no slot): the lower half holds controls; ad spacing rule cannot be met |
| Any posture, banned `AdContext` | `AdSlot` renders nothing; in debug it throws, so a test fails (AD3) |

### 6.3 Proving the swap without an SDK
1. Feature code uses only `AdSlot(placement)`. Providers are chosen in the app's flavor source sets: `src/full` binds NoOp; `src/play` binds NoOp (nothing ships) and `FakeAdsProvider` in `playDebug` only.
2. Tests: the same feature screen is rendered with NoOp, Fake and a failing Fake; screenshots show no gap, a labelled test ad, and a collapsed slot. `AdsProviderContract` runs against NoOp and Fake now and against `ads-admob` later. A banned-context test fails on an ad in a banned place. Consent test: no `request` before `canRequestAds`.
3. Catalog screen toggles NoOp <-> Fake live on the phone.

### 6.4 Where the AdMob adapter plugs in later
New library module `ads-admob` (no change to existing modules beyond the ad areas LIB-10 adds to `designsystem`) -> app `build.gradle` adds `playImplementation(io.github.tutushubham:ads-admob:x.y.z)` -> `src/play/.../PlayBindings` binds `AdsProvider`, `ConsentProvider` and `AdRenderer` to it -> the `play` merged manifest then contains `INTERNET` and `AD_ID` from that module and nothing else of its own; the guard's allow-list for `play` changes in the same PR and is fixed when the SDK is vetted. Adding the adapter also needs: AdMob account, UMP consent message, Play Console ads declaration and data-safety update, privacy policy (owner actions and later issues).

## 7. Adaptive and foldable architecture (FD1 to FD6)
### 7.1 The adaptive layer (in `designsystem`)
| Piece | Purpose |
|---|---|
| `AdaptiveInfo` (plain data) | `widthClass`, `heightClass`, `posture` (Flat, Book, Tabletop), `fold` (bounds, orientation, half-opened, separating, occluding; null if none) |
| `rememberAdaptiveInfo()` | Builds it from the window size and the fold reported by a `FoldProvider`; the default `WindowFoldProvider` reads Jetpack WindowManager `WindowInfoTracker`. `FoldingFeature` gives state, orientation, occlusion type, `isSeparating` and bounds, **not** the hinge angle. Tabletop = HALF_OPENED + HORIZONTAL; book = HALF_OPENED + VERTICAL; dual-screen devices count as separating even when FLAT |
| `LocalFoldProvider` + `MutableFoldProvider` | Tests, previews and screenshot tests set any fold without hardware, or pass an `AdaptiveInfo` straight to a layout. This is what makes foldable behavior verifiable without a foldable |
| `AdaptiveScaffold` | Nav bar (compact) -> rail (medium and up), chosen by `navigationFor(info)` (`NavigationSuiteScaffold`). No ad areas yet (6.2) and no insets: the app handles insets and edge-to-edge (`AppShell`) |
| `HingeSafe` | Exposes the fold bounds and safe zone (bounds plus 16dp) in local coordinates and keeps children out of the zone when the fold is separating or occluding |
| `TwoPane(first, second)` | A separating fold is the boundary (side by side or above and below), else split by width; no side-by-side pane under 320dp, own gutters and scroll per pane. List-detail routing is not in the library: the app uses Navigation 3 scenes |
| `TabletopLayout(top, bottom)` | Content above a separating horizontal fold, controls below, **placed by hinge bounds, never a 50/50 split** (per the official tabletop guidance); otherwise one scrolling column |
| Rules | Nothing important across `hinge.bounds` when separating; essential controls reachable in every posture; state in ViewModel or `rememberSaveable` so rotation, fold and unfold keep selection, scroll position, running scan and open dialog (FD3); manifest keeps the activity resizable and adds no orientation lock |
| Not used | The new `mediaQuery`/`UiMediaScope` posture API is behind an experimental flag (`ComposeUiFlags.isMediaQueryIntegrationEnabled`) in the docs read; do not depend on it. The wrapper isolates this: switching later touches only `designsystem` |

Verified versions on Google Maven (2026-11-27): `androidx.window:window` 1.5.1 stable (1.6.0-alpha05 exists), Compose Material 3 Adaptive 1.3.0 stable (1.4.0-alpha03 exists), `material3-window-size-class` 1.5.0 stable.

### 7.2 Verification
The tiers T0 to T6 (what each covers and cannot cover), the screenshot matrix and the per-module, per-feature and per-flavor test plans are in `testing-strategy.md`. The adaptive layer is built so every tier can inject any size and posture through an `info: AdaptiveInfo` parameter or `LocalFoldProvider`.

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

## 10. Spike plan
Spike code lives on throwaway branches `spike/<issue>-<name>` in the app repo (a debug-only screen in `fullDebug`), never merged; the durable output is a result comment on the issue. Order: (1) F1.2 cycle count inside the battery feature; (2) F4.2 cache sizes inside the cache helper; (3) Shizuku on A063 (spike only: install manager, wireless-debug start, bind, permission, one harmless command; client size; `UserService` need); (4) F8.0 force-stop; (5) F7.0 cache trim route; (6) F9.0 All-files scan; (7) F10.0 hashing speed (decides Room). F7.0 needs no app UI and only the elevated module, so it may run early, before F8 ships. Tooling spikes: hinge-aware list-detail and `window-testing`, deferred with posture work; GitHub Packages access from app CI, before the first release. Settled: Navigation 3 (`feature-api` exposes it, `tech-stack.md`), the screenshot tool (LIB-2) and the ABI check (LIB-7).

## 11. Registry entries
The factory finds reusable code through its `registry/modules.yml` (fields listed at the top of that file). `android-libs` has one entry there listing each module with its purpose and usage doc; the card that adds or changes a library updates it. Maturity starts experimental; "validated" needs a second consumer or one week of use.

## 12. Open questions
- Owner: PC items stay out of `play` until a Play declaration is decided.
- Owner approval needed to install the emulator (about 1-2 GB) when foldable verification (T5) starts; a real foldable (T6) is the owner's call.
- With posture work, after v0.1: hinge-aware behavior of the Navigation 3 list-detail scene strategy; `adb shell wm size` widening on A063.
- Before the first release: GitHub Packages Free plan quota (500 MB storage, 1 GB transfer per month), the package Actions-access setting for app CI, authenticated reads of private packages.
- Large-screen orientation-lock behavior at targetSdk 36.
- Whether the AdMob SDK adds `ACCESS_NETWORK_STATE` to the `play` manifest.
