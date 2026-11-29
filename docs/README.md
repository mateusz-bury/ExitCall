# ExitCall documentation

This directory contains the maintained project documentation for ExitCall.

## Current technical baseline

As of 2026-11-29, P2 product-quality work is active and the v1.0 scope is the owner-accepted plan in [`process/BACKLOG.md`](process/BACKLOG.md). Onboarding/demo, the production Home dashboard, the Settings information surfaces and the missed-call notification are merged.

The merged baseline includes:

- production Android identity `com.mateuszbury.exitcall`,
- one shared immediate/scheduled call pipeline,
- scheduler persistence, edit/reschedule/cancel and physically verified reboot recovery,
- Notifications-required capability policy with optional FSI and CallStyle fallback,
- exact-alarm gating only for precise scheduled calls,
- privacy-friendly system contact selection and shared phone-number handling,
- global `AppSettings` for ringtone, vibration, configurable 5–60 s ring duration and the missed-call toggle,
- scheduled snapshots of alert settings,
- unified incoming-call termination behavior,
- polished Incoming/Active call presentation,
- functional Active Call keypad, Mute, More and real Phone/Speaker/Bluetooth routing,
- mandatory first-run onboarding and one controlled ExitCall demo,
- guided demo audio on the communication route, with handset output, Bluetooth ringtone isolation and Mute accepted on the primary device,
- Settings tutorial replay that finishes without launching another demo,
- a production Home dashboard driven by existing call/configuration/readiness state,
- in-app privacy, safe-use, support, About and open-source notices,
- an optional missed-call notification after an unanswered timeout (PR #108),
- a reset of legacy caller data after the first-run demo (PR #111),
- GitHub Actions CI for unit tests, lint and the debug build (PR #115).

The immediate work frontier is the reliability close-out (#99 in open PR #112, call-surface hardening #116–#119, #8/#59 verification), then the Play policy review (#28), the dependency refresh (#122) and the monetization chain #121 → #74 → #75 → #77 → #113. Custom audio (#76) is post-v1.0.

The Markdown files below are maintained living documentation. Versioned DOCX specifications are historical snapshots.

## Architecture and decisions

- [`architecture/TECHNICAL_DOCUMENTATION.md`](architecture/TECHNICAL_DOCUMENTATION.md) - living component architecture, state ownership, scheduler/capability/call/demo lifecycles and technical boundaries
- [`architecture/DECISIONS.md`](architecture/DECISIONS.md) - maintained product and technical decisions, including capabilities, audio routing, onboarding, monetization and release boundaries
- [`architecture/SCHEDULER_LIFECYCLE.md`](architecture/SCHEDULER_LIFECYCLE.md) - exact scheduling, edit/reschedule/cancel, settings snapshots, Direct Boot recovery and scheduler invariants

## Testing

- [`testing/REGRESSION_SUITE.md`](testing/REGRESSION_SUITE.md) - maintained physical-device test cases with stable IDs; executions are recorded in issue #9
- CI: [`../.github/workflows/android-ci.yml`](../.github/workflows/android-ci.yml) - unit tests, Android lint and the debug build on every pull request

## Audits

- [`audits/CODE_AUDIT_2026-11-29.md`](audits/CODE_AUDIT_2026-11-29.md) - `DECISIONS.md` rule-by-rule code evidence and verdicts, findings A–G (#116–#122)
- [`ONBOARDING_DEMO_AUDIT_2026-09-07.md`](ONBOARDING_DEMO_AUDIT_2026-09-07.md) - requirement-to-code audit and physical verification checklist for #29 / PR #98

## Process

- [`process/BACKLOG.md`](process/BACKLOG.md) - roadmap, owner-accepted v1.0 scope and Play constraints, completed work and later workstreams
- [`process/PROJECT_WORKFLOW.md`](process/PROJECT_WORKFLOW.md) - GitHub Project workflow, status conventions and contribution model
- [`process/RELEASE_CHECKLIST.md`](process/RELEASE_CHECKLIST.md) - release checks: CI, regression, dependency notices, privacy accuracy, Play Console declarations and Go/No-Go

## Specifications

Historical specification snapshots:

- `specifications/ExitCall_MVP_Specification_v1.1_opt.docx`
- `specifications/ExitCall_MVP_Specification_v1.2_opt.docx`
- `specifications/ExitCall_MVP_Specification_v1.3_opt.docx`

## Source-of-truth order

1. GitHub Issues for actionable scope, execution records and acceptance criteria.
2. Maintained Markdown under `docs/` for current architecture, decisions and roadmap context.
3. Versioned DOCX files for historical specification snapshots.

When implementation or product decisions change materially, update the relevant issue and maintained Markdown in the same workstream.
