# Screen: Ad consent step and ad choices (`play` flavor only)
Req: AD5, AD8, D4 | Access: L0 | Route: `play` onboarding (after the access pages, before Home); Settings > Privacy and ads > Ad choices. Absent from `full` (no route, no strings).
## Purpose
Tell the user plainly that this version shows ads, what that involves, and let them choose before any ad is requested. The consent form itself is shown by the consent provider (a UMP-style form); this page is the app's own explainer in front of it.
## Layout
- Compact: single page in the onboarding pager. Heading "About ads in this version". Body: "This version is free and shows ads. Ads come from an ad service over the internet. The app does not send your battery readings, app list, files or photos. The ad service may receive technical device information and an advertising ID, depending on your choices. You can change this any time in Settings > Ad choices." Must match the privacy policy and the store data declaration.
- Two buttons of equal weight and size (no nudging): `Review ad choices` (opens the consent form) and `Not now`. Step indicator "Step 4 of 5".
- Medium+/book: centered column max 560dp or the right pane next to the step list; tabletop: heading and body on top, buttons in the bottom half. Nothing across the fold.
- No ad is shown on this page (banned context).
## Components
`Button`/`OutlinedButton` (equal), `Text`, the library `StateCard` for the provider-unavailable state.
## States
| State | Behavior |
|---|---|
| Consent required for the region | Page as above; `Review ad choices` opens the provider form; on return the page shows "Your ad choice is saved" and Next |
| Consent not required | Page shows the information and a single `Continue`; no form; ads may be requested per provider rules |
| Status unknown (offline, provider error) | Card "Could not check ad choices. Ads stay off until this works. You can try again in Settings." and `Continue`; no ad request |
| `Not now` or form closed without a choice | App fully usable, ads stay off; no repeat prompt; the choice remains available in Settings > Ad choices |
| Choice later changed in Settings | Slots update at once (collapse if consent is withdrawn) |
| Rotate, fold or process death while the form is open | Page restored; no ad request until resolved |
## Settings entries (`play`)
- `Ad choices`: opens the privacy options form when the provider reports one is required; otherwise a sheet "No ad choices to change for your region".
- `About ads`: static text: what is shown (banner ads in a few screens, always labelled "Ad"), why (supports a free app), what the app never does (no ads on the widget, setup pages, confirmations or results; no use of your app list or usage data for ads), how to change consent.
## Interaction and motion
Shared-axis slide as in onboarding (fade with reduced motion). No haptic on `Not now` (not an error); `Confirm` haptic only if the form reports a saved choice.
## Copy rules
Neutral, no scarcity, no guilt ("Not now" is not "No thanks, I hate free apps"), no countdown, no pre-selected choice, no "accept all" emphasis.
## A11y checks (A1-A6 plus)
Both buttons are 48dp tall, equally focusable, with descriptions ("Review ad choices, opens a form"); the heading is announced; page text is real text; the provider form is the provider's (check it with TalkBack in the usability plan P9); focus returns to the heading after the form closes; layout works at 200% font and in book/tabletop with nothing in the fold safe zone.
## Events
None (X8 analytics rule). Local flag: consent step shown.
## Acceptance
- No ad request before the consent state allows it, tested with a fake consent provider for each status (U, AD5).
- `Not now` leads to Home with ads off and Settings reaching Ad choices in 2 taps (I, M).
- `full` build contains no consent route, strings or code path (U).
- Copy review: wording matches the privacy policy and the honest-claims rules.
## Open questions
- Owner: confirm "Not now means no ads" (D14).
- Legal wording and region behavior need review before any release.
- Consent status names and which statuses apply per region come from background knowledge; check against the provider's documentation.
- Whether the provider reports a privacy options form in every region (drives the "No ad choices to change" sheet), and who restores the form's own state after rotation or process death.
