# ExitCall

ExitCall is a native Android safety app that provides a user-configured incoming-call experience to help someone leave an awkward or uncomfortable situation naturally.

## Current v1.0 state

The core Android call pipeline works on physical hardware. P2 product-quality work is active; onboarding, the production Home dashboard, the Settings information surfaces and the missed-call notification are merged. The owner-accepted v1.0 scope is maintained in [`docs/process/BACKLOG.md`](docs/process/BACKLOG.md).

Current merged baseline includes:

- immediate and exact scheduled calls through one shared foreground-service / Activity pipeline,
- one persisted pending schedule with edit, reschedule, cancel and reboot recovery,
- Notifications as a hard delivery requirement,
- Full Screen Intent where Android permits it, with high-priority CallStyle notification fallback,
- exact-alarm access required only for precise future scheduling,
- unified Answer / Decline / Android-Back / timeout cleanup,
- privacy-friendly Android single-phone contact selection and shared phone-number validation,
- production Settings for ringtone, vibration and 5–60 s ring duration,
- polished Incoming and Active call surfaces with the persistent `EC` safety marker,
- functional Active Call keypad, Mute, route picker and More panel,
- real Phone / Speaker / Bluetooth audio routing with route-state synchronization and cleanup,
- mandatory first-run onboarding and a controlled ExitCall demo with guided local audio,
- Settings tutorial replay that finishes without launching another demo,
- a production Home dashboard with next-call, caller, sound and real readiness state,
- in-app privacy, safe-use, support, About and open-source notices,
- an optional missed-call notification after an unanswered timeout.

Most recent merged work:

- PR #106: Settings privacy/safe-use/support/About and open-source notices,
- PR #108: configurable missed-call notification (#53),
- PR #111: reset of a legacy caller after the first-run demo (#110).

Current focus (full order in [`docs/process/BACKLOG.md`](docs/process/BACKLOG.md)):

1. reliability close-out: battery guidance (#99, open PR #112), call-surface hardening from the 2026-11-29 audit (#116–#119), capability and portrait verification (#8, #59),
2. Google Play policy review before Billing (#28) and a dependency refresh (#122),
3. monetization: call-outcome recorder (#121), trial (#74), Billing (#75), paywall (#77), validation (#113),
4. release package and Go/No-Go (#78), with closed testing started once a stable core build exists.

Custom call audio (#76) is post-v1.0.

## Stack

- Kotlin
- Jetpack Compose / Material 3
- Android AlarmManager
- BroadcastReceiver
- Foreground Service
- NotificationCompat CallStyle / Full Screen Intent
- SharedPreferences + Device Protected Storage
- GitHub Actions CI: unit tests, Android lint and a debug build on every pull request

## Repository layout

- `app/` - Android application source
- `.github/workflows/` - CI (unit tests, lint, debug build)
- `docs/architecture/` - maintained architecture and product/technical decisions
- `docs/process/` - backlog, v1.0 scope, project workflow and release checklist
- `docs/testing/` - physical regression suite (executions are recorded in issue #9)
- `docs/audits/` - dated code and documentation audits
- `docs/specifications/` - historical versioned specification snapshots

## Documentation

See [`docs/README.md`](docs/README.md) for the documentation index.

GitHub Issues are the source of truth for actionable work. The maintained roadmap is in [`docs/process/BACKLOG.md`](docs/process/BACKLOG.md).
