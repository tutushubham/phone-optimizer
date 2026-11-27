# Phone Optimizer: UX Flows

Owner: UX/UI Designer. Issue ai-factory#22, revised in ai-factory#60 (2026-11-27) for foldable postures (requirements FD), ad slots (AD), flavors (D) and the library-ready design system (L). Text replaced by ai-factory#60 is marked **Superseded**. Inputs: `prd.md`, `requirements.md` (F1-F11, X1-X13), `vision.md`, `research/feasibility.md`. Design tokens and components: `design-system.md`. Screen specs: `screens/`. Labels: **[A]** assumption, **[U]** unverified. Single user (the owner), so no persona set; one persona below.

## 1. Persona, jobs, principles
- **Owner (Shubham), Nothing Phone (1), Android 15.** Technical, wants control and every feature, tolerates setup (Shizuku), distrusts "booster" apps. [A, from PRD]
- Jobs: (1) see what the phone really reports; (2) reach the right system screen fast; (3) clear space safely; (4) know exactly what an action did.
- Principles: Honest (source on every number), Tiered (feature works at its level, shows the next level), Safe (preview, confirm, protect, undo, history), Calm (no urgency, little motion), Modular (one pattern reused across features).

## 2. Information architecture and navigation
```
Shell (adaptive navigation)
 |- Home            -> Battery detail, Memory detail, Shortcuts, History (latest), Access summary
 |- Tools           -> Cache helper (F4), Brightness presets (F5)
 |                  -> Advanced (Wave B): Batch cache clear (F7), Stop apps (F8), Junk scan (F9),
 |                                        Photo finder (F10), Large files (F11)
 |- Settings        -> Appearance, Haptics and sound, Permission manager (X2), History (X10),
                       Help (X4), About (X5)
Onboarding (first run only, re-openable from Settings)
Widget (outside the app)
```
- Compact: `NavigationBar` with 3 destinations (Home, Tools, Settings). Medium: `NavigationRail`. Expanded: rail plus two panes where useful (section 6).
- Back: system back pops within a destination, then returns to Home, then exits (Home is the start). Each tab keeps its own back stack and scroll state. Predictive back supported. [A]
- Deep links (internal): widget buttons and notifications open `Home`, `Battery`, `Shortcuts`; no external deep links accepted (no INTERNET, no exported intent that performs actions). [A]
- Tools shows Wave B items under an "Advanced" header with an `AccessStateCard` reflecting elevated mode; they are always visible (so the owner sees what exists) but show their state; if the build excludes the advanced layer (`play` flavor, requirements D2) the section is absent, not disabled (**Superseded** reference to X11; see section 11).

## 3. First run and onboarding
```mermaid
flowchart TD
  A[Launch first time] --> B[Welcome: what the app does, what it never does]
  B --> C{Per access card}
  C --> C1[Display settings access WRITE_SETTINGS: Allow / Skip]
  C --> C2[Usage access optional: Allow / Skip]
  C --> C3[Elevated mode Shizuku: Set up / Skip]
  C --> C4[Photos and videos: Allow / Skip]
  C --> C5[All files access: Allow / Skip]
  C1 & C2 & C3 & C4 & C5 --> D[Summary: what is on, what is off, what will ask later]
  D --> E[Home]
```
- Wave A needs nothing: the welcome has a prominent "Start" that goes straight to Home; the access cards are a second, optional step "Set up extra features" (skippable as a whole). Rationale: honest, low pressure; matches X1. [A]
- Each card states: what it enables, why Android requires it, what keeps working if skipped, how to undo it (Section "Permission manager"). Text is the Play prominent-disclosure draft.
- Onboarding never requests all at once; each Allow opens exactly one system screen/dialog and returns to the card with the new state.
- Re-openable from Settings > Permission manager. Completing or skipping sets `onboarding_done`; features still prompt at first use if their access is missing (X1).

### Play flavor onboarding (new, ai-factory#60)
In `play`, a consent page is inserted before Home; `full` has no such page and no ad mention anywhere. Details: `screens/ad-consent.md`.
```mermaid
flowchart TD
  A[Launch first time] --> B[Welcome: what it does, what it never does, 'free with ads']
  B -->|Continue| K[About ads and ad choices]
  B -->|Set up extra features| C[Display settings access] --> C2[Usage access optional] --> K
  K -->|Review ad choices| F[Consent form from the consent provider] --> D[Summary or Home]
  K -->|Not now| D
  K -->|Consent not required in region| D
```
- `play` welcome primary is `Continue` (goes to the consent page, then Home). It replaces `Start (straight to Home)` for `play` only. The decision D10 holds for `full`.
- The consent page is never skipped silently, but "Not now" is always available and keeps the whole app usable (ads simply stay off). No ad request exists before consent state allows it (AD5).

## 4. Permission and access flows (every access in `requirements.md`)
General state machine for any access (cards use `AccessStateCard`):
```mermaid
stateDiagram-v2
  [*] --> NotAsked
  NotAsked --> Granted: user allows
  NotAsked --> Skipped: onboarding Skip
  NotAsked --> Denied: user declines or backs out
  Skipped --> Prompting: first use of dependent feature
  Denied --> Prompting: user taps dependent feature or "Try again"
  Prompting --> Granted
  Prompting --> Denied
  Granted --> Revoked: changed in system settings (seen on resume)
  Revoked --> Prompting
  Granted --> [*]
```
Rules: (1) State is always re-read on `ON_RESUME`, never trusted from memory. (2) A skip or denial is not nagged: re-prompt only on explicit use of a dependent feature or from Permission manager; at most one rationale per use. (3) After denial the feature stays usable at the lower level in the access table. (4) Granted state shows a "Manage in system settings" link.

| Access | Grant | Deny / back out | Skip (onboarding) | Re-prompt |
|---|---|---|---|---|
| **WRITE_SETTINGS** (F5) | Rationale card, then `ACTION_MANAGE_WRITE_SETTINGS` for this package. On return, `Settings.System.canWrite` true -> card "On", presets enabled. | Returns with canWrite false: card "Off"; preset buttons stay enabled and open Display settings (requirement F5.3 fallback); inline text "Needs display access to change brightness here". | Same as deny, no message. | Tapping any preset when off shows the rationale sheet once, then opens the grant screen. No "don't ask again" exists for special access, so Re-prompt is always possible. |
| **Usage access** (F4 sizes, optional) | Rationale, `ACTION_USAGE_ACCESS_SETTINGS`; verify via app-ops check on resume. | Cache list renders without sizes; a quiet inline banner "Sizes need usage access" with Allow. Queue works. | As deny. | Banner remains but is dismissible per session; Permission manager always shows it. |
| **Shizuku / elevated (L2)** | Four states, see below. After Shizuku is running, app shows Shizuku's permission dialog (via Shizuku API). Granted -> L2 On. | Dialog denied: card "Elevated access denied", button "Ask again". If the user chose "deny and don't ask again" in Shizuku, the card says "Allow this app in Shizuku's authorized apps" with Open Shizuku. | As deny. Wave B screens show their lower-level fallback. | From any Wave B screen's `AccessStateCard` or Permission manager. |
| **All-files access** (F9, F11 part) | Rationale ("lets the app list files outside media folders; never reads inside other apps' private folders"), `ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION`; verify with `Environment.isExternalStorageManager()` on resume. | Scan uses a user-picked folder (SAF `ACTION_OPEN_DOCUMENT_TREE`): button "Pick a folder to scan". Large files limited to media and Downloads. | As deny. | At first use of Junk scan / Large files "other folders". Always available in Permission manager. |
| **READ_MEDIA_IMAGES / READ_MEDIA_VIDEO** (F10, F11) | Runtime dialog after a rationale card. On Android 14+ the dialog may offer "Select photos and videos": treat as **Limited access** (state "Some photos only"), scan only the granted set, show "Allow all" action. | Denied once: Photo finder offers picker mode (`PickVisualMedia`, user selects a set to compare); card "Photos not allowed". Denied twice, the system stops showing the dialog: card text changes to "Android won't ask again. Open app settings to allow" with a button; picker mode remains. | As deny. | Rationale sheet on next entry to Photo finder / Large files; after "won't ask again" only the settings route is offered. |
| **Photo-picker fallback** (F10) | Not a permission: always available, no rationale needed. | n/a | n/a | n/a. Copy states honestly: "Compares only the photos you pick." |
| **System delete/trash request** (F10, F11) | `MediaStore.createDeleteRequest/createTrashRequest` system dialog is the confirmation. | User declines in the system dialog: nothing deleted, result "Nothing deleted". | n/a | Re-selects. |

### Elevated mode (Shizuku) states, as the user sees them
| State | Card title and body | Primary action | Wave B screen behavior |
|---|---|---|---|
| Not installed | "Elevated mode is off. Needs the Shizuku app." | "How to set up" (opens Help guide; link to Shizuku's official page, verified at build [U]) | Fallback path shown (guided queue / App Info link / folder picker) |
| Installed, **not running** | "Shizuku is installed but not running. Start it again, for example after a restart." | "Open Shizuku" and "Show steps" (sheet: 1 Turn on Developer options and Wireless debugging; 2 Open Shizuku, start via wireless debugging; 3 Return here; "Check again") | Same fallback; screen does not hang; no spinner longer than 3 s, then this card |
| Running, permission not granted | "Shizuku is running. Allow this app to use it." | "Allow" (Shizuku dialog) | Fallback until granted |
| Running and granted (L2 On) | "Elevated mode is on." plus the exact capabilities shown | "Manage", "Learn what it can do" | Full Wave B feature |
- Step text for Nothing OS and A063 specifics is **[U]**: Wireless-debugging steps and the restart-needs-restart behavior must be confirmed by the owner in the first spike; Help copy is updated from that result.
- Elevated state is re-checked on resume, every time a Wave B screen opens, and when Shizuku's binder dies. The screen switches to the "not running" card without crash and keeps any previewed selection. [A]
- If Shizuku stops during an action: stop the queue, report partial result honestly ("Cleared 3 of 8 before Shizuku stopped"), history entry says "Interrupted".

## 5. Destructive and stopping actions (F7, F8, F9, F10, F11; X10)
Pattern: **Scan or list -> Preview -> Confirm -> Act -> Measured result -> Undo where possible -> History.**
```mermaid
flowchart LR
  A[List / scan real data] --> B[Preview: grouped, sizes, per-item select]
  B --> C{Protected items?}
  C -->|yes| D[Shown, locked, reason; never selectable]
  C --> E[ConfirmSheet: exact count, size, what will NOT be touched]
  E -->|Cancel| B
  E -->|Confirm| F[Act with real progress and Cancel]
  F --> G[Result: measured before/after, items failed, items skipped]
  G --> H{Undo possible?}
  H -->|trash/restore| I[Snackbar Undo, window length shown]
  H -->|no| J[Statement: cannot be undone]
  G --> K[Local history entry]
```
- **Preview:** nothing selected by default for deletions (explicit opt-in); for cache clear, "selected = largest N" is a convenience button, not preselected. Sizes shown with `ProvenanceLabel`. Items grouped by category; each group collapsible with select-all.
- **Protected items:** system UI, launcher, keyboard, dialer, this app, user-defined list (F8.1); allow-list of paths (F9.4); user media is never in junk scan. Shown as locked rows with `ProtectedBadge` and the reason, so the user sees why something is absent.
- **Confirm:** a `ConfirmSheet` states verb + count + size ("Delete 12 files, 48 MB"), what is not affected, and whether undo exists. The confirm button repeats the verb. No pre-ticked "don't ask again". No countdown. The action button is not at the same spot as the cancel button's previous position (avoids accidental double tap). [A]
- **Progress:** determinate where counts are known, with Cancel; screen stays usable; no fake sweep.
- **Undo:** Photos/videos use trash where available (`createTrashRequest`, Android 11+) with Snackbar "Moved 4 items to trash. Undo" and the system's trash retention stated as "about 30 days [U, depends on device]". Cache clear and force stop cannot be undone: the sheet says so and force stop says "Apps may restart on their own".
- **Result:** "Freed 312 MB (measured)" = measured before/after free space for that storage volume; if the measured number is 0 or negative (other writes occurred), the screen says "No measurable change" rather than the sum of estimates. Partial failures listed.
- **History (X10):** every action logs what, when, how many, result, locally only. Keep last 200 entries or 90 days [A, owner can change]. Clear history is a Settings action with confirm. Screen: `screens/history.md`.

## 6. Adaptive layouts, foldable postures and hinge rules (rewritten in ai-factory#60)
**Superseded** by this section: the earlier posture table (API names were unverified), the assumption "no foldable and no emulator" and the "verification without an emulator" list (now the tiers in 6.6). Mechanism notes follow the official `adaptive` skill and the Android docs "Make your app fold aware" (read 2026-11-27) [V]; exact Compose symbols and versions are for the Engineer to confirm [U]. The spec is mechanism-neutral: what the user sees and what state survives. Foldable behavior stays **unverified on a device** until an emulator or a real foldable is used (owner approval needed for the emulator).

### 6.1 Terms
Width class: Compact < 600dp, Medium 600-839dp, Expanded >= 840dp. Height class: Compact < 480dp, Medium 480-899dp, Expanded >= 900dp [V, standard breakpoints]. Posture comes from the window's `FoldingFeature` (state FLAT or HALF_OPENED, orientation HORIZONTAL or VERTICAL, occlusionType NONE or FULL, `isSeparating`, `bounds`); the hinge angle is not exposed [V docs].
| Posture | Detected as | Typical window | Layout intent |
|---|---|---|---|
| Closed / cover | no folding feature in the window (cover display) | Compact | phone layout |
| Flat, large | FLAT or none, window Medium/Expanded | Medium / Expanded | rail + list-detail |
| Book | HALF_OPENED + VERTICAL hinge | Medium/Expanded width | two panes, split exactly at the hinge |
| Tabletop | HALF_OPENED + HORIZONTAL hinge | any width, including Compact (flip-style phones) | top half = visual/summary, bottom half = scrolling content and controls |
| Flat, non-separating fold | FLAT, `isSeparating` false | Medium/Expanded | treated as Flat large; controls still avoid the fold bounds |
| Tablet, phone landscape, split-screen, desktop window | no folding feature | by size class | same as the size class row; no posture logic |
Do not lock orientation and do not opt out of activity recreation in the manifest [V adaptive skill]; state continuity is designed for recreation (6.5).

### 6.2 Navigation and panes by size class
| Context | Navigation | Content |
|---|---|---|
| Compact | bottom `NavigationBar` (3 destinations) | single column, one pane; primary action in the bottom area |
| Compact height (phone landscape) | rail if width >= 600dp, else bar | single column; Home cards 2 columns if width >= 480dp |
| Medium | `NavigationRail` | list-detail (canonical layout) for list screens, otherwise 2-column grid |
| Expanded | rail (wide rail optional) | list-detail or 3-column Home; reading panels max 840dp |
List-detail is used for the screens named in requirements FD2 (cache helper, junk scan, photo finder, large files, history) and also Tools, Settings and Help. Rules: the detail pane shows a placeholder when nothing is selected; the detail pane has no back arrow when both panes are visible; a detail that is full-screen on a phone (for example photo compare) leaves full-screen mode when two panes fit [V adaptive skill]. **Superseded:** earlier specs named `ListDetailPaneScaffold`; the adaptive skill says to implement multi-pane with Navigation 3 scene strategies, which needs the app to use Navigation 3. The Architect decides (open item O2).

### 6.3 Hinge-aware spacing (nothing across the fold)
- **H1** Fold zone = `FoldingFeature.bounds`; safe zone = fold zone plus 16dp (`space.m`) on each side along the axis across the fold.
- **H2** When the fold `isSeparating` or occludes (FULL): no control, text, list row, sheet, ad slot or focus target intersects the safe zone. Image-only content (photos in compare) never spans an occluding fold; it is split by pane.
- **H3** Book: pane boundary = fold bounds, not 50/50 (use the real bounds). Each pane has its own gutters (24dp) and its own scroll. A pane narrower than 320dp is not allowed: fall back to the single-pane stacked layout [A].
- **H4** Tabletop: scrolling content lives entirely in one half (the bottom half, nearest the hands); the top half holds non-scrolling context (title, key value, instruction, photos). Primary actions are in the bottom half. [A]
- **H5** If the top-half content does not fit at the current font scale (up to 200%), do not shrink or clip: use the normal single-region layout for that screen (tabletop customization off) and keep scrolling working.
- **H6** Edge-to-edge insets (system bars, cutouts) apply in addition to the safe zone. Targets remain 48dp with at least 8dp between adjacent targets, also next to the fold.
- **H7** No custom animation tied to the hinge angle. Layout changes on fold/unfold are a short crossfade (instant with reduced motion). [A]
- **H8** Ad slots obey H2 and section 10.

### 6.4 Key screens by posture and size class
Each cell is a design intent [A]; per-screen details are in `screens/<name>.md` under "Posture, flavor and ads".
| Screen | Closed / Compact | Flat, Medium and Expanded | Book | Tabletop |
|---|---|---|---|---|
| Home | one column of cards | Medium 2 columns, Expanded 3; Battery detail opens in a side pane | left pane Battery + Memory, right pane Shortcuts + Latest action (one column per pane, split at the fold) | top: Battery card (level, status); bottom: scroll of Memory, Shortcuts, Latest action |
| Battery, Memory | header, rows, explainer | header + rows left, explainer right | left header + rows, right explainer | header above the fold, rows and explainer below |
| Shortcuts | 4 rows | 2x2 grid | 2x2 grid, one column per pane | top: title + battery saver state; bottom: the four targets |
| Tools | list | list left, selected tool in the detail pane (placeholder when none) | list left of the fold, tool right | top: title; bottom: list (an open tool applies its own tabletop rule) |
| Cache helper | list + sticky bar | list left, queue card and instructions right | list left, queue right | top: title, "Selected 4", current instruction; bottom: list + Start/Next/Skip/Stop |
| Brightness | state card, preset group | one column max 560dp, centered | state card left, presets right | top: state card; bottom: presets and slider |
| Photo finder (see 11 for `play`) | groups list, compare pager | groups left, compare (2-4 photos side by side) right | groups left, compare right; no photo crosses the fold | top half: photos; bottom half: Keep/Remove, Previous/Next, Review (no gesture-only control) |
| Large files, Junk scan, Batch cache clear, Stop apps (`full`) | list + sticky bar | list left, totals + Review right | list left, totals/confirm right | top: totals and progress; bottom: list; ConfirmSheet is limited to the bottom half |
| History | list | list left, entry right | list left, entry right | top: entry summary; bottom: list |
| Settings, Permission manager | grouped list | list left, section right | list left, section right | top: title + summary ("3 of 5 on"); bottom: list |
| Help | list | list left, entry right | same | top: entry title; bottom: entry text (scrolls) |
| About | one column | one column max 560dp | left identity + version, right privacy + licenses | top: identity; bottom: scrolling rest |
| Onboarding | pager | centered column max 560dp or step list left + page right | step list left of the fold, page right | top: heading + why; bottom: state card + Allow / Not now |
| Widget | n/a | n/a | n/a | n/a: unaffected by posture; verify it re-renders on fold/unfold (launcher) |

### 6.5 State continuity on fold, unfold, rotate, resize
Rule: anything the user did or is waiting on survives a fold/unfold, a cover/inner display switch, rotation and window resize (activity recreation), and open dialogs and sheets stay open. Values from the system (permissions, battery, memory, Shizuku) are re-read, never restored from memory. "Process death" = restored after the system kills the app in the background (P). The mechanism (saved state, view model, persistence) is the Architect's; this table is the acceptance list.
| Screen | Kept on fold/unfold/rotate | Also kept after process death (P) |
|---|---|---|
| Shell | selected tab, each tab's back stack and scroll | tab and back stack |
| Home | scroll, open side pane | open side pane |
| Battery, Memory | scroll, "About these numbers" expanded | scroll |
| Cache helper | selection, search text, sort, scroll, queue running flag, queue position, which apps were done or skipped | selection, queue position and done set (the user leaves for system screens during the queue) |
| Brightness | slider drag in progress | previous brightness and mode (F5.2 already persists) |
| Photo finder (`full`) | mode, scan progress (scan continues, not restarted), open group, compare index, keep/remove choices, open ConfirmSheet | mode, choices; an interrupted scan restarts with a note [A] |
| Large files, Junk scan, Batch cache clear, Stop apps (`full`) | selection, expanded categories, scroll, scan progress, open ConfirmSheet; an action in flight keeps running and the result screen is restored | selection; the result is in History (X10) |
| History | scroll, filter chips, selected entry | filter, selected entry |
| Settings, Permission manager, Help | open section or entry, scroll | open section or entry |
| Onboarding | current page, per-card state shown (re-read from system) | current page |
| Ad consent page (`play`) | current page; if the consent form is open, the form's own state is the consent provider's duty [U]; no ad request starts until consent is resolved | page |
| Ad slot (`play`) | slot keeps its ad if its size is unchanged; a size change may reload it at most once per posture or size change (no reload storms) [A] | none (ads are not state) |
A11y on continuity: TalkBack focus returns to the same logical element after a layout change; a layout change is not announced; selection state is announced as before.

### 6.6 Verification tiers (supersedes the earlier "verification without an emulator" list)
| Tier | Now (A063, no foldable) | Later (emulator, needs owner approval) | Later (real foldable, owner has none yet) |
|---|---|---|---|
| Layout per posture and size | Compose previews and screenshot tests at 360, 411, 600, 840dp wide, font scale 1.0/1.3/2.0, light/dark; posture and fold bounds injected through a fake folding-feature provider; the catalog app's fold simulator (design-system.md 12) | foldable AVD with posture and hinge controls: book, tabletop, flat, cover/inner switch | real hinge, crease, cover display, ergonomics |
| State continuity | instrumented test that recreates the activity per screen (FD3) | fold/unfold with the app running, mid-queue and mid-scan | same, plus real use |
| Small windows | A063 Developer options "Smallest width" 600 and 840, split-screen, freeform window; Font size and Display size maximum [U menu names on Nothing OS] | resizable AVD | n/a |
| Ads and flavors | fake ad provider screenshots, `play` and `full` manifests and string checks | `play` build on the AVD with the fake provider | real ad provider only after vetting (later) |
Cannot be covered now: real hinge occlusion and crease, the cover-to-inner switch timing, device-specific posture reporting. QA marks foldable acceptance criteria "not verified on device" until then.

## 7. Honest design checklist (applies to every screen)
- No scan theater: scans show real counts and real file names; no animated "analyzing" beyond real progress.
- "Nothing found" is a valid result: states what was searched ("Searched Downloads, Documents and cache folders: 0 files matched"), when, and what was not searched. Never "Your phone is clean" or a score.
- No fear prompts: no red alarm styling for normal states; `statusCaution` only for measured values the phone itself flags (for example battery health class "overheat").
- No fake urgency, no notification nags, no badges on unused features.
- Limits stated where they matter: "Android decides which apps stay in memory" on Memory; "Opens the system screen. You tap Clear cache" on Cache helper.
- Every number: `ProvenanceLabel` (Reported / Measured / Estimate / Not reported).
- Requirement flags (nothing needs a deceptive pattern). Gaps sent to Product: see `design-decisions.md` section 3.

## 8. Core flow summaries (happy path plus edge states; details in screen specs)
| Flow | Steps | Edge states covered |
|---|---|---|
| Check battery | Home -> Battery card -> `screens/battery.md` | no cycle count; no design capacity; charging/discharging change; hot |
| Open a power-saving setting | Home or Shortcuts -> tap -> system screen | target missing -> fallback message |
| Dim screen | Brightness -> preset -> done -> Restore | no WRITE_SETTINGS; restore after app killed (persisted previous values) |
| Guided cache clear | Cache helper -> select -> Start -> per-app App Info -> Next/Skip -> summary | sizes unavailable; app uninstalled mid-queue; user leaves and returns |
| Batch cache clear (L2) | Advanced -> select -> preview -> confirm -> result | not running; interrupted; zero measured change |
| Stop apps (L2) | list -> preview -> confirm -> result | protected apps; apps restart |
| Junk scan | choose scope -> scan -> preview -> confirm -> result | no All-files access; nothing found; deletion failures |
| Photo finder | permission/picker -> scan (cancellable) -> groups -> compare -> choose keeps -> system dialog | limited access; no duplicates; 5k+ library; user declines dialog |
| Large files | list -> open or delete -> confirm | media only; file vanished |

## 9. Success measures (heuristic, local only; no analytics per X8) [A]
Task success and time on task are measured in the owner's usability sessions (`design-decisions.md` section 4). In-app "events" are only local history entries; no telemetry. Per-screen "Events" fields therefore read "none (X8)" or name the local history entry.

## 10. Ad slots (`play` flavor only; added in ai-factory#60)
`full` has no ad code path and no ad UI (AD scope). Policy basis: Play Ads policy as summarized in `research/monetization-and-policy.md` section 7 (no ads where users normally tap controls, no look-alike of app or system UI, no unexpected interstitials) [V per research]; Play review outcomes are not guaranteed. Banner type only in v1 (a native placeholder type is reserved with the same positions). **No interstitial, app-open or rewarded ads in v1** (decision D13, owner to confirm).

### 10.1 Allowed slots (this table is the registry the AD3 test uses)
| Slot ID | Screen | Position | Compact | Medium / Expanded | Book | Tabletop |
|---|---|---|---|---|---|---|
| `tools_end` | Tools | end of the scrolling list, after the last tool row; not sticky | full list width | bottom of the list pane; also bottom of the detail placeholder while nothing is selected | list pane (left or right of the fold, never across it) | end of the scrolling list in the bottom half |
| `help_end` | Help | end of the entry list, after the last group | full list width | bottom of the list pane | list pane | end of scroll, bottom half |
| `about_end` | About | end of content, after the licenses list | full width | max 560dp column | right pane end | end of scroll, bottom half |
Rules for the whole table: at most one slot visible per screen at a time; never in a detail pane that shows content (placeholder only); never within the safe zone of a fold (H2); never above or beside the first screenful of a screen that has controls.

### 10.2 Banned contexts (each needs a test: no slot may render here)
| Context | Why |
|---|---|
| Widget; any surface outside the app | policy: no ads outside the app; honest-claims surface |
| Every onboarding page, including welcome and the ad-consent page | permission and consent pages must stay clean |
| Destructive or stopping confirmations (ConfirmSheet, delete or stop dialogs, system delete request) | accidental taps on a destructive moment |
| Result and progress screens (MeasuredResult, queue done, scan in progress, History entry detail) | AD7: nothing next to a measured result |
| App launch, splash, cold start, returning from background | no unexpected full-screen or launch ads |
| Home, Battery, Memory, Shortcuts, Brightness | they show measured values or are control-dense (decision D13; owner may reopen Home) |
| Screens with selection checkboxes or action bars: Cache helper, Photo finder, Large files, Junk scan, Batch cache clear, Stop apps | ads would sit where people tap controls |
| Permission manager, access and rationale cards, Settings rows and the privacy options | trust and consent surfaces |
| Error states, empty states that carry a call to action | looks like part of the message |
| Any state where consent does not allow ads, or the provider has no ad | slot collapses to nothing |

### 10.3 Look and spacing rules
- **AS1 Label:** the word "Ad" is always visible, top-start inside the frame, `labelLarge`, at least 12sp, contrast 4.5:1, localized; never hidden, never merged into other text. TalkBack reads "Advertisement" before the content.
- **AS2 Frame:** 1dp outline (`outlineVariant`), shape M, transparent or lowest container; visibly different from app cards (filled `surfaceContainer`). Never uses `statusCaution`, `statusBlocked`, error colors, warning icons, switches, button-like or navigation-like chrome. The frame, not the ad creative, carries the identification, because creatives are not ours to control. [A]
- **AS3 Spacing:** at least 24dp (`space.l`) vertical clearance from any tappable control or list row, at least 16dp from screen gutters, safe zone from the fold (H2). Never between a control and its helper text; never inside a list between rows.
- **AS4 Size and reflow:** width = pane content width (full width Compact; pane width otherwise); height set by the ad, reserved only when an ad is loaded. No empty frame and no lone "Ad" label: with no ad or no consent the slot has zero height. Because slots are at the end of content, a late-loading ad never moves controls above it (FD5).
- **AS5 Consent gate:** the slot renders nothing and requests nothing until the consent state allows (AD5).
- **AS6 No custom close or "X" buttons, no countdowns, no reward prompts.** Only the creative's own controls exist.
- **AS7 Posture and size change:** the slot follows 10.1 for the new layout; at most one reload per change.
- **AS8 Copy separation:** app result figures and ads never share a card or a line (AD7). Ads are not described in the app's text beyond the "Ad" label and the Settings explanation.
- **AS9 Accessibility:** the slot is one focus target, skippable with heading navigation; an ad never traps focus; ad text scales with the creative's own rules (not controllable) [A]; with 200% font the label and frame still fit; no information in the app depends on an ad.
- **AS10 `full` flavor:** the slot composable, label strings and spacing do not exist.

## 11. Flavor differences: `full` vs `play` (added in ai-factory#60)
Principles (requirements D2, D4):
- The shell builds Tools items, Home chips, Help entries, Permission cards, onboarding pages and history filters from the feature registry. A feature that is absent produces **no** UI: no disabled button, no "not included" note, no locked row, no mention in Help, onboarding, widget or strings.
- Copy that differs by flavor is flavor-specific text, not text with a switch inside. Privacy statements are the main case (honesty: `play` talks to the internet for ads).
- Baseline `play` content (working view, requirements section D): Play-safe features only. Photo finder is picker mode only; Large files, Batch cache clear, Stop apps and Junk scan are absent; Brightness presets are present pending the Play declaration check (removable). Owner decisions O1 and O3.
| Screen | `full` | `play` |
|---|---|---|
| Shell | Home, Tools, Settings | same |
| Home | Battery, Memory, Shortcuts, Access summary (5 accesses), Latest action, "Elevated mode on" chip when on | same cards; Access summary counts only the 2 accesses that exist; no elevated chip; Latest action only from features present |
| Tools | Cache helper, Brightness, then "Advanced": Batch cache clear, Stop apps, Junk scan, Photo finder, Large files | Cache helper, Brightness, Photo compare (picker); no "Advanced" header; ad slot `tools_end` |
| Cache helper | banner "Batch clear is available" when elevated mode is on | no such banner; otherwise identical |
| Brightness | as specified | same. If removed after the Play declaration check: the Tools item and Help entry disappear; Shortcuts "Display settings" stays |
| Photo finder | modes Duplicates, Large, Similar; library scan; access states; picker fallback | titled "Compare photos"; primary `Pick photos to compare`; modes Duplicates and Similar over the picked set only; no Large mode, no library scan, no access card. If removing picked photos is not possible without media access [U, needs a spike]: compare is read-only and the Remove toggle and Review are absent (no dead buttons) |
| Large files, Junk scan, Batch cache clear, Stop apps | present (spikes pending) | absent: no route, no Help entry, no history filter, no strings |
| History | filters for all features | filters only for present features |
| Settings | Appearance, Feedback, Access (5 cards), Data, Info | adds group "Privacy and ads" (Ad choices, About ads); Access has 2 cards |
| Permission manager | Display, Usage, Elevated mode, Photos and videos, All files ("3 of 5 on") | Display, Usage only ("1 of 2 on") |
| Onboarding | Welcome (`Start` to Home), 5 access pages, summary: "Step n of 7" | Welcome (`Continue`), Display settings, Usage access, About ads (consent), summary: "Step n of 5"; no Shizuku, photos or all-files page |
| Help | 14 groups incl. Elevated mode setup, All-files and Photos guides | Battery, Shortcuts, Widget, Cache helper, Brightness, Memory, Compare photos, History, Privacy and ads; no removed-feature entries or guides |
| About | privacy card "no internet permission, nothing leaves this phone, no analytics"; line "Advanced tools: included" | privacy card ads-aware (see `screens/about.md`); no "advanced tools" line; "Privacy policy" button (opens the browser; user-initiated) [A, policy URL pending] |
| Widget | status + shortcuts; Wave B buttons only if elevated mode is on | same (Wave B buttons never exist in `play`); never an ad, never consent UI |
| Ads and consent | none | consent step, ad slots (section 10), privacy options |
Privacy wording by flavor (honest claims, no false statement of "offline" in `play`):
- `full`: "No internet permission. Nothing leaves this phone. No analytics."
- `play`: "This version connects to the internet only to show ads. The app does not send your battery readings, app list, files or photos. The ad service may receive technical device information and an advertising ID, depending on your ad choices." [U wording needs legal and Data safety alignment before release]
Checks: a string-resource check per flavor for removed-feature words (D4); a registry-driven screenshot of Tools, Help, Onboarding and Permission manager per flavor (U); a walk-through of every visible button in `play` (usability test P6).

## 12. Open items from ai-factory#60
- O1 Owner: Photo finder and Large files in `play` (picker-only and absent are the design baseline).
- O2 Architect: Navigation 3 scene strategies vs scaffolds for list-detail (the adaptive skill requires Navigation 3).
- O3 Owner: whether Brightness (WRITE_SETTINGS) ships in `play` after the declaration check.
- [U] Deleting photos chosen through the Photo Picker without media access; Play review of the ad placements; consent form behavior while a fold change is in progress.
