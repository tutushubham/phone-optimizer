# Phone Optimizer

An offline Android device-care app: battery health, shortcuts to the settings that save power, a guided cache helper, memory info, brightness presets, a home-screen widget, and an advanced layer (batch cache clear, stop apps, junk scan, photo finder, large files). It reports what the phone actually measures and never makes "boost" claims.

Built by the AI factory as its first pilot, on top of standalone reusable libraries, with a `full` and a `play` flavor so Play-problematic features can be left out.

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
App skeleton (APP-0) with flavors `full` and `play`; first features: Battery (F1, `:feature:battery`), Shortcuts (F2, `:feature:shortcuts`) and Memory (F6, `:feature:memory`) and Cache helper (F4, `:feature:cache-helper`); more come with v0.1 (`docs/architecture.md` section 1). The shared libraries live in [android-libs](https://github.com/tutushubham/android-libs) and are built from source.

## Build
Set the path of an android-libs clone, checked out at `factoryLibs.commit` from `gradle.properties`, once in `~/.gradle/gradle.properties`:

```
factoryLibs.path=C:/dev/android-libs
```

Then run `./gradlew assembleFullDebug check`, or `./gradlew installFullDebug` with the phone connected.
