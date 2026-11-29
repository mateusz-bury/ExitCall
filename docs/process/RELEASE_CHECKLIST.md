# ExitCall release checklist

Use this checklist for every release candidate and after any production dependency, permission or data-flow change. The v1.0 scope and order live in [`BACKLOG.md`](BACKLOG.md); the final gate is #78.

## Build and CI

- [ ] CI (`.github/workflows/android-ci.yml`) is green on the release commit: unit tests, lint with 0 errors, debug build.
- [ ] The release AAB is built from that commit with the production signing key, and `versionCode`/`versionName` are bumped.
- [ ] The release AAB installs from a Play testing track and starts normally (onboarding on a fresh install).

## Regression

- [ ] Every P0 case in [`docs/testing/REGRESSION_SUITE.md`](../testing/REGRESSION_SUITE.md) passes on the release candidate, recorded in #9 with device, Android version and build SHA.
- [ ] TC-039 passes: with Full Screen Intent revoked (the expected Play state on Android 14+), calls arrive through the CallStyle notification and Answer/Decline work.
- [ ] TC-060 passes: release logcat contains no caller name, phone number or schedule details, and no ExitCall debug/info lines.
- [ ] The v1.0 core subset of #113 (trial, paywall, Billing, restore) passes.

## Open-source notices

- [ ] Take the release runtime dependency report from CI (job log or the `release-runtime-dependencies` artifact), or run `./gradlew :app:dependencies --configuration releaseRuntimeClasspath`.
- [ ] Compare the **resolved** versions with `app/build.gradle.kts` and `gradle/libs.versions.toml`; declared versions are only floors (#122).
- [ ] Update the in-app Open-source licenses inventory, versions, copyright notices and license destinations.
- [ ] Exclude test, debug and build-only tooling unless its license explicitly requires distribution in the app.
- [ ] Verify Settings → Open-source licenses is readable and Back returns to Settings.
- [ ] Verify the complete Apache 2.0 license link and its visible fallback address.

## Privacy, safe use and support

- [ ] Compare the in-app privacy summary with `AndroidManifest.xml`, backup rules and current local persistence.
- [ ] Confirm every described Android capability matches current runtime behavior.
- [ ] Verify the safe-use text still states that ExitCall is not an emergency service.
- [ ] Verify the support destination and visible fallback destination.
- [ ] Verify About displays the production app name, author and current version.

## Google Play Console

- [ ] **Closed testing:** a personal developer account created after 2023-11-13 needs a closed test with at least 12 testers opted in for at least 14 consecutive days before applying for production; review usually takes up to 7 days ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/14151465)). Start the closed test as soon as a stable AAB with the core call flow exists (after #74) and keep it running while Billing (#75/#77) is finished.
- [ ] **Full Screen Intent declaration:** complete the `USE_FULL_SCREEN_INTENT` declaration. For apps targeting Android 14+, only calling and alarm apps keep the permission by default; Play revokes it at install for other apps, and users can re-grant it in Special app access ([AOSP FSI limits](https://source.android.com/docs/core/permissions/fsi-limits), [Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821)). ExitCall must degrade to the CallStyle notification (TC-039).
- [ ] **Foreground-service type declaration:** declare `mediaPlayback` for `IncomingCallService` in App content with a description, the user impact if interrupted and a video showing how the user triggers the feature ([Play Console Help](https://support.google.com/googleplay/android-developer/answer/13392821)). #28 confirms the type first: Play describes `mediaPlayback` as user-initiated playback.
- [ ] **Exact alarms:** confirm the current Play policy for `SCHEDULE_EXACT_ALARM` and the user-facing justification (#28).
- [ ] **Data safety, privacy policy URL, content rating, target audience, store listing and assets** are complete and match the app (#78).
- [ ] **Billing:** the Premium in-app product is active with the planned price and Play regional pricing; license testers are configured (#75, #113).

## Go/No-Go

- [ ] No open Critical/High defect affects the call lifecycle, scheduler, persistence, lock screen, privacy or billing.
- [ ] The Go/No-Go decision is recorded in #78 before the production rollout.
