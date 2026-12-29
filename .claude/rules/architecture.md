---
paths:
  - "**/src/*/kotlin/**"
---

# Architecture rules

Clean Architecture across the module layout in `CLAUDE.md`. Gradle enforces the module direction; these rules explain it and cover what Gradle cannot see.

## Layers and dependency direction

| Layer | Contains |
|---|---|
| `:core:domain` | JVM module, pure Kotlin. Models, value objects, use cases, and the **interfaces** the outer layers implement. |
| `:core:database` | Android library. Implementations of the domain interfaces: SQLDelight, mappers, the `SnapshotStore` over the seven tables. |
| `:core:backup` | Android library, the Ktor engine `okhttp` among its dependencies. The snapshot file and its account: DTOs, decoder, Supabase Storage, the backup cycle, auth. |
| `:core:presentation` | Android library, Compose-free, on `androidx.lifecycle`'s `lifecycle-viewmodel` (ADR 024 Decision 2): the MVI base in `mvi/`, the error copy (`DomainException.toUserMessage()`) in `error/`, the Spanish money and date formatters in `format/`, the presentation models `SelectableCategory` and `TransactionUi`, the theme choice (`ThemeChoice`) in `theme/`, and the category icon and colour catalog (ids, Spanish names, keywords, search) in `category/`. |
| `:core:ui` | Compose: the navigation vocabulary (`AppRoute`, `NoticeFreeRoute`, `CaptureRoute`, `BottomBarRoute`, `TabBackStacks`, `AppNavigator`, `rememberAppNavigator`, `TabReselectedEffect`, `EffectsWhenResumed`, `rememberTapsWhenResumed`, `ignoreDoubleTapAcrossPages`, `NavHostBindings`, `ScreenResults`, the `PlatformHostActions` interface) in `navigation/`, the design system (theme tokens, atoms, fonts), the shared sheets, the render half of the category catalog (the icon vectors and colour tokens). |
| `:core:testing` | JVM module. Test fixtures on `:core:domain` alone: the fakes, the read fixtures and the JUnit4 `MainDispatcherRule`; wired into feature modules, `:androidApp`, `:core:backup` and `:core:presentation` as `testImplementation`. Fixture list: `core/testing/CLAUDE.md`. |
| `:feature:*` | One screen family: its Compose-free ViewModels, its Compose screens and nav entries, its `@Serializable` routes and its Koin module. |
| `:androidApp` | `MainActivity`, `EmmApp`, the app shell (nav host, entry graph, shortcut routes, the SAF host actions), the Koin graph over `coreModules` (`core/di/`) and one wiring file per feature that binds something, the platform Koin module, the backup orchestrator, the preference stores, the lifecycle edges, flavors, shortcuts, the session keystore. |

Allowed dependencies, and nothing else:

```
androidApp        -> feature:*, core:backup, core:database, core:ui, core:presentation, core:domain
feature:*         -> core:ui, core:presentation, core:domain, core:testing
core:backup       -> core:domain (+ core:testing, test)
core:database     -> core:domain
core:ui           -> core:presentation, core:domain
core:presentation -> core:domain (+ core:testing, test)
core:testing      -> core:domain
```

`checkModuleBoundaries` fails the gate on any other edge; only `:androidApp` may depend on a feature.

- `:core:domain` is pure Kotlin, a JVM module: `kotlinx-coroutines-core` and `kotlinx-datetime` only. No Android, no SQLDelight, no Supabase, no Ktor. `checkModuleBoundaries` fails it on any plugin but `justchill.jvm.library`, and on that one an `android.*` import does not compile. A `java.*` import does compile and stays out by review; `rg -n '^import (java|javax)\.' core/domain/src/main` prints nothing.
- Whatever asks "what day is it" takes an injected `Clock` **and** an injected `TimeZone`, and neither parameter carries a default: a default never blocks an explicit argument, so a test passing a fake clock also passes against the ambient one. `:androidApp`'s `core/di/ClockAndIdModule.kt` is the only place a clock or a zone enters the graph; `AppGraphKoinTest` asserts by identity that every graph-built `com.emm.` class holds the bound instances. `TodayFlow.today()` is the one way a ViewModel derives the date.
- The modules in `:androidApp`'s `core/di/` bind interface to implementation in one place. `SnapshotStore` is bound there too, which is what keeps `:core:backup` off `:core:database`. A ViewModel takes `:core:domain` interfaces, never a SQLDelight type or a `Default*` implementation.
- Binding them is `:androidApp`'s `core/di/` and `wiring/`; nothing else names one. The leak check is `rg -l 'Default[A-Z][A-Za-z]*(Repository|DataSource)' -g '{androidApp,feature}/**/src/**/*.kt' -g '!**/src/*[tT]est*/**' -g '!**/core/di/**' -g '!**/wiring/**' .`, run from the repo root, and it returns nothing.
- SQLDelight on device is the source of truth for reads and writes. Supabase holds snapshot backups (ADR 009); nothing reads rows from it. A snapshot crosses the two modules as a `LocalSnapshot` of domain models, never as a SQLDelight row or a DTO.

## Dependency inversion is the seam

The domain declares the contract; the infrastructure obeys it. The domain never imports an implementation.

- Repository interfaces (`{Entity}Repository`) live in `:core:domain`. Implementations (`Default{Entity}Repository` over a `{Entity}LocalDataSource`) live in `:core:database`.
- A platform capability a feature needs (`GoogleSignInLauncher`) is an interface in that feature or in `:core:domain`, implemented in `:androidApp` and bound in `androidPlatformModule`.

## A use case only where there is domain logic

A pure read goes from the ViewModel straight to the `Repository` interface. A use case whose whole body is one `repository.x(...)` call on a read is a rename, not a layer. Writes earn one far more often, because a write is where the invariants are.

Loan writes always go through `CreateLoanUseCase` / `UpdateLoanUseCase`, or `SplitSpendUseCase` when they come from a split Spend; the first and the last build the `Loan` with `newLoan`. `LoanRepository.create` / `update` accept a fully built `Loan`, so nothing compiles against the rule. A ViewModel calling them fails review, however well-formed the `Loan` looks.

## Errors

Sealed `DomainException` (`core/domain/.../shared/error/`) is the one failure type. `:core:database`'s `shared/SafeCall.kt` (`safeDbRead`, `safeDbWrite`, `catchAsDomainException`) translates SQLDelight exceptions into it, a failed read as `DatabaseReadError` and a failed write as `DatabaseError`; `:core:presentation`'s `core/presentation/error/DomainExceptionExt.kt` renders the Spanish message. Add a failure mode by extending `DomainException`, never with a new exception type. `isDefect` says whether `MviViewModel` reports a failure that it catches: `Unknown`, and a database failure that is neither a lock nor a full disk. The backup reports its own through `DiagnosticsLogger`.

Every catch-all owes a `CancellationException` arm first. `runCatching` and `catch (e: Exception)` both swallow it, the body runs on, and a cancelled loader overwrites the winner. Rethrow cancellation, then catch `Exception` (`MviViewModel.launchSafe` is the pattern); a `Flow.catch` lambda owes the arm explicitly.

## Each layer owns its own model

A SQLDelight row, a domain model and a `UiState` are three different things even when their fields match. Mappers convert between them (`{entity}Mappers.kt` in `:core:database`, `toUi` mappers beside the ViewModel that needs them).

- A SQLDelight row never reaches a `UiState`.
- A domain model never carries presentation concerns (formatted strings, resource ids, colors).
- A presentation model carries a semantic id (`iconId`, `colorId`), never an `ImageVector` or a `Color`; the render layer resolves it against the catalog (`:core:ui`'s `core/ui/category/CategoryResolve.kt`).

This is not duplication to be removed. See `principles.md`, DRY.

## MVI contract

Naming lives in `naming.md`. This is the flow. The base class is `mvi/MviViewModel.kt` in `:core:presentation`, which applies no Compose plugin, so a Compose import there does not compile.

- **One state object per feature.** `<Feature>UiState : UiState` is a `data class` (or a `sealed interface` of data classes) with every field `val` and immutable collections. A module whose screens read state declared elsewhere declares it stable in its `compose_stability.conf`; a `var` or a `MutableMap` turns that declaration into a lie no compiler catches.
- **One public entry point.** `MviViewModel<S, I, E>` exposes `state: StateFlow<S>`, `effect: Flow<E>` and `onIntent(intent: I)`. A screen reaches its ViewModel through those three and nothing else.
- **State is a `StateFlow`, effects are one-shot.** Effects (navigation, snackbars) go through the buffered channel and are consumed once. An effect is never stored in `UiState`, because state replays on recomposition and would fire it twice.
- **State stores what the user chose, never what was resolved.** A selection is an id; the resolved object is a getter over the catalog held in the same state. A stored resolved object is a cache with no invalidation, and it is how a movement gets filed under a deleted category. A save writes the resolved selection, never the raw id.
- **Effects ride a `Channel`, never a `SharedFlow`.** Collectors live inside an entry and die when it is buried; the channel buffers until the next one, a replay-0 `SharedFlow` drops. An effect is a navigation or a transient message; anything the UI keeps rendering (a sheet, a dialog, a focus) is state.
- **One exception: a system-presenter payload may sit in screen state.** A payload handed from an effect to a system presenter (SAF `CreateDocument`) and cleared when that presenter closes is allowed, because moving it into `UiState` would store an effect in state. Only `pendingExport` in `androidApp/.../shell/PlatformHostActions.kt` holds one; `rg -nP '^(?!.*\bpendingExport\b).*remember[^\n]*(Effect|Pending|Ready)' -g '{androidApp,feature}/**/src/**/*.kt' -g '!**/src/*[tT]est*/**' .` prints any other.
- **A visibility flag lives in `UiState`, never in `remember` / `rememberSaveable`** (ADR 012). One sheet field per screen: an enum when sheets are mutually exclusive, a `Boolean` when there is one. Whether a password is shown is the exception its Decision 4 makes: a plain `remember`. What is typed on a form lives in `UiState`. With a `TypedText` the field holds the text, the intent that saves carries it, and `UiState` keeps a copy that only draws the page (ADR 032): every field is written so. What is typed dies with the process, but for the pads of Anotar, a debt and a payment, whose drafts `SavedPadDraft`, `SavedLoanDraft` and `SavedPaymentDraft` mirror into the `SavedStateHandle`. A sheet's own draft, before it is handed over, is outside the rule and may be `rememberSaveable`.
- **A ViewModel never switches dispatcher.** No `withContext` or `Dispatchers.` in a ViewModel; `:core:database` owns its threading.
- **`launchSafeIn` retries a collector three times (200/400/800 ms) after its last value, then dies for the ViewModel's life.** A value that passes the whole chain gives the retries back, so a flow that emits a placeholder before it reads, or a good value and then one whose handling throws, retries for ever and never tells its error. It heals lock contention, not a persistent failure; a ViewModel outlives the frames that feed it, so a dead collector stays dead unless the ViewModel starts a new one when its screen is shown again, usually with `RestartableRead`. Its `onError` may return null to stay silent, as `launchSafe`'s may. `stateIn` / `shareIn` upstreams bypass the funnel: today all are fed by `todayFlow()` alone, and a data-backed one has no error door.
- **A `when` helper split out of `onIntent` takes a nested sealed sub-interface, never the wide intent type with an `else`** (`onMovementIntent` in `AddTransactionViewModel`): the `else` swallows a new intent forgotten in the helper.
- **The screen is callback-driven.** `<Feature>Screen` collects `state`, hands `vm::onIntent` down to a private stateless content composable, and its effects are consumed with `EffectsWhenResumed`, in the screen or in its entry. The pads of a movement, a debt and a payment are the exception: they use a plain `LaunchedEffect`, because `OnResumed` already sends their exit again (`feature/loan/CLAUDE.md`, The pads). It never touches a repository or a use case.
- **The entry wires navigation.** `<Feature>Entries.kt` registers `entry<Route>` in `AppNavHost`'s `entryProvider`, obtains an `AppNavigator` with `rememberAppNavigator(bindings.tabStacks)`, and passes host state as lambdas.
- **ViewModels never hold literal UI copy.** A ViewModel emits an enum or another typed value (`ProfileEffect.Notify(ProfileMessage.OperationInProgress)`), never a Spanish string; the screen or its entry resolves it to text.
- **Intents describe what the user did**, not what the ViewModel should do. Local UI state with no business meaning (an expanded section) may stay as `remember` inside the composable.

## A ViewModel is compose-free

`checkComposeFreeViewModels` is on the gate: it fails any `*ViewModel.kt` or `*UiState.kt` in the module carrying an `import androidx.compose` line. Every module runs it, `:androidApp` included. In a feature it is the only check, and it reads those two file names alone: a Compose import compiles in every other file of the module.

What the task cannot see, and review does, over the same files. It prints nothing:

```
rg -n -e 'BuildConfig' -e '\bR\.' -e 'stringResource|painterResource' -e '@Preview|tooling\.preview' -e 'LocalConfiguration' -e 'koin\.androidx' -g 'feature/**/src/**/*ViewModel.kt' -g 'feature/**/src/**/*UiState.kt' .
```

MockK never leaks into a production source set either: `rg -l 'io\.mockk' -g '**/src/**/*.kt' -g '!**/src/*[tT]est*/**' .` returns nothing.

A check that names a source set by hand goes quiet when the code moves. Every check here globs `src/**` and subtracts the tests, and a new one proves it sees files with `rg --files` and the same globs before it counts. The closing `.` is load-bearing: with no path, `rg` in an agent's shell reads stdin and waits forever.

## Koin

- A binding is registered exactly once. A feature exposes `<feature>Module` with its ViewModels only; `:androidApp`'s `wiring/<Feature>Wiring.kt` binds that feature's use cases and `includes` it. `featureWirings` lists them, and takes `<feature>Module` itself when there is nothing to bind, as with `reportModule`. What no single feature owns is a module in `:androidApp`'s `core/di/`, listed in `coreModules`, and imports no Android type: a platform binding goes in `androidPlatformModule`. `appModules()` (`core/AppGraph.kt`) is `coreModules`, `featureWirings` and `androidPlatformModule`. `startKoin` is called only in `:androidApp`'s `EmmApp`.
- Every new ViewModel goes into `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`. A binding whose only consumer is a `koinInject` / `koin.get` outside the graph owes its own test.

## Routes and the back stack

`AppRoute` is a plain interface in `:core:ui`'s `core/ui/navigation/AppRoute.kt`, alongside `NoticeFreeRoute : AppRoute`, the marker of a pad or an edit page, which no notice may cover, `CaptureRoute : NoticeFreeRoute`, the marker of a form the app can come back to (`AddTransactionRoute`, `EditTransactionRoute`, `AddLoanRoute`, `AddPaymentRoute`), and `BottomBarRoute : AppRoute`, the marker the three tab roots implement and nothing else (ADR 028 Decision 5). A feature declares its own concrete routes and exports them as `val <feature>Routes: List<KClass<out AppRoute>>`; `RouteSerializationTest` concatenates the registries.

- **Every route the host can push is `@Serializable`, fields included.** Each entry is stored by class name, and `:core:ui`'s `SavedRouteSerializer` finds the class and its serializer again by that name, so an unserializable route crashes on process-death restore and nowhere else. Routes are no longer a sealed hierarchy a reflection scan can enumerate: `RouteSerializationTest` (`:androidApp`) concatenates the route registries and asserts its hand-written samples cover exactly that union, then round-trips each sample. A route missing from its registry is never round-tripped.
- **One door is no door.** A destination reachable through exactly one entry point is unreachable the moment that entry is gated. Gate the content of an entry point, never its existence. Before deleting a row that pushes a route, `rg` the route and confirm a second door exists.
- **Moving to a route that may already be on the stack uses `AppNavigator.pushToTop`, never `push`.** `push` guards with `backStack.contains(route)`, a duplicate guard that silently does nothing once the target is buried. `pushToTop` pops what sits above and reveals or replaces the route.
- **`NavEntry.content` closures are cached until the back stack changes.** Host state an entry reads arrives as a `() -> T` accessor, never by value; or as an observable holder such as `NavHostBindings.results`. A result one screen leaves for another is a property of `:core:ui`'s `ScreenResults`, never a callback pair through the entry graph.
- **Each tab has its own back stack, and the way out is through Inicio** (ADR 028): `TabBackStacks` holds one stack per tab, rooted at that tab's route, and the selected tab. `push`, `pushToTop` and `popToCapture` act on the selected tab's stack; `pop` at a tab's root returns to `HOME_ROUTE`'s tab, or brings up the form left behind that root if there is one, and at the home root changes nothing, because the system exits the app there. `selectTab` leaves every stack as it was. A movement or a split that is saved leaves with `popToHome`, which drops the page it leaves and lands on Inicio's root; a debt, a payment and an edit leave with `pop`. Forms left over Inicio from another tab stay behind a fresh root; `returnToCapture`, or back on Inicio, brings one to the top without losing the others. A row that opens a `CaptureRoute` in Inicio looks for it in the stack first (`openMovement` in `AppEntryGraph.kt`), because `push` refuses a buried one. Nothing replaces a root but the welcome page's `replaceAll` on first launch, and `startOverAtHome` after a copy lands.
- **A tab's ViewModel outlives a visit to another tab.** A screen that loads once, instead of collecting a flow, re-reads when it is shown again. An effect sent meanwhile is handled on the next visit, so an effect that leaves the screen is collected with `:core:ui`'s `EffectsWhenResumed`: `AppNavigator` refuses an entry that is not resumed, and an exit collected mid transition is lost for good.
- **A tap that opens another page, another app or the share sheet through the ViewModel goes through `rememberTapsWhenResumed`**, or a second tap during the transition opens it again after Back. So does a tap that opens a sheet or a picker on a page where another control opens a page, as the chips of Buscar, or the sheet can still be open after Back. One that the ViewModel opens after work, as a refused file, is not guarded: it must still show. Three cases need no guard: a row that calls `AppNavigator.push` itself, because `push` refuses a page that is not resumed; an effect that no tap sent, a save that ended or a message, which waits with `EffectsWhenResumed`; and what is sent from inside a sheet, which keeps the raw `onIntent`, because a dismissal lost while the page is not resumed would leave it open. A tap in a sheet that opens the share sheet is guarded in the ViewModel instead (`isShareSheetOpen` in `PersonLoansViewModel`). A tap that opens nothing can keep the raw `onIntent`, because the guard also drops a first tap while the page comes in; Deudas and a Person's page guard all of theirs, and the split its save.
- **A page that is covered closes its sheets** through their own `onDismissRequest`: `:core:ui`'s `PageThatCanBeCovered`, applied to every entry in `TabEntries.kt`, also when the new page opens after some work. `EmmSheet` registers by itself, so a screen adds nothing for this; the tap that opens the sheet still goes through `rememberTapsWhenResumed`. Three cases keep the sheet: a write in flight (`isDismissible = false`), a shortcut, and a sheet that opens the page itself, which says so with `rememberPageOpenerOfASheet`, as `SheetExit` does. A sheet that waits for a read before it is drawn calls `CloseWhenThePageIsCovered` while it waits, as Resumen's; one that a tap opens only after some work, as "Revisar" of Ajustes, always calls it, and its ViewModel stops waiting. Under a page that a sheet opened, that sheet hears no tap outside, no drag and no back press, because the second tap of a double tap falls there (`rememberDismissalOfASheet`).
- **The second tap of a double tap, within 300 ms and 24dp, never reaches the page that the first one opened**: `ignoreDoubleTapAcrossPages`, on the root of `AppNavHost`, drops it for every page, so a page adds no guard of its own. A page that changes its content without changing its route, as the steps of the sign-in or the chips of Con qué pagas, applies it with its step or with what it draws. It also drops the second tap of one that began on a sheet or outside it, on its scrim. `EmmSheet` does the same the other way round: the second tap of one that opened the sheet, from a page or from another sheet, neither closes it nor presses an option. It does not replace `rememberTapsWhenResumed`: a second tap more than 24dp away, as at the other end of a row, still reaches the page that leaves.

## When a new dependency crosses a layer

Before adding a dependency to any package, check the direction above. If the change needs `:core:domain` to reach outward, the design is wrong: invert it with an interface in `:core:domain`.
