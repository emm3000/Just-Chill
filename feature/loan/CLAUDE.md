# :feature:loan — CLAUDE.md

The ledger of Loans, in both directions (ADR 030). One package per page: `loans/` is Deudas, the list of people; `personloans/` a Person's page and its payment request; `addloan/` and `addpayment/` the two pads; `editloan/` and `editpayment/` the pages that edit and delete a Loan or a payment, with `editor/` for what those two share, and `personchooser/` for the grid of people. What several pages use is at the root. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, so keeping Compose out of the other models is on the reviewer.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. `compose_stability.conf` is wired in this build file; losing that line fails nothing and turns the domain types the screens take unstable. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, with `:core:testing` for its tests, and nothing else; `checkModuleBoundaries` fails the gate on any other edge.

`./gradlew :feature:loan:testDebugUnitTest`, which the gate runs. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`.

## Composition tests

This module is the repo's composition-test pilot; every other feature carries the harness too. In a `justchill.android.feature` module it is four lines of the module's own build file and one properties file: `testOptions.unitTests.isIncludeAndroidResources = true` in `android { }`, `testImplementation` of `androidx-ui-test-junit4` and `robolectric`, `debugImplementation` of `androidx-ui-test-manifest`, and `src/test/resources/robolectric.properties`. The manifest library goes on `debugImplementation` because its `ComponentActivity` must land in the merged debug manifest the unit tests read. Without the resources flag the Robolectric suites fail.

`src/test/resources/robolectric.properties` carries `sdk=35` and `qualifiers=w411dp-h891dp` once for the module, not a `@Config` per suite: Robolectric refuses SDK 36 on Java 17 (`Android SDK 36 requires Java 21`) and this project is on the 17 toolchain, and the fixed viewport keeps the same content composed regardless of the host's default device.

`AddLoanTypingTest` and `EditLoanTypingTest` type in the sheets over the real ViewModels and compare what is shown with what is stored.

New suites import `androidx.compose.ui.test.junit4.v2.createComposeRule`, never the deprecated `androidx.compose.ui.test.junit4.createComposeRule`: v2 composes on a `StandardTestDispatcher`, so work is queued and a test that needs it settled calls `waitForIdle()` or advances `mainClock`.

Adding the harness to another module: copy those four lines and the properties file, and nothing else. Check the suite really runs: the `testDebugUnitTest` XML counts the new tests and shows 0 skipped.

### Composing a nav entry against a real back stack

A `<feature>Entries` body needs no `NavDisplay`. `entryProvider { }` is a plain builder returning `(NavKey) -> NavEntry<NavKey>`, `NavEntry.Content()` is public, and `NavBackStack` has a public `vararg` constructor, so the real entry composes against real stack state. `bindings.tabStacks` is a `TabBackStacks` whose home tab holds that stack:

```kotlin
val backStack: NavBackStack<NavKey> = NavBackStack(HomeRoute, PersonLoansRoute(personKey = "ana torres"))
val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider { loanEntries(bindings) }
composeRule.setContent { EmmTheme { resolveEntry(backStack.last()).Content() } }
```

The assertion is then `backStack.toList()` after the click, so seed enough entries that each navigation verb leaves a different shape — a stack where `pop()` and `replaceAll(root)` both land on `[root]` cannot tell the two branches apart. `:feature:onboarding`'s `OnboardingEntriesTest` is the worked example.

The caveat: outside a `NavDisplay`, `LocalLifecycleOwner` is the Robolectric host activity, which is always RESUMED, so `AppNavigator`'s mid-transition guard is inert under this recipe and only `push`'s duplicate check survives. A suite meant to pin that guard needs a real `NavDisplay`.

## Koin and the graph

`loanModule` is declared here and binds the six ViewModels, nothing else. `:androidApp`'s `wiring/LoanWiring.kt` includes it and adds the loan use cases, and is the only file outside this module that binds anything of the ledger's; the repositories are bound in `:androidApp`'s `core/di/DataModule.kt`, the one module that sees `:core:database`. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Dates

`TodayFlow` decides the day, the injected `Clock` only ever supplies the time of day. Until a day is picked, both pads note on `TodayFlow`'s day at the clock's hour; one that Deshacer brought back starts with the record's own day, and keeps its hour. Editing composes the picked date with the record's **original** time of day. Writing the clock's day instead is the regression these tests exist for.

The ViewModel of a pad takes `Clock` and `TimeZone` as two parameters: a holder built in `loanModule` hides both from `AppGraphKoinTest`'s identity check, and a wrong zone saves a payment at the wrong hour.

## Interest

Stored in basis points, and written with no zeros at the end (`bpsToPercentText`): 7.5%, 7.25%, 10%. `percentTextToBps` does not clamp. `canChangeInterest` is the one rule of what can be typed: up to `:core:domain`'s `MAX_INTEREST_BPS`, two decimals and one separator, with a `%` or spaces around it only when they come with a number, as in a paste. The field refuses the rest whole, and `TypedInterest` says so only when it is a number above the limit, so a rate is never lowered in silence. Closing its sheet carries the text (ADR 032).

## The reader is never the other person

`namesTheReader` (`:core:domain`) says whether a name is "Tú". The Loan pad and the editor of a Loan refuse it in the state, under the name, and offer nobody stored that way, nor one that Deshacer brings back. A Loan already stored with "Tú" is real data: it opens, takes payments and every other change, and can be deleted. Its editor takes only the name it was stored with. Confirming carries the name the field shows.

## The wait to note another

`isWaitingUnderItsWords` says when the words are on screen, and `:core:presentation`'s `onceAlreadyNotedIsRead` counts the 1.5 s, starting over each time they come back. Both pads need `OnResumed` without a later `OnPaused`; in a test the ledgers' `openPad` sends it. The payment pad also needs no sheet open and its Loans read. The Loan pad needs its people read or unreadable and no sheet open but that of another person, which says the words too, whatever became of the people.

## The pads

- `LoanSaved` and `PaymentSaved` carry the `Undo` of the save, built in the ViewModel. It is null once the process died, and the message then offers no Deshacer.
- A tap on a person saves a Loan, and a button saves a payment. What is typed outlives the process (ADR 012): `SavedLoanDraft` and `SavedPaymentDraft` are each one `@Serializable` object under one key (`KeptDraft.kt`). A new field takes a default, so a draft saved before it still opens.
- The Loan pad opens without the people it could not read: `KnownPeople.Unread` offers Reintentar, and "another person" still saves. Reintentar goes back to `Loading` in both pads and keeps what is typed.
- A payment is noted against the Loans on screen. When they changed meanwhile, `LoansChangedMeanwhile` refuses it and the pad shows the new ones. While a save runs, the pad draws the Loans it was sent with (`shownLoans`), so its figures do not move as the rows land.
- After the process ends, the payment pad asks whether its draft was already noted and says so before the first tap (`tellIfItWasNotedBeforeDying`).
- `typedNote` is what the open sheet of the note shows, spaces included; `note` is what is stored, trimmed as the sheet closes. The `*NoteTypingTest` suites type in the sheet over the real ViewModels and compare what is shown with what is stored.
- `popFrom` leaves a pad only when it is the page on top. A save that ended off screen stays `Done`, and `OnResumed` sends its exit again. The pad collects `effect` with a plain `LaunchedEffect`: `OnResumed` already sends the exit again, and `EffectsWhenResumed` would deliver it twice.

## Editing a Loan or a payment

- `LoanEdits` and `PaymentEdits` hold only what differs from what is stored, and null means untouched, so a new read renews the rest.
- Every edit, save and delete is dropped while a write runs (`EditorWriting`), but what the sheets of the note, the interest and another person tell, because undo skips the rules of a field.
- A read that changes an untouched interest or note raises its count (`interestRewriteCount`, `noteRewriteCount`), and the open field takes the new text.
- Once leaving without saving is confirmed, the ViewModel ignores every intent (`isLeaving`), because the page still takes taps while it animates out. While the question is open (`isAskingToLeave`) it takes no save and no delete.
- A read that failed under the page leaves it as it was, and any intent starts it again once the intent is done: a save must compare what the reader saw, never what a new read just brought. After a refusal the page shows the new record and keeps what was typed.
- The use cases take the record that was shown and write nothing when the stored one differs (`LoansChangedMeanwhile`, told as `LoanOrPaymentWriteFailure.ChangedMeanwhile`).
- `Gone` is a record that no longer exists. The page does not say it while its own delete runs.
- The total of a Loan may not go under what was paid (`isBelowPaid`), and a payment may not go over what the other payments leave (`mostThatFits`).
- Deleting asks nothing: it deletes at once and offers Deshacer, a Loan with its payments.

## Payment request

Only the Lent direction has one. `PersonLoansUiState.paymentRequest` is null with nothing left to pay and after a failed read, because the amount may be old; an open request then closes (`withoutAStaleRequest`). While it is being changed, sending and copying carry the text of the field (ADR 032); otherwise they carry nothing and the message comes from the ledger. `isShareSheetOpen` drops a second tap, and `ScreenResumed` clears it.

## Reading

- Deudas and a Person's page each read both directions in one query, so their lists fail together. `ScreenShown` and `RetryClicked` start the read again only after it failed, and a failed read is told on the page, never as a message. With nothing to show the page goes back to `Loading`; old rows stay with their notice (`hasFailedRead`) until the read answers.
- `PersonLoansRoute` carries the name and the direction, so the page has its title before the read. The row to the other direction uses `replaceTop`, which takes the page's place, so Back leaves the Person.
