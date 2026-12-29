# :feature:account — CLAUDE.md

Con qué pagas: the Accounts, how many movements each has, and the sheet that adds, changes or deletes one. One ViewModel, `AccountsViewModel`, and one screen serve two routes: `AccountsRoute`, the page pushed from Ajustes, and `AddAccountRoute`, which `:androidApp` pushes from the capture forms and which closes when an Account is added. One package, `com.emm.justchill.feature.account`, in one source set (ADR 025 Decision 7). `checkComposeFreeViewModels` keeps Compose out of `*ViewModel.kt` and `*UiState.kt`, and out of no other file.

`justchill.android.feature`, which brings `:core:domain`, `:core:presentation`, `:core:ui`, Koin, the lifecycle ViewModel, navigation3-runtime and serialization, and `:core:testing` to the tests. The build file adds the composition-test harness of `:feature:loan`'s `## Composition tests`, one library of its own, `androidx-material-icons-extended`, for the account type glyphs, and a `compose_stability.conf` declaring `com.emm.justchill.**` stable, because the state carries `Account`, a `:core:domain` type, unstable without it.

## DI and navigation

- `accountModule` exposes the ViewModel and nothing else. `:androidApp`'s `wiring/AccountWiring.kt` `includes` it and binds the three use cases, because a use case is not the feature's to own.
- `AccountRoutes.kt` holds both routes, `@Serializable`, plus `accountRoutes`, the registry `:androidApp`'s `RouteSerializationTest` unions. A new route lands in both or it is never round-tripped.

## Feature gotchas

- No screen shows an Account's balance or Net: it has no opening balance to add up from.
- `AccountsViewModel` takes five constructor parameters and review holds it to six: a datum joins through the query or an existing flow before it earns a new parameter.
- An account carries no colour: its row shows the icon of its type in `textPrimary`, on a neutral plate. `AccountTypeLook.kt` holds the order, icons and labels of the types.
- A failed read is a state of the page (`AccountsPage`), never a message. The accounts and their counts are one read; `ScreenShown` and `RetryClicked` start it again only after it failed. While they load the page claims nothing, not even that there are none.
- `AccountsUiState.deletion` says whether the open Account can go, and `DeleteAccountUseCase` decides again on the write.
- While the editor writes, the ViewModel ignores every intent of the editor except `NameChanged`, because the copy follows the field and what is written is the name that came with `SaveClicked` (ADR 032). So the sheet is there to say how the write ended: a failure is `AccountEditorUi.problem`, drawn in the sheet.
- The suggestions and their chips are shared with the pad's sheet (`:core:presentation`'s `suggestionsMissingFrom`, `:core:ui`'s `AccountSuggestionChips`). One is not offered while an Account has its name.
- Adding one moves the chips and the rows, and so does the line of a failed add as it comes and goes, so the page takes `:core:ui`'s `ignoreDoubleTapAcrossPages` with both: the second tap of a double tap presses nothing that came under the finger. Each chip keeps its own node (`key`), or a finger already down would press the chip that takes its place. Two chips tapped in two places add both, even while the first is being written, and `AccountAdded` is sent once, after the last; when either fails it is not sent, so `AddAccountRoute` stays open to say so.

## Testing

`./gradlew :feature:account:testDebugUnitTest`. `AccountsViewModelTest` uses `FakeAccounts` and `FakeMovements`; `AccountsUiStateTest`, `AccountsCopyTest` and `AccountTypeColumnsTest` need no Compose either. `AccountsScreenTest`, `AccountNameTypingTest`, `QuickTapsOnTheChipsTest` and `AccountsScreenFitTest` compose on Robolectric; the second types in the sheet over the real ViewModel and compares what is shown with what is stored, the third taps the chips over the real ViewModel, and the last checks that no text of the page or the sheet is cut at 360x640dp and font scale 1.3 in both themes.
