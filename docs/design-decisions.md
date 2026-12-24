# Phone Optimizer: Design Decisions, Gaps and Usability Test Plan

Owner: UX/UI Designer. Related: `design-system.md`, `ux-flows.md`, `screens/`. Status: the owner approved the design direction and plan; the library repo is `android-libs`, and component names are working names.

## 1. Decisions
| # | Decision | Why |
|---|---|---|
| D1 | Material 3 (Compose Material3 1.5.0 stable) with Expressive motion/shape bias; stable APIs only by default, experimental ones (`LoadingIndicator`, `MaterialShapes`) only with explicit opt-in behind fallbacks | Expressive core is stable in 1.5.0; some visuals are still experimental |
| D2 | App palette (teal seed `#2F6F73`, the app's brand, not the library's) default on; wallpaper colors opt-in; light/dark/system | The visual language depends on its own palette (owner, 2026-12-24) |
| D3 | Three destinations (Home, Tools, Settings); Wave B under Tools > Advanced in `full`; in `play` the Advanced section is absent | Minimal, honest, scales to rail on large screens |
| D4 | `ProvenanceLabel` on every number (Reported/Measured/Estimate/Not reported) | Makes honest claims structural (X9) |
| D5 | Destructive pattern: preview, confirm sheet, protected rows, measured result, undo where possible, local history | X10, `prd.md` principle 3 |
| D6 | No analytics; events are local history only | X8 |
| D7 | Haptics through platform constants; sound off by default, system effects only, no bundled audio | License-free, respects system settings |
| D8 | Original "care ring" icon concept; no booster cliches | Avoids copied artwork |
| D9 | A History screen is specified | X10 needs it and the PRD scope did not list it |
| D10 | Onboarding in `full` starts with "Start" to Home; access setup is an optional second step. In `play` the welcome leads to the consent page first | Wave A needs none; reduces nagging |
| D11 | Foldable support by posture: Book = two panes split at the real hinge bounds; Tabletop = non-scrolling context on top, scrolling content and actions below (also on compact flip-style windows); nothing interactive in the 16dp safe zone around a separating or occluding fold | FD1, FD3, FD4; follows the official adaptive guidance |
| D12 | List-detail is a layout spec, not a component name. Implementation follows the adaptive skill (Navigation 3 scene strategies), not `ListDetailPaneScaffold`; whether the app adopts Navigation 3 is the Architect's call | The skill says not to use the scaffolds; mechanism choice is architecture |
| D13 | Ads in `play`: banner only; three slots (`tools_end`, `help_end`, `about_end`) at the end of scrolling content; none on Home, Battery, Memory, Shortcuts, Brightness or any screen with selection or measured results; no interstitial, app-open or rewarded ads in v1 | `research/monetization-and-policy.md` section 7, AD3, AD7; calm, honest product |
| D14 | Consent: an app-owned explainer page in `play` onboarding, then the consent provider's form; "Not now" keeps the app fully usable with ads off; re-offered only from Settings > Ad choices (no nagging) | AD5, AD8, no dark patterns |
| D15 | Flavors: features absent from `play` leave no UI trace (no disabled or "not included" items); baseline `play` is Play-safe features only, Photo finder in picker mode | D2, D4, "no dead buttons" |
| D16 | The design system is a brand-neutral library: brand seed colors, icon and all copy live in the app; component names carry no app meaning (`SourceLabel`, `StateCard`, ...) | L1, L5 |
| D17 | Privacy copy is flavor-specific; `play` never says "nothing leaves this phone" | Honest claims (X9) |
| D18 | The library has a catalog app with a fold simulator ("posture lab"), so posture and hinge rules are testable before any foldable | FD6, L2 |
| D19 | Visual direction "living instrument" (`design-system.md` 5a) over an editorial and an Expressive-shapes direction | Strongest presentation that still draws only real numbers (owner, 2026-12-24) |

## 2. Requirement gaps and defaults
- F8 candidate-app source is unspecified (the running list is limited; usage stats needs usage access).
- F4 list scope: system apps are included by default.
- F5: the 20% preset is fixed by default, with an optional slider.
- X5 contact details are pending.
- X3 has no "use wallpaper colors" toggle; it is added as a Settings extra.
- No requirement needs a deceptive or Play-risky UI pattern. All flagged copy is within the honest-claims reference.

## 3. Usability test plan (owner runs on the Nothing Phone (1), about 30 minutes)
Participants: the design asks for 5 people; the owner is a real but biased user, so ask 4 others (family, friends) to try Wave A tasks; Wave B tasks only for the owner (needs Shizuku). Observe, do not coach. Record time and errors on paper. No real users have been involved yet, so all findings from the design are heuristic until run.
| # | Task (no hints) | Success looks like | Measure |
|---|---|---|---|
| T1 | Find out the battery temperature and whether the phone reports cycle count | Reads value and "Not reported" correctly | time, misread |
| T2 | Open the setting to turn on Battery saver | Reaches the system screen in 2 taps | taps |
| T3 | Dim the screen to 20% then put it back | Uses presets and Restore; copes with the permission prompt | errors, time |
| T4 | Clear the cache of 3 apps with the guided helper | Completes the queue | time, hesitation |
| T5 | Say what the app will and will not do before allowing anything (onboarding) | States skip/no-access consequences | comprehension |
| T6 (owner) | With Shizuku stopped, open Batch cache clear and explain what is wrong and what to do | Understands "not running" card | time, errors |
| T7 (owner) | Delete 5 files in Junk scan, then say what was deleted and how much was freed | Reads measured result; finds history | comprehension |
| T8 | Add the widget and use a button | Works | success |
| T9 | Change font size to largest and display size to largest, repeat T1 | No clipped content | defects |
Post-task questions (3): "What did you think the app did?", "Did any text feel pushy or unclear?", "Anything you were afraid to tap?". Rate each task: success / success with help / fail. Defects go to issues with severity. Also run the A063 checks: TalkBack on for T1-T3, animation scale off for T3, 200% font.

## 4. Posture, ad and flavor checks (not run yet)
Run later, on an emulator with a foldable device profile and on a real foldable (neither is available now; the emulator needs the owner's approval). Today the same cases run as screenshot and unit tests with the posture lab (`design-system.md` 12). Pass/fail uses the acceptance of each screen spec.
| # | Setup | Task | Pass |
|---|---|---|---|
| P1 | Closed to open, mid-task | Start the cache queue (2 of 4 done), unfold, fold, unfold | same queue position, selection and scroll; no restart; focus on the same element |
| P2 | Book posture | Open Cache helper, History, Settings, Help | two panes split at the hinge; no text, control or row across the fold; each pane scrolls on its own |
| P3 | Tabletop | Battery, Cache helper, Brightness (and Photo compare) | context on top, scroll and actions at the bottom; Next/Skip/Stop and presets reachable with one hand; no scrolling content crosses the fold |
| P4 | Tabletop, font 200% | Battery, Cache helper | fits or falls back to the normal layout; nothing clipped |
| P5 | Rotate, split-screen and cover display | Home, Photo compare | no clipping at 360dp and 840dp; no state loss; widget re-renders correctly on both displays |
| P6 | `play` build, fake ad provider | Visit every screen and tap every visible button | no dead button, no mention of removed features (Tools, Home, Help, About, onboarding, widget) |
| P7 | `play`, fold and unfold on Tools and Help | Watch the ad slot | labelled "Ad", 24dp clear of controls, never across the fold, no layout jump, no slot on a banned screen |
| P8 | `play`, first run | Choose "Not now" on the consent page, then find Ad choices in Settings | app fully usable, no ad shown, privacy options reachable in 2 taps |
| P9 | `play`, TalkBack on | Tools with a slot, consent page | "Advertisement" announced, slot skippable, consent buttons labelled |
| P10 | `full` build | Search all screens for ad or consent UI | none |
Limits: the emulator does not reproduce real hinge or crease behavior; only a real foldable covers ergonomics. Findings stay heuristic until run with people.

## Open questions
Owner:
- Brand: keep the seed teal `#2F6F73` and the "care ring" icon concept, or a color/style preference? Is the app name final (working title kept)?
- History retention default: 200 entries or 90 days.
- Battery capacity estimate: wanted at all? If yes, confirm the A063 design capacity; hidden by default.
- `play` baseline: Photo finder in picker mode only and Large files absent, or the library-scan variant if a Play declaration is later approved?
- Brightness presets (WRITE_SETTINGS) in `play`: keep pending the declaration check, or remove up front?
- Ads (D13): confirm no ads on Home and no interstitials (this lowers revenue; Home is the busiest screen).
- Consent (D14): confirm that "Not now" means no ads, with re-offer only from Settings.
- Component names (D16): confirm the neutral names (`design-system.md` section 11) with the brand kept in the app.

Unverified items (Shizuku steps on Nothing OS, trash retention, ad placement review, picked-photo deletion, `play` privacy wording, foldable behavior, contrast values, haptic API levels) are listed in the Open questions of `ux-flows.md` and `design-system.md`.
