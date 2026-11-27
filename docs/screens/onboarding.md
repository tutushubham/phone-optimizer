# Screen: Onboarding and permission requests
Req: X1, X2, F5.3, F7-F11 access | Access: requests all; none required | Route: first run, or Settings > Permission manager > "Run setup again"
## Purpose
Explain each optional access (what, why, what stops working if skipped), request it in context, allow skipping. Wave A works with none.
## Layout
- Compact: `HorizontalPager`, 1 welcome page + 1 page per access (5) + summary. Bottom bar: `Skip` (text button, left) and primary (right). Dots indicator is decorative (hidden from TalkBack); step announced as "Step 2 of 7".
- Medium/Expanded: single centered column max 560dp, or two panes (list of accesses left, detail right).
- Welcome page: app name, one sentence ("Shows what your phone reports and helps with settings and cleanup. Works offline."), a "Never does" list (no boosting claims, no data leaves the phone, nothing deleted without your OK), primary `Start` (straight to Home in `full`; in `play` it is `Continue` and leads to the consent page, see Posture, flavor and ads), secondary `Set up extra features`.
## Components
`AccessStateCard` per access, `Button`, `TextButton`, `HorizontalPager`, `ModalBottomSheet` (Shizuku setup steps).
## Per-access page
| Access | Title | Why | If skipped |
|---|---|---|---|
| Display settings (WRITE_SETTINGS) | Change brightness from the app | Android requires this switch before an app can set brightness | Brightness buttons open Display settings instead |
| Usage access | Show cache sizes (optional) | Android shares app storage stats only with usage access | Apps listed without sizes |
| Elevated mode (Shizuku) | Clear caches and stop apps in one go | Android blocks other apps from doing this; Shizuku lends this app limited system access that you start yourself | Advanced tools show guided alternatives |
| Photos and videos | Find duplicate and large photos | Needs to read your media library; stays on the device | You can pick photos to compare instead |
| All files access | Scan folders outside media | Lets the app list files in shared storage; never opens other apps' private data | Scan one folder you pick |
## States
| State | Behavior |
|---|---|
| Default | Card "Not allowed yet", primary `Allow` |
| Granted (on return) | Card "On" with check icon and text; auto-advance after 600 ms (no auto-advance with reduced motion or TalkBack: user taps Next) |
| Denied / back out | Card "Not allowed" (neutral, not red), "You can allow it later in Settings", Next enabled |
| Shizuku not running/installed | `AccessStateCard` with Show steps (ux-flows section 4) |
| Limited photo access (Android 14+) | "Some photos allowed" with `Allow all` |
| Rotate / process death | Page and states restored; states re-read from system on resume |
| OEM has no settings screen for the access | "This phone has no screen for this. Feature stays off." Next enabled; no crash |
## Interaction and motion
Shared-axis slide (fade only with reduced motion). Haptic `Confirm` once when an access becomes granted. Denial is not an error: no `Reject`.
## Copy
Neutral, no exaggeration, no scarcity. Buttons: `Allow`, `Not now`, `Skip all`, `Next`, `Done`.
## A11y checks (baseline A1-A6 plus)
Pager operable by buttons, not swipe only. Page heading announced. `Allow` description "Allow display settings access, opens system settings". State change announced via live region ("Display settings access is now on"). Focus returns to page heading after returning from the system screen. Skip always focusable.
## Events
None (X8). Local flag `onboarding_done`.
## Acceptance
- Skip all -> Home with Wave A usable (I).
- Skip then open dependent feature -> rationale appears (X1) (I, M).
- Every access page lists what/why/if skipped (copy review).
- States match system after returning (M on A063).
## Assumptions / questions
Page order and the "Never does" wording need owner OK.

## Posture, flavor and ads (ai-factory#60)
- Posture: book: step list ("Step 2 of 5") left of the fold, current page right; tabletop: heading and why on top, state card and Allow / Not now in the bottom half. Kept: current page (also after process death); states re-read from the system.
- **Flavor `play`:** pages are Welcome, Display settings, Usage access, About ads (consent, `ad-consent.md`), Summary ("Step n of 5"). Welcome primary is `Continue` (to the consent page, then Home); it adds one line "Free, with ads. You choose how in a later step." and its "Never does" list drops "no data leaves the phone" in favor of "never sends your battery, app or file data" (honest wording). No Shizuku, photos or all-files page. **Superseded for `play`:** the `Start` straight-to-Home behavior (D10 stays for `full`).
- Ads: never on any onboarding page.
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
- Acceptance: `play` onboarding contains no removed-feature wording (U); consent page reachable by TalkBack with labelled buttons (M).
