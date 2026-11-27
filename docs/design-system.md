# Phone Optimizer: Design System (draft v0.1)

Owner: UX/UI Designer. library-ready split (section 11), catalog app (12), posture and ad-slot components (13). Superseded text is marked. Status: draft for owner approval before the design-system module is built. Labels: **[V]** verified from a cited source, **[U]** unverified or from background knowledge, **[A]** assumption.
Module boundary: **Superseded** by section 11 (the design system is a standalone, brand-neutral library; the app supplies brand and text). Earlier text named `PhoneOptimizerTheme`; the library theme has a neutral name (11.3).

Where this document and `ux-flows.md` sections 6, 10 and 11 differ on posture, ads or flavors, those sections win.

## 1. Material 3 Expressive in Compose: availability (checked 2026-11-27)
Sources (all accessed 2026-11-27):
- Compose Material3 release notes: https://developer.android.com/jetpack/androidx/releases/compose-material3
- Material 3 in Compose (theming, dynamic color): https://developer.android.com/develop/ui/compose/designsystems/material3
- Material 3 Adaptive release notes: https://developer.android.com/jetpack/androidx/releases/compose-material3-adaptive
- https://m3.material.io/blog/building-with-m3-expressive returned an empty body (title only): no Material-site guidance could be read. [U]

| Fact | Finding | Status |
|---|---|---|
| Latest stable `androidx.compose.material3:material3` | **1.5.0, released 2026-11-18** (RC 1.5.0-rc01 on 2026-11-04; 1.6.0-alpha01 on 2026-11-18) | [V] release notes |
| Expressive in 1.4.x | Stable 1.4.0 (2025-09-24) had all `ExperimentalMaterial3ExpressiveApi` APIs removed; notes said to use 1.5.0-alpha for them | [V] |
| Expressive in 1.5.0 | New expressive components arrived in the 1.5.0 line. Stable in 1.5.0: `ButtonGroup`, `SplitButton`, `ToggleButton`, `FloatingToolbar`, `BottomAppBar` and top-app-bar variants, `SearchBar` (slot-based), `Slider`, `BasicAlertDialog`; `MaterialTheme.motionScheme` (graduated 1.5.0-alpha15, 2026-02-25); expressive color scheme helpers promoted in 1.5.0-alpha18 | [V] per fetched release notes; exact symbol names (for example `MaterialExpressiveTheme` vs `materialExpressTheme`) not confirmed, check in the API reference before coding [U] |
| Still experimental in 1.5.0 | `LoadingIndicator`, `ContainedLoadingIndicator`, `MaterialShapes` (+ `toShape`/`toPath`), `AppBarWithSearch`, `carouselParallaxScrollEffect`, standalone static `BottomSheet`. `WideNavigationRail` final status not stated on the page read | [V] / [U] for rail |
| Opt-in annotation | `Material3ExpressiveApi` (no `OptIn` needed) added 1.5.0-alpha18; remaining experimental APIs still need `ExperimentalMaterial3Api` / `ExperimentalMaterial3ExpressiveApi` opt-in | [V] |
| Adaptive library | `material3-adaptive` stable **1.3.0**; latest alpha 1.4.0-alpha03 (2026-10-07). `material3-window-size-class` 1.5.0 | [V] |
| Dynamic color | Android 12+; `dynamicLightColorScheme/dynamicDarkColorScheme`; fall back to static light/dark scheme | [V] |
| Docs statement | "M3 Expressive complements the Android 16 visual style"; device is Android 15, so system UI will not match Expressive; the app carries the style itself | [V] doc, [A] consequence |

**Verdict:** Material 3 Expressive is usable in production Compose as of 1.5.0 stable (2026-11-18, 9 days old). Core theming, motion scheme and the buttons/toolbar components are stable; a few visuals are still experimental.
**Design rule:** specs use only stable APIs by default. Experimental pieces are allowed only behind the listed fallback, and the Engineer must opt in explicitly per file and record it in `design-decisions.md`.

| Expressive feature | Use | Fallback if experimental/unavailable |
|---|---|---|
| Expressive motion scheme (`MaterialTheme.motionScheme`) | yes (stable) | standard scheme |
| `ButtonGroup`, `SplitButton`, `ToggleButton`, `FloatingToolbar` | yes (stable) | `Row` of `Button`s, `SegmentedButton` |
| `LoadingIndicator` | optional, with opt-in, for indeterminate waits only | `CircularProgressIndicator` / `LinearProgressIndicator` |
| `MaterialShapes` (morphing shapes) | optional for icon-tile decoration | `RoundedCornerShape` from the shape scale |
| `WideNavigationRail` | optional on Expanded | `NavigationRail` (stable) |
| Expressive typography (emphasized styles) | emulate with weight on existing styles [U that an official API exists] | `Typography` with `FontWeight.SemiBold` variants |

Version rule: pin the exact Material3 version in `tech-stack.md` (Architect). Because 1.5.0 is new, a 1.4.x pin is acceptable but loses the expressive APIs. Recommendation: 1.5.0. [A]

## 2. Color
- **Dynamic color** (Android 12+, device is API 35): default ON, from the wallpaper. Settings toggle "Use wallpaper colors" (X3 extension, see decisions).
- **Static fallback** (API under 31, or toggle off): original scheme generated from seed colors below with Material Theme Builder (https://material-foundation.github.io/material-theme-builder/, a web tool, no dependency) [U on URL]. Light and dark both defined. Full tonal roles are produced at build time; the Engineer pastes generated roles, the Designer then checks the contrast table.
- Seeds [A]: primary `#2F6F73` (deep teal), secondary `#5B6B6C` (slate), tertiary `#8A5A44` (clay), error from M3 default. Neutral surface roles from the generator.
- Rule: use role pairs only (on-primary on primary, on-container on container). No hard-coded hex in feature code.
- **Status colors (custom, 3 roles, each with on-color and container):** `statusOk`, `statusCaution`, `statusBlocked`. Always paired with an icon and a text label (never color alone). In dynamic mode they are fixed harmonized hues, not wallpaper-derived. Contrast must be at least 4.5:1 text, 3:1 icon, checked in both themes.
- Dark: system/light/dark setting (X3); default follows system. True-black option not specified. [A: not needed]
- High contrast text: respect system "High contrast text" (no custom handling beyond role pairs).

## 3. Typography
- Font: system default (Roboto on A063). No third-party fonts (license-free). [A]
- Type scale: M3 default 15 styles [V] (display 57/45/36, headline 32/28/24, title 22/16/14, body 16/14/12, label 14/12/11). Used subset: `headlineSmall` (screen titles), `titleLarge/Medium` (cards), `bodyLarge/Medium`, `labelLarge/Medium`, `displaySmall` for the one big number on Home/Battery.
- Emphasized variants: `titleMedium` and `headlineSmall` at SemiBold for expressive hierarchy.
- All sizes in `sp`; layouts must survive 200 percent font scale (A4). Numbers use tabular figures where available (`fontFeatureSettings = "tnum"`) so live values do not jitter. [U that A063's Roboto supports it]
- Units are always shown (mAh, mV, °C, MB, GB) and use locale formatting; temperature in °C with Fahrenheit by locale only if the locale uses it. [A]

## 4. Shape, spacing, elevation
- Shape scale (M3): XS 4dp, S 8dp, M 12dp, L 16dp, XL 28dp, full. Expressive bias: cards use L, primary buttons full or XL, dialogs and bottom sheets XL top corners.
- Spacing: 4dp grid. Tokens: `space.xs 4`, `s 8`, `m 16`, `l 24`, `xl 32`. Screen side gutter 16dp compact, 24dp medium, 32dp expanded. Minimum touch target 48dp (A1) even if the visual is smaller.
- Elevation: tonal surfaces first (surface container roles), shadows only for dialogs, sheets and FAB-like floating elements.

## 5. Motion
- Use `MaterialTheme.motionScheme` (expressive scheme) [V stable]: spatial specs (spring) for size/position changes, effects specs for color/alpha.
- Allowed motion: shared-axis/fade between screens, list item placement, progress changes, expanding a card to detail, completion check morph (single, under 400 ms).
- Forbidden: looping decorative animation, fake scanning sweeps, counters that count up to a number that is already known, anything implying work that is not happening.
- Reduced motion (A5): when system animation scale is 0 (Developer options or Remove animations), replace spring/slide with instant or 100 ms fade; progress still updates.
- Progress honesty: determinate bar only when real counts exist ("Checked 1,200 of 5,000 photos"); otherwise indeterminate with a text of what is being read. Never an animated percentage that is not tied to counts.

## 6. Haptics and sound (X7)
Haptics (use platform constants via `HapticFeedback`/`View.performHapticFeedback`, never raw `Vibrator` patterns; this honors the system "Touch feedback/vibration" setting automatically):
| Moment | Constant (Compose type / View constant) | Min API |
|---|---|---|
| Toggle on/off (Settings switches, selection toggles) | `ToggleOn`/`ToggleOff` / `TOGGLE_ON/OFF` | 34 (falls back to `CONTEXT_CLICK` below) [U exact fallback] |
| Confirm of a destructive action (after user taps the final confirm) | `Confirm` / `CONFIRM` | 30 |
| Action completed with result | `Confirm` once | 30 |
| Action failed or blocked | `Reject` / `REJECT` | 30 |
| Slider/preset step (brightness) | `SegmentTick` / `SEGMENT_TICK` | 34 |
| Long-press to multi-select | `LongPress` | all |
- One haptic per user-visible event. None for scrolling, polling updates, live battery refresh, or background-completed work. None when the setting "Haptic feedback" in app Settings is off; also none when the OS has touch feedback off (automatic by using the platform API).
- If TalkBack is on, skip decorative haptics (system already provides feedback) except Confirm/Reject. [A]
Sound:
- Default OFF [A]. When ON: only system sound effects (`SoundEffectConstants.CLICK`) for completion and only if the system "Touch sounds" is enabled. No bundled audio in v1 (avoids license work).
- Never auto-play on launch. No sound for errors beyond haptic. Owner decision if a custom completion tone is wanted (must be original or CC0, license recorded).

## 7. App icon direction (original; concept only, no binaries)
- Concept "care ring": a thick, slightly open ring (like a gauge that is honest about being partial) with a small solid dot at the opening, centered on a solid deep-teal background. Foreground one-color shape, background flat `#2F6F73` [A].
- Adaptive icon: 108dp canvas, key content inside the 66dp safe circle; foreground and background layers separate; **monochrome layer** (Android 13+ themed icon) uses the ring shape alone. [U about layer sizes, standard adaptive-icon spec]
- Avoids cliches of booster apps (rocket, lightning bolt, broom, shield). Avoids resemblance to Shizuku, SD Maid or system icons. License: drawn by the owner or a designer for this project, so the owner holds rights; Material Symbols (Apache-2.0 [U]) allowed for in-app glyphs only.
- Deliverable later: vector XML by the Engineer from this description; owner approves a rendering. Round/squircle masks must both look right.

## 8. Component inventory (M3 first; custom needs a reason)
| Component | Compose / M3 | Stability | Used in |
|---|---|---|---|
| Theme | `MaterialTheme` + `PhoneOptimizerTheme` | stable | all |
| Navigation | `NavigationBar` (compact), `NavigationRail` (medium), `WideNavigationRail` or permanent drawer (expanded) | stable / [U] | shell |
| Top app bar | `TopAppBar` / `MediumTopAppBar` (collapses) | stable | all screens |
| Cards | `Card`, `ElevatedCard`, `OutlinedCard` | stable | Home, lists |
| Buttons | `Button`, `FilledTonalButton`, `OutlinedButton`, `TextButton`, `ButtonGroup`, `SplitButton` | stable | all |
| Toggle/choice | `Switch`, `Checkbox`, `RadioButton`, `SegmentedButton`/`ToggleButton`, `FilterChip` | stable | Settings, previews |
| Lists | `ListItem` in `LazyColumn`, `HorizontalDivider` | stable | most |
| Sliders | `Slider` | stable | Brightness |
| Dialogs | `AlertDialog` (confirm), `ModalBottomSheet` (preview+confirm) | stable | destructive flows |
| Feedback | `Snackbar` (with Undo), `LinearProgressIndicator`, `CircularProgressIndicator`; `LoadingIndicator` optional | stable / experimental | all |
| Pager/Stepper | `HorizontalPager` + dots | stable | Onboarding |
| Adaptive | `NavigationSuiteScaffold`, list-detail and supporting-pane via Navigation 3 scene strategies per the adaptive skill (**superseded:** `ListDetailPaneScaffold`, `SupportingPaneScaffold`; open item O2), `currentWindowAdaptiveInfo()` | adaptive 1.3.0 stable [V] | shell, lists |
| Widget | Jetpack Glance  | n/a | Widget |
| Icons | Material Symbols as vector drawables | n/a | all |

**Custom components (each with reason):**
| Name | Built from | Reason |
|---|---|---|
| `ProvenanceLabel` | `AssistChip`-like `Text`+icon | Every number carries "Reported by phone", "Measured", "Estimate" or "Not reported". Enforces honest-claims rule structurally; no M3 equivalent |
| `AccessStateCard` | `Card` + `Button` | One consistent card for a permission/elevated-access state (granted, needed, not running, blocked) used by onboarding, Settings and feature screens |
| `PreviewList` | `LazyColumn` + `ListItem` + `Checkbox` | Destructive preview: per-item/per-group select, size, protected badge, totals. Reused by F7-F11 |
| `ConfirmSheet` | `ModalBottomSheet` | Final summary and confirm for destructive actions (pattern in `ux-flows.md` section 5) |
| `ProtectedBadge` | `Icon` + text | Shows an item that cannot be selected and why |
| `MeasuredResult` | `Card` | Before/after values with source labels; used after actions |
| `EmptyState` | `Column` | Honest "nothing found" with a reason and next step; no illustration needed |

## 9. Content rules (feeds X9 lint)
- Voice: plain, calm, specific, first person never ("we"), no exclamation marks, no emoji.
- Banned in strings (lint list): boost, speed up, optimize performance, turbo, deep clean, clean N GB, junk-free, "your phone is at risk/infected/slow", "issues found", "fix all", "free up RAM" (as a promise), countdowns, urgency. Allowed forms: "Freed 312 MB (measured)", "Phone reports 38 °C".
- Every number states its source via `ProvenanceLabel`. Percent values without a method are not shown (F1.3).
- Buttons say what happens ("Open Battery saver settings", "Delete 12 files"), never "Fix", "Optimize", "Clean now".
- Errors: what happened, what it means, what to do; never blame the user.

## 10. Accessibility baseline (referenced as A1-A6 in every screen spec)
- **A1** Touch targets at least 48x48dp; spacing between adjacent targets at least 8dp.
- **A2** Contrast: text 4.5:1, large text and icons 3:1, in light, dark, dynamic and static schemes; focus/selected states visible without color alone.
- **A3** TalkBack: every icon-only control has `contentDescription`; headings marked; state (selected, checked, disabled, "needs access") announced; reading order matches visual order; custom actions for swipe/long-press; live values use `liveRegion` politely and not more than once per 5 s.
- **A4** Font scale up to 200 percent and display size large: no clipped or overlapping text; content scrolls; no information only in truncated text.
- **A5** Reduced motion respected (section 5); no auto-advancing content.
- **A6** Meaning never by color alone (icon + text); no information conveyed by haptic or sound alone.
- Also: RTL-safe (start/end, no hard-coded left/right), strings externalized, no text in images.

## 11. Library-ready design system (requirements L1-L5)
The design system is a standalone, independently versioned and tested library consumed by the Phone Optimizer app and later apps. Module name, version and repo layout are the Architect's (ai-factory#59); names below are working names [A].

### 11.1 Rules for the library
1. **No app-specific text or branding** in tokens, components, resources, previews or API: no "Battery", "Cache", "Shizuku", "Phone Optimizer", no brand seed color, no app icon, no app string. Components take text and icons as parameters or slots.
2. The only strings the library may own are generic UI words (for example "Ad", "Cancel", "Next", "Back", "Advertisement" description, "Selected"), prefixed `ds_`, overridable and localizable; the app can replace every one.
3. The theme takes a color scheme and an optional typography and shape set as input. The library ships a neutral baseline scheme for previews and the catalog only; the app passes its brand.
4. No feature logic, permission logic, network code, ad SDK types or analytics. No manifest permissions. Public API uses only stable Material 3 APIs, so consumers need no experimental opt-in [A]; experimental pieces (`LoadingIndicator`, `MaterialShapes`) stay internal behind the fallbacks in section 1.
5. Accessibility baseline A1-A6 (section 10) is built in and tested in the library's own Compose tests; reduced-motion and 200% font are covered in the catalog.
6. Every public component has a README entry (purpose, parameters, states), a preview per state, and a screenshot test; the `ds_` resource prefix prevents clashes.

### 11.2 What is library and what stays in the app
| Item | Library | App |
|---|---|---|
| Spacing, shape, elevation, motion tokens; typography scale | yes | none |
| Theme function, dynamic color support, neutral baseline scheme | yes | passes its brand scheme; "Use wallpaper colors" switch label |
| Status roles (`statusOk`, `statusCaution`, `statusBlocked`) with on-colors | yes (generic semantics) | may override hues |
| **Brand seed colors** (teal `#2F6F73`, slate, clay), generated light/dark schemes | no | yes |
| **App icon** ("care ring") and adaptive icon layers | no | yes |
| **App name, all copy, the banned-words list** | no (lint tool is generic) | yes |
| Components in 11.3 | yes | compose them |
| Posture and hinge helpers, adaptive shell and pane helpers (section 13) | yes (here or in a sibling adaptive module; Architect decides) | supplies destinations |
| Ad slot frame (visual only) | yes | the ads library fills it; no ad SDK type in the design system |
| Haptics, sound, permissions and access logic, safety/preview rules, widget kit | other libraries  | feature wiring |
| Feature screens, flavor tables, onboarding content | no | yes |

### 11.3 Components: names and API in the library
Earlier names are **superseded** where they carry app meaning.
| Earlier name (section 8) | Library name | API notes (no app text) |
|---|---|---|
| `PhoneOptimizerTheme` | `DsTheme` [A] | `colorScheme`, optional `typography`, `shapes`, `dynamicColor: Boolean` |
| `ProvenanceLabel` | `SourceLabel` | `source: Reported / Measured / Estimate / Unavailable`, optional `text` override; default words are `ds_` strings; the honest-claims rule stays app policy |
| `AccessStateCard` | `StateCard` | `state: Granted / Needed / Unavailable / Blocked`, slots for title, body, actions; knows nothing about permissions or Shizuku |
| `PreviewList` | `SelectableList` | groups, row slots, `locked` rows with reason text, totals slot |
| `ProtectedBadge` | `LockedBadge` | `text` parameter |
| `ConfirmSheet` | `ConfirmSheet` | `verb`, `summary` lines, `notAffected`, `undoNote` as parameters; confirm button repeats the verb |
| `MeasuredResult` | `ResultCard` | rows of label, value, `SourceLabel` |
| `EmptyState` | `EmptyState` | title, reason, optional action |
| new | `AdSlotFrame` | `label` (default "Ad"), content slot; draws frame, label and spacing per `ux-flows.md` 10.3; collapses to zero height when content is empty |
| new | `HingeSafe`, `TabletopLayout(top, bottom)`, `TwoPane(first, second)` | section 13 |

## 12. Catalog / sample app for the library (screens to specify and later build)
A small app inside the library repo, used for standalone tests (L1, L2), screenshot tests and the owner's design review. It contains no Phone Optimizer content. Screen list:
| # | Screen | Shows | Checks |
|---|---|---|---|
| 1 | Index | list of the screens below, version, build info | navigation, TalkBack order |
| 2 | Tokens | color roles light/dark, dynamic vs static, contrast pairs with measured ratios, type scale, spacing, shape, elevation, motion specs | contrast table (A2), 200% font |
| 3 | Components | every component in every state (default, disabled, locked, error, long text, RTL) incl. `StateCard` four states, `SelectableList`, `ConfirmSheet`, `ResultCard`, `SourceLabel`, `EmptyState` | A1-A6, screenshot tests |
| 4 | Ad slot | `AdSlotFrame` with a fake creative, no creative, long label, 200% font; spacing guides drawn | AS1-AS4, collapse to zero |
| 5 | Adaptive shell | nav bar, rail, list-detail with placeholder, two-pane, supporting pane | no back arrow in two-pane, placeholder |
| 6 | Posture lab | **fold simulator**: width presets 360/411/600/840dp, posture selector (closed, flat, book, tabletop), draggable fold bounds and occlusion toggle, safe-zone overlay | H1-H5 without hardware; also the injection harness for screenshot tests |
| 7 | Brand swap | two unrelated brand schemes (not the Phone Optimizer teal) applied live | proves no app branding in the library |
| 8 | Accessibility | toggles for font scale (1.0 to 2.0), RTL, reduced motion, high contrast text, dark mode | A4, A5, RTL |
The posture lab is a test aid, not a user feature. It is how FD1, FD3 and FD4 are checked now, before any emulator or foldable exists.

## 13. Posture and hinge components (specified here, built in the library)
| Component | Behavior | Notes |
|---|---|---|
| `HingeSafe` | exposes the fold bounds and safe zone (bounds plus 16dp) in local coordinates; modifier keeps children out of the zone when it is separating or occluding | uses the folding-feature state; never assumes a 50/50 split [V adaptive skill] |
| `TabletopLayout(top, bottom)` | top region above the fold, bottom region below; falls back to normal layout if the top content does not fit at the current font scale (H5) | conditional layout when content differs between postures (skill option A) |
| `TwoPane(first, second)` | splits at the fold in book posture, by width otherwise; no pane under 320dp; own gutters and scroll per pane | list-detail behavior itself comes from the Navigation 3 scene strategy (O2) |
| Posture input | one injectable provider so tests and the posture lab can fake posture and fold bounds | no hinge angle logic |
| Unverified [U] | the media-query-based posture API in the adaptive skill needs an experimental flag in Compose; whether to use it or the window-info flow is an Engineer choice | check versions before coding |
Accessibility: pane order for TalkBack is first pane then second; selecting a list item moves focus to the detail pane heading; layout switches keep focus on the same logical element; no touch target inside the safe zone is smaller than 48dp.
