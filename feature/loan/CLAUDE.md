# :feature:loan — CLAUDE.md

The informal-loan ledger: Deudas, the list of people, a person's loans, a loan's detail with its payments, and the add/edit loan form. Deudas is in the package `loans/`; the other screens are at the root, `com.emm.justchill.feature.loan`. One source set: the four ViewModels, their `UiState` / `Intent` / `Effect`, `loanModule`, the Compose-free models they build (`LoanRowUi`, `LoanPaymentRowUi`, `LoanSummaryUi`, `PersonTotalsUi`, `LoanPaymentFormUi`, `PaymentMethodUi`, `InterestPercent`, the `LoanFormSheet` and `PaymentSheet` enums), and beside them the screens, sheets, dialogs, the `@Serializable` routes, `loanRoutes` and `loanEntries`. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, so keeping Compose out of the other models is on the reviewer.

`justchill.android.feature`, plus `kotlinx-coroutines-core`, `kotlinx-datetime`, `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. `compose_stability.conf` is wired in this build file; losing that line fails nothing and turns the domain types the screens take unstable. Depends on `:core:ui`, `:core:presentation` and `:core:domain`, with `:core:testing` for its tests, and nothing else; `checkModuleBoundaries` fails the gate on any other edge.

`./gradlew :feature:loan:testDebugUnitTest`, which the gate runs. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`.

## Composition tests

This module is the repo's composition-test pilot; every other feature carries the harness too. In a `justchill.android.feature` module it is four lines of the module's own build file and one properties file: `testOptions.unitTests.isIncludeAndroidResources = true` in `android { }`, `testImplementation` of `androidx-ui-test-junit4` and `robolectric`, `debugImplementation` of `androidx-ui-test-manifest`, and `src/test/resources/robolectric.properties`. The manifest library goes on `debugImplementation` because its `ComponentActivity` must land in the merged debug manifest the unit tests read. Without the resources flag the Robolectric suites fail.

`LoanDetailScreenTest` renders `LoanDetailScreen` inside `EmmTheme` with a recording `onIntent` and pins what the ViewModel suite cannot see: the top-bar actions exist by content description and carry a click action (share, only with money left to pay, then edit and delete), the `Abonos` header renders, the `Registrar abono` CTA renders and clicks through to `OnAddPaymentClick`, and each top-bar click records `OnPaymentRequestClick` / `OnEditLoanClick` / `OnDeleteLoanClick`. A settled summary (`remainingCents = 0L`) asserts the CTA **keeps** its click action and is not enabled: `clickable(enabled = false)` leaves `SemanticsActions.OnClick` in place and adds `disabled()` (#243).

`src/test/resources/robolectric.properties` carries `sdk=35` and `qualifiers=w411dp-h891dp` once for the module, not a `@Config` per suite: Robolectric refuses SDK 36 on Java 17 (`Android SDK 36 requires Java 21`) and this project is on the 17 toolchain, and the fixed viewport keeps the header and the CTA composed regardless of the host's default device.

New suites import `androidx.compose.ui.test.junit4.v2.createComposeRule`, never the deprecated `androidx.compose.ui.test.junit4.createComposeRule`: v2 composes on a `StandardTestDispatcher`, so work is queued and a test that needs it settled calls `waitForIdle()` or advances `mainClock`.

Adding the harness to another module: copy those four lines and the properties file, and nothing else. Check the suite really runs: the `testDebugUnitTest` XML counts the new tests and shows 0 skipped.

### Composing a nav entry against a real back stack

A `<feature>Entries` body needs no `NavDisplay`. `entryProvider { }` is a plain builder returning `(NavKey) -> NavEntry<NavKey>`, `NavEntry.Content()` is public, and `NavBackStack` has a public `vararg` constructor, so the real entry composes against real stack state. `bindings.tabStacks` is a `TabBackStacks` whose home tab holds that stack:

```kotlin
val backStack: NavBackStack<NavKey> = NavBackStack(HomeRoute, DetailRoute, ManifestoRoute())
val resolveEntry: (NavKey) -> NavEntry<NavKey> = entryProvider { onboardingEntries(bindings, HomeRoute, onFirstLaunchSeen) }
composeRule.setContent { EmmTheme { resolveEntry(backStack.last()).Content() } }
```

The assertion is then `backStack.toList()` after the click, so seed enough entries that each navigation verb leaves a different shape — a stack where `pop()` and `replaceAll(root)` both land on `[root]` cannot tell the two branches apart. `:feature:onboarding`'s `OnboardingEntriesTest` is the worked example.

The caveat: outside a `NavDisplay`, `LocalLifecycleOwner` is the Robolectric host activity, which is always RESUMED, so `AppNavigator`'s mid-transition guard is inert under this recipe and only `push`'s duplicate check survives. A suite meant to pin that guard needs a real `NavDisplay`.

## Koin and the graph

`loanModule` is declared here and binds the four ViewModels, nothing else. `:androidApp`'s `wiring/LoanWiring.kt` includes it and adds the seven loan use cases, and is the only file outside this module that binds anything of the ledger's; the repositories are bound in `:androidApp`'s `core/di/DataModule.kt`, the one module that sees `:core:database`. Every ViewModel here is listed in `AppGraphKoinTest`'s `EXPECTED_VIEW_MODELS`.

## Dates

`TodayFlow` decides the day, the injected `Clock` only ever supplies the time of day. Both payment sheets open on `TodayFlow`'s day, a new loan is lent on `TodayFlow`'s day at the clock's hour, and editing a payment composes the newly picked date with the payment's **original** time of day. Writing the clock's day instead is the regression these tests exist for.

`LoanDetailViewModel` takes `Clock` and `TimeZone` as two parameters: a holder built in `loanModule` hides both from `AppGraphKoinTest`'s identity check, and a wrong zone saves a payment at the wrong hour.

## Interest

Stored in basis points. `percentTextToBps` deliberately does not clamp: `MAX_INTEREST_BPS` in `:core:domain` is the one place an out-of-range rate is rejected, so a clamp here would silently accept what the domain means to refuse. `sanitizeInterestPercentInput` drops exactly the keystrokes the parser would discard — decimals past two, separators past the first — so the field never shows text it does not parse.

## Payments

- The sheet's amount ceiling is the loan's remaining; while editing a payment it is remaining **plus** that payment's own amount, because the edit replaces it rather than adding to it. While the page is outdated the sheet has no ceiling (`remainingCents` is null), and the use case is what refuses.
- Every confirm intent is idempotent while in flight. `OnDeleteLoanConfirm`, `OnDeletePaymentConfirm`, `OnPaymentConfirm` and `Save` dispatched twice before the first resolves call their use case once.
- A loan that disappears from `byId` emits `LoanDeleted`, never a blank page, and a soft delete that re-emits null emits it only once.
- Remaining follows the repository flow after a payment edit or delete; only after a failed read does the write start the read again.
- A payment that fails to save is `LoanPaymentFormUi.failureMessage`, drawn in the sheet, because the page's snackbar is behind it; a new try and any edit clear it, and with no sheet open it is `ShowError`. `failureCount` makes the same words twice two announcements: a retry can fail within one frame, and TalkBack would hear no change.
- A read that fails under the payment sheet is not the form's: the ViewModel keeps it, and the page says it once, as `ShowReadError`, when the sheet closes, unless a new read has started first.

## Payment request

`paymentRequest` is null, and the share button is not drawn, with nothing left to pay. `shareablePaymentRequest` is also null while the page is outdated: the button stays, disabled, because the amount may be old. The message quotes only a one-line note that titles the page. `isShareSheetOpen` drops a second tap, and `ScreenResumed` clears it.

## Pages

- Deudas reads both directions in one query, through `PersonBalanceRepository`, so its lists fail together. `LoansUiState.page` (`LoansPageUi`) is what the screen draws. It reads again on `ScreenShown` and `RetryClicked`, only after a failure, and tells a failed read on the page, never as a message. A row for borrowed money cannot be pressed until the Person's page shows it (`PersonRowUi.canOpen`).
- On a person's page `isLoaded` is false until the read succeeds, and only then can it say it is empty. `PersonLoansRoute` carries the name, so the page has its title before the read. A loan's `summary` is null until it is read, and until then the page is its bar alone. On a person's page and a loan's `isUnreadable` is a read that failed with nothing loaded, and adds `UnreadLoansCallout`.
- `isOutdated` is a read that failed on a page that was loaded, and draws `OutdatedLoansCallout` between the title and the figures. Both pages read again on return (`ScreenVisibilityChanged`), a loan's page also after a payment is written, only if the last read failed and none is running. On a loan's page a new read drops `untoldReadFailure`: it tells its own failure. A read that fails while the page is hidden sends no message: the notice alone tells it.
- `LoanSummaryUi.title` is the note up to `LONGEST_NOTE_AS_TITLE`, else "Préstamo a" and the name; `showsPerson` and `showsNote` say which property carries the other.
- A person's "Total a pagar" sums `Loan.totalDue` and shows only when it differs from what was lent. Without it, Te debe, Prestado and Pagado do not add up once a loan has interest.

## Tone

Positive remaining takes `success`, a settled balance takes the muted step, and an unsettled non-positive remaining stays monochrome. This is the person's page: `PersonTotalsUi.balance` is a `PersonBalanceUi`, which carries the tone as `PersonRemainingTone`, set by its `toUi` in `:core:presentation`'s `core/presentation/loan/` (`PersonBalanceUiTest` pins the three). In Deudas the amounts are neutral, under the name of their direction.
