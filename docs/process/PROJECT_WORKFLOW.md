# ExitCall Project Workflow

This file defines the intended GitHub Project setup and daily operating rules.

## Status columns

Use these columns in the main board:

1. **Backlog** — known work that is not selected for immediate execution.
2. **Ready** — the next task(s) that are prepared to start.
3. **In Progress** — work actively being implemented now.
4. **Testing** — implementation is complete and needs validation.
5. **Done** — completed and validated work.
6. **Icebox** — future/exploratory ideas that must not interrupt v1.0 delivery.

## Project fields

### Priority

- `P1` — v1.0 blocker / reliability-critical
- `P2` — v1.0 quality / important functionality
- `P3` — beta / post-v1.0 improvement
- `P4` — future / exploratory

An issue that blocks a P1 issue should itself be P1. The title prefix (`P1:` …) and the board field should always match.

### Type

- Feature
- Bug
- Technical
- UX
- Testing
- Research
- Product
- Release
- Documentation

### Area

- Call Flow
- Incoming Call
- Active Call
- Scheduler
- Call Setup
- Settings
- Audio
- Android System
- Home
- UI / Theme
- Repository
- Release / Growth
- iOS

### Size

- `S` — small, usually suitable as a light task
- `M` — medium, normally one focused work item
- `L` — large, should usually be broken down before implementation

### Release

- `v1.0`
- `Post-v1.0`

Older issues say `MVP`; treat it as `v1.0`. The v1.0 scope is the owner-accepted plan in [`BACKLOG.md`](BACKLOG.md).

## Issue body header

New issues start with the same header lines, then the body:

```text
**Priority:** P1
**Type:** Bug / Reliability
**Area:** Scheduler / Android System
**Size:** S
**Release:** v1.0
**Depends on:** #...
**Related:** #..., #...
```

## Recommended views

### Flow

Board grouped by Status. Show all six status columns.

### v1.0

Filter:

- `Release = v1.0`
- exclude `Done`
- exclude `Icebox`

Sort Priority with P1 first.

### Today / Current

Show only:

- `Ready`
- `In Progress`
- `Testing`

Keep this view intentionally small.

### Icebox

Filter `Status = Icebox`.

### Done

Filter `Status = Done`, newest completed work first.

## Working rules

- Keep at most **one issue In Progress**.
- A normal session should contain **one large task or at most two small tasks**.
- New ideas go to Backlog or Icebox instead of interrupting current P1 work.
- A task moves to Testing when implementation is finished but physical/device validation is still needed.
- A task moves to Done only after its acceptance criteria are satisfied.
- Partial implementation does not automatically mean a task stays In Progress. If work is intentionally paused behind a dependency, move it back to Backlog/blocked and keep the actual next task Ready.
- Trackers (for example #23) stay in Backlog; their children carry the status.

## Contribution model

- Code may be written by an agent through pull requests (owner decision 2026-11-29). The owner reviews, tests on the physical Motorola and merges. Unless the owner explicitly says otherwise, an agent does not merge, push to `main`, force-push someone else's branch, close issues or delete branches.
- Every PR names the issue it closes (`Closes #N` only when fully fixed), lists the manual test cases from [`docs/testing/REGRESSION_SUITE.md`](../testing/REGRESSION_SUITE.md) that the owner must run, and states what was not verified.
- CI (`.github/workflows/android-ci.yml`) must be green before merge. It compiles the app, runs JVM unit tests and Android lint, and builds the debug APK; it does not replace physical testing.
- Stacked PRs are allowed when one change depends on another; the PR description says so, and GitHub retargets the stacked PR when its base merges.
- Commits are small and reviewable; behaviour changes come with unit tests where the logic can be isolated, and with documentation updates in the same PR.

## Current sequence

The ordered v1.0 plan is maintained in [`BACKLOG.md`](BACKLOG.md) (section "v1.0 release scope"). This file no longer keeps its own sequence, to avoid two diverging lists.

Preferred user-facing actions are:

- `Start call`
- `Schedule a call`
- `Set up a call`
