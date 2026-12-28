# :feature:account — CLAUDE.md

Accounts: the month list, create, edit, delete, and the Loan balance row that sits under them. One package, `com.emm.justchill.feature.account`, in one source set (ADR 025 Decision 7): `src/main` holds the two ViewModels, their `UiState` / `Intent` / `Effect`, `AccountMonthUi`, `accountModule`, the screens, `AccountPalette`, the `@Serializable` routes, `accountRoutes` and `accountEntries`. `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

`justchill.android.feature`, which brings `:core:domain`, `:core:presentation`, `:core:ui`, Koin, the lifecycle ViewModel, navigation3-runtime and serialization, and `:core:testing` to the tests. The build file adds the composition-test harness of `:feature:loan`'s `## Composition tests`, one library of its own, `androidx-material-icons-extended`, for the account type glyphs, and a `compose_stability.conf` declaring `com.emm.justchill.**` stable, because `AccountsUiState` and `AccountMonthUi` carry `:core:domain` types (`Account`, `YearMonth`), which are unstable without it.

## DI and navigation

- `accountModule` exposes the two ViewModels and nothing else. `:androidApp`'s `wiring/AccountWiring.kt` `includes` it and binds the three use cases, because a use case is not the feature's to own.
- `AccountRoutes.kt` holds `AccountsRoute` and `AddAccountRoute`, both `@Serializable`, plus `accountRoutes`, the registry `:androidApp`'s `RouteSerializationTest` unions. A new route lands in both or it is never round-tripped.
- `accountEntries` takes `onOpenLoans: (AppNavigator) -> Unit`; `:androidApp` supplies the push, since the Loans feature is not this module's to import. `LoansSection` is the only caller, and it is mounted once the month's read ends, whether it succeeded, failed or found an empty ledger: gated on the ledger having data, it could never lead to the first loan.

## Feature gotchas

- No screen shows an account balance. Accounts have no opening balance, so `AccountMonthUi.net` is a month-scoped net and the row says so.
- An account carries no colour: its row shows the type icon in grey (`.claude/rules/ui-components.md`, icons are never tinted). `AccountPalette.kt` here holds the type icon and label maps and nothing else.
- `isLoaded` is false until the accounts and the month's movements are read, and `LoansTotalUi.isLoaded` until the loans are. Until then the page claims nothing: no figure, no empty state. After a failed read of the month (`hasReadFailed`) each account names the month its figure is from. A part that failed and was never loaded is `isUnreadable`: the page says so in `UnreadAccountsCallout`, or in the second line of the loans row when only the loans failed.
- The ViewModel outlives a tab change, so the entry sends `ScreenVisibilityChanged`: a return reads again only the part whose `hasReadFailed` is up, and only if no read of it is running. A read that fails while the tab is hidden sends no `ShowReadError`, and one held under another screen is never shown later.
- A rename that fails is `failureMessage` on the edit in `UiState`, drawn as the name field's error; while it saves, the ViewModel ignores a dismissal, so the dialog is there to say how it ended. A read that fails under the edit dialog is the page's: the ViewModel keeps it and tells it once when the dialog closes, or drops it if the page is hidden first, because a return reads again.
- Delete refuses while the account still has live transactions (`AccountHasTransactions`); the confirm dialog warns about them.
- `AccountsViewModel` takes six constructor parameters, the ceiling review holds it to: a new datum needs a join through the query or an existing flow, never a seventh parameter.
- The month comes from the injected `TodayFlow`, never a hand-written `today()`.

## Testing

`./gradlew :feature:account:testDebugUnitTest`. `AccountsViewModelTest` uses MockK with `MainDispatcherRule` and `FakeTodayFlow` from `:core:testing`; `AccountRowToneTest`, `LoansSectionToneTest` and `AccountsCopyTest` are plain `kotlin.test` over the pure functions next to the screens. `AccountRowTest`, `AccountMetaFitTest`, `AccountsRowLayoutTest`, `AccountsScreenTest`, `EditAccountFieldsTest` and `AddAccountContentTest` compose on Robolectric. `EditAccountFieldsTest` renders the dialog's body, not the dialog: on Robolectric a text field inside a platform-width `Dialog` lays out without end until the heap runs out.
