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
- A failed read is a state of the page (`AccountsPage`), never a message. The accounts and their counts are one read; `ScreenShown` and `RetryClicked` start it again only after it failed. With nothing to show the page goes back to `Loading`; old accounts stay with their notice (`hasFailedRead`) until the read answers. While they load the page claims nothing, not even that there are none.
- `AccountsUiState.deletion` says whether the open Account can go, and `DeleteAccountUseCase` decides again on the write.
- While the editor writes, the ViewModel ignores every intent of the editor except `NameChanged`, because the copy follows the field and what is written is the name that came with `SaveClicked` (ADR 032). So the sheet is there to say how the write ended: a failure is `AccountEditorUi.problem`, drawn in the sheet.
- The suggestions and their chips are shared with the pad's sheet (`:core:presentation`'s `suggestionsMissingFrom`, `:core:ui`'s `AccountSuggestionChips`). One is not offered while an Account has its name, except one added in this visit: its chip stays where it was, disabled and with a check, until the page opens again.
- A tap on a chip moves no chip, because the next finger is already on its way to another one. So an Account added with a chip goes under the chips, in "Recién agregadas" (`AccountsUiState.justAdded`), and not to the list above them. A page that opened empty keeps its chips in place too: the check on the chip and the first sentence, now "Listo, ya puedes anotar con qué pagaste.", are the news. `SuggestionAddUi.settled` sends those Accounts to the list on `ScreenShown` and when the editor writes: a sheet covers the page then, and a deletion could leave the list above empty. The page keeps `:core:ui`'s `ignoreDoubleTapAcrossPages` for the second tap of a double tap. Two chips tapped in two places add both, even while the first is being written, and `AccountAdded` is sent once, after the last, with its id, which `AddAccountRoute` hands to the form that asked (`bindings.results.createdAccount`); when either fails it is not sent, so `AddAccountRoute` stays open to say so.

## Testing

`./gradlew :feature:account:testDebugUnitTest`. `AccountsViewModelTest` uses `FakeAccounts` and `FakeMovements`; `AccountsUiStateTest`, `AccountsCopyTest` and `AccountTypeColumnsTest` need no Compose either. `AccountsScreenTest`, `AccountNameTypingTest`, `QuickTapsOnTheChipsTest` and `AccountsScreenFitTest` compose on Robolectric; the second types in the sheet over the real ViewModel and compares what is shown with what is stored, the third taps the chips over the real ViewModel, and the last checks that no text of the page or the sheet is cut at 360x640dp and font scales 1.3 and 2.0 in both themes, and that the first account added on the empty page moves no chip.
