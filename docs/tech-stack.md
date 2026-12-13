# Phone Optimizer: tech stack

Status: the owner approved the layout and the plan. Versions checked 2026-11-27 against Google Maven, Maven Central and the GitHub API (latest stable unless marked). Base for both repos = `android-template` (listed in the factory's `registry/modules.yml`): Gradle 9.9.2, AGP 9.5.3, Kotlin 2.4.21, Compose BOM 2026.11.01, JDK 21, compileSdk 37.2. Single source of truth for versions in each repo: `gradle/libs.versions.toml`; both repos use the same toolchain line (compat policy in `architecture.md` 2.4). Two repos: the library repo (`android-libs`, Maven group `io.github.tutushubham`) and the app repo (`phone-optimizer`). Layout, consumption, publishing channel and versioning: `architecture.md` section 2.

## Core choices
| Area | Choice | Version | Repo | Why / alternative rejected |
|---|---|---|---|---|
| Language/UI | Kotlin, Jetpack Compose, Material 3 | M3 1.5.0 stable (BOM-managed) | both | Template baseline. Expressive APIs are wrapped inside `designsystem`, so UX decisions (`design-system.md`) do not touch other modules |
| Adaptive and fold | `material3-window-size-class` 1.5.0, Compose Material 3 Adaptive (`adaptive`, `adaptive-layout`, `adaptive-navigation`) **1.3.0 stable** (1.4.0-alpha03 exists), Jetpack WindowManager `androidx.window:window` **1.5.1 stable** (1.6.0-alpha05 exists), `window-testing` for tests | verified on Google Maven | libs (`designsystem`) | Official; list-detail scaffolds, `collectFoldingFeaturesAsState()`, `FoldingFeature` (state, orientation, occlusion, `isSeparating`, bounds; no hinge angle). Only `designsystem` uses them; apps get `AdaptiveInfo`. New `mediaQuery`/posture API is experimental: not used |
| Navigation | Navigation 3 (skill `navigation-3`) | 1.2.2 | app, libs (`feature-api`) | Features contribute destinations through `FeatureEntry` |
| DI | **Hilt** (KSP) in the **app repo only**; libraries are DI-agnostic (constructor injection, lists/interfaces) | 2.60.1, KSP 2.3.15 | app | Builds on AGP 9.5.3 with Kotlin 2.4.21 (APP-1 #12, first attempt). `@IntoSet` multibinding builds the feature/access registries and lets a flavor include or omit a module without code change. Rejected for libraries: forcing Hilt on every consumer and on standalone tests. Rejected: Koin 4.2.2 (runtime failures, flavor wiring by hand), manual DI. Fallback if Hilt fails on AGP 9.5.3: Koin (max 3 attempts); the risk does not touch the libraries |
| Async/state | Kotlin coroutines + Flow, ViewModel + `StateFlow`, unidirectional data flow | AndroidX/JetBrains | both | Standard; scans cancellable, off main thread (X13) |
| Settings storage | DataStore Preferences | 1.3.0 | libs (`prefs`) | Official, small. No SharedPreferences |
| History (X10) | DataStore with JSON via kotlinx.serialization, capped (about 200 entries) | | libs (`safety`) | Simplest thing that works |
| Database | **None now.** Room 2.8.5 only if the F10 spike shows a persistent hash index is needed | | app | Reuse-before-build |
| Background | WorkManager (`work-runtime-ktx`) for periodic widget refresh: the system's own period cannot be requested from code, and Glance already depends on WorkManager | 2.12.0 | libs (`widgetkit`) | |
| Widget | Jetpack Glance (`glance-appwidget`; `glance-material3` for the colour bridge) | 1.2.0 stable (1.3.0-alpha02 exists) | libs (`widgetkit`) | Official |
| Elevated access | Shizuku API client (`dev.rikka.shizuku:api` + `provider`) | 13.1.5 (Maven Central) | app (`advanced:elevated`), spike first | See vetting below. Spike-only approval given 2026-11-27 |
| Ads | **No SDK now.** `ads-api`/`ads-ui`/`ads-fake` contracts and providers. Later `ads-admob` library: AdMob SDK + User Messaging Platform (UMP) for consent | not chosen | libs; app `playImplementation` later | Vet licence, size and privacy before adding; AdMob account needed; PRD non-goal until then |
| Billing | **None.** `Entitlements` no-op in `feature-api` | | libs | Billing module only when a paywall exists |
| SDKs | compileSdk 37.2 (template), **targetSdk 36**, **minSdk 31** (approved 2026-11-27) | | both | Material You dynamic color, no legacy branches; `EXTRA_CYCLE_COUNT` is API 34, guard it |
| Build | Gradle 9.9.2, AGP 9.5.3, version catalog, `build-logic` convention plugins in each repo (libraries: library, compose, publish, explicit API, test; app: app, feature, hilt, test, distribution guards) | | both | Standard "Now in Android" pattern. Kotlin `explicitApi()` on all libraries |
| Flavors | dimension `distribution`: `full` and `play` (`architecture.md` section 5) | | app | D1-D5; libraries have no flavors |

## Library publishing
| Topic | Choice | Notes |
|---|---|---|
| Publishing plugin | Gradle `maven-publish` (built in), AGP `singleVariant` publishing; tag `<module>/vX.Y.Z` triggers the release workflow | No new tooling |
| ABI check | Kotlin Gradle plugin ABI validation (built in): `model` now; Android libraries from 1.0 | With AGP built-in Kotlin it produces no dump for Android libraries |
| Standalone test | Per-module CI job, `catalog` sample app, screenshot gallery | `architecture.md` 2.5 |

## Quality and test stack (both repos; libraries first)
| Layer | Tool | Notes |
|---|---|---|
| Lint/format | ktlint (template, MIT, active) + Android Lint | detekt (Apache-2.0, active) **deferred** until a rule ktlint/Lint cannot express |
| Unit (JVM) | JUnit 4.13.2 (template), kotlinx-coroutines-test, hand-written fakes; Turbine for Flow (Apache-2.0, vet at first use) | Logic in pure-Kotlin modules |
| Compose UI + adaptive on JVM | Robolectric + `compose-ui-test-junit4` with `@Config(qualifiers=...)`, `window-testing` (`FoldingFeature` test factories, publisher rule) (Apache-2.0, vet at first use) | Runs without emulator; size qualifiers and injected `AdaptiveInfo` |
| Screenshot tests | **Compose Preview Screenshot Testing (official)**, AGP test suites (`testOptions { screenshotTests }`), recommended by the `testing-setup` skill for AGP >= 9.5.0-alpha03 (template is 9.5.3). Fallback 1 **Roborazzi** (Apache-2.0, Robolectric-based). Fallback 2 Paparazzi 1.3.5 stable (Apache-2.0) | Official tool first (reuse before building); try in this order, max 3 attempts total |
| Preview rendering | `android preview list/render` (Android CLI; PNG without a device or IDE) | Always `--no-metrics` |
| Instrumented | AndroidX Test + Compose UI test on the physical A063 (adb, USB) | Emulator only for foldable verification (owner approval, about 1-2 GB) |
| CI | GitHub Actions, one workflow per repo: `build test lint ktlintCheck` (libraries: per-module matrix; app: `full` and `play`) plus the guards in `architecture.md` section 8 | Same as template |

## Official Android skills per repo (candidates: install each when first needed and read its SKILL.md once; each repo's `docs/tech-stack.md` records what is installed)
Installed in the app repo (`.claude/skills/`): `adaptive`, `edge-to-edge`.
Library repo: `android-cli`, `testing-setup`, `adaptive`, `edge-to-edge`, `android-permissions-security`, `navigation-3`, `glance-canonical-layouts`, `glance-appwidget-updates-and-memory`, `play-policy-insights`. App repo: `android-cli`, `testing-setup`, `adaptive`, `edge-to-edge`, `navigation-3`, `android-permissions-security`, `android-intent-security`, `play-policy-insights`, `jetpack-compose-performance`, `anr-audit-and-fix`, `android-profiler`, `r8-analyzer`, glance skills. Install in a PR (rule: `registry/android-skills.md`). `agp-9-upgrade` and `play-billing-library-version-upgrade` are not needed.

## Shizuku vetting (rule: license, maintenance, security, size)
| Check | Result |
|---|---|
| Provenance | RikkaApps/Shizuku (server + manager app), RikkaApps/Shizuku-API (client libs). Official docs: https://shizuku.rikka.app/ and the repos' READMEs |
| License | Shizuku: Apache-2.0. Shizuku-API: MIT (GitHub API, 2026-11-27). Brand restriction (name/icon/app ID) is irrelevant: we use the API only |
| Popularity/health | About 34.8k stars, not archived, 544 open issues. Shizuku repo last push 2025-06-18; releases v13.5.3 (2023-11), v13.5.4 (2024-03), v13.6.0 (2025-05-25). API repo pushed 2026-11-19. Maven Central `api`/`provider` latest 13.1.5 (2023-09; stable, no newer client release). **Maintenance: moderate, slow release cadence**; accepted because the client surface is small and stable |
| Security | Server runs with adb (shell) or root privileges; our app only gets a binder and a per-app permission the user grants. Risk concentrates in what the app asks the shell to do. Mitigation: typed command allow-list (no free-form shell, no `pm clear`; F7.3), protected app list (F8.1), confirm + history (X10). Provider is protected with `INTERACT_ACROSS_USERS_FULL` per README. The user must install the Shizuku manager app separately (about 2.6 MB APK, GitHub release); we do not bundle or run it |
| Size | Client libs expected to be small (well under 1 MB); measured in the Shizuku spike |
| Transitive deps / hidden API | `api` needs `aidl`/`shared` and AndroidX annotation; hidden-API access may pull `AndroidHiddenApiBypass` (Apache-2.0, LSPosed); `Shizuku.newProcess` may be non-public in v13 so a bound `UserService` may be required. Resolved in the spike; any extra dependency is vetted separately |
| Start-up friction | Needs wireless debugging start after each reboot on non-root phones. Acceptable for the owner; guide screen in X2 |
| Play | PP: only in `advanced:elevated`, `fullImplementation`; never in `play` (D2, D3) |
| Verdict | **Pass with caveats**; spike-only approval given 2026-11-27. Added only in the app repo on a spike branch first. Fallback if it fails: user-run adb commands plus the F4 guided queue |

## Other vetting (verified 2026-11-27 via GitHub API/Maven)
| Item | License | Last push | Notes |
|---|---|---|---|
| Hilt/Dagger | Apache-2.0 | 2026-11-25 | Google-maintained; app repo only |
| Koin (fallback) | Apache-2.0 | 2026-11-06 | |
| Roborazzi | Apache-2.0 | 2026-11-24 | fallback screenshot tool |
| Paparazzi | Apache-2.0 | 2026-11-26 | stable 1.3.5, 2.0.0-alpha05 exists |
| ktlint | MIT | 2026-11-26 | |
| detekt | Apache-2.0 | 2026-11-26 | deferred |
| AndroidX (Compose, Material 3 Adaptive, WindowManager, Glance, DataStore, Room, Navigation, WorkManager) | Apache-2.0 | Google Maven | Official |
| AdMob SDK, UMP | Google terms | not vetted | Not added |

## Open questions
- Official screenshot testing, Roborazzi and Paparazzi on AGP 9.5.3; `android preview render` on our projects.
- Which stable adaptive/WindowManager release has `collectFoldingFeaturesAsState` and `currentWindowAdaptiveInfoV2`; `window-testing` APIs.
- Material 3 Expressive: in stable 1.5.0 or only in alpha (1.6.0-alpha01 exists).
- Shizuku client size and whether a `UserService` is required (spike).
- Robolectric and Turbine licence and version; ABI validator for Android libraries before 1.0.
- GitHub Packages quotas and the Actions-access setting; GitHub Actions minutes on the owner's plan.
- AdMob SDK permissions (`ACCESS_NETWORK_STATE`).
