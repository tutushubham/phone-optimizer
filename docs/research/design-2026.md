# Visual redesign: research and direction (checked 2026-12-24)

Status: **proposed**, waiting for the owner. Mockups: [`../design/directions.png`](../design/directions.png) (source `directions.html`; sample values). Once agreed, the direction is folded into `design-system.md` and `screens/`.

## Product frame
- **Who:** the owner, and developers the app is shown to as a portfolio piece.
- **Smallest useful version:** theme, chart components, Home, Battery, Memory and the cleanup result. That is what a viewer sees in the first minute.
- **Success (not yet measured):** every number readable in the usability tasks of `design-decisions.md` as before; 3 developers shown the app call the design good without being prompted about it; no new dependency; accessibility and fold checks still pass.
- **Risks:** charts implying data the phone does not give; motion that looks like fake work; canvas drawing that TalkBack cannot read; screens pending phone checks get redrawn (run those checks once, after the redesign).

## What 2026 design is rewarding
| Finding | Source | Used here |
|---|---|---|
| Apple Design Award, Visuals and Graphics: Tide Guide, full-screen custom charts, animation, a palette tied to the sky | [Apple](https://www.apple.com/newsroom/2026/06/apple-reveals-winners-of-the-2026-apple-design-awards/) | The chart is the screen |
| Interaction award: Moonlitt, praised for easy onboarding and material treatment | same | One object as the hero |
| Inclusivity award: Guitar Wiz, Dynamic Type, contrast, not relying on color | same | Every chart has a text and list equivalent |
| Android picks: Gradient Weather's large animated header and line graphs that follow conditions; PeakFinder's line art | [Android Authority](https://www.androidauthority.com/best-looking-android-app-designs-2026-3673845/) (one author's opinion) | Color and header follow real state |
| M3 Expressive research (46 studies, 18,000+ people): preferred by all ages; key elements found up to 4x faster using size, color, shape, containment. Removing labels or replacing a list with art hurt usability | [Google Design](https://design.google/library/expressive-material-design-google-research) | Big hero, contained cards, labels always kept |

No app was copied; only patterns are taken.

## Directions considered
| | Idea | For | Against |
|---|---|---|---|
| **A, Living instrument (recommended)** | Dark teal, luminous rings and gauges, one hero number; light theme with the same layout | Strongest screenshots; suits measured data; keeps the teal brand | Needs care for contrast and a good light theme |
| B, Field notes | Paper, huge thin numbers, fine lines | Distinctive, very readable | Little visual drama |
| C, Shape play | Full Expressive shapes and color | Friendly, shows off Compose | Can read as a toy; uses experimental `MaterialShapes` |

## Direction A rules
- **Honest visuals:** every area, angle and height is a reported or measured number. Missing data draws nothing and says "Not reported". No score, no sweep, no count-up.
- **Charts over time** cover only what the app saw while open ("since you opened this screen"); no background collection.
- **Motion:** gauges fill once on arrival; a real delete shrinks its tiles into the result. A loop runs only while its state is live (the battery surface while charging). Reduced motion: static or fade. This changes `design-system.md` section 5, which forbids every loop.
- **Color:** the app palette is the default; wallpaper colors become opt-in. This changes D2.
- **Build:** Compose `Canvas` in `designsystem`; no new dependency, no image or font assets.
- **Access:** each chart is one focus stop with a spoken summary; the storage map has a list view; at 200% text, gauges give way to rows; fold postures keep `ux-flows.md` 6.

## Open assumptions
- Storage totals on Home come from `StatFs` (no permission); to be checked on the phone.
- The storage map shows only what the current access covers; the rest is one "Not searched" tile. Media tiles need the Large files access.
- Not mocked: Cache helper, Brightness, Shortcuts, Settings, widget. They take A's cards, type and color.
