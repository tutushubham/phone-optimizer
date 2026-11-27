# Screen: Help
Req: X4 | Access: L0 | Route: Settings > Help (also "?" in top bar of each feature screen, deep-linking to that entry)
## Purpose
Plain-language description of each feature, its limits, and the setup guides. Every feature has an entry (X4).
## Layout
Searchless short list (under 20 entries) of `ListItem`s, grouped: Battery, Shortcuts, Widget, Cache helper, Brightness, Memory, Batch cache clear, Stop apps, Junk scan, Photo finder, Large files, History, Elevated mode setup, Privacy. Detail: heading, "What it does", "What it cannot do", "Access it needs", "What if I skip it". Medium+: list/detail panes.
## Content rules per entry
Source: `requirements.md` limits; no marketing. Examples: Memory "Android manages memory; this screen only reports it." Cache helper "Opens each storage screen; you tap Clear cache." Stop apps "Apps may restart on their own." Photo finder "Similar photos are not identical; you choose what to keep."
## Guides (steps)
Elevated mode setup (Shizuku start, steps marked "Check on your phone", Nothing OS specifics **[U]** until spike), Allow display settings access, Allow usage access, Allow all files access, Photos limited vs all.
## States
| State | Behavior |
|---|---|
| Normal | Offline static content (no network) |
| Feature excluded from build | Entry absent |
| Guide step not matching the phone | "Menu names differ by phone" note and system search hint |
## A11y checks (A1-A6 plus)
Headings hierarchical; numbered steps as a list semantic; no screenshots (text only) so nothing is image-only; links open system settings via buttons with destination text.
## Events
None.
## Acceptance
Every F-feature has an entry (U check against feature registry); copy review for banned terms.

## Posture, flavor and ads (ai-factory#60)
- Posture: list left, entry right; tabletop: entry title on top, entry text scrolls in the bottom half. Kept: selected entry, scroll.
- **Flavor `play`:** entries only for present features (Battery, Shortcuts, Widget, Cache helper, Brightness, Memory, Compare photos, History); no Elevated mode, All-files or Photos guides; new entry "Ads and privacy choices". Privacy entry uses the `play` wording in `ux-flows.md` 11. The `?` button on a feature screen exists only if its entry exists.
- Ads: slot `help_end` at the end of the entry list (not inside an entry), `play` only.
- A11y: targets 48dp and 8dp apart also beside the fold; TalkBack order pane 1 then pane 2; focus kept on the same element after a layout change; at 200% font tabletop falls back to the normal layout.
- Acceptance: every present feature has an entry and no entry points to a removed feature (U registry check).
