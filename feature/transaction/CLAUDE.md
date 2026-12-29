# :feature:transaction — CLAUDE.md

Everything a movement is: `capture/` holds the pad, where a tap on a Category saves; `edit/` the page that edits a saved movement and deletes it; `split/` the page that splits a saved Spend (ADR 027). `categorychips/` and `accountoptions/` hold what the pad and the edit page both draw. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, and only for Compose. Keeping Compose out of the other files that a ViewModel reaches, and Android, Navigation 3 and kotlinx-serialization out of all of them, is on the reviewer. Two exceptions: the draft of the pad, `SavedPadDraft`, with its `SavedStateHandle` and its JSON, and `TakenBackMovement`, `@Serializable` because `AddTransactionRoute` carries it.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, with `:core:testing` for its tests, and nothing else; `checkModuleBoundaries` fails the gate on any other edge. The day, note and amount sheets and the pieces of an edit page (`editor/`) are `:core:ui`'s shared vocabulary, `TransactionUi` is `:core:presentation`'s: consume them, never copy them here.

`./gradlew :feature:transaction:testDebugUnitTest`, which the gate runs. The Robolectric harness follows `:feature:loan`'s `## Composition tests` recipe: its four build-file lines and `src/test/resources/robolectric.properties`. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`. `TransactionDateEndToEndTest` is in `:androidApp`'s test set: it drives the date through the real repository over an in-memory SQLite, which needs `:core:database`, an edge a feature module may not have.

The pad's screenshot matrix lives in `:androidApp`, which applies `id("justchill.screenshot")`. It renders `AddTransactionScreenContent`, public only because the matrix is in another module, under `@PreviewWindowEdges` from `androidApp/src/screenshotTest/`, over its own copy of `populatedCaptureState()` there, against the PNGs in `androidApp/src/screenshotTestDevDebug/reference/`. `./gradlew :androidApp:validateDevDebugScreenshotTest` compares, and runs on the gate; `updateDevDebugScreenshotTest --rerun` re-renders after an intended change and never deletes a stale PNG. The plugin refuses to apply unless the root `gradle.properties` sets `android.experimental.enableScreenshotTest=true`, so AGP's "is experimental" warning on every configure is expected. The renderer skips `AppNavHost`'s `Scaffold` insets and ignores the device spec's `navigation=`, so the `bars` cells and the `360x568 font 130%` ones subtract a 24dp status bar and a 48dp three-button bar by hand: `360x568 bars` stands in for a 360x640dp phone and `360x728 bars` for the Redmi 15C (360x800dp). The rest overstate the pad's height by the system bars.

## Koin and the graph

`transactionModule` is declared here and binds the three ViewModels, nothing else. `:androidApp`'s `wiring/TransactionWiring.kt` includes it and adds the use cases that only this feature has; `GetCategoryOrderUseCase`, which Buscar reads too, is in `dataModule`. `EditTransactionViewModel` and `SplitSpendViewModel` are the two parametrised bindings: the DSL builds each constructor by hand, so every dependency is listed, `todayFlow` included. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Routes and cross-feature navigation

`AddTransactionRoute()` is pushed over the open tab by Anotar and the launcher shortcut. Its close key pops back to the screen that pushed it; its save leaves on `popToHome`, so a pad pushed from any tab or a shortcut lands on Inicio, or on the form left open there, and stays in no tab's stack, and a message is the feedback. `TransactionSaved` carries a `SavedMovement` (its month, its Amount and the Category's name, which the message says) and the `Undo` of the save, which the ViewModel builds. The `Undo` is null once the process died, and the message then offers no Deshacer. Deshacer opens the pad again as it was (`AddTransactionRoute.takenBack`), hour included (`takenBackTime`); it has no `movementId`, so its save writes a new row. The save lands on that month: `bindings.results.savedMonth` carries it to Inicio; the close key never moves the browsed month. `AddTransactionRoute` and `EditTransactionRoute` are `FormAwaitingResultRoute`s, the marker `popToFormAwaitingResult()` reads; `SplitSpendRoute` is a `FormRoute` and no `FormAwaitingResultRoute`. Adding a category and adding an account both leave this feature, so each arrives as a callback supplied by the host, never as a route value. The one for a category takes a `NewCategoryRequest`, which carries the searched word. The sheet closes before the page opens, so Back returns to the pad or the edit page with no sheet. The category created there comes back through `bindings.results.createdCategory`, which each capture entry applies only when `isFor` its own route. An account created there comes back selected, the same way, through `createdAccount`.

## Capture

- A tap on a chip is the save, so the pad selects no Category. A Category created from the pad saves too.
- An id-based selection has no expiry: an Account missing when the catalog first loads still lands when a later emission carries it. One that was deleted falls back to the normal defaults: never crash and never show an empty selection.
- What the route asks for, a type or a pad taken back, is applied once per pad (`isPreselectConsumed`). The entry's `LaunchedEffect(key)` restarts on rotation, on a theme change and on popping back from the category screen, and a second firing would silently revert what the user picked.
- A shortcut over an open pad changes its type and nothing else (`bindings.results.padType`, `OnPadRequested`); over one that is saved, it leaves an empty pad; over one whose save is under way, it does nothing (`RequestedPad.kt`), and the save then lands on Inicio. A pad taken back with Deshacer is an open pad.
- Reintentar goes back to `Loading` and keeps what is typed.
- The amount digits are irreducible. Every entry point shortens the path to the amount pad; no field, chip row or sheet gets added to `AddTransactionScreen`.
- `SaveAttempt` is the whole state of the save. A pad that is `Running` or `Done` ignores every `IgnoredWhileSaving` intent, which is what keeps two taps to one movement; only a refused or failed save takes them again. What is missing and what failed is said above the chips (`PadPrompt`), not in a snackbar.
- `movementId` is chosen at the first tap and dropped when the Amount changes, so a save repeated after the process died rewrites its own row instead of writing a second one. If that movement changed meanwhile, nothing is written and the pad says so (`SaveAttempt.AlreadyNoted`).
- A refusal because the movement was already noted is kept with the draft, and the pad says it again after the process died. A tap counts as another movement only after the words have been on screen for 1.5 s in a row, with the pad resumed (`isOnScreen`, from `OnResumed` to `OnPaused`), the catalog read and no sheet over them (`isWaitingUnderItsWords`). A pad emptied for a shortcut keeps `isOnScreen`: no resume follows, so without it the wait would never start.
- What is typed lives in the `SavedStateHandle` as one JSON object (`SavedPadDraft`), so it outlives the process: one of ADR 012's exceptions. A new field needs a default, or a draft without it opens an empty pad.
- A save that finishes in the background loses its exit, because `popToHome` refuses an entry that is not RESUMED. `SaveAttempt.Done` stays, in saved state too, and the exit is sent again when the pad resumes (`OnResumed`, from the entry's own lifecycle inside `AddTransactionScreen`). Resume also fires on the first composition and on popping back from the category screen, so without a completed save it sends nothing. The pad collects `effect` with a plain `LaunchedEffect`, for the reason in `feature/loan/CLAUDE.md`, The pads.
- `typedNote` and `note` are what `feature/loan/CLAUDE.md`, The pads, says.
- The chips of the pad keep the raw `onIntent`: a first tap while the pad comes in must count (`TapWhileThePadOpensTest` in `:androidApp`).
- The pad's date is `null` until the user picks one, and `null` is not "no date": it is the day of the tap that saves. `TodayFlow` decides that day, the injected `Clock` only supplies the time.
- The pad is portrait-only and measures its window: `:core:ui`'s `rememberPadFit` decides the rows of chips, from five to three, the gap and the tallest Amount. Under three whole rows the chips scroll and the keys stay. `fitPadDetails` decides who gives way in the row of details: the drawings, then the note, then the Account, never the day.
- "Crear «…»" takes the name its field shows when it is pressed, never the one last drawn, here and in Edit (`CategorySearchTypingTest`, `EditedCategorySearchTypingTest`).

## Edit

- `MovementEdits` holds only what was changed, and null means untouched. It is drawn over what is stored, so a new read renews the rest. A pick that was deleted elsewhere is dropped (`editsStillPossible`). A save reads the movement again and puts the edits over that, never over the copy on the page.
- `observeTotals()` is what makes this page and the split read their movement again: it emits after a write to the table, and each emission runs `find`.
- The type of a movement is its Category's. `CategoryEdit.Removed` keeps the type when the Category goes.
- `EditTransactionPage.Gone` is a movement that no longer exists; the page does not say it while its own delete runs.
- Deleting asks nothing: it deletes at once and offers Deshacer.
- The rows that open a sheet are `dropUnlessResumed`, because Repartir opens a page beside them; what the sheets send does not (`TapWhileTheEditorLeavesTest` in `:androidApp`).
- `isLeaving`, `isAskingToLeave` and `noteRewriteCount` work as in `feature/loan/CLAUDE.md`, Editing a Loan or a payment.
- A read that died keeps the page in sight, and any intent starts it again, after the intent is handled. A save does not wait for it: it reads the movement by itself.
- A Category created from this page is picked, not saved.
- Repartir opens only over a Spend with no unsaved changes (`SplitOffer.Ready`).

## Split

- `SplitSpendPage` is what the page shows, `SplitEditing.kt` what each edit does to it and `SplitSpendPageReading.kt` what a read does.
- `rememberClickWhenStill` ignores a tap over something that has just moved under the finger.
- Leaving after the save is `pop`, then `popToHome`. A failed save reads the movement again.
- Adding carries the name its field shows, and the ViewModel empties the field with `rewriteCount`. The intents of the name carry the `rewriteCount` their field had taken, so `TypedPerson` can tell a second press or a late text from what was typed after.
- The draft of a split dies with the process (ADR 012).
