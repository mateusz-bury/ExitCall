# ExitCall Backlog

GitHub Issues are the source of truth for actionable work. This file is the maintained roadmap and priority map.

Priority labels below follow the current issue titles. Where the GitHub Project board disagrees, the board is being aligned by the owner (see PR #115).

## Current phase

**P2 product-quality work is active; the v1.0 plan below is the owner-accepted scope (2026-11-29).**

As of 2026-11-29:

- The P1 call pipeline baseline is stable on the primary Motorola. Production identity is `com.mateuszbury.exitcall`.
- Reboot recovery is implemented and physically verified (#10).
- Capability policy is implemented: Notifications required, FSI recommended with CallStyle fallback, exact alarms only for precise scheduling (#8 still needs its targeted device pass).
- Scheduler edit/reschedule/cancel (#12), system ringtone picker (#13), single-phone contact picker (#14), phone-number validation (#15) and production Settings with configurable timeout (#58) are complete.
- Incoming/Active presentation (#16/#17, PR #87), intentional Back behavior (#18, PR #85) and navigation consistency (PR #86) are complete.
- Active Call controls and routing are complete through #20/#22 and PR #97. #21 was closed on 2026-09-08; its remaining Phone ↔ Speaker ↔ Bluetooth switching/disconnect matrix is carried by TC-050 in the regression suite.
- Onboarding/demo (#29, PR #98), Home dashboard (#30, PR #105) and Settings information/notices (#101/#103, PR #106) are complete. #54 (EC marker education) was closed on 2026-09-08; marker preservation for future visual variants stays with #36.
- Missed-call notification after unanswered timeout is complete (#53, PR #108). Resetting a legacy caller after the first-run demo is complete (#110, PR #111).
- Battery-optimization guidance (#99) is implemented in open PR #112, not yet verified on the device.
- The physical regression cases now live in [`docs/testing/REGRESSION_SUITE.md`](../testing/REGRESSION_SUITE.md); #9 is the execution record.
- GitHub Actions CI runs unit tests, lint and a debug build on every PR (#114, PR #115).
- The 2026-11-29 audit ([`docs/audits/CODE_AUDIT_2026-11-29.md`](../audits/CODE_AUDIT_2026-11-29.md)) filed #116–#122.

Working rule: **one large task or at most two small tasks active at once**.

---

## v1.0 release scope — owner-accepted plan (2026-11-29)

There is no fixed release date. v1.0 ships when the release gate in #78 and the regression gate in `docs/testing/REGRESSION_SUITE.md` pass. Each issue keeps its own acceptance criteria.

### Order of work

1. **Reliability and capability close-out**
   - #99 battery-optimization guidance — open PR #112; needs device verification and a rebase onto the CI and call-surface work.
   - #8 capability UX — implementation complete; close after the targeted device pass (TC-035 to TC-039).
   - #59 portrait lock — close by verification (TC-041).
   - #9 regression suite — cases maintained in the repository; record runs in #9.
   - Call-surface hardening found by the audit: #116 (ending a call reveals ExitCall Home / Recents), #117 (recreation shows a stale Incoming screen), #118 (release logging of caller data), #119 (refused service start loses a scheduled call). Fixed in PR #123 (stacked on #115), pending device verification.
   - #120 Direct Boot (call due before first unlock) — owner decision; fix may be post-v1.0.
2. **#28 Google Play policy review — early, before Billing.** FSI expectation, exact-alarm policy, foreground-service type and declarations (see the Play constraints below).
3. **#122 dependency refresh** — before Billing adds a new dependency.
4. **Monetization chain**
   - #121 call-outcome recorder keyed by `callId` (foundation of #74).
   - #74 local free-call trial and gating.
   - #75 Google Play Billing and permanent Premium entitlement.
   - #77 paywall and post-trial purchase flow.
   - #113 end-to-end validation, trimmed to a core v1.0 subset of about 15 P0 cases; the remaining cases become post-v1.0 extensions.
5. **#78 release package and Go/No-Go.**

#25 automated tests: only the trial/outcome logic tests (#121/#74) are in v1.0 scope; broader persistence/scheduler coverage continues post-v1.0.

### Post-v1.0

#76 custom local audio, #26 full OEM compatibility matrix (v1.0 uses the primary Motorola plus closed-test devices), #33 post-call summary, #34 configurable post-call behavior, #36 visual call variants, #31 localization, #32 localized voice, #100 theme selection, #102 default audio output, #104 local-data controls. Icebox: #40–#43.

### Google Play constraints that shape the plan

- **Closed testing before production.** A personal developer account created after 2023-11-13 must run a closed test with at least 12 testers opted in for at least 14 consecutive days before it can apply for production access; review usually takes up to 7 days ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/14151465)). Start closed testing as soon as a stable release AAB with the core call flow exists (after #74), and continue Billing work (#75/#77) during those 14 days.
- **Full Screen Intent.** For apps targeting Android 14+, Play revokes `USE_FULL_SCREEN_INTENT` at install for apps without calling or alarm functionality; the user can re-grant it in Special app access ([AOSP FSI limits](https://source.android.com/docs/core/permissions/fsi-limits), [Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821)). Expect this for ExitCall: the CallStyle notification fallback is the typical path (TC-039, TC-053).
- **Foreground-service type.** `IncomingCallService` uses `mediaPlayback`. Apps targeting Android 14+ must declare each foreground-service type in Play Console (App content) with a description, the user impact and a video of the feature; Play describes the `mediaPlayback` use case as user-initiated playback ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821)). #28 must confirm whether `mediaPlayback` is acceptable for a user-scheduled ringing alert or whether another type fits better.
- Data safety, privacy policy, content rating, target audience and store listing are part of #78.

---

## P1 — completed implementation baseline

Completed core behavior includes:

- persisted caller identity,
- one shared immediate/scheduled call pipeline,
- exact `AlarmManager` scheduling,
- scheduler persistence and reboot recovery,
- notification / Full Screen Intent capability handling,
- CallStyle notification fallback when FSI is unavailable,
- lock-screen Answer / Decline / Hang Up lifecycle,
- unified unanswered/decline/back cleanup,
- portrait-only Activity configuration,
- permanent production application ID.

Key completed issues include #1-#7, #10-#18, #27, #38, #44-#52, #55, #58 and #110 where applicable to their final scope.

### Remaining P1 verification/follow-up

- [ ] #8 Final capability UX/policy: implementation and onboarding wording are done; the targeted physical pass (TC-035 to TC-039) remains.
- [ ] #59 Portrait lock: implementation and earlier evidence exist; close after TC-041 is recorded.
- [ ] #9 Physical regression suite: cases maintained in `docs/testing/REGRESSION_SUITE.md`; record executions in #9.
- [ ] #116 / #117 / #119 call-surface and delivery hardening (2026-11-29 audit).
- [ ] #121 call-outcome recorder (foundation of #74).

#51 timeout cleanup is closed; configurable timeout ownership moved to #58 and is implemented.

---

## Pre-P2 — architecture hardening

- #35 Light `MainActivity` refactor.
  - PR #71 extracted capability/platform resolution and the capability dialog.
  - PR #72 extracted the Compose root and lightweight main-screen navigation state.
  - PR #73 extracted heavy scheduler picker composition/performance work.
  - No Navigation Compose, ViewModel/DI framework or duplicate scheduler/call pipeline was introduced.
- PR #85 later unified Incoming Call termination signals and removed stale lifecycle divergence.

---

## P2 — product quality / important functionality

### Scheduler and Call Setup

- [x] #12 Edit/reschedule/cancel the single pending scheduled call. PR #80.
- [x] #13 Android system ringtone picker. PR #81.
- [x] #14 Privacy-friendly Android single-phone contact picker; no broad address-book import. PR #82.
- [x] #15 International phone-number validation, normalization and formatting. PR #83.
- [x] #58 Production Settings foundation + global ringtone/vibration + configurable 5–60 s ring duration. PR #84.
- [ ] #76 Local custom voice recording and audio-file import — **post-v1.0** (owner decision 2026-11-29).

### Incoming Call / Active Call

- [x] #16 Polish IncomingCallScreen layout and vertical positioning. PR #87.
- [x] #17 Polish Answer/Decline slider visuals and native-style call icon. PR #87.
- [x] #18 Intentional Back behavior: Incoming Back = decline/cleanup, Active Back = Return to Android. PR #85.
- [x] #19 System vibration and Do Not Disturb behavior verified on the primary device.
- [x] #20 Bluetooth/headset audio-route support. Route picker and shared router merged; hardware combinations stay in regression coverage.
- [x] #21 Real Phone/Speaker route behavior (closed 2026-09-08). The remaining switching/disconnect/cleanup matrix is TC-050.
- [x] #22 ActiveCallScreen controls. Keypad, route picker, More and functional demo-playback Mute are merged.
- [x] #53 Configurable missed-call notification after unanswered timeout only. PR #108.
- [x] #54 EC marker and real-vs-ExitCall education (closed 2026-09-08). Variant integration stays with #36 (post-v1.0).
- [ ] #116 Ending a call must return to the previous app, not ExitCall Home; no call screen in Recents (P1).
- [ ] #117 Activity recreation must not show a stale Incoming screen (P1).

### Home / Settings

- [ ] #23 Settings integration tracker. Remaining v1.0 children: #99 (open PR #112) and #75. #76 and #34 moved post-v1.0; #31/#100/#102/#104 stay post-v1.0. #53/#101/#103 are complete.
- [x] #30 Production Home dashboard first slice: Next call, Caller, Sound and real readiness. PR #105; trial/Premium joins only after #74/#75.
- [x] #101 Open-source licenses and third-party notices. PR #106.
- [x] #103 Privacy, safe use, support and About information. PR #106.
- [x] Shared navigation polish: Home Settings gear + common Back top bar for Setup/Schedule/Settings. PR #86.
- [ ] #99 Battery-optimization reliability guidance — open PR #112, pending device verification.
- #24 theme centralization is complete; PR #87 additionally aligned call surfaces/system navigation bar with the shared palette.

### Reliability / testing / repository

- [ ] #9 Maintain and execute the physical regression suite (`docs/testing/REGRESSION_SUITE.md`).
- [ ] #25 Automated safety net. v1.0: trial/outcome logic tests with #121/#74. Pure unit tests exist for phone numbers and ring duration; CI runs them on every PR.
- [ ] #26 Android/OEM compatibility matrix — full matrix post-v1.0; v1.0 uses the primary Motorola plus closed-test devices.
- [ ] #118 Release builds must not log caller identity or schedule details.
- [ ] #119 A refused service start must not silently lose a scheduled call.
- [ ] #120 Direct Boot: scheduled call due before first unlock (decision needed).
- [ ] #122 Refresh template-era dependencies before Billing.

---

## P3 — onboarding, monetization and release

- [x] #29 Mandatory first-run onboarding with one ExitCall demo, capability education and EC-marker rule. Completed through merged PR #98.
- [ ] #121 Call-outcome recorder keyed by `callId` — foundation of #74.
- [ ] #74 Local free-call trial: 2 configurable calls after demo; after a properly started call, Answer, Decline or unanswered Timeout each consume exactly one free use; the demo never does.
- [ ] #75 Google Play Billing one-time Premium entitlement; Play purchase state is authoritative when available.
- [ ] #77 Premium/paywall UX during onboarding and after trial exhaustion.
- [ ] #113 Validate trial, paywall, Billing and restore end-to-end (core v1.0 subset).
- [ ] #28 Review current Google Play requirements for FSI, exact alarms, foreground service and notifications — do early, before Billing.
- [ ] #39 Maintain architecture/product/release documentation.
- [ ] #78 Final Google Play release package and production-readiness gate.
- [ ] #33 Lightweight post-call summary — post-v1.0.
- [ ] #34 Configurable post-call exit behavior; Return to Android remains default — post-v1.0.
- [ ] #36 Google Phone-like and Samsung-like presentation variants over one shared call engine — post-v1.0.

#37 monetization-model decision is complete; delivery remains in #121/#74/#75/#77 and related release work.

---

## P4 — post-v1.0 / icebox
- #31 Localization framework and language selection.
- #32 Localized guided voice content.
- #100 System/Light/Dark theme selection.
- #102 Default audio-output preference decision.
- #104 Local-data management controls.
- #40 Lightweight marketing experiments after product validation.
- #41 Selected Asian-market partner/distribution research.
- #42 Native iOS evaluation in Swift / SwiftUI after Android validation.
- #43 IP, branding and launch-protection review.

---

## Recently completed

### #110 / PR #111 — reset legacy caller after the first-run demo

Completing the first-run onboarding demo now saves a fresh `CallConfig()`, so an upgraded installation no longer shows an old caller name. Cancelling the demo and Settings tutorial replay do not touch caller data.

### #14 / #15 — contact and phone identity quality

PR #82 uses Android's system phone-data picker and intentionally avoids `READ_CONTACTS`/bulk enumeration. PR #83 adds one shared phone-number validation/normalization/formatting layer and keeps the incoming notification channel silent so `IncomingCallService` remains the single owner of ringtone/vibration alerting.

### #58 — production Settings and configurable timeout

PR #84 introduced `AppSettings` / `AppSettingsStore` as the source of truth for global ringtone, vibration and ring duration. PR #108 extends it with the persisted missed-call notification preference. Legacy ringtone/vibration values are migrated once from `CallConfigStore`. Ring duration supports 5/10/20-second presets plus Custom 5–60 seconds. Settings exposes live Notifications/Exact Alarm/FSI status and explicit Coming soon placeholders for later work.

A new scheduled call captures an `AppSettings` snapshot. Therefore changing global ringtone/vibration/timeout or the missed-call notification preference later does not silently alter an already pending scheduled call.

### PR #85 — incoming lifecycle consistency

Incoming termination now uses one maintained cleanup contract. Notification Decline, timeout and Android Back cannot leave a stranded incoming Activity or alerting service behind. Active Call behavior is isolated from late incoming termination signals.

### #16 / #17 and PR #87 — call-screen presentation polish

Incoming and Active surfaces were rebuilt against the supplied native call references while keeping ExitCall's own design language and `EC` marker. The call UI now uses centralized theme colors, a dark system navigation bar, vector call/action icons and a wide Hang Up control. PR #87 established the visual baseline; #20/#22 and PR #97 later completed the control and audio-route behavior described below.

### PR #86 — navigation/header consistency

Home uses a Settings gear action. Call Setup, Schedule and Settings share one reusable back-arrow top bar so icon, size, placement and behavior are consistent.

### #20 / #22 / PR #97 — Active Call behavior and demo audio

Active Call now has functional Keypad, route picker and More panels. The shared audio router owns real Phone/Speaker/Bluetooth selection and restores prior audio state on cleanup. PR #97 routes demo narration as communication audio, prevents the phone speaker from duplicating Bluetooth ringtone output and connects Mute to player volume. Handset output, Bluetooth ringtone isolation and Mute were accepted on the primary device; the remaining switching/disconnect matrix is TC-050.

### #29 / PR #98 — completed onboarding/demo flow

First run includes the controlled demo and completes only after Answer → Hang Up. PR #98 added capability/audio education and lifecycle-safe timeout/background cleanup. Settings tutorial replay now ends with Finish and returns to Settings without launching another call.

### #30 / PR #105 — production Home dashboard foundation

Home now presents the next scheduled call, caller identity, sound/vibration summary and real delivery readiness from existing sources of truth. Trial/Premium information remains intentionally absent until #74/#75 provide authoritative state.

### #101 / #103 / PR #106 — Settings information surfaces

The disabled Help & Information placeholders now open readable privacy/safe-use/support/About and open-source notices screens. Privacy copy matches the current local-only app architecture while disclosing Android system backup behavior. Production dependencies, copyright owners and the Apache 2.0 destination are documented, and the release checklist owns future notice/privacy verification.

### #53 / PR #108 — configurable missed-call notification

Settings now persists an enabled-by-default missed-call toggle. Only an unanswered timeout posts the regular notification; Answer and Decline never do. The notification uses current caller identity, a dedicated non-ringing channel, the system notification sound and the existing vibration preference. Scheduled calls capture the toggle in their existing `AppSettings` snapshot.

---

## Current architecture observations

- Production package identity is `com.mateuszbury.exitcall`.
- `CallConfigStore` is the durable source of truth for caller identity and phone number. Legacy ringtone/vibration fields remain only as migration compatibility until cleanup is safe.
- `AppSettingsStore` is the durable source of truth for global ringtone URI/name, vibration, ring duration and missed-call notification preference.
- `ScheduledCallStore` persists the single future trigger plus the `AppSettings` snapshot captured when it was scheduled, including missed-call behavior.
- `ScheduledCallScheduler` owns exact-alarm registration, replacement, cancellation and recovery.
- Normal scheduling, reboot recovery, exact-alarm permission recovery and app-start recovery reuse one scheduled-call `PendingIntent` identity.
- Immediate calls use current `AppSettings`; scheduled calls use their captured alert-settings snapshot.
- Caller identity remains current `CallConfig` at delivery time for both immediate and scheduled calls.
- Notifications are required for call delivery.
- Full Screen Intent improves lock-screen presentation but is not a hard requirement; high-priority CallStyle notification is the fallback and, for Play installs on Android 14+, the expected typical path.
- Exact-alarm access is required only for exact future scheduling.
- `ActiveCallAudioRouter` is the shared owner of Phone/Speaker/Bluetooth communication routing for production and demo Active Call.
- Demo narration is local communication audio. Its Mute changes player volume and does not claim to mute a real telephony microphone.
- Settings tutorial replay ends with Finish and returns to Settings without invoking `DemoCallFlow` or mutating onboarding completion, call configuration or future entitlement state.
- Settings information and license screens are routed from Settings and return there on top-bar or Android Back.
- The app requests no Internet permission; current user/configuration data remains app-local, while Android-controlled device backup is disclosed separately.
- Immediate and scheduled ExitCalls converge on the same service/activity lifecycle.
- The terminal call outcome is still decided in several places; #121 introduces the single recorder before any trial consumption.
- CI (`.github/workflows/android-ci.yml`) compiles, runs JVM unit tests and lint on every PR; physical behavior stays in the regression suite.
- Markdown under `docs/` is the maintained living documentation; versioned DOCX files are specification snapshots.

## Explicit product decisions

- Do **not** bulk-import contacts; use Android's system single-phone picker on demand.
- Do **not** add random-contact selection.
- Do **not** intentionally bypass Android DND/global vibration policy.
- Keep caller identity Call Setup separate from global Settings.
- Global ringtone, vibration and ring duration belong to Settings.
- Keep one pending scheduled call in v1.0.
- v1.0 UI is English-only; additional UI/audio localization is post-v1.0.
- Onboarding includes 1 demo + 2 free configurable calls, then a one-time Premium unlock.
- The demo never consumes a free call. After a properly started normal call, Answer, Decline or unanswered Timeout each consume exactly one.
- Custom user audio remains local to the device and is post-v1.0.
- Default post-call behavior is Return to Android.
- Android ships first; iOS is a separate later platform project if product validation justifies it.
