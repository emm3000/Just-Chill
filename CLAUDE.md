# CLAUDE.md

Operating manifest for this repo. Loaded in every session.

## Mandatory state

The product is a **local-first** personal finance app. SQLDelight on device is the source of truth for reads and writes; the app is fully usable with no account and no network. The copy of the ledger is a JSON file that the person saves and brings back by hand; ADR 034 takes it to their Google Drive next. There is no account, no server, no row replication and no multi-device convergence. The sync engine is gone and is not coming back; its schema stays.

No third-party users, but **the author runs the release daily on a device holding real accumulated data**. UI is cheap to redo; a destructive migration is not.

## Modules

```
androidApp        -> feature:*, core:backup, core:database, core:ui, core:presentation, core:domain
feature:*         -> core:ui, core:presentation, core:domain, core:testing
core:backup       -> core:domain
core:database     -> core:domain
core:ui           -> core:presentation, core:domain
core:presentation -> core:domain
core:testing      -> core:domain
```

- `:core:domain` — **pure Kotlin**, a JVM module (`justchill.jvm.library`): models, value objects, use cases and the repository interfaces. `kotlinx-coroutines-core` and `kotlinx-datetime` only.
- `:core:database` — Android library (`justchill.android.library`), the domain interfaces implemented: SQLDelight (`JustChillDatabase`, the schema and migrations), mappers, and `SnapshotStore` over the seven tables.
- `:core:backup` — Android library (`justchill.android.library`), the snapshot file: its DTOs, one frozen shape per version, the decoder and the export, and the copies in the person's Google Drive. Never depends on `:core:database`.
- `:core:presentation` — the Compose-free half of the shared UI vocabulary (ADR 024 Decision 2), an Android library (`justchill.android.library`) on `:core:domain`, `androidx.lifecycle`'s viewmodel, coroutines and datetime: the MVI base (`MviViewModel` and its contracts) in `mvi/`, `toUserMessage` in `error/`, the Spanish money and date formatters in `format/`, `SelectableCategory`, the icon catalog (`CategoryIcon`, `AppIconCatalog`) and the colour ids in `category/`, `TransactionUi` in `transaction/`, `pickableMonths` in `month/`, `TypedAmount` and `KeypadKey` in `amount/`, how the write of an edit page is going (`EditorWriting`) in `editor/`, `AccountSuggestion` in `account/`, the rule of a note in `note/`, `FileSaveResult` in `file/`, `ThemeChoice` in `theme/`. No Compose.
- `:core:ui` — the Compose UI vocabulary more than one feature uses, on `:core:presentation`: the navigation vocabulary (`AppRoute`, `TabBackStacks`, `AppNavigator`, `NavHostBindings`) in `navigation/`, the sheets that pick a day, a Month, a note or an amount in `sheets/`, what the edit pages share in `editor/`, the measure of the chips in `chips/` and of the pads in `pad/`, the design system (theme tokens, atoms and the bundled fonts), and the render half of the capture vocabulary — the icon vectors and colour tokens in `category/`, `AccountSuggestionChips` in `account/`. Never depends on `:core:database` or `:core:backup`.
- `:core:testing` — the test-fixture module, a JVM one (`justchill.jvm.library`): the fakes, the read fixtures and the JUnit4 `MainDispatcherRule`; on `:core:domain` only, wired into feature modules, `:androidApp`, `:core:backup` and `:core:presentation` as `testImplementation`. Fixture list: `core/testing/CLAUDE.md`.
- `:feature:{account, category, home, loan, onboarding, profile, report, transaction}` — eight, one screen family each (ADR 015): Compose-free ViewModels, screens, `@Serializable` routes with a `<feature>Routes` registry, nav entries, a `<feature>Module` binding its ViewModels, tests.
- `:androidApp` — `MainActivity`, `EmmApp`, the app shell (`shell/`: the nav host, its entry graph, the launcher shortcut routes, `rememberPlatformHostActions`), the Koin graph (`core/AppGraph.kt`) over `coreModules` (`core/di/`: `dataModule`, `backupModule`, `clockAndIdModule`, `appScopeModule`, `shellModule`) and `featureWirings` (one `wiring/<Feature>Wiring.kt` per feature that binds more than its own module), the platform Koin module, `startKoin`, the export history, the preference stores, the edge of coming back to the app, the `dev` / `prod` flavors, shortcuts.

Shared Gradle configuration lives in convention plugins under `build-logic/convention` (`justchill.*`): `android.application`, `android.library`, `android.compose`, `android.feature`, `android.release`, `jvm.library`, `sqldelight`, detekt, `screenshot`, the quality gate. They set Java 17, opt-ins, test dependencies and each library's unit tests in the gate; on an Android module also the SDKs (`minSdk` 28), and on an Android library the namespace from the module path. A module build file applies its plugins and declares its own dependencies. `gradle/libs.versions.toml` is the only place a version is written; `kotlin-gradle-plugin`, and with it `:core:domain`'s stdlib, reaches build-logic at `kotlinVersion` through the `kotlin-compose` and `kotlin-serialization` markers (see the `kotlin-compose` alias comment).

## Product

Manual capture of income and spending in soles, in under fifteen seconds per movement; accounts, categories, a month report, and informal loans as a parallel ledger. Spanish only, free, no ads, no bank sync. The Won't-have rows and the acceptance criterion: `docs/PRODUCT_REQUIREMENTS.md`.

## Non-negotiable rules

These bind on every change, including a new file created before any Kotlin has been read.

- **Readable by a human with no AI.** A person opens the tree and finds where a thing lives, what a file is for and where a new thing goes. A path that misleads blocks review, and so does a new file that its reader cannot explain in one sentence. The tests: `.claude/rules/principles.md`, the tree test and the reader test.
- **Zero comments in Kotlin.** No KDoc, no `//`, no banners, no commented-out code, no exceptions. A piece that needs one is made plainer first; a reason the code still cannot show goes to a name, a test, the module's `CLAUDE.md` or an ADR: `.claude/rules/kotlin-style.md`.
- **A rare case earns no code by being possible.** It gets a ticket when it stores, changes or loses data or what somebody typed, when the app crashes or leaves no way out, or when a person reached it by hand: `.claude/rules/principles.md`, YAGNI.
- **Explicit types** on every property and local `val` / `var`, and the supertype when the abstraction is what matters. Omit only when the right-hand side is a constructor call that already names the type.
- **Only the repo's atoms** (`:core:ui`'s `core/ui/atoms/`) in feature screens. Never a raw Material3 control. See `.claude/rules/ui-components.md`.
- **MVI per feature**: one `UiState` (all `val`), one `onIntent(intent)` entry point on `MviViewModel<S, I, E>`, effects consumed once and never stored in state. A ViewModel lives in its feature module and never imports Compose; `checkComposeFreeViewModels` is on the gate.
- **`:core:domain` stays pure Kotlin.** If it needs to reach outward, invert with an interface in `:core:domain`. Failure modes extend sealed `DomainException`, never a new exception type.
- **Dates take an injected `Clock` and `TimeZone`, no defaults.**
- **Rebuild, never adapt.** When existing code, config or structure does not fit the target architecture, replace it with a clean implementation. No shims, wrappers or compatibility patches over legacy.
- **The full gate is green before every merge**, and the tests of the touched modules before every commit: `.claude/rules/verification.md`, The gate. `qualityGate` is the gate; its task list is the `qualityGate` task `description`, never a prose copy.
- **Every route the nav host can push is `@Serializable`.** The crash is on process-death restore only, invisible to the compiler; `RouteSerializationTest` is the net.
- **A `CREATE TABLE` change ships its three artifacts**: the `.sq` edit, the `N.sqm`, the `databases/(N+1).db`, plus an instrumented test per starting version. See `.claude/rules/sqldelight.md`.
- **English for every identifier; Spanish only in user-facing values**, addressing the reader as tú, never vos.
- **Never add `Co-Authored-By`** or any AI attribution to a commit, a PR, an issue or a comment; a hook blocks it (`scripts/justchill-trailer-check`). Conventional commits, linear history. Never push `trunk` without being asked, with one exception: the orchestrator pushes the docs-only commits that close a wave (the dispatch log) on its own, as Gema does.

## Detailed rules

Path-scoped, loaded when matching files are touched:

| File | Covers |
|---|---|
| `.claude/rules/architecture.md` | Layer boundaries, dependency inversion, use-case admission, errors, the MVI contract, Koin, routes |
| `.claude/rules/naming.md` | Uncle Bob, official Kotlin, files and packages, naming patterns by layer, English identifiers |
| `.claude/rules/kotlin-style.md` | Explicit types, comment policy, Kotlin idioms, what production forbids, complexity limits, Compose sizing |
| `.claude/rules/principles.md` | Readability with its tree test and reader test, flat control flow, YAGNI, KISS, SOLID with its tests, DRY with its caveat, what is rejected |
| `.claude/rules/testing.md` | What a test proves, fakes first, ViewModel tests |
| `.claude/rules/verification.md` | The evidence each changed area owes, and how to report it |
| `.claude/rules/ui-components.md` | The atoms iron rule, which token to reach for and why |
| `.claude/rules/sqldelight.md` | Schema changes: the three artifacts a migration ships, the migration test |
| `.claude/rules/github-workflows.md` | CI, the gate's definition, pinned actions, the release upload |

Each module carries a `CLAUDE.md` with its build and test facts and its feature gotchas.

## Stack

Kotlin, Jetpack Compose, Navigation 3, Koin, SQLDelight 2, Crashlytics on `prod` only. No Analytics.

## Commands

- `scripts/justchill-batch <pr>:<reviewed sha> ...` — joins up to eight approved PRs on `trunk`, runs the gate once for all, finds the red ones by halves and posts the `local-gate` status PRs require on the green ones; `--dry-run` only joins them.
- `scripts/justchill-ci` — the same for a PR alone: waits for its turn, runs `CI=true ./gradlew qualityGate lintDevDebug assembleDevDebug` on a clean, pushed HEAD and posts `local-gate`; `--dry-run` prints it instead.
- `scripts/justchill-turn <command>` — runs a full gate when one of the two turns of this Mac is free, the second only with 55 % of memory free. Module tasks take no turn.
- `scripts/justchill-merge`, `scripts/justchill-wave-close`, `scripts/justchill-orphans` — merge a reviewed SHA and log it, close one peer, list what closed peers left behind; each takes `--dry-run`. Their use: `docs/agents/multi-session.md`, Between tickets.
- `scripts/test-justchill-*` — the tests of those scripts and of the attribution hook, outside the gate.
- `./gradlew qualityGate` — the gate CI runs, defined in `QualityGateConventionPlugin.kt`; its `qualityGate` task `description` is the task list. `ConventionPluginTest`'s gate constants pin the per-module closure only.
- `./gradlew detekt` — the lint the gate runs on every module (ADR 018), one config in `config/detekt/detekt.yml` and no baseline. Locally it rewrites formatting in place; with `CI=true` it reports it instead, and that is how CI fails on it.
- `./gradlew assembleDevDebug` — dev debug build; `assembleProdRelease` for the release.
- `./gradlew :androidApp:validateDevDebugScreenshotTest` — the capture pad's screenshot matrix (`@PreviewWindowEdges`), on the gate; `updateDevDebugScreenshotTest --rerun` re-renders the references after an intended visual change. It lives in `:androidApp` because `:feature:transaction` was to become a module the screenshot plugin does not support (ADR 024 Decision 5); that module is an Android library again, and the matrix stays until a ticket moves it back. Update never deletes a stale PNG: clear `androidApp/src/screenshotTestDevDebug/reference/` first when a cell is renamed or dropped.
- `./gradlew test` — every module's host tests; per module `:<module>:testDebugUnitTest` on an Android library, `:core:domain:test` on the JVM one that has tests, and `:androidApp:testDevDebugUnitTest` for the graph, the routes and the suites that cross modules.
- `./gradlew :core:database:connectedDebugAndroidTest` — the migration suite, on `justchill-api36`. `docs/agents/multi-session.md` `## Isolation: emulators` holds the pool split.
- Test tasks go `UP-TO-DATE` or `FROM-CACHE` across sessions: `--rerun-tasks` re-runs every task in the invocation, `--no-build-cache` stops a stale cache hit.

## Test stack

JUnit4, MockK, `kotlinx-coroutines-test`, plain `kotlin.test` where it suffices. Test names are backtick sentences naming the rule (`` `refuses while live dependents exist`() ``). Fixture locals are named by role. `MainDispatcherRule` (`:core:testing`) goes in every ViewModel test that touches `viewModelScope`; a ViewModel that injects `TodayFlow` takes `:core:testing`'s fake. A test that waits observes the transition, never samples the state: subscribe before triggering and assert the recorded sequence. A getter whose deletion leaves the suite green is not covered.

## Custom slash commands

- `/checks` — `./gradlew qualityGate lintDevDebug assembleDevDebug` by hand, failures grouped by module.
- `/feature <Name>` — full MVI scaffold for a new `:feature:<name>` module.
- `/agents-review` — review the pending diff against these rules.
- `/release` — tag trunk and upload a draft to the Play alpha track.
- `/wave <issues>` — boot one peer session per ticket and dispatch.

## Final rule

If a doc contradicts the current code, the code wins and the doc gets updated afterwards.

## Agent skills

### Skill routing

Load the skill before the work starts:

- An unknown-cause bug: `mattpocock-skills:diagnosing-bugs`. New or changed behavior: `mattpocock-skills:tdd`.
- An architecture or domain decision, an ADR, a `CONTEXT.md` term: `mattpocock-skills:domain-modeling`.
- A plan to stress-test before it is ticketed: `mattpocock-skills:grilling`. Reading legwork: `mattpocock-skills:research`.
- A diff that is not a PR: `mattpocock-skills:code-review`. Editing a skill, a rule, an agent or this file: `mattpocock-skills:writing-for-agents`.

### Issue tracker

Issues and specs live in GitHub Issues for `emm3000/Just-Chill` via the `gh` CLI. See `docs/agents/issue-tracker.md`.

### Triage labels

Default vocabulary: `needs-triage`, `needs-info`, `ready-for-agent`, `ready-for-human`, `wontfix`. See `docs/agents/triage-labels.md`.

### Design and reference docs

- `gh issue list --label ready-for-agent` — the committed work. No doc holds a work list.
- `core/database/CLAUDE.md` `## Snapshots` before touching `core/database/src/**/backup/`; `.claude/rules/sqldelight.md` before a `.sq`, a `.sqm` or a migration test.
- `docs/PRODUCT_REQUIREMENTS.md` — the Won't-have rows (ADRs amend them by row id), the NFRs, the acceptance criterion. Read before scoping a feature.
- `docs/play/` (advertising ID, listing, privacy policy) and `docs/release.md` — the store-facing set. Read before a Play submission, a privacy change or a release tag.

### Domain docs

Single-context: `CONTEXT.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

### Multi-session orchestration

The orchestrator reads `docs/agents/multi-session.md` before dispatching any ticket; a dispatched peer reads `docs/agents/peer.md` instead.
