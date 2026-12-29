---
paths:
  - "**"
---

# Verification

Pick the evidence from the whole change: staged, unstaged and new files, or the commit range under review. Every area it touches owes its row. An area with no row owes what its own `CLAUDE.md` names.

| Changed area | Required evidence |
|---|---|
| Kotlin, a resource or a build file | Before the commit, the tests and the lint of every module it touches (The gate, below); before the merge, `local-gate` |
| A use case, a mapper, a ViewModel rule | The host-test task the module's `CLAUDE.md` names, with the new rule's red run quoted |
| A ViewModel or a `UiState` | The row above; the purity check in `architecture.md` prints nothing |
| A repository, a data source, a Koin module | The leak check in `architecture.md` returns nothing; `./gradlew :androidApp:testDevDebugUnitTest`, which runs `AppGraphKoinTest`. A binding that suite cannot see (`androidApp/CLAUDE.md`, Testing) is opened in the emulator pass |
| A route or the back stack | `./gradlew :androidApp:testDevDebugUnitTest`, which runs `RouteSerializationTest`; a new destination opened in the emulator pass |
| A screen | In the emulator pass, a screenshot of each changed screen and state, in Oscuro and in Claro once the screen has moved to ADR 028 (`docs/agents/peer.md`, Screenshots) |
| An atom default or a theme token | The row above for every screen it changes, found with `rg`, not remembered |
| The capture pad | `./gradlew :androidApp:validateDevDebugScreenshotTest`; a re-rendered reference is named in the PR with the reason |
| `.sq`, `.sqm`, `databases/` | The three artifacts, the instrumented suite and the restore drill, all in `sqldelight.md` |
| The backup file or its restore | The module's host tests; `./gradlew :androidApp:testDevDebugUnitTest --tests '*GoldenSnapshotRestoreTest'` |
| `build-logic/`, a Gradle file, `gradle/libs.versions.toml` | The first row; a convention plugin also owes `./gradlew qualityGate --dry-run` before and after. R8, a keep rule, AGP or signing also owe `./gradlew assembleProdRelease`: no PR run covers them (`github-workflows.md`) |
| `config/detekt/detekt.yml` | `CI=true ./gradlew detekt`; the PR says why a rule moved |
| `.github/` | `actionlint`; a workflow that cannot run from its PR is reported as not run |
| `scripts/` | `bash -n` or `zsh -n`, `shellcheck` on bash; the script's `scripts/test-*` exits 0 under `/usr/bin/timeout -k 1 120` |
| `.claude/`, any `CLAUDE.md` | Frontmatter parses, `jq . .claude/settings.json` passes; every path, command and task it names exists; every `rg` check it cites was run |
| Other docs | Every fact checked against the code it describes |

A diff outside the first row owes no local Gradle run before the commit. Its PR still needs `local-gate`.

## The gate

The full gate, with lint and the dev build, runs once for each ticket: after the review and before the merge, for every approved PR together.

- **While it works**, a ticket runs the modules it touches: the host-test task each module's `CLAUDE.md` names and `./gradlew :<module>:detekt :<module>:checkCommentFreeKotlin`. A change to what a `:core:*` module exposes also runs `./gradlew :androidApp:testDevDebugUnitTest`, which compiles every module. None of these takes a turn.
- **The PR opens and is reviewed without `local-gate`.** A missing one is normal there; a `FAILURE` is not.
- **Once approved**, `scripts/justchill-batch` joins the PRs on `trunk`, runs the gate on the result and posts `local-gate` on each reviewed head: `docs/agents/multi-session.md`, The batch.
- **A PR alone**, one with no ticket or with no other to wait for, gets it from `scripts/justchill-ci`, run in a checkout of its pushed head.

`scripts/justchill-merge` refuses a head without a green `local-gate`, and the `trunk` push runs the gate and lint again.

## On a device

A ticket is code and host tests, written with no emulator. Its PR body lists, under `Not run`, each changed screen and state and every other check above that waits for the emulator pass, which the orchestrator runs once at the end (`docs/agents/multi-session.md`, The emulator pass).

Three checks run on a device inside their own ticket, because the owner's data is at stake: a migration, the restore of a copy, and sign-in.

## Reporting

- Run the checks after the last edit. A result counts only while its inputs are unchanged. A cached gate is a valid gate; a quoted red or green run of a test is not one when its task says `UP-TO-DATE` or `FROM-CACHE` (root `CLAUDE.md`, Commands).
- Report each command, its exit code and the decisive line. A command that did not start, a missing tool or an absent device is **not run**, never passed.
- A failure outside the change is reported as found. It is never fixed in silence and never used to shrink the scope.
- That the change works, that it was reviewed and that it may be committed are three facts. Report each one.
