# Code audit — 2026-11-29

**Baseline:** `main` at `e723c66` (after PR #111)  
**Tracking:** #114, PR #115. Fixes for findings A–D are in PR #123, stacked on #115 (issues #116–#119).  
**Scope:** every rule in `docs/architecture/DECISIONS.md` checked against the Kotlin sources, the manifest and the Gradle files; prior review findings A–G re-verified independently; documentation claims checked against GitHub issue state on 2026-11-29.  
**Method:** static source review, plus the first CI run on PR #115 (compile, 14 JVM unit tests, Android lint, debug build). No emulator or physical device was available. Behaviour that only a device can show is marked **Untestable here** and mapped to a case in `docs/testing/REGRESSION_SUITE.md`.

Paths are relative to `app/src/main/java/com/mateuszbury/exitcall/` unless they start with `app/`, `gradle/` or `docs/`. Line numbers refer to `e723c66`.

Verdicts: **Conforms**, **Deviates**, **Not implemented**, **Untestable here**.

## Summary

- 89 rules checked: 74 Conform (several with a caveat that points to a finding), 6 Deviate, 4 Not implemented, 5 Untestable here.
- Deviations: rules 3.4 and 13.4 (finding A, #116), 7.2 (finding D, #119, plus notification revocation after scheduling, open PR #112), 9.6 (finding C, #118), 18.5 (finding G, #122) and 21.2 (hard-coded UI strings, #31, post-v1.0). Finding B (#117) is a caveat on rule 13.2; findings E and F are caveats on rules 8.8 and 14.3.
- The first CI run found two pre-existing build problems, both fixed in PR #115 without behaviour change: the Compose BOM was not applied to `androidTest` dependencies (lint and the instrumentation tests could not build), and lint reported three `NewApi` errors in `audio/ActiveCallAudioRouter.kt`.

| Finding | Severity | Owning issue | Status |
| --- | --- | --- | --- |
| A. Ending a call can reveal ExitCall Home; call screen kept in Recents | High | #116 | Fixed in PR #123 (device verification pending) |
| B. Recreation can show a stale Incoming screen | Medium | #117 | Fixed in PR #123 (device verification pending) |
| C. Release logcat contains caller name and schedule time | Medium | #118 | Fixed in PR #123 (device verification pending) |
| D. Refused service start silently loses a scheduled call | Medium | #119 | Fixed in PR #123 (device verification pending) |
| E. Call due before first unlock after reboot is lost silently | Low | #120 | Documented; owner decision |
| F. Terminal outcome decided in five places without a call identity | High for #74 (no current user impact) | #121 | Foundation step of #74 |
| G. Template-era dependency versions; notices list declared, not shipped, versions | Low | #122 | Before Billing (#75) |

---

## 1. `DECISIONS.md`, rule by rule

### Production Android identity

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 1.1 | `namespace` and `applicationId` are `com.mateuszbury.exitcall` | `app/build.gradle.kts:7`, `:13` | Conforms |
| 1.2 | Kotlin packages use the root namespace | every source file under `com.mateuszbury.exitcall` | Conforms |
| 1.3 | App-scoped action strings use the production identity | `IncomingCallService.kt:47-51` | Conforms |

### Product language and positioning

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 2.1 | Primary actions `Start call`, `Schedule a call`, `Edit scheduled call`, `Set up a call` | `app/src/main/res/values/strings.xml:75-78`; `ui/screens/CallSetupScreen.kt:106` | Conforms |
| 2.2 | Discreet, credible, safety-oriented tone | copy in `strings.xml` | Untestable here (tone); no conflicting copy found |

### Product structure

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 3.1 | Call Setup owns caller identity and phone number | `ui/screens/CallSetupScreen.kt:32-100`; `MainActivity.kt:356-359` | Conforms |
| 3.2 | Settings owns ringtone, vibration and ring duration | `ui/screens/SettingsScreen.kt:136-155`, `:190-229`; `MainActivity.kt:360-363` | Conforms |
| 3.3 | Home is a compact readiness/configuration dashboard | `ui/screens/HomeScreen.kt:43-268` | Conforms |
| 3.4 | Default post-call behaviour is Return to Android | Hang Up calls `finish()` (`IncomingCallActivity.kt:137-140`); the call Activity shares the main task affinity (`app/src/main/AndroidManifest.xml:47-53`) | **Deviates** — finding A |
| 3.5 | One pending scheduled call | single request code `4001` (`scheduler/ScheduledCallScheduler.kt:169`); single trigger key (`model/ScheduledCallStore.kt:147-148`) | Conforms |
| 3.6 | Consistent back-arrow header; Home exposes a Settings gear | `ui/components/ExitCallTopBar.kt:16-38`; `ui/screens/HomeScreen.kt:130-138` | Conforms |

### Core Android call pipeline

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 4.1 | One engine: action/alarm → receiver → service → alerting → CallStyle → FSI → Activity | `MainActivity.kt:71-81`; `CallAlarmReceiver.kt:12-36`; `IncomingCallService.kt:90-238` | Conforms |
| 4.2 | No separate engines for immediate/scheduled/visual variants | only `IncomingCallService` alerts for real calls; `ui/screens/DemoCallFlow.kt` is the documented onboarding exception | Conforms |

### Configuration ownership

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 5.1 | `CallConfigStore` is the source of truth for caller name and phone | `model/CallConfigStore.kt:15-69`; read at delivery in `IncomingCallService.kt:109` | Conforms |
| 5.2 | Legacy ringtone/vibration fields only for the one-time migration | `model/AppSettingsStore.kt:65-80` | Conforms (one debug log still prints the legacy `vibrate` field, `IncomingCallActivity.kt:101-104`) |
| 5.3 | `AppSettingsStore` owns ringtone URI/name, vibration, ring duration | `model/AppSettingsStore.kt:19-63` | Conforms; it also owns the missed-call toggle since PR #108 (doc updated in PR #115) |
| 5.4 | Presets 5/10/20 s, Custom 5–60 s, default 20 s | `model/AppSettings.kt:11-25`; `ui/screens/SettingsScreen.kt:190-229`; `AppSettingsTest` (green in CI) | Conforms |

### Scheduling snapshot semantics

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 6.1 | `ScheduledCallStore` stores when the call fires | `model/ScheduledCallStore.kt:24-61` | Conforms |
| 6.2 | Caller name/phone are current at delivery | `IncomingCallService.kt:109` | Conforms |
| 6.3 | Alert settings captured at scheduling; editing creates a fresh snapshot | `MainActivity.kt:83-89`; `scheduler/ScheduledCallScheduler.kt:134-139` | Conforms; the snapshot also includes the missed-call toggle (`ScheduledCallStore.kt:38-41`) |
| 6.4 | One `PendingIntent` identity | `ScheduledCallScheduler.kt:114-125` | Conforms |

### Capability policy

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 7.1 | Notifications required: Start and Schedule do not launch without them | `capability/CallCapabilityResolver.kt:21-36`; `MainActivity.kt:113-143` | Conforms (checked when the user acts) |
| 7.2 | No ringtone/vibration-only hidden delivery treated as success | `IncomingCallService.kt:224-232` starts alerting without re-checking notification availability at delivery time; `CallAlarmReceiver.kt:31-35` crashes and loses the call when the start is refused | **Deviates** — revocation after scheduling: open PR #112 adds a delivery-time check; refused start: finding D |
| 7.3 | FSI recommended, not required; CallStyle fallback | FSI is not in the blocking chain (`CallCapabilityResolver.kt:21-36`); notification built with CallStyle + FSI (`IncomingCallService.kt:203-222`) | Conforms in code; device behaviour Untestable here (TC-039, TC-053) |
| 7.4 | Exact alarms required only for scheduling | `CallCapabilityResolver.kt:28-33`; `ui/MainApp.kt:83-93` | Conforms |
| 7.5 | No persisted false success when exact registration fails | `ScheduledCallScheduler.kt:105-112`, `:127-164` | Conforms |

### Scheduling and recovery

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 8.1 | `setExactAndAllowWhileIdle()` for exact scheduling | `ScheduledCallScheduler.kt:128-132` | Conforms |
| 8.2 | Material date/time pickers | `ui/screens/ScheduleDatePickerDialog.kt`; `ui/screens/ScheduleTimePickerDialog.kt:29-32` | Conforms |
| 8.3 | Scheduler owns registration, replacement, cancellation, recovery | `ScheduledCallScheduler.kt:30-77` | Conforms |
| 8.4 | Trigger and snapshot in device-protected storage | `ScheduledCallStore.kt:11-18` | Conforms |
| 8.5 | Explicit cancellation removes the alarm and all metadata | `ScheduledCallScheduler.kt:52-77`; `ScheduledCallStore.kt:96-106` | Conforms |
| 8.6 | A fired call consumes the pending schedule | `CallAlarmReceiver.kt:15-17` | Conforms (a refused start after consumption is silent: finding D) |
| 8.7 | Expired calls are discarded, not replayed late | `ScheduledCallStore.kt:55-58`; `ScheduledCallScheduler.kt:92-103` | Conforms |
| 8.8 | Recovery is idempotent and reuses the scheduler path | `scheduler/ScheduledCallRecoveryReceiver.kt:9-27`; `MainActivity.kt:289` | Conforms; Direct Boot gap: finding E |

### Contacts and privacy

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 9.1 | No bulk import, no `READ_CONTACTS`, system single-phone picker | `app/src/main/AndroidManifest.xml:5-15`; `ui/screens/CallSetupScreen.kt:183-184`, `:279-337` | Conforms |
| 9.2 | Persist only name and selected number after Save | `CallSetupScreen.kt:59-100`; `MainActivity.kt:356-359` | Conforms |
| 9.3 | No `INTERNET` permission, no upload path | `AndroidManifest.xml:5-15` | Conforms |
| 9.4 | System backup disclosed while enabled | `AndroidManifest.xml:18`; `strings.xml:98` | Conforms |
| 9.5 | No random-contact selection | no such code | Conforms |
| 9.6 | Caller data stays on the device and out of shared diagnostics (privacy copy, `strings.xml:96-98`) | caller name logged in every build: `IncomingCallActivity.kt:101-104`, `IncomingCallService.kt:130-133`; schedule time logged: `ScheduledCallScheduler.kt:97-100`, `:142-145` | **Deviates** — finding C |

### Phone-number handling

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 10.1 | One shared formatter/validator for manual and picked numbers | `phone/PhoneNumberFormatter.kt:23-117`; `CallSetupScreen.kt:57`, `:87-97` | Conforms |
| 10.2 | `+` preserved, `00` → `+`, E.164 maximum, blank allowed, Polish grouping | `PhoneNumberFormatter.kt:45-117`; `PhoneNumberFormatterTest` (9 tests, green in CI) | Conforms |

### Ringtone and notification sound ownership

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 11.1 | System ringtone picker in Settings, silent disabled | `SettingsScreen.kt:136-155` | Conforms |
| 11.2 | URI/title persisted in `AppSettingsStore` | `AppSettingsStore.kt:24-33` | Conforms |
| 11.3 | Immediate calls use current settings, scheduled calls the snapshot | `IncomingCallService.kt:110-111`, `:240-271`; `CallAlarmReceiver.kt:16-29` | Conforms |
| 11.4 | Missing/unresolvable URI falls back to the system default | `audio/IncomingCallAlertPlayer.kt:92-107` | Conforms |
| 11.5 | Incoming channel silent and non-vibrating | `IncomingCallService.kt:313-333` | Conforms |
| 11.6 | Answer, Decline, Back, timeout and shutdown stop alerting | `IncomingCallService.kt:273-306`, `:335-352`; `IncomingCallActivity.kt:206-213` | Conforms |

### Vibration and Android system behaviour

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 12.1 | Global vibration preference in Settings | `AppSettings.kt:6`; `SettingsScreen.kt` | Conforms |
| 12.2 | No intentional DND/global vibration bypass | `IncomingCallAlertPlayer.kt:70-90` (ringtone usage, silent/DND check for Bluetooth), `:169-177` (`USAGE_RINGTONE` vibration) | Conforms (device result recorded in #19) |
| 12.3 | Cleanup cancels ExitCall vibration on every path | `IncomingCallAlertPlayer.kt:50-61` | Conforms |

### Incoming-call lifecycle and Back

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 13.1 | Incoming Back is an intentional Decline | `IncomingCallActivity.kt:108-112`, `:195-198` | Conforms |
| 13.2 | Notification Decline and timeout close a still-incoming Activity through the app-scoped signal | `IncomingCallService.kt:279-281`; `IncomingCallActivity.kt:43-57`, `:75-81` | Conforms, but the signal is lost across recreation: finding B |
| 13.3 | A late incoming finish signal never closes an Active Call | `IncomingCallActivity.kt:45-48` | Conforms |
| 13.4 | Active Call Back = Return to Android | no handler for Active (`IncomingCallActivity.kt:108-110`), so the platform default `finish()` applies inside the shared main task | **Deviates** — finding A |

### Incoming-call timeout and missed-call behaviour

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 14.1 | Timeout 5–60 s, default 20 s | `AppSettings.kt:11-25`; `IncomingCallService.kt:128`, `:234-237` | Conforms |
| 14.2 | Scheduled calls keep the captured timeout | `IncomingCallService.kt:240-271` | Conforms |
| 14.3 | Answer and Decline never create a missed-call notification | `IncomingCallService.kt:289-298` | Conforms; a Timeout racing a notification Answer can produce both (finding F) |
| 14.4 | Missed call only after an unanswered timeout with the toggle on | `IncomingCallService.kt:289-298` | Conforms |
| 14.5 | Regular notification semantics, not the ringtone | `notification/MissedCallNotifier.kt:68-125` | Conforms |

### Active Call controls and routing

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 15.1 | `Audio Emoji` removed | no references | Conforms |
| 15.2 | Keypad and More are real dismissible panels | `ui/screens/ActiveCallScreen.kt:206-243`, `:431-549` | Conforms |
| 15.3 | Mute is stateful; in the demo it controls player volume only | `ActiveCallScreen.kt:260-273`; `audio/DemoVoicePlayer.kt:73-78` | Conforms |
| 15.4 | Real Phone/Speaker/Bluetooth requests; UI follows the accepted route | `audio/ActiveCallAudioRouter.kt:88-116`, `:214-227` | Conforms in code; audible result Untestable here (TC-050) |
| 15.5 | Production and demo share `ActiveCallAudioRouter` | `IncomingCallActivity.kt:39-41`; `DemoCallFlow.kt:44-46` | Conforms |
| 15.6 | Cleanup restores the prior audio mode/route | `ActiveCallAudioRouter.kt:118-140`, `:187-212` | Conforms (lint `NewApi` errors at `:156`, `:193`, `:196` fixed in PR #115 by annotating the already guarded helpers) |

### Visual direction and EC marker

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 16.1 | Matte/dark surfaces, sage accent, red Hang Up | `ui/theme/Theme.kt:7-27`; `ActiveCallScreen.kt:302-321` | Untestable here (visual); code consistent |
| 16.2 | Discreet fixed `EC` marker on Incoming and Active | `ui/screens/IncomingCallScreen.kt:86-97`; `ActiveCallScreen.kt:324-335` | Conforms |
| 16.3 | Future visual variants are presentation layers only | #36 | Not implemented (post-v1.0) |

### Custom call audio

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 17.1 | Local recording/import, preview, fallback, start ~3 s after Answer | #76 | Not implemented (moved to post-v1.0 on 2026-11-29) |

### Settings structure

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 18.1 | Live ringtone/vibration/duration and capability rows | `SettingsScreen.kt` | Conforms |
| 18.2 | App version read from build metadata | `MainActivity.kt:340` | Conforms |
| 18.3 | Tutorial replay returns to Settings without a demo | `ui/MainApp.kt:181-195` | Conforms |
| 18.4 | Unimplemented features are disabled `Coming soon` rows | `SettingsScreen.kt:274-404`, `:539-555` | Conforms |
| 18.5 | Dependency changes run `RELEASE_CHECKLIST.md`; notices stay accurate | `ui/screens/OpenSourceLicensesScreen.kt:54-94` lists declared versions; the release classpath resolves `core-ktx` 1.16.0, `lifecycle-runtime-ktx` 2.9.4, `activity-compose` 1.8.2 | **Deviates** — finding G |

### Onboarding and demo

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 19.1 | Mandatory first-run onboarding | `MainActivity.kt:294-329` | Conforms |
| 19.2 | Demo uses the same surfaces, not the foreground-service pipeline | `DemoCallFlow.kt:28-148` | Conforms |
| 19.3 | Narration only after Answer, on the communication route | `DemoCallFlow.kt:112-120` | Conforms |
| 19.4 | Decline, Back, timeout, background/lock cancel without completing | `DemoCallFlow.kt:81-110`, `:124`, `:130` | Conforms |
| 19.5 | Only Answer then Hang Up completes onboarding | `DemoCallFlow.kt:144`; `MainActivity.kt:296-304` | Conforms |
| 19.6 | Tutorial replay mutates nothing | `MainApp.kt:181-195` | Conforms |
| 19.7 | The demo never consumes a configurable call | no consumption exists yet | Conforms (re-check with #121/#74) |

### Monetization and entitlement

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 20.1 | 1 demo + 2 free calls; Answer/Decline/Timeout consume one after a properly started call | no trial code; onboarding copy said "A timeout does not" (`strings.xml:46`, corrected in PR #115) | Not implemented (#121 → #74) |
| 20.2 | Gating at 0 uses; Premium non-consumable; Play state authoritative | no Billing code | Not implemented (#75, #77, #113) |

### Language and localization

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 21.1 | v1.0 UI is English-only | `MainActivity.kt:248-262` forces English | Conforms |
| 21.2 | User-facing strings resource-based and localization-ready | hard-coded strings in `ui/components/CallCapabilityDialog.kt:21-49`, `ActiveCallScreen.kt:250-295`, `CallSetupScreen.kt:106-120`, parts of `SettingsScreen.kt` | **Deviates** (minor; #31, post-v1.0) |

### Platform and release strategy; development workflow

| # | Rule | Evidence | Verdict |
| --- | --- | --- | --- |
| 22.1 | Android first; iOS separate | process | Untestable here (process) |
| 22.2 | Explicit Go/No-Go; Play readiness items | #78; CI and the regression suite now support it | Untestable here (process) |
| 22.3 | Issues are the source of truth; Markdown is living documentation | several Markdown statements were stale against GitHub (section 4) | Untestable here (process); corrected in PR #115 |

---

## 2. Findings A–G

### A. Ending a call can reveal ExitCall Home; the call screen stays in Recents — High — #116

- `IncomingCallActivity` has no `taskAffinity` or `excludeFromRecents` (`AndroidManifest.xml:47-53`). Both call PendingIntents are activity starts from a service (`IncomingCallService.kt:145-181`); Android forces `FLAG_ACTIVITY_NEW_TASK` and, with the default package affinity, reuses ExitCall's main task when it exists.
- Hang Up, Incoming Back and the finish broadcast call `finish()` (`IncomingCallActivity.kt:54`, `:139`, `:197`); Active Back falls back to the platform default.
- Effect: the call surface is stacked on `MainActivity` whenever ExitCall was opened earlier (typical right after scheduling). Ending the call shows ExitCall Home, or shows it at the next unlock. The call task also remains in Recents, and relaunching it replays its last intent: a stale Incoming or Active screen without a service.
- Fix (PR #123): dedicated, excluded-from-Recents task for the call surface (`taskAffinity=""`, `excludeFromRecents="true"`), explicit `FLAG_ACTIVITY_NEW_TASK` with the existing `CLEAR_TOP | SINGLE_TOP`, `finishAndRemoveTask()` on every end path, explicit Active Back. Device verification: TC-052 to TC-056.

### B. Activity recreation can show a stale Incoming screen — Medium — #117

- `currentScreen` is plain state (`IncomingCallActivity.kt:35`) re-derived from the launch intent (`:83-92`) and never saved. After a slider Answer the intent is still the full-screen intent, so any recreation during Active Call rebuilds Incoming although the service has stopped (`:121-125`).
- The finish broadcast can be missed while the Activity is being recreated (receiver unregistered in `onDestroy`, re-registered in `onCreate`).
- The Active Call timer is `remember` state (`ActiveCallScreen.kt:64-66`) and restarts at 00:00.
- Triggers: uiMode/dark mode, font scale, display size, locale; "Don't keep activities"; process death while the call surface is in the background. Rotation does not apply (portrait lock).
- Fix direction: saved screen state, an in-process "incoming call is ringing" flag owned by the service, finish (not show) an Incoming screen without a ringing call, saved timer. Device verification: TC-057 to TC-059.

### C. Release logcat contains caller name and schedule time — Medium — #118

- 19 `Log.d` and 4 `Log.i` calls run in every build type. Caller name: `IncomingCallActivity.kt:101-104`, `IncomingCallService.kt:130-133`. Trigger time: `ScheduledCallScheduler.kt:97-100`, `:142-145`.
- Other apps cannot read logcat, but bug reports and ADB can. It contradicts the local-only privacy copy.
- Fix direction: one logging helper; debug/info only in debug builds; warnings/errors never carry user data; a source test that keeps all code on the helper. Device verification: TC-060.

### D. A refused service start silently loses a scheduled call — Medium — #119

- `CallAlarmReceiver.kt:15-17` consumes the schedule (correct), then `:31-35` starts the service without handling `ForegroundServiceStartNotAllowedException`/`IllegalStateException`/`SecurityException` or a `null` result.
- Exact alarms carry a foreground-service start exemption, so this is rare, but background restriction or OEM power management (#99/#112) can still refuse the start. Result: receiver crash, nothing rings, no notice.
- Fix direction: keep consume-once ordering; treat exception or `null` as not started; error log without user data plus a non-ringing "couldn't start" notification. Device verification: TC-061 (forced failure is optional because it needs ADB component control).

### E. A scheduled call due before the first unlock after a reboot is lost silently — Low — #120

- `ScheduledCallRecoveryReceiver` is direct-boot aware and touches only device-protected storage, so recovery before unlock is safe (`AndroidManifest.xml:36-45`; `ScheduledCallStore.kt:113-116` skips the legacy migration while locked).
- `CallAlarmReceiver`, `IncomingCallService` and `IncomingCallActivity` are not direct-boot aware. Before the first unlock only direct-boot-aware components can run, so the alarm cannot execute ExitCall code: no ring, no crash. After unlock the expired trigger is discarded by design.
- Trap: making only the receiver direct-boot aware would crash, because the service reads credential-protected `CallConfigStore`/`AppSettingsStore`.
- Not fixed: it needs a product decision (document, small notice, or full direct-boot delivery) and a reboot-without-unlock device test (TC-062). Options are listed in #120.

### F. The terminal call outcome is decided in five places — High for #74, no current user impact — #121

- Answer: `IncomingCallActivity.kt:121-125` (slider), `:83-97` and `:168-182` (notification). Decline: `:108-120`, `:195-198` (slider/Back) and `IncomingCallService.kt:95-104` (notification). Timeout: `IncomingCallService.kt:34-41`.
- The Activity stops the service identically for Answer and Decline (`IncomingCallActivity.kt:206-213`); `FinishReason` knows only `TIMEOUT` and `DECLINE` (`IncomingCallService.kt:308-311`). A Timeout and a near-simultaneous notification Answer can both happen today.
- Required before the trial: a per-call `callId`, a "properly started" marker before alerting, and one persisted, idempotent first-wins outcome recorder. Shaped as the foundation step of #74 in #121; not implemented here.

### G. Template-era dependency versions — Low — #122

- Declared `core-ktx` 1.10.1, `lifecycle-runtime-ktx` 2.6.1, `activity-compose` 1.8.0 (`gradle/libs.versions.toml:3-8`); `core-splashscreen` 1.2.0 is hard-coded outside the catalog (`app/build.gradle.kts:54`).
- The CI release dependency report resolves 1.16.0, 2.9.4 and 1.8.2 because the Compose BOM pulls newer versions. The in-app notices list the declared versions.
- Fix before Billing (#75), under CI, with a P0 device pass.

---

## 3. Other observations

| # | Observation | Evidence | Owner |
| --- | --- | --- | --- |
| O1 | Notifications revoked after scheduling: the service still rings while its notification is hidden | `IncomingCallService.kt:224-232` | open PR #112 (#99) |
| O2 | Timeout racing a notification Answer yields a missed-call notification and an Active Call | `IncomingCallService.kt:289-298`; `IncomingCallActivity.kt:83-97` | #121 |
| O3 | `startForeground` failure inside the service is not handled (Android 12+ restrictions); rare given the exact-alarm exemption | `IncomingCallService.kt:224-227` | watch in #26; revisit with #119 if seen on devices |
| O4 | FGS type `mediaPlayback` needs a Play Console declaration with a video; Play's `mediaPlayback` use case is user-initiated playback. `systemExempted` is allowed for apps holding `SCHEDULE_EXACT_ALARM`, but immediate calls do not require exact alarms | `AndroidManifest.xml:9`, `:27-30` | #28 |
| O5 | While the phone is unlocked and in use, Android shows the call as a heads-up notification rather than launching the full-screen Activity; on `main` the notification has no content intent, so tapping its body does nothing | `IncomingCallService.kt:203-222` | open PR #112 adds a content intent; TC-009 |
| O6 | Play revokes `USE_FULL_SCREEN_INTENT` at install on Android 14+ for apps without calling/alarm functionality, so the CallStyle fallback is the typical Play path | platform policy | #28, TC-039, TC-053 |
| O7 | Kotlin warnings: redundant `else` in an exhaustive `when` (`IncomingCallActivity.kt:144`); deprecated `isSpeakerphoneOn`/`isBluetoothScoOn` reads (`ActiveCallAudioRouter.kt:51-52`, legacy path) | CI compile log | cleanup when touched |
| O8 | 32 lint warnings, none blocking; notable: `LockedOrientationActivity`/`DiscouragedApi` (deliberate portrait lock, #59), `AppBundleLocaleChanges` (harmless while only default English resources exist), 11 `UseKtx`, 6 `GradleDependency` (#122) | CI lint summary | as listed |
| O9 | Instrumentation tests (`OnboardingGateTest`) could not build before PR #115 and still are not run in CI (needs an emulator) | `app/build.gradle.kts:48-51` (no Compose BOM for `androidTest`) | #25 |
| O10 | Production Active Call has no audio content in v1.0 (custom audio #76 moved post-v1.0); only the onboarding demo has a voice track | `IncomingCallActivity.kt:129-142` | product note (#76) |

---

## 4. Documentation corrections made in PR #115

- Trial rule: `DECISIONS.md` and `BACKLOG.md` said unanswered Timeout does not consume a free use; the onboarding copy (`onboarding_trial_rules`) said the same. All now follow the owner decision (Answer, Decline or Timeout each consume one use after a properly started call). #37, #74, #77 and #113 already stated the new rule.
- Issue status: #21 and #54 were described as open/in testing but are closed on GitHub (2026-09-08); the remaining #21 route matrix now lives in TC-050. #53 (PR #108) and #110 (PR #111) were missing or listed as upcoming work. #19 was still referenced as pending verification.
- Sequence: README, the docs index and the technical documentation still named #53 as the next task and placed #76 before #74. Replaced by the owner-accepted v1.0 plan in `BACKLOG.md`.
- Scope: #76 custom audio, #26 full OEM matrix and #33/#34/#36 are post-v1.0; #28 moves before Billing.
- `PROJECT_WORKFLOW.md` still showed the 2026-08-29 sequence (#3 → #6 → …) and listed #59 as completed although it is open.
- `TECHNICAL_DOCUMENTATION.md` omitted the `MODIFY_AUDIO_SETTINGS` and `BLUETOOTH` (≤ API 30) permissions and the missed-call setting in `AppSettings` and in the scheduled snapshot.
- The physical regression cases moved from the #9 body to `docs/testing/REGRESSION_SUITE.md`, with stale expectations refreshed (TC-001, TC-007, TC-009, TC-039).

## 5. Limits of this audit

- No emulator or physical device was used. Verdicts about lock screen, FSI, alarms, audio and OEM behaviour come from source reading and Android documentation and are mapped to regression cases.
- The GitHub Project board could not be read or edited from this environment; board observations come from the owner's review notes and are listed in PR #115 for the owner.
- Instrumentation tests were not executed.
