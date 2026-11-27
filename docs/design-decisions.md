# Phone Optimizer: Design Decisions, Gaps and Usability Test Plan

Owner: UX/UI Designer. Related: `design-system.md`, `ux-flows.md`, `screens/`. Labels: **[A]** assumption, **[U]** unverified.

## 1. Decisions (recommended, awaiting owner approval)
| # | Decision | Why |
|---|---|---|
| D1 | Material 3 (Compose Material3 1.5.0 stable, 2026-11-18) with Expressive motion/shape bias; stable APIs only by default | Expressive core is stable in 1.5.0; some visuals still experimental |
| D2 | Dynamic color default on, static teal fallback, light/dark/system | Owner's phone is Android 15; fallback keeps it deterministic |
| D3 | Three destinations (Home, Tools, Settings); Wave B under Tools > Advanced | Minimal, honest, scales to rail on large screens |
| D4 | `ProvenanceLabel` on every number (Reported/Measured/Estimate/Not reported) | Makes honest claims structural (X9) |
| D5 | Destructive pattern: preview, confirm sheet, protected rows, measured result, undo where possible, local history | X10, PRD principle 3 |
| D6 | No analytics; events are local history only | X8 |
| D7 | Haptics through platform constants; sound off by default, system effects only, no bundled audio | License-free, respects system settings |
| D8 | Original "care ring" icon concept; no booster cliches | Avoids copied artwork |
| D9 | Added a History screen spec (X10 needs it but it was not in the screen list) | Completeness |
| D10 | Onboarding starts with "Start" to Home; access setup is an optional second step | Wave A needs none; reduces nagging |

### 1b. Decisions (recommended, awaiting owner approval)
| # | Decision | Why |
|---|---|---|
| D11 | Foldable support by posture: Book = two panes split at the real hinge bounds; Tabletop = non-scrolling context on top, scrolling content and actions below (also on compact flip-style windows); nothing interactive in the 16dp safe zone around a separating or occluding fold | FD1, FD3, FD4; follows the official adaptive guidance [V] |
| D12 | List-detail is a layout spec, not a component name. Implementation follows the adaptive skill (Navigation 3 scene strategies); this supersedes `ListDetailPaneScaffold` in earlier docs. Architect decides Navigation 3 adoption (O2) | skill says not to use the scaffolds; mechanism choice is architecture |
| D13 | Ads in `play`: banner only; three slots (`tools_end`, `help_end`, `about_end`) at the end of scrolling content; none on Home, Battery, Memory, Shortcuts, Brightness or any screen with selection or measured results; no interstitial, app-open or rewarded ads in v1 | policy research section 7, AD3, AD7; calm, honest product |
| D14 | Consent: an app-owned explainer page in `play` onboarding, then the consent provider's form; "Not now" keeps the app fully usable with ads off; re-offered only from Settings > Ad choices (no nagging) | AD5, AD8, no dark patterns |
| D15 | Flavors: features absent from `play` leave no UI trace (no disabled or "not included" items); baseline `play` is Play-safe features only, Photo finder in picker mode | D2, D4, "no dead buttons" |
| D16 | The design system is a brand-neutral library: brand seed colors, icon and all copy live in the app; component names carry no app meaning (`SourceLabel`, `StateCard`, ...) | L1, L5 |
| D17 | Privacy copy is flavor-specific; `play` never says "nothing leaves this phone" | honest claims (X9) |
| D18 | The library has a catalog app with a fold simulator ("posture lab"), so posture and hinge rules are testable before any foldable | FD6, L2 |
**Changes to earlier decisions:** D10 ("Start goes straight to Home") holds for `full` only; in `play` the welcome leads to the consent page first. D2: the teal seed `#2F6F73` is now the app's brand, not the library's. D3 and the "Advanced is always visible" bullet apply to `full`; in `play` the Advanced section is absent. The earlier assumption that no emulator is planned is replaced by the tiers in `ux-flows.md` 6.6. Other D1-D10 stand.

## 2. Decisions needed from the owner
1. Approve the design direction (D1-D18) before the design-system module is built.
2. Brand: keep seed teal `#2F6F73` and "care ring" icon concept, or give a color/style preference. App name final? (Working title kept.)
3. Allow experimental Expressive APIs (`LoadingIndicator`, `MaterialShapes`) with opt-in, or stable only? Recommendation: stable only in v1.
4. Sound: none, system click only (recommended), or a custom completion tone (needs an original or CC0 sound and license record).
5. History retention default: 200 entries or 90 days.
6. Battery capacity estimate: wanted at all? Confirm A063 design capacity if yes; default hidden.
7. Pin Material3 at 1.5.0 (9 days old) or 1.4.x (stable, loses the expressive stable APIs)? Recommendation 1.5.0, Architect confirms in `tech-stack.md`.
8. (O1) `play` baseline: Photo finder in picker mode only and Large files absent, or ship the library-scan variant if a Play declaration is later approved?
9. (O3) Brightness presets (WRITE_SETTINGS) in `play`: keep pending the declaration check, or remove up front?
10. Ad placement v1 (D13): confirm no ads on Home and no interstitials (this lowers revenue; Home is the busiest screen).
11. Consent (D14): confirm that "Not now" means no ads, with re-offer only from Settings.
12. Library naming (D16): confirm neutral names and that the brand stays in the app; Architect picks module names (ai-factory#59).

## 3. Requirement gaps and questions sent to Product & Research
- X10 asks for a history screen; not listed in the PRD scope. Added (D9).
- F8 candidate-app source is unspecified (running list is limited; usage stats needs usage access).
- F4 list scope: include system apps? Default yes.
- F5: is the 20% preset a fixed value or user-editable? Default fixed, optional slider.
- X5 contact details pending.
- X3 has no "use wallpaper colors" toggle; added as a Settings extra.
- No requirement needs a deceptive or Play-risky UI pattern. All flagged copy is within the honest-claims reference.

## 4. Usability test plan (owner runs on the Nothing Phone (1), about 30 minutes)
Participants: the design asks for 5 people; the owner is a real but biased user, so ask 4 others (family, friends) to try Wave A tasks; Wave B tasks only for the owner (needs Shizuku). Observe, do not coach. Record time and errors on paper. [A: no real users involved yet; all findings from this doc are heuristic until run.]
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
Post-task questions (3): "What did you think the app did?", "Did any text feel pushy or unclear?", "Anything you were afraid to tap?". Rate each task: success / success with help / fail. Defects go to issues with severity. Also run the A63 checks: TalkBack on for T1-T3, animation scale off for T3, 200% font.

## 4b. Posture, ad and flavor checks (not run yet)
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
Limits: the emulator does not reproduce real hinge or crease behavior; only a real foldable covers ergonomics. Findings stay "heuristic" until run with people.

## 5. Open assumptions summary
- All colors, spacing and copy are drafts; contrast not yet measured (needs generated scheme).
- Foldable/tabletop behavior is a design intent, not verified on a device (see `ux-flows.md` sections 6 and 6.6). Ad-slot and consent behavior, the `play` privacy wording and picked-photo deletion without media access are unverified [U] (see `ux-flows.md` section 12).
- Shizuku setup steps on Nothing OS and trash retention are unverified.
- Android API availability for some haptic constants is from background knowledge [U]; Engineer verifies in the API reference.
