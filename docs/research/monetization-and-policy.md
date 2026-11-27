# Phone Optimizer: Monetization and Play Policy Research

Author: Product & Research. All sources accessed 2026-11-27. Facts come from the official pages cited; the fetch tool summarizes pages, so exact legal wording must be re-read on the source before anything is promised in the PRD or store listing. Items marked **UNVERIFIED** were not confirmed from an official source in this pass.

## 1. Ad product for an Android app

| Option | Valid for Android in-app ads? | Evidence | Notes |
|---|---|---|---|
| **AdMob (Google Mobile Ads SDK)** | **Yes, this is the Google product for apps.** | AdMob docs describe ad units as "containers you place in your apps" (https://support.google.com/admob/answer/6128738). Android UMP/consent docs are under developers.google.com/admob (https://developers.google.com/admob/android/privacy). | Recommended default. AdMob eligibility and payout threshold: **UNVERIFIED** (page truncated). |
| **AdSense** | **Not the right product for a native app.** AdSense is the website product. | The AdSense help page fetched did not mention apps at all (https://support.google.com/adsense/answer/10162); no official statement found either way. Conclusion rests on background knowledge: **UNVERIFIED** from an official page. | The owner's "Google Ads / AdSense" wish maps to AdMob. (Google Ads is the advertiser-side product; a publisher app does not use it to earn.) |
| **Meta Audience Network** | **Still operating per its changelog, but not a primary choice.** | Meta changelog (updated 2026-05): Android apps must use SDK 6.21 or later (released 2025-10-28; 6.22 recommended) because older SDKs fail on apps targeting Android 12+. No sunset date given (https://developers.facebook.com/documentation/audience-network/setting-up/platform-setup/android/changelog). Google still documents a Meta adapter for AdMob mediation (https://developers.google.com/admob/android/mediation/meta). | Reasonable later as an AdMob mediation partner; a standalone integration adds a second SDK, second consent surface and Data safety entries. Sign-up eligibility and revenue terms: **UNVERIFIED**. |

Recommendation: AdMob only for v1 monetization. Add Meta only via AdMob mediation, and only if fill or eCPM justifies another SDK.

## 2. Consent (UMP / GDPR) and children

| Topic | Finding | Source |
|---|---|---|
| UMP SDK | Google's User Messaging Platform; current Android artifact shown `com.google.android.ump:user-messaging-platform:4.0.0`. | https://developers.google.com/admob/android/privacy |
| Required flow | Call `requestConsentInfoUpdate()` on every launch, then `loadAndShowConsentFormIfRequired()`; check `canRequestAds()` before any ad request; if `getPrivacyOptionsRequirementStatus()` says so, provide a settings entry that calls `showPrivacyOptionsForm()`. | same |
| Regions | Page names EEA, UK, Switzerland as regions you can force for test devices; the exact legal scope of the Google EU User Consent Policy and US state messages was not on the page: **UNVERIFIED** here. | same |
| Children | If children are a target audience, the Families policy applies: declare target age groups; mixed-audience apps need a neutral age screen; ads to children or users of unknown age must come only from Google Play Families Self-Certified Ads SDKs; no interstitial immediately at launch, no interest-based ads or remarketing. | https://support.google.com/googleplay/android-developer/answer/9893335 |
| Implication | Utility app for adults: declare an adult target audience, no child-directed design. | same |

## 3. Billing

| Option | Terms | Source |
|---|---|---|
| **Google Play Billing** | Required for in-app digital features, subscriptions and paid downloads sold on Play; apps may not steer users to non-Play payment inside the app; in-app price must match Play's; listing must say if features need payment. Alternative billing only in eligible regions after enrolling. | https://support.google.com/googleplay/android-developer/answer/9858738 |
| Play service fee | Subscriptions 15% (standard tier); first $1M/yr 15% then 30% for other IAP. Updated schedule for EEA, UK, US (from 2026-06-30) and Australia, Japan (from 2026-09-30): auto-renewing subscriptions 10% + 5% billing fee; other new-install transactions 20% + 5%. The fetched table was garbled: **re-read the original before quoting numbers**. | https://support.google.com/googleplay/android-developer/answer/112622 |
| **RevenueCat** (helper over Play Billing, still uses Play Billing underneath) | Whole feature suite free to start; no charge below $2.5K monthly tracked revenue (MTR, measured before platform cut); 1% of MTR at or above $2.5K (Pro). Credit card optional at sign-up, but parts of the product lock at $2.5K MTR without one. Enterprise negotiated. | https://www.revenuecat.com/pricing/ |
| Trade-off | RevenueCat = less billing code and server-side entitlement, but a third-party SDK that sees purchase and app-user IDs (Data safety and privacy policy entries, SDK vetting per factory rule) and a vendor dependency. Play Billing Library direct = no extra vendor, more code (receipt validation, entitlement logic). Both fit behind a `Billing` abstraction. | derived |

Recommendation for the Architect: define a billing interface; implement with Play Billing directly first (offline-first app, small SKU set) and treat RevenueCat as a drop-in alternative when server-side entitlements or experiments are wanted. The decision belongs to the Architect, not this note.

## 4. Data safety form and privacy policy

| Requirement | Detail | Source |
|---|---|---|
| Data safety form | Required for every app on closed, open or production tracks (internal-only testing exempt), even if no data is collected. Must stay accurate; Google does not verify but may enforce (blocked updates, removal). | https://support.google.com/googleplay/android-developer/answer/10787469 |
| Third-party code | Data sent off-device by SDKs (ads, billing, analytics, crash reporting) counts as collection. Check each SDK provider's published disclosures. | same |
| Privacy policy | Required even with no data collected (needed to complete the form). Must be active, public, non-geofenced, not a PDF, labelled as a privacy policy, name the developer/app, state developer contact, data types accessed/collected/used/shared, recipients, secure handling, retention and deletion. Link in Play Console and in-app. | https://support.google.com/googleplay/android-developer/answer/10144311 |
| Prominent disclosure | Needed where data use may be unexpected (e.g. background); shown in-app before the permission prompt, with a clear affirmative action; cannot live only in the policy. | same |
| Consistency | Data safety section must match the privacy policy. | same |
| Account deletion | Only needed if the app has accounts. The planned app has none (offline). | same |

## 5. New personal developer account

| Item | Finding | Source |
|---|---|---|
| Fee | US$25 one-time; prepaid cards not accepted. | https://support.google.com/googleplay/android-developer/answer/6112435 |
| Identity | Age 18+; Google may ask for a government ID and a credit card in the legal name. Address, phone, D-U-N-S details: not on page, **UNVERIFIED**. | same |
| Device verification | Personal account owners must verify access to an Android device with the Play Console mobile app before publishing. The owner's Nothing Phone (1) should serve. | same |
| Testing gate | Personal accounts created after 2023-11-13: closed test with **at least 12 testers opted in continuously for 14 days**, then apply for production access. | https://support.google.com/googleplay/android-developer/answer/14151465 |
| Implication | Plan about 3 weeks minimum from first closed-test release to production, plus finding 12 real testers (owner network). Closed-testing builds need the Data safety form and privacy policy ready. The page shows no update date, so whether Google has changed these numbers recently should be **checked in Play Console at sign-up**. | |

Note for the factory: creating the account, paying, and any ID/card entry are owner-only actions.

## 6. Target API level

| Item | Finding | Source |
|---|---|---|
| Now | New apps and updates (phone/tablet) must target **Android 16 (API 36)** or higher from **2026-08-31** (API 35 was the rule from 2025-08-31). That date has passed: a new app must target API 36. | https://support.google.com/googleplay/android-developer/answer/11926878 |
| Extension | Developers could request an extension to 2026-11-01 (now expired). | same |
| Existing apps | Must target API 35+ to stay available to new users on newer Android. | same |
| 2027 | Next step (likely API 37 around 2027-08-31 by Google's annual pattern) is **UNVERIFIED**; the page lists no 2027 date. Re-check before the first update after mid-2027. | pattern only |
| Implication | Build with targetSdk 36. The owner's phone runs Android 15 (API 35); a target-36 app runs there fine, but 36-specific behaviour changes cannot be tested on-device. | |

## 7. Ad placement and deceptive-ad rules

Source for this section: Play Ads policy, https://support.google.com/googleplay/android-developer/answer/9857753.

- Ads only inside the serving app; no home-screen ads, none triggered by home/exit buttons, none interfering with other apps or system buttons.
- Ads must not imitate app UI or system alerts; the user must be able to tell which app serves them (important for a "cleaner" app: no fake "device at risk" ads).
- Cannot force a click or personal data entry; blocking ads must be dismissible without penalty; no false close buttons; no ads where users normally tap in-app controls.
- Full-screen interstitials must not appear unexpectedly (e.g. before a splash screen) and must be closeable within 15 seconds unless opt-in rewarded; no repeated back-to-back interstitials.
- No lock-screen monetization (app is not a lock-screen app).
- Advertising ID: use only for ads/analytics, honor the personalization opt-out on each access; location may not be requested solely for ads.
- Ad content must suit the app's content rating.

## 8. Play rules for cleaner, booster and optimizer apps

No Play page found that names "cleaner/booster" apps specifically; the rules come from general policies. The fetch of the Deceptive Behavior page reported no booster/cleaner wording and no performance-claim standard, so reviewer treatment is **UNVERIFIED**: treat as strict.

| Rule | Detail | Source |
|---|---|---|
| Misleading claims | No false or misleading claims in title, description, icon or screenshots; no claiming features that cannot work, even as "prank". | https://support.google.com/googleplay/android-developer/answer/17006354 |
| Mimicking OS | Must not mimic OS or other apps' warnings. | same |
| Device and network abuse | No unauthorized interference with the device; must follow default Android system optimization requirements; non-allowlisted apps may not bypass power management; no installing apps without consent. | https://support.google.com/googleplay/android-developer/answer/9888379 |
| Sensitive permissions in general | Data/permission must be needed for the core functionality promoted in the listing; request in context; restricted permissions need a Play Console declaration; respect refusal and offer a workable alternative. | https://support.google.com/googleplay/android-developer/answer/9888170 |

### Per-permission risk

| Permission / API | Play rule | Risk for this app | Source |
|---|---|---|---|
| `QUERY_ALL_PACKAGES` | Allowed only when the core purpose is to discover and interoperate with installed apps; permitted uses named: device search, antivirus, file managers, browsers. Cleaners/optimizers not listed. Inventory data can never be sold/shared for ads or analytics. Declaration form required. | **High.** A per-app cache list/selection needs an installed-app list. Use targeted `<queries>` or a launcher-intent query instead, or expect rejection. Never use app inventory for ads. | https://support.google.com/googleplay/android-developer/answer/10158779 |
| `MANAGE_EXTERNAL_STORAGE` (All files access) | Only if SAF/platform intents are insufficient for core function; declaration plus prompt to Special app access. Permitted: file management (incl. maintenance), backup, antivirus, document management, on-device search, encryption, device migration. Invalid: media file access, user-picked files. Storage/junk cleaners and duplicate finders are not named (a file-management "maintenance" reading is arguable). | **High.** Junk-file scanning across storage is likely rejected or contested. Safer: app-owned storage, MediaStore and pickers. | https://support.google.com/googleplay/android-developer/answer/10467955 |
| `READ_MEDIA_IMAGES` / `READ_MEDIA_VIDEO` | For API 33+, allowed only if the Photo Picker or system pickers cannot support core functionality; declaration required. | **High** for a duplicate-photo scanner (scanning a whole library is not picker-based). May need user-selected sets via the picker, or an approved declaration. | https://support.google.com/googleplay/android-developer/answer/9888170 and https://developer.android.com/training/data-storage/shared/photo-picker |
| Accessibility API | Cannot change settings without permission, bypass platform privacy/security controls or deceptively alter UI; `isAccessibilityTool=true` only for disability-support apps; others need prominent disclosure, consent and listing documentation; use narrower APIs where possible. | **Very high.** Automating clear-cache/force-stop through accessibility is the classic rejected pattern. Avoid on Play. | https://support.google.com/googleplay/android-developer/answer/9888170 |
| Usage access (`PACKAGE_USAGE_STATS`) | No dedicated Play policy page found. Android reference: user grants it in Settings. Treat as sensitive app-inventory-adjacent data; justification and disclosure expected. **UNVERIFIED** policy status. | **Medium to high.** Needed to see which apps ran in background; must be core, disclosed, never fed to ads or analytics. | https://developer.android.com/reference/android/Manifest.permission |
| Modify system settings (`WRITE_SETTINGS`), battery/refresh-rate deep links | Not examined in this pass: **UNVERIFIED**. Feasibility belongs to the sibling feasibility issue. | Probably low if used as user-initiated shortcuts. | n/a |

## 9. Implications for the app design

1. Ads: AdMob only in v1, behind an `Ads` abstraction; UMP consent gate before any ad request; "Privacy options" entry in Settings; no ads on the home/widget surfaces or at launch.
2. Billing: behind a `Billing` abstraction; Play Billing direct first, RevenueCat optional; the paywall must show Play prices and must not link to outside payment.
3. Treat ads and billing SDKs as vetted third-party code: list them in the Data safety form and privacy policy; no ad or analytics use of installed-app or usage data.
4. Target SDK 36; plan for the 12-testers/14-days closed test; privacy policy and Data safety form must exist before the first closed-test release (internal-only tracks are exempt).
5. Avoid `QUERY_ALL_PACKAGES`, `MANAGE_EXTERNAL_STORAGE`, accessibility automation and (unless the Photo Picker proves insufficient) `READ_MEDIA_*` in the Play build; prefer deep links to system App Info/Storage screens, the Photo Picker and targeted package queries. An "advanced mode" using adb or Shizuku privileges should be a sideload-only build, not the Play build.
6. Store listing and in-app copy: no "boost", "speed up", "clean X GB", fake scans or fake warnings unless numbers are measured and real; show only what the device actually reports.
7. Onboarding permission explanations double as the Play "prominent disclosure"; skipped permissions degrade gracefully (Play expects a workable alternative after refusal).
8. Declare an adult target audience only; no Families program obligations.
9. Re-check at publish time: Play fee schedule, 12/14 testing numbers, 2027 target API, AdMob payout eligibility, Meta Audience Network terms.
