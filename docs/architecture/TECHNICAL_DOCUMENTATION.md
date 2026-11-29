# ExitCall Technical Documentation v1.6

**Status:** living technical documentation  
**Baseline date:** 2026-11-29  
**Platform:** Android  
**Production application ID:** `com.mateuszbury.exitcall`

This document describes the v1.0 implementation baseline after the P2 call/audio work through PR #97, completed onboarding/demo work in PR #98, the Home dashboard foundation in PR #105, Settings information surfaces in PR #106, the missed-call notification in PR #108 and the first-run caller reset in PR #111. The 2026-11-29 audit (`docs/audits/CODE_AUDIT_2026-11-29.md`) and the call-surface, logging and scheduled-delivery fixes that followed it (#116–#119) are reflected in sections 12, 15, 16, 17 and 23.

Versioned DOCX files under `docs/specifications/` remain historical specification snapshots. This Markdown document is the current technical source of truth.

---

## 1. Technical scope

ExitCall is a native Android application that lets a user configure an incoming-call experience, start it immediately or schedule one precise future call.

Current merged implementation covers:

- persisted caller identity and phone number,
- privacy-friendly Android single-phone contact selection,
- phone-number validation/normalization/formatting,
- immediate call start,
- exact future scheduling,
- edit/reschedule/cancel of one pending scheduled call,
- process-death and reboot scheduler recovery,
- high-priority CallStyle notification delivery,
- Full Screen Intent where Android permits it,
- CallStyle fallback when FSI is unavailable,
- lock-screen presentation,
- Answer / Decline / Android-Back / Hang Up lifecycle,
- configurable unanswered timeout 5–60 seconds,
- production Settings foundation,
- global ringtone/vibration/ring-duration persistence,
- scheduled snapshots of alert settings,
- system ringtone picker with default fallback,
- centralized theme and polished Incoming/Active call surfaces,
- functional Active Call keypad, More, Mute and route picker,
- real Phone/Speaker/Bluetooth communication-audio routing with Android-confirmed route state,
- mandatory first-run onboarding and a controlled ExitCall demo,
- local guided demo audio after Answer,
- Settings tutorial replay that finishes without launching another demo,
- production Home dashboard backed by current call/configuration/readiness state,
- privacy, safe-use, support, About and open-source notices screens,
- consistent main-app back navigation/header presentation,
- configurable missed-call notification after an unanswered timeout (PR #108).

Important remaining v1.0 areas are the call-surface hardening from the 2026-11-29 audit (#116–#119), battery guidance (#99, open PR #112), the Play policy review (#28), the call-outcome recorder and trial/Premium ownership (#121 → #74 → #75 → #77) and the release gate (#78). Custom local audio (#76) is post-v1.0.

---

## 2. Technology stack

- Kotlin
- Android SDK
- Jetpack Compose
- Material 3
- AndroidX Activity / Activity Result APIs
- AlarmManager exact alarms
- BroadcastReceiver
- Foreground Service
- NotificationCompat CallStyle
- Full Screen Intent
- SharedPreferences
- Device Protected Storage for scheduled metadata/recovery

No backend, remote database, cloud synchronization or user account backend is required by the current baseline.

---

## 3. High-level architecture

ExitCall intentionally keeps a compact native Android architecture. The project does not currently need Navigation Compose, a DI framework or a second call engine.

```text
Compose UI
    |
    v
MainApp / MainActivity
    |
    +--> CallConfigStore --------------------+
    |                                       |
    +--> AppSettingsStore ----------------+  |
    |                                    |  |
    +--> CallCapabilityResolver          |  |
    |                                    |  |
    +--> ScheduledCallScheduler          |  |
             |                           |  |
             v                           |  |
         AlarmManager                    |  |
             |                           |  |
             v                           |  |
       CallAlarmReceiver                 |  |
             | settings snapshot         |  |
             +---------------------------+  |
                                            |
                                            v
                                   IncomingCallService
                                            |
                   +------------------------+------------------+
                   |                        |                  |
                   v                        v                  v
             CallStyle notif.          ringtone           vibration
                   |
                   v
           IncomingCallActivity
                   |
             +-----+------+
             |            |
             v            v
      IncomingCallScreen  ActiveCallScreen
```

Immediate and scheduled calls converge on the same `IncomingCallService -> IncomingCallActivity` lifecycle.

---

## 4. Package structure

Primary source root:

`app/src/main/java/com/mateuszbury/exitcall`

### Root Android components

- `MainActivity.kt`  
  Main-process lifecycle/platform coordinator. Owns capability gating, scheduler operations/recovery, app-settings state and immediate foreground-service start.

- `IncomingCallService.kt`  
  Foreground service responsible for CallStyle delivery, ringtone, vibration, configurable unanswered timeout and shared incoming-call cleanup.

- `IncomingCallActivity.kt`  
  Lock-screen-capable call Activity in its own task, excluded from Recents. Owns incoming-to-active transition, Back/decline/Hang Up behavior, saved call-screen state and call-surface system-bar presentation.

- `CallAlarmReceiver.kt`  
  Receives the scheduled alarm and runs `ScheduledCallTrigger`: consumes the scheduled metadata, starts the normal call-delivery pipeline with the settings snapshot and reports a refused start.

### `call/`

- `CallSurfacePolicy.kt` — pure decisions for the call surface: which screen to show after a fresh start or recreation, when to close a stale Incoming screen, the late-finish rule and when leaving the screen ends an Active Call.

### `diagnostics/`

- `ExitCallLog.kt` — the only logging entry point; debug/info only in debug builds.
- `LogPolicy.kt` — pure level policy used by `ExitCallLog`.

### `notification/`

- `MissedCallNotifier.kt` — regular missed-call notification after an unanswered timeout (#53).
- `ScheduledCallFailureNotifier.kt` — non-ringing notice when Android refuses to start a scheduled call (#119).

### `capability/`

- `CallCapability.kt`
- `CallCapabilityResolver.kt`

Centralizes Android/version-specific checks and settings routing for Notifications, Full Screen Intent and exact alarms.

### `model/`

- `CallConfig.kt`
- `CallConfigStore.kt`
- `AppSettings.kt`
- `AppSettingsStore.kt`
- `ScheduledCallStore.kt`

### `phone/`

- shared phone-number formatter/validator used by manual entry and contact-picked values.

### `audio/`

- `ActiveCallAudioRouter` is the shared owner of Android communication-device discovery, Phone/Speaker/Bluetooth route requests, route-state observation and cleanup,
- `DemoVoicePlayer` prepares the bundled local voice as communication audio and exposes playback-volume Mute.

### `scheduler/`

- `ScheduledCallScheduler.kt`
- `ScheduledCallRecoveryReceiver.kt`
- `ScheduledCallTrigger.kt` — pure delivery steps for a fired alarm (consume once, start, report failure).

Owns exact registration, replacement, cancellation, recovery and fired-alarm delivery.

### `ui/`

- `MainApp.kt`
- `components/ExitCallTopBar.kt`
- `components/`
- `screens/`
- `theme/`

Current screens include Home, Call Setup, Schedule, Settings, onboarding, the controlled demo flow, Incoming Call and Active Call plus isolated date/time picker dialogs.

---

## 5. Sources of truth

The current architecture intentionally separates three persistence concerns.

### 5.1 `CallConfigStore`

Current product source of truth for caller presentation:

- caller name,
- phone number.

`CallConfig` still contains legacy ringtone/vibration fields because `AppSettingsStore` performs one-time migration from older installations. New code should not reintroduce these legacy fields as the global settings source.

### 5.2 `AppSettingsStore`

Global call settings source of truth:

- ringtone URI,
- ringtone display name,
- vibration enabled/disabled,
- ring duration seconds,
- missed-call notification enabled/disabled (PR #108).

`RingDuration` rules:

- minimum: 5 s,
- maximum: 60 s,
- default: 20 s,
- presets: 5 / 10 / 20 s.

`AppSettingsStore` migrates ringtone/vibration once from legacy `CallConfigStore` state and then owns future changes.

### 5.3 `ScheduledCallStore`

Device-protected scheduled state:

- future trigger timestamp,
- scheduled `AppSettings` snapshot: ringtone URI/name, vibration, ring duration and the missed-call toggle.

A scheduled call therefore has intentional snapshot semantics for alert behavior while caller identity remains current-at-delivery.

---

## 6. Main application navigation

`MainActivity` owns Android lifecycle/platform orchestration. `MainApp` owns the lightweight Compose screen state.

```text
HOME
  |-- Set up a call --> CALL_SETUP
  |-- Schedule/Edit --> SCHEDULE_CALL
  |-- Settings ------> SETTINGS
  |                      |-- Tutorial replay
  |                      |-- Privacy / safe use / support / About
  |                      |-- Open-source licenses
  |-- Start call ----> capability gate -> IncomingCallService
```

Navigation conventions after PR #86:

- Home exposes Settings as a gear icon.
- Call Setup, Schedule and Settings share `ExitCallTopBar` and the same back-arrow asset/placement.
- Android Back on Call Setup, Schedule and Settings returns Home.
- Tutorial replay and both Settings information screens return to Settings on top-bar or Android Back.

The separate Incoming/Active call Activity is outside this main-process screen state machine.

---

## 7. Caller identity and contact selection

Call Setup edits caller name and phone number only.

PR #82 uses Android's system phone-data picker:

- `Intent.ACTION_PICK`,
- `ContactsContract.CommonDataKinds.Phone.CONTENT_TYPE`,
- no broad `READ_CONTACTS`,
- ExitCall reads only the returned selected row,
- picker cancellation preserves previous values,
- selected values are persisted only when Call Setup is saved.

This avoids address-book enumeration and OEM-specific duplicated custom contact lists inside ExitCall.

---

## 8. Phone-number validation and formatting

PR #83 introduced one shared validation/normalization path.

Rules include:

- blank number is allowed,
- common visual separators are accepted while editing,
- `+` is valid only as a leading international prefix,
- `00` international prefix normalizes to `+`,
- unsupported letters/characters are rejected,
- E.164 15-digit maximum is enforced,
- a conservative minimum digit count rejects obviously unusable input,
- Polish `+48`/9-digit values receive readable display grouping,
- incoming call surfaces use the same formatter.

Call Setup disables Save for invalid non-blank phone values.

---

## 9. Production Settings architecture

PR #84 introduced the Settings foundation.

### Live settings

- Ringtone: Android system ringtone picker.
- Vibration: persisted global switch.
- Ring duration: 5 / 10 / 20 s presets + validated Custom 5–60 s.

### Live device readiness

- Notifications,
- Exact alarms,
- Full-screen calls.

Each supported capability row can route to the relevant Android setting and state refreshes after returning to the app.

### Tutorial replay

Settings can reopen the informational tutorial. In replay mode the final page uses Finish and returns directly to Settings; `DemoCallFlow` remains exclusive to first-run onboarding. Tutorial replay may not write onboarding completion, user Call Setup data, scheduled state or entitlement state.

### Help and information

PR #106 replaced the two disabled information placeholders with routed screens:

- `InformationScreen`: privacy, safe-use limits, verified developer support destination, author and installed version,
- `OpenSourceLicensesScreen`: declared production dependency inventory, versions, copyright owners and Apache 2.0 destination,
- both routes use resource-based copy and return to Settings,
- `docs/process/RELEASE_CHECKLIST.md` owns verification after dependency, permission, persistence or support-link changes.

### Explicit placeholders

Features whose owners are not implemented remain disabled/`Coming soon` rather than opening empty destinations. These include custom voice/audio, battery guidance, language/theme, after-call behavior, purchase restore and local-data management.

### Version display

Settings reads the installed version from `BuildConfig.VERSION_NAME` rather than hardcoding display text. The app module must keep Android `BuildConfig` generation enabled when this path is present.

---

## 10. Ringtone and vibration ownership

The system ringtone picker now lives in Settings, not Call Setup.

Selection flow:

1. open Android `RingtoneManager.ACTION_RINGTONE_PICKER`,
2. preselect stored URI or Android default,
3. silent selection is disabled,
4. store URI + display title in `AppSettingsStore`,
5. cancelling preserves the previous selection.

Playback fallback:

```text
configured AppSettings ringtone URI
          |
          | null / unavailable
          v
Android system default ringtone
```

Vibration is controlled by `AppSettings.vibrate`.

ExitCall does not intentionally override Android DND/global sound policy.

---

## 11. Immediate call pipeline

```text
Home: Start call
    |
    v
MainActivity.ensureCallCapabilities(requireExactAlarm = false)
    |
    +--> Notifications missing -> capability UX -> stop until resolved
    +--> FSI missing -> allowed; CallStyle fallback remains valid
    |
    v
startForegroundService(IncomingCallService)
    |
    +--> current caller identity from CallConfigStore
    +--> current global settings from AppSettingsStore
    |
    v
CallStyle notification + ringtone + vibration + configured timeout
    |
    +--> Full Screen Intent where available
    +--> high-priority CallStyle fallback otherwise
    |
    v
IncomingCallActivity
```

Immediate calls never depend on exact-alarm permission.

---

## 12. Scheduled call pipeline

```text
Home: Schedule / Edit
    |
    v
ScheduleCallScreen
    |
    v
capability gate: Notifications + Exact Alarm
    |
    v
ScheduledCallScheduler.schedule(trigger, current AppSettings)
    |
    v
AlarmManager.setExactAndAllowWhileIdle(...)
    |
    v
ScheduledCallStore.save(trigger + AppSettings snapshot)
    |
    v
CallAlarmReceiver -> ScheduledCallTrigger
    |
    +--> load snapshot
    +--> clear pending scheduled metadata (exactly once, before starting)
    |
    v
IncomingCallService(snapshot)
    |
    +--> start refused / service unresolvable:
         error log (no user data) + "Scheduled ExitCall couldn't start" notification;
         the consumed schedule is not replayed
```

At delivery:

- caller name/phone are read from current `CallConfigStore`,
- ringtone/vibration/timeout use the captured scheduled `AppSettings` snapshot.

Editing/rescheduling captures a new snapshot.

See `SCHEDULER_LIFECYCLE.md` for complete invariants and recovery behavior.

---

## 13. Reboot and exact-alarm recovery

`ScheduledCallRecoveryReceiver` is Direct-Boot-aware and listens for:

- `LOCKED_BOOT_COMPLETED`,
- `BOOT_COMPLETED`,
- `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.

Recovery reuses the same scheduler registration path and same scheduled-call `PendingIntent` identity.

Behavior:

- future state + exact access -> re-register once,
- future state + no exact access -> keep persisted state for later recovery,
- expired state -> clear and never replay late,
- app startup also performs an idempotent restore attempt as an OEM fallback.

Trigger and settings snapshot live in device-protected storage so recovery does not lose scheduled alert semantics.

Delivery itself is not direct-boot aware: `CallAlarmReceiver`, `IncomingCallService` and `IncomingCallActivity` cannot run before the first unlock, so a call due in that window does not ring and is discarded as expired after unlock (#120).

---

## 14. Android capability policy

### Notifications

Hard requirement. No call pipeline starts successfully without them.

### Full Screen Intent

Recommended but not mandatory. When denied/unavailable, the CallStyle notification remains the fallback path.

### Exact alarms

Required only for exact future scheduling. Immediate calls remain independent.

`CallCapabilityResolver` centralizes checks and Android settings intents. `MainActivity` owns pending user actions and rechecks after settings return.

---

## 15. Foreground service and CallStyle notification

`IncomingCallService` is the single incoming alert owner.

At call start it:

1. creates/ensures the incoming notification channel,
2. loads caller identity,
3. resolves scheduled snapshot or current `AppSettings`,
4. calculates `unansweredTimeoutMs`,
5. marks the incoming call as ringing (`IncomingCallService.isIncomingCallRinging`, read by `IncomingCallActivity`),
6. builds full-screen/Answer/Decline PendingIntents; the two activity intents use `NEW_TASK | CLEAR_TOP | SINGLE_TOP`,
7. starts foreground CallStyle notification,
8. starts ringtone,
9. starts vibration when enabled,
10. starts timeout callback.

Every termination path clears the ringing flag (`finishIncomingCall` and `onDestroy`).

Current constants:

- channel: `incoming_call_channel_v2`,
- notification ID: `1002`.

The v2 notification channel is intentionally high-importance but has channel sound disabled and channel vibration disabled. This prevents Android notification audio from competing with the selected ExitCall ringtone/vibration managed by the service.

---

## 16. Shared incoming-call termination lifecycle

PR #85 unified the incoming termination contract.

`IncomingCallService.finishIncomingCall(reason)` is guarded by `isEnding` and:

1. removes timeout callback,
2. broadcasts app-scoped `ACTION_CALL_FINISHED`,
3. stops ringtone/vibration,
4. removes foreground notification,
5. stops the service.

This path is used for timeout and notification Decline.

### Incoming screen Answer

```text
stop IncomingCallService
-> stop alerting/notification
-> switch Activity state to ACTIVE_CALL
```

### Incoming screen Decline / Android Back

```text
stop IncomingCallService
-> finishAndRemoveTask()
```

The Activity also listens for `ACTION_CALL_FINISHED` and closes (with `finishAndRemoveTask()`) only while still in Incoming state. A late incoming termination signal therefore cannot close an already active call.

### Notification Answer

Answer starts/reuses `IncomingCallActivity` with `EXTRA_START_ACTIVE = true` and `CLEAR_TOP | SINGLE_TOP` semantics. This remains the duplicate-Active-call prevention mechanism.

### Call task and recreation (#116, #117)

- `IncomingCallActivity` has `taskAffinity=""` and `excludeFromRecents="true"`. The full-screen and Answer PendingIntents start it in its own task, never in `MainActivity`'s task, and a second call or notification Answer finds the existing call task through its component.
- Hang Up, Active Back, Incoming Back/Decline and the finish signal call `finishAndRemoveTask()`. Android then shows whatever was in front before the call: the previous app, the launcher or the lock screen.
- Leaving an Active Call by user choice (`onUserLeaveHint`: Home, Recents, opening another app) ends it like Hang Up, because nothing could bring the user back to it.
- The visible screen is saved in `onSaveInstanceState`. On creation `CallSurfacePolicy.decideStart` combines the saved screen, the launch intent and the ringing flag: a saved screen wins over the launch intent; an Incoming screen without a ringing call closes immediately; a restored Active Call restarts its audio router but never stops the service (a newer call may be ringing).
- The Active Call timer is `rememberSaveable`. The selected audio route is not restored after recreation; Android's default communication route applies again.

### Remaining gap

The terminal outcome (Answer, Decline, Timeout) is decided in several places without a per-call identity; the Activity stops the service identically for Answer and Decline. A single idempotent recorder keyed by `callId` is required before any trial consumption (#121).

---

## 17. Active Call lifecycle, controls and audio

After Answer, `IncomingCallActivity` renders `ActiveCallScreen`.

Current behavior:

- timer increments locally once per second,
- caller name/phone and avatar remain visible,
- Hang Up ends the call and removes the call task (Return to Android),
- Android Back does the same, handled explicitly,
- Home, Recents or opening another app also ends the Active Call (no background call to return to),
- incoming service alerting is stopped before Active Call,
- Keypad and More open dismissible local panels,
- Mute is stateful; in the controlled demo it sets player volume to zero without pausing/restarting the track,
- the route panel exposes available Phone/Speaker/Bluetooth routes and reflects the route Android accepted.

`ActiveCallAudioRouter` is shared by production and demo Active Call. It requests communication devices, observes system route changes where supported, handles rejected requests without showing false UI state and restores the previous audio mode/route on cleanup.

The demo creates a controlled `CallConfig`, uses the bundled local narration and starts voice only after Answer. `DemoCallFlow` is separate from the production foreground-service pipeline and must never consume a configurable-call entitlement. PR #98 consolidated Back/Decline/Hang Up/timeout/background cleanup into one idempotent finish path.

PR #97 device evidence:

- handset earpiece output accepted,
- Bluetooth ringtone no longer duplicated through the phone speaker,
- playback Mute/unmute accepted.

#21 was closed on 2026-09-08. Explicit Phone ↔ Speaker ↔ Bluetooth switching, wired-device removal/fallback and full cleanup remain a physical check: TC-050 in `docs/testing/REGRESSION_SUITE.md`.

---

## 18. Incoming Call UI

PR #87 also polished `IncomingCallScreen`:

- removed the prototype oversized avatar from Incoming,
- centered caller name and optional number in the upper portion,
- kept lower space clear for the answer control,
- replaced Unicode handset with a vector call icon,
- retained left Decline / right Answer horizontal drag semantics,
- retained a threshold so partial drags return to center,
- aligned slider/handle colors and rounded geometry with the ExitCall theme.

The `EC` marker remains top-right and unobtrusive.

---

## 19. Theme and system bars

Centralized Material 3 theme direction:

- matte/dark background,
- restrained dark surface hierarchy,
- sage/pastel green primary accent,
- clear red destructive Hang Up treatment,
- light foreground text,
- explicit `EC` call marker.

Call-flow colors alias the main ExitCall palette rather than maintaining a separate blue/black sub-theme.

`IncomingCallActivity` explicitly aligns the Android navigation bar with the dark call UI and disables light navigation-bar icon mode for the call surface where supported.

---

## 20. Manifest / Android components

Current declared permissions include:

- `VIBRATE`
- `SCHEDULE_EXACT_ALARM`
- `RECEIVE_BOOT_COMPLETED`
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MEDIA_PLAYBACK`
- `USE_FULL_SCREEN_INTENT`
- `POST_NOTIFICATIONS`
- `MODIFY_AUDIO_SETTINGS` (Active Call routing)
- `BLUETOOTH` with `maxSdkVersion="30"` (legacy Bluetooth SCO routing)

`IncomingCallService` declares `android:foregroundServiceType="mediaPlayback"`; its Play Console declaration is part of #28.

Runtime components:

- `MainActivity`
- `IncomingCallActivity`
- `IncomingCallService`
- `CallAlarmReceiver`
- `ScheduledCallRecoveryReceiver`

`ScheduledCallRecoveryReceiver` is Direct-Boot-aware.

`MainActivity` and `IncomingCallActivity` are portrait-locked. `IncomingCallActivity` additionally declares `launchMode="singleTop"`, `taskAffinity=""`, `excludeFromRecents="true"`, `showWhenLocked` and `turnScreenOn`.

---

## 21. Reliability invariants

The current architecture should preserve these invariants:

1. Immediate and scheduled calls share one service/activity call engine.
2. Notifications are required; FSI is not.
3. Exact-alarm access is required only for scheduling.
4. One pending scheduled call exists in v1.0.
5. Scheduled state is persisted only after successful alarm registration.
6. Rescheduling replaces the previous alarm and settings snapshot.
7. Cancellation clears OS alarm + all scheduled metadata.
8. Expired schedules never replay late.
9. Caller identity has one current source of truth in `CallConfigStore`.
10. Global ringtone/vibration/ring duration have one source of truth in `AppSettingsStore`.
11. Pending scheduled calls preserve their captured alert-settings snapshot.
12. CallStyle notification channel does not create competing ringtone/vibration alerting.
13. Incoming termination is centralized/idempotent.
14. A late incoming finish event cannot kill an Active Call.
15. UI variants/polish must not fork call business logic.
16. Ending a call never reveals ExitCall Home unless ExitCall was the app in use; no call screen stays in Recents.
17. An Incoming screen is shown only while its call rings, including after Activity recreation.
18. A refused scheduled-call start is reported to the user, never silent, and never replayed late.
19. Release logcat contains no caller name, phone number or schedule time.

---

## 22. Testing state

Physical-device testing remains essential because ExitCall depends on Android/OEM behavior around alarms, notifications, FSI, lock screen, audio routes and system bars.

Current test assets:

- physical regression cases in `docs/testing/REGRESSION_SUITE.md` (TC-001 to TC-064), with executions recorded in #9,
- JVM unit tests, run by CI on every pull request: phone-number handling and ring duration; `CallSurfacePolicyTest` (start/recreation decisions); `ScheduledCallTriggerTest` (consume-once and failure reporting); `LogPolicyTest`; `LoggingSourcePolicyTest` (no direct `android.util.Log`, no caller identity in any log call, no schedule time in release-visible log calls),
- GitHub Actions CI (`.github/workflows/android-ci.yml`): `testDebugUnitTest`, `lintDebug` (0 errors required) and `assembleDebug`, plus the release runtime dependency report,
- three onboarding/tutorial-gate instrumentation tests from PR #98 (they build since PR #115 but are not run in CI, which has no emulator),
- reboot/scheduler physical verification on the primary Motorola hardware,
- PR #97 user acceptance for earpiece demo output, Bluetooth ringtone isolation and playback Mute,
- PR #98 onboarding/demo audit and device checklist.

Targeted physical coverage still needs recorded results for the route matrix (TC-050), portrait (TC-041, #59) and FSI fallback (TC-039, #8). #25 owns broader automated coverage; for v1.0 only the trial/outcome logic tests (#121/#74) are in scope. #26 owns the full OEM matrix (post-v1.0).

---

## 23. Privacy boundaries

Current baseline:

- no backend/cloud account required,
- no `INTERNET` permission and no ExitCall-managed upload path,
- Android may include app-private data in system-managed backup according to device settings and current backup rules,
- no bulk contacts access,
- contact picker reads only the selected phone-data row,
- caller configuration is local,
- caller name, phone number and schedule times are never written to release logcat (#118),
- app settings are local,
- scheduler metadata is local,
- future custom voice/audio under #76 remains local to device,
- no user recording is uploaded externally.

---

## 24. Current technical frontier

The ordered v1.0 plan is maintained in `docs/process/BACKLOG.md` (owner-accepted 2026-11-29). In short:

1. Close out reliability: #99 (open PR #112), #8 and #59 by verification, call-surface hardening #116–#119, decision on #120.
2. Review Google Play policy early (#28): FSI is expected to be revoked for Play installs on Android 14+, the `mediaPlayback` foreground-service type needs a declaration, exact-alarm policy.
3. Refresh dependencies before Billing (#122).
4. Monetization: #121 call-outcome recorder, then #74 trial, #75 Billing, #77 paywall, #113 validation.
5. Release package and Go/No-Go (#78), with closed testing started as soon as a stable AAB with the core call flow exists.

Keep #121 isolated from presentation: one recorder decides the terminal outcome per `callId`, and every surface reports to it. Settings tracker #23 remains an integration map; implementation stays in its owning child issues.

---

## 25. Documentation rule

GitHub Issues define actionable scope/acceptance criteria. Maintained Markdown under `docs/` defines current architecture, decisions and roadmap context. Versioned DOCX files are historical snapshots unless explicitly refreshed.

Material architecture/product changes should update code/issue scope and living documentation in the same workstream.
