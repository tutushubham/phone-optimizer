# Phone Optimizer

An offline Android device-care app: battery health, shortcuts to the settings that save power, cache clearing (Android's own dialog in `full`, a guided helper in `play`), memory info, brightness presets, a home-screen widget, and an advanced layer (junk scan and large files; batch cache clear, stop apps and a photo finder are planned). It reports what the phone actually measures and never makes "boost" claims.

Built by the AI factory as its first pilot, on top of standalone reusable libraries, with a `full` and a `play` flavor so Play-problematic features can be left out.

## Highlights
- **Honest device care:** shows what the phone measures and links to the right system settings, with no "boost" claims.
- **Modular:** an app shell plus feature modules (battery, shortcuts, memory, brightness, cache helper in `play`, widget) on the shared [android-libs](https://github.com/tutushubham/android-libs).
- **Two flavors:** `full` and `play`, with build guards driven by `distribution-policy` so Play-problematic features stay out of the Play build.
- **Product docs:** brief, PRD, testable requirements, architecture, design system, per-screen specs and a test strategy in `docs/`.
- **Built by agents:** planned, built, reviewed and tested by the [AI Android studio](https://github.com/tutushubham/ai-factory), with every change going through a pull request.

**Stack:** Kotlin, Jetpack Compose and Material 3, Hilt, Navigation 3, Glance, AGP 9.5, minSdk 33.

## Progress
Live Kanban board (all tasks, status, owner): https://github.com/users/tutushubham/projects/2
Issues: https://github.com/tutushubham/phone-optimizer/issues

## Docs
| File | Content |
|---|---|
| `docs/brief.md`, `docs/prd.md`, `docs/requirements.md` | The owner's brief; product requirements; testable requirements |
| `docs/architecture.md`, `docs/modules.md`, `docs/tech-stack.md` | Structure, libraries, flavors, versions (the build plan is on the board) |
| `docs/testing-strategy.md` | Test tiers, matrix, and plans per module, feature and flavor |
| `docs/design-system.md`, `docs/ux-flows.md`, `docs/design-decisions.md`, `docs/screens/` | Design language, flows, design decisions, one spec per screen |
| `docs/research/` | Feasibility and policy research |

## Status
Built in both flavors: Battery (F1), Shortcuts (F2), Widget (F3), Cache helper (F4), Brightness (F5) and Memory (F6), under `feature/`. Built in `full` only: Junk scan (F9) and Large files (F11), under `advanced/`. More come with v0.1 (`docs/architecture.md` section 1). The shared libraries live in [android-libs](https://github.com/tutushubham/android-libs) and are built from source.

## Build
Set the path of an android-libs clone, checked out at `factoryLibs.commit` from `gradle.properties`, once in `~/.gradle/gradle.properties`:

```
factoryLibs.path=C:/dev/android-libs
```

Then run `./gradlew assembleFullDebug check`, or `./gradlew installFullDebug` with the phone connected.
