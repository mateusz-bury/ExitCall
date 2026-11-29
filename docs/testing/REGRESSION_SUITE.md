# ExitCall physical regression suite

**Status:** maintained test-case definitions  
**Execution record:** issue #9 (one comment per run, template below)  
**Baseline:** `main` at `e723c66` (2026-11-29). Section I describes the behaviour expected after the call-surface hardening tracked in #116–#119.  
**Devices:** primary Motorola (owner); closed-test devices before v1.0 (#78). The full OEM matrix is post-v1.0 (#26).

This file defines the manual physical-device test cases. It replaces the case list that used to live in the body of #9; #9 stays open as the release-quality execution record. Automated JVM unit tests and lint run in CI (`.github/workflows/android-ci.yml`) and do not replace these cases: alarms, notifications, Full Screen Intent, the lock screen, audio routing and OEM power management can only be verified on a device.

Test-case IDs are stable. Cases are never renumbered; new cases get the next free ID and are placed in the section where they belong. A retired case keeps its ID with a note.

## How to run and record

1. Record the build first: commit SHA, branch/PR, build type (debug or release), device model and Android version.
2. Run the cases for the area you changed, plus every P0 case before a release candidate.
3. Post one comment on #9 per run using the template at the end of this file. A case is PASS only if the global rule below holds.
4. Open (or link) a GitHub issue for every FAIL. BLOCKED needs a reason (for example, the device lacks the setting).

Priorities: **P0** blocks a release candidate. **P1** must pass or be explicitly accepted by the owner. **P2** records platform behaviour that informs a decision.

## Global PASS rule

A case passes only when the expected user-visible result occurs **and** nothing leaks:

- no duplicate call Activity, notification or Active Call timer,
- no ringtone or vibration after the call ended,
- no lingering incoming-call notification,
- no stale scheduled-call state on Home,
- no unexpected unlock or navigation change,
- ending a call never reveals ExitCall Home unless ExitCall was the app in use before the call (#116),
- after a call ended, Recents never offers a call screen (#116).

## Useful commands

- Toggle dark mode: `adb shell cmd uimode night yes` and `adb shell cmd uimode night no`.
- Change font size: `adb shell settings put system font_scale 1.15` and back with `1.0`.
- Capture logs: `adb logcat -c` then `adb logcat -v time > exitcall-log.txt` (stop with Ctrl+C).

---

# A. Launch, navigation and Call Setup

## TC-001 — Fresh install opens mandatory onboarding [P0]
**Owning issue:** #29  
**Preconditions:** Fresh install or cleared app data.  
**Steps:** Launch ExitCall and wait for the splash screen to finish.  
**Expected:** No crash. The portrait onboarding Welcome page is shown, not Home. No call starts. Home appears only after the first-run demo completes (TC-046).

## TC-002 — Back from Call Setup without saving [P1]
**Owning issue:** #18, #86  
**Preconditions:** Home displayed.  
**Steps:** Open Set up a call → edit Caller name → Android Back without Save → reopen Set up a call.  
**Expected:** Home returns after Back; the unsaved edit is discarded and the previously saved value is shown.

## TC-003 — Back from Schedule without scheduling [P1]
**Owning issue:** #12, #86  
**Preconditions:** Notifications and exact-alarm access available.  
**Steps:** Open Schedule a call → change date/time → Android Back without scheduling.  
**Expected:** Home returns; no alarm is created; `Next call` is unchanged.

## TC-004 — Save caller configuration [P0]
**Owning issue:** #3, #14, #15  
**Preconditions:** Home displayed.  
**Steps:** Open Set up a call → Caller = `Test Caller` → Phone = `555 010 020` → Save → reopen Set up a call.  
**Expected:** Name and phone are restored exactly. Home shows the caller.

## TC-005 — Call configuration survives process death [P0]
**Owning issue:** #3  
**Preconditions:** TC-004 completed.  
**Steps:** Remove ExitCall from Recents → relaunch → open Set up a call.  
**Expected:** Saved values remain; no field returns to defaults.

## TC-006 — Call configuration survives device reboot [P0]
**Owning issue:** #3  
**Preconditions:** Non-default caller saved.  
**Steps:** Reboot → unlock → launch ExitCall → open Set up a call.  
**Expected:** Values match the pre-reboot values.

## TC-007 — Saved caller identity on Incoming and Active Call [P0]
**Owning issue:** #6, #87  
**Preconditions:** Caller = `Test Caller`, number = `555 010 020`; notifications allowed.  
**Steps:** Lock the phone, trigger a call (schedule 1 minute ahead) so the full-screen Incoming screen appears → inspect → Answer → inspect Active Call.  
**Expected:** Incoming shows `Test Caller` and `555 010 020` (no avatar on Incoming since PR #87). Active Call shows `Test Caller`, `Mobile  555 010 020` and the avatar initial `T`. No stale or default caller appears.

## TC-008 — Empty phone number is not rendered [P1]
**Owning issue:** #15  
**Preconditions:** Caller saved with a blank phone number.  
**Steps:** Trigger a call → inspect Incoming → Answer → inspect Active Call.  
**Expected:** Caller name visible; no blank or stale phone row on either screen.

---

# B. Immediate call delivery and lifecycle

## TC-009 — Immediate call while ExitCall is in the foreground [P0]
**Owning issue:** #5, #7  
**Preconditions:** Home visible, phone unlocked; notifications allowed.  
**Steps:** Tap `Start call` once and observe.  
**Expected:** Exactly one incoming call: ringtone, vibration if enabled and one CallStyle notification with Answer/Decline. While the phone is unlocked and in use, Android normally presents the call as a heads-up notification instead of the full-screen screen; the full-screen Incoming screen appears when the screen is off or locked. Record which presentation appeared.

## TC-010 — Immediate call stays stable when ExitCall is backgrounded [P1]
**Owning issue:** #5  
**Steps:** Start call → immediately press Home and use another app.  
**Expected:** The call is delivered once and alerts once; no crash, silent delivery or duplicate.

## TC-011 — Incoming call over the lock screen [P0]
**Owning issue:** #7  
**Preconditions:** Full Screen Intent allowed (Settings → Full-screen calls shows Enabled).  
**Steps:** Schedule a call 1 minute ahead → lock the phone → wait.  
**Expected:** Screen wakes; Incoming appears above the lock screen without unlocking the device; ringtone and vibration run.

## TC-012 — Decline with the slider [P0]
**Owning issue:** #17, #85  
**Preconditions:** Full-screen Incoming visible.  
**Steps:** Drag the slider left past the threshold → release → observe for 5 seconds.  
**Expected:** Incoming closes; ringtone/vibration stop; notification removed; Active Call does not open.

## TC-013 — Answer with the slider [P0]
**Owning issue:** #1, #17  
**Preconditions:** Full-screen Incoming visible.  
**Steps:** Drag the slider right past the threshold → release.  
**Expected:** Alerting stops; notification removed; exactly one Active Call; timer increments once per second.

## TC-014 — Slider below threshold performs no action [P1]
**Owning issue:** #17  
**Steps:** Partial drag toward Answer, release; partial drag toward Decline, release.  
**Expected:** Slider returns to centre; Incoming and alerting continue; neither action fires.

## TC-015 — Notification Answer produces one Active Call [P0]
**Owning issue:** #55  
**Preconditions:** Incoming call ringing; notification visible.  
**Steps:** Tap `Answer` in the notification → inspect Active Call and Recents.  
**Expected:** Alerting stops; exactly one Active Call exists.

## TC-016 — Notification Decline cleans up [P0]
**Owning issue:** #85  
**Steps:** Tap `Decline` in the notification → inspect notification shade, sound and vibration.  
**Expected:** Alerting stops; notification disappears; any Incoming screen closes; Active Call does not open.

## TC-017 — Unanswered timeout follows the configured ring duration [P0]
**Owning issue:** #51, #58  
**Preconditions:** Settings → Ring duration set to a known value (for example 10 s).  
**Steps:** Start a call → do nothing → measure until it stops → inspect.  
**Expected:** After approximately the configured duration the call stops: Incoming closes, ringtone/vibration stop, notification removed, Active Call never opens. Missed-call behaviour is covered by TC-048/TC-049.

## TC-018 — Active Call timer and Hang Up [P0]
**Owning issue:** #2  
**Preconditions:** Active Call open.  
**Steps:** Observe the timer for at least 5 s → Hang Up → inspect Recents.  
**Expected:** Timer increments once per second; the call closes; no notification, ringtone or vibration remains; the call cannot be resumed from Recents. Where the user lands is covered by TC-052 to TC-056.

## TC-019 — EC marker on call surfaces [P1]
**Owning issue:** #54  
**Steps:** Verify `EC` on Incoming → Answer → verify `EC` on Active Call.  
**Expected:** Marker visible top-right on both surfaces, unobtrusive, no overlap.

## TC-020 — Vibrate OFF is respected [P0]
**Owning issue:** #19, #58  
**Preconditions:** Settings → Vibrate OFF.  
**Steps:** Start a call → observe haptics → Decline.  
**Expected:** Ringtone plays; the ExitCall vibration pattern does not.

## TC-021 — Default ringtone path works [P1]
**Owning issue:** #13  
**Preconditions:** Settings use the system default ringtone; ring volume audible.  
**Steps:** Start a call → listen → Decline.  
**Expected:** The system ringtone plays and loops and stops on Decline.

---

# C. Scheduler and scheduled state

## TC-022 — Schedule screen initializes with a future time [P1]
**Owning issue:** #4, #12  
**Preconditions:** No scheduled call.  
**Steps:** Open Schedule a call → inspect the initial date/time.  
**Expected:** About 5 minutes in the future, 24-hour format.

## TC-023 — Date and time picker selection [P1]
**Owning issue:** #4  
**Steps:** Select a future date → confirm → select a future time → confirm.  
**Expected:** Displayed date/time exactly match the selection; changing one does not corrupt the other.

## TC-024 — Past schedule is rejected [P0]
**Owning issue:** #4  
**Steps:** Select a past date/time → tap schedule.  
**Expected:** No alarm; Schedule stays open with `Choose a date and time in the future.`

## TC-025 — Schedule a future call and show it on Home [P0]
**Owning issue:** #4, #30  
**Steps:** Pick a time at least 2 minutes ahead → schedule → inspect Home.  
**Expected:** Home returns; `Next call` shows the selected date/time.

## TC-026 — Scheduled state survives process death [P0]
**Owning issue:** #10  
**Steps:** With a future call scheduled, remove ExitCall from Recents → relaunch before the trigger.  
**Expected:** Same `Next call`; the call still fires once at the selected time.

## TC-027 — Rescheduling replaces the pending call [P0]
**Owning issue:** #12  
**Steps:** Schedule A → edit to B → verify Home shows B → wait through A and B.  
**Expected:** Nothing at A; exactly one call at B.

## TC-028 — Scheduled trigger with ExitCall in the foreground [P0]
**Owning issue:** #5  
**Steps:** Keep ExitCall Home visible until the trigger.  
**Expected:** One incoming call at the selected time; afterwards the schedule is no longer pending.

## TC-029 — Scheduled trigger with ExitCall in the background [P0]
**Owning issue:** #5  
**Steps:** Press Home, use another app, wait for the trigger.  
**Expected:** One delivery without opening ExitCall; normal cleanup.

## TC-030 — Scheduled trigger with the screen locked [P0]
**Owning issue:** #7, #44  
**Steps:** Lock the phone before the trigger → wait.  
**Expected:** Device wakes; Incoming appears above the lock screen at the selected time.

## TC-031 — Scheduled state clears after the trigger [P0]
**Owning issue:** #12  
**Steps:** Let a scheduled call fire → Answer or Decline → open Home.  
**Expected:** `Next call` = `Not scheduled`.

## TC-063 — Scheduled call keeps its settings snapshot [P1]
**Owning issue:** #58, #53  
**Steps:**
1. Settings: ring duration 10 s, vibrate ON, missed-call notification ON.
2. Schedule a call 3 minutes ahead.
3. Change Settings to ring duration 5 s, vibrate OFF, missed-call notification OFF.
4. Let the scheduled call time out.
5. Edit the schedule after changing settings once more, then let it time out again.

**Expected:** Step 4 rings about 10 s with vibration and posts the missed-call notification (snapshot A). Step 5 uses the settings current at the time of editing (snapshot B). Caller identity is always the current Call Setup value.

---

# D. Reboot and alarm recovery

## TC-032 — Future scheduled call survives reboot [P0]
**Owning issue:** #10  
**Steps:** Schedule at least 5 minutes ahead → reboot → unlock normally before the trigger → do not reschedule → wait.  
**Expected:** Exactly one call at the original time.

## TC-033 — Expired persisted call is not replayed after reboot [P0]
**Owning issue:** #10  
**Steps:** Schedule a call → keep the phone off/rebooting until the trigger passed → boot and unlock → observe for 1 minute → open Home.  
**Expected:** No late call; Home = `Not scheduled`.

## TC-034 — Re-granting exact-alarm access restores one future call [P1]
**Owning issue:** #10  
**Steps:** With a future schedule, revoke exact-alarm access → re-grant before the trigger → do not reschedule → wait.  
**Expected:** Exactly one call fires.

---

# E. Capability and permission handling

## TC-035 — Notifications denied blocks the immediate call [P0]
**Owning issue:** #8  
**Preconditions:** ExitCall notifications disabled.  
**Steps:** Tap Start call → dismiss the capability dialog with `Not now`.  
**Expected:** Dialog shown; no call, ringtone, vibration or service.

## TC-036 — Granting notifications resumes the pending immediate call [P1]
**Owning issue:** #8  
**Steps:** Notifications not granted → Start call → grant through the presented flow → return.  
**Expected:** Exactly one call starts without another tap.

## TC-037 — Exact alarm denied blocks scheduling [P0]
**Owning issue:** #8  
**Steps:** Exact alarms unavailable → tap Schedule a call → dismiss.  
**Expected:** Dialog shown; no alarm; Home unchanged.

## TC-038 — Granting exact alarms resumes the schedule flow [P1]
**Owning issue:** #8  
**Steps:** Tap Schedule a call → open settings → grant → return.  
**Expected:** The Schedule screen opens once without a second tap.

## TC-039 — Full Screen Intent unavailable uses the CallStyle fallback [P0]
**Owning issue:** #8, #28  
**Preconditions:** Notifications enabled; Full Screen Intent disabled for ExitCall (Settings → Apps → Special app access → Full screen intents). This is the expected state for Play installs on Android 14+.  
**Steps:**
1. Start an immediate call.
2. Use notification `Answer` and verify exactly one Active Call.
3. Repeat and use notification `Decline`.
4. Repeat with a scheduled call while the phone is locked.

**Expected:** Missing FSI never blocks a call. A high-priority CallStyle notification with working Answer/Decline appears; both actions converge on the single call lifecycle; nothing lingers.

---

# F. Regression guards and system behaviour

## TC-040 — No duplicate Active Call when the screen and the notification coexist [P0]
**Owning issue:** #55  
**Steps:** With Incoming showing and the notification visible, answer on one surface and immediately use the other.  
**Expected:** Only one transition to Active Call; one timer.

## TC-041 — Portrait orientation is enforced [P1]
**Owning issue:** #59  
**Preconditions:** System auto-rotate ON.  
**Steps:** Rotate on Home, Set up a call, Schedule, Settings, onboarding/demo Incoming and demo Active Call, production Incoming and Active Call.  
**Expected:** Everything stays portrait; no recreation, duplicate UI or state loss. Recording a PASS with device and Android version closes #59.

## TC-042 — Cleanup after every termination path [P0]
**Owning issue:** #85, #116  
**Steps:** Run independent calls ended by: slider Decline; Incoming Android Back; notification Decline; Answer → Hang Up; Answer → Android Back; unanswered timeout. After each, wait 5 s and inspect the shade, sound, vibration and Recents, then start the next call.  
**Expected:** Every path is clean and the next call starts normally.

## TC-043 — Repeated calls remain stable [P1]
**Owning issue:** #5  
**Steps:** Immediate → Decline; immediate → Answer/Hang Up; scheduled → timeout; immediate again.  
**Expected:** Four independent lifecycles without crash, duplicate or stale state.

---

# G. Onboarding and demo

## TC-044 — First-run onboarding requires notifications [P0]
**Owning issue:** #29, #8  
**Preconditions:** Fresh install; deny notifications when asked.  
**Steps:** Advance to the capability page → try to continue → grant notifications → continue to `Start demo call`, leaving Full Screen Intent and exact alarms off.  
**Expected:** Continue is blocked while notifications are off and works once they are granted; FSI and exact alarms never block onboarding.

## TC-045 — Demo exits that must not complete onboarding [P0]
**Owning issue:** #29  
**Steps:** Start the demo and end it, in separate attempts, with: slider Decline; Android Back; unanswered timeout; Home during Incoming; locking the phone during the one-second voice delay; Home during the voice.  
**Expected:** Onboarding stays incomplete; no ringtone or voice continues or starts later; returning does not restart audio automatically.

## TC-046 — Demo Answer → Hang Up completes onboarding [P0]
**Owning issue:** #29, #110  
**Steps:** Start the demo → Answer → hear the voice on the earpiece → Hang Up → relaunch ExitCall.  
**Expected:** Home opens and onboarding is not shown again; Caller shows `ExitCall` (legacy names are reset); the demo did not change the schedule or Settings.

## TC-047 — Settings tutorial replay ends without a call [P1]
**Owning issue:** #29  
**Preconditions:** Custom caller, custom settings and a future schedule saved.  
**Steps:** Settings → View tutorial again → go through all pages → Finish → restart ExitCall.  
**Expected:** Returns to Settings without any Incoming/Active call; caller, settings and schedule are unchanged before and after restart.

---

# H. Settings, missed call and audio

## TC-048 — Missed-call notification after an unanswered timeout [P1]
**Owning issue:** #53  
**Preconditions:** Settings → Missed call notification ON.  
**Steps:** Start a call and let it time out.  
**Expected:** One regular notification `Missed call from <caller>` with the system notification sound (not the ringtone); tapping it opens ExitCall.

## TC-049 — No missed-call notification after Answer, Decline or with the toggle OFF [P1]
**Owning issue:** #53  
**Steps:** Answer one call, Decline one call, then turn the toggle OFF and let one call time out.  
**Expected:** No missed-call notification in any of the three cases.

## TC-050 — Active Call audio route switching and cleanup [P1]
**Owning issue:** #20, #21 (both closed; this case carries the remaining physical matrix)  
**Steps:** In the demo Active Call (it has audible voice): Phone → Speaker → Phone; with a Bluetooth headset: Phone/Speaker ↔ Bluetooth; disconnect the active Bluetooth device; Hang Up; start the next demo or call.  
**Expected:** The selected route follows what Android accepted and is audible on that device; no simultaneous phone-speaker playback with Bluetooth; disconnect falls back cleanly; Hang Up restores the previous audio mode and route.

## TC-051 — Settings information and open-source notices [P2]
**Owning issue:** #101, #103  
**Steps:** Settings → Privacy, safe use & support → scroll → open the developer profile link → Back; Settings → Open-source licenses → open the Apache 2.0 link → Back.  
**Expected:** Screens are readable, links open (or show the fallback text), Back returns to Settings.

---

# I. Call-surface lifecycle and privacy

These cases verify #116–#120. On `main` at `e723c66` the cases for #116 and #117 reproduce the defects ("Before the fix"); with the fix from PR #123 they must pass.

## TC-052 — Lock-screen call returns to the previously used app [P0]
**Owning issue:** #116  
**Preconditions:** Full Screen Intent allowed. ExitCall Home opened recently, so its task exists in the background.  
**Steps:**
1. Open ExitCall Home, schedule a call 2 minutes ahead.
2. Press Home, open Chrome (any other app), then lock the phone.
3. When the call appears full-screen over the lock screen, Answer with the slider, wait 5 s, Hang Up.
4. Unlock the phone.

**Expected:** After Hang Up the lock screen is shown. After unlock, Chrome is shown. ExitCall Home never appears.  
**Before the fix:** ExitCall Home appears after unlock (the call surface joined ExitCall's main task).

## TC-053 — Notification Answer with Full Screen Intent revoked returns to the previous app [P0]
**Owning issue:** #116, #8  
**Preconditions:** Full Screen Intent disabled for ExitCall. ExitCall Home opened recently.  
**Steps:**
1. Open ExitCall Home, schedule a call 2 minutes ahead, press Home and open Chrome. Keep the phone unlocked.
2. When the heads-up call notification appears, tap `Answer`.
3. Wait 5 s on Active Call, then Hang Up.

**Expected:** Exactly one Active Call. After Hang Up, Chrome is shown, not ExitCall Home.  
**Before the fix:** ExitCall Home is shown after Hang Up.

## TC-054 — Back ends the call and returns to the previous app [P0]
**Owning issue:** #116, #18  
**Steps:**
1. Repeat TC-053 up to Active Call, then press Android Back instead of Hang Up.
2. Repeat TC-052 up to the full-screen Incoming screen, then press Android Back (Incoming Back = Decline).

**Expected:** (1) The call ends (audio mode restored) and Chrome is shown. (2) The call is declined, alerting stops, and the lock screen is shown; after unlock Chrome is shown. ExitCall Home never appears.

## TC-055 — Recents never retains a call screen [P0]
**Owning issue:** #116  
**Steps:** After each of TC-052, TC-053 and TC-054, open Recents. Also open Recents while a call is ringing full-screen, then switch to another app and open Recents again.  
**Expected:** After a call ended, Recents shows no ExitCall call screen; if ExitCall appears, it shows and opens Home. While ringing, Android may show the ringing call as the current task; once another app is opened it disappears from Recents. Nothing in Recents relaunches an Incoming or Active screen without a real call.  
**Before the fix:** The call screen stays in Recents and can relaunch a stale Incoming or Active screen.

## TC-056 — Ending a call when ExitCall itself or the launcher was in use [P1]
**Owning issue:** #116  
**Steps:**
1. On ExitCall Home tap Start call → Answer from the notification → Hang Up.
2. Schedule a call 2 minutes ahead, press Home and stay on the launcher home screen until the call arrives → Answer from the notification → Hang Up.

**Expected:** (1) ExitCall Home is shown again, because it was the app in use. (2) The launcher is shown.

## TC-057 — Dark-mode toggle during Incoming [P1]
**Owning issue:** #117  
**Preconditions:** USB debugging; full-screen Incoming visible (lock the phone before the call).  
**Steps:** Run `adb shell cmd uimode night yes` while ringing; then Answer. Repeat with a new call and Decline; repeat with a new call and let it time out. Restore with `night no`.  
**Expected:** Incoming stays visible and ringing after the toggle; Answer, Decline and timeout each still end the call exactly once and clean up; no second Incoming screen.  
**Before the fix:** Mostly passes; the timeout variant can leave an Incoming screen without ringing if the finish signal races the recreation.

## TC-058 — Dark-mode toggle during Active Call [P1]
**Owning issue:** #117  
**Steps:** Answer a call with the slider → wait until the timer shows at least 00:10 → run `adb shell cmd uimode night yes` → observe → Hang Up. Repeat with `adb shell settings put system font_scale 1.15`. Restore both.  
**Expected:** Active Call stays visible and the timer continues from its value (no reset to 00:00); Hang Up works.  
**Before the fix:** The Incoming screen reappears without ringing, service or timeout.

## TC-059 — "Don't keep activities" during Incoming and Active Call [P1]
**Owning issue:** #117  
**Preconditions:** Developer options → Don't keep activities ON (turn it OFF afterwards).  
**Steps:**
1. Full-screen Incoming ringing → press Home → tap notification `Answer` → Hang Up.
2. Full-screen Incoming ringing → press Home → let the call time out → open ExitCall from the launcher and open Recents.
3. Answer a full-screen call with the slider → press the power button (screen off) → wait 5 s → turn the screen on.

**Expected:** (1) Exactly one Active Call. (2) ExitCall opens Home; no Incoming screen anywhere. (3) Active Call is shown with the timer continuing, never an Incoming screen.  
**Before the fix:** Step 3 shows a stale Incoming screen.

## TC-060 — Release-build logcat contains no caller data [P0]
**Owning issue:** #118  
**Preconditions:** A **release** build installed (signed with your key). Caller = `ZZTestCaller`, phone = `555 010 020`.  
**Steps:**
1. `adb logcat -c`, then start capturing with `adb logcat -v time > exitcall-release.txt`.
2. Schedule a call 1 minute ahead; let it ring; Answer; Hang Up. Start an immediate call and Decline it. Start one more and let it time out.
3. Stop the capture. Search it: `findstr /i /c:"ZZTestCaller" /c:"555010020" /c:"555 010 020" exitcall-release.txt` (Windows) or `grep -iE "ZZTestCaller|555010020|555 010 020" exitcall-release.txt`. Also search for debug lines from ExitCall tags: `findstr /c:"D/ExitCall" /c:"I/ExitCall" exitcall-release.txt`.

**Expected:** No line contains the caller name or number, and no `D/ExitCall*` or `I/ExitCall*` lines exist. Only warnings/errors may appear, and they contain no user data. If a match comes from a system component rather than an ExitCall tag, record the line in #118.

## TC-061 — Scheduled delivery after the receiver hardening [P0]
**Owning issue:** #119  
**Steps:**
1. Schedule a call 2 minutes ahead, lock the phone, wait. Repeat with ExitCall in the background and the phone unlocked.
2. Optional forced failure (only possible if the device lets ADB change component state; Android Studio "Run" builds are test-only and usually allow it): `adb shell pm disable com.mateuszbury.exitcall/.IncomingCallService`, schedule a call 2 minutes ahead, wait; then `adb shell pm enable com.mateuszbury.exitcall/.IncomingCallService` and start an immediate call. If ADB reports `Shell cannot change component state`, mark step 2 BLOCKED.

**Expected:** (1) The call is delivered normally, and no failure notification appears. (2) Nothing rings, no crash dialog appears, a non-ringing `Scheduled ExitCall couldn't start` notification is shown and opens ExitCall, Home shows `Not scheduled`, and after re-enabling an immediate call works.

## TC-062 — Scheduled time passes before the first unlock after a reboot [P2]
**Owning issue:** #120  
**Steps:** Schedule a call 5 minutes ahead → reboot → do **not** unlock → wait until 2 minutes after the scheduled time → observe → unlock → open ExitCall.  
**Expected (current design, record what you observe):** Nothing rings before unlock; no crash dialog after unlock; Home shows `Not scheduled`; no late call. Record the result in #120 to inform the decision there.

## TC-064 — Leaving an Active Call ends it [P1]
**Owning issue:** #116 (product rule to confirm)  
**Steps:**
1. Answer a call, wait 5 s on Active Call, press Home. Open Recents, then open ExitCall from the launcher.
2. Repeat, but leave with the Recents gesture/button instead of Home.
3. Repeat, but open another app by tapping one of its notifications in the shade.
4. Control: during an Active Call, pull down the notification shade and close it again; then press the power button, wait 5 s and turn the screen on.

**Expected:** (1–3) The Active Call ends immediately: no call screen in Recents, ExitCall opens Home, no ExitCall sound remains, and media in other apps plays normally afterwards. (4) The Active Call continues and the timer keeps counting.  
If you prefer an Active Call to keep running in the background instead, say so in PR #123: the rule is one separate commit.

---

# Release gate

A v1.0 release candidate is accepted only when:

- [ ] All P0 cases are executed on the release candidate build.
- [ ] All P0 cases PASS, except explicitly BLOCKED cases with a recorded owner decision.
- [ ] No open Critical/High defect affects the call lifecycle, scheduler, persistence, lock screen, privacy or billing.
- [ ] TC-039 passes (FSI revoked is the expected state for Play installs on Android 14+).
- [ ] TC-060 passes on a release build.
- [ ] Device, Android version and build SHA are recorded in #9.
- [ ] Every FAIL has a linked GitHub issue.
- [ ] The suite was re-run after fixes touching the scheduler, persistence, `IncomingCallService`, `IncomingCallActivity` or capability handling.
- [ ] The monetization suite in #113 (v1.0 core subset) passes.

Suggested order for a full pass: A → B → C → D → E → F → G → H → I.

# Execution record template (comment on #9)

```markdown
## Regression run YYYY-MM-DD — <PASS / FAIL / PARTIAL>

- Build / commit SHA:
- Branch / PR:
- Build type: debug / release
- Device / Android version:
- Tester:
- Scope: full / targeted (list areas)

| TC | Result | Notes / bug |
| --- | --- | --- |
| TC-001 | PASS | |
```

# Change log

- 2026-11-29: Added TC-064 (leaving an Active Call ends it) for PR #123; section I now refers to PR #123.
- 2026-11-29: Migrated from the body of #9 into the repository (#114). Refreshed TC-001 (fresh install opens onboarding), TC-007 (no avatar on Incoming since PR #87), TC-009 (heads-up presentation while unlocked), TC-018 and TC-042 (Back paths, landing place), TC-039 (FSI fallback wording from the #9 comment of 2026-09-03). Added TC-044 to TC-063: onboarding/demo (#29), missed call (#53), the remaining #21 route matrix, Settings information screens, call-surface lifecycle and privacy (#116–#120) and the scheduled settings snapshot.
