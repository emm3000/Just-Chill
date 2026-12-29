# :feature:category — CLAUDE.md

Categorías: the list by type with how many movements each has, the page that adds one and the page that edits or deletes one. One source set under `com.emm.justchill.feature.category`: a package per screen, `categories/`, `addcategory/` and `editcategory/`, `form/` for what the last two share, and at the root the `@Serializable` routes, `categoryRoutes`, `categoryEntries` and `categoryModule`. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, so keeping Compose out of the models they hold (`CategoryFormUi`, `WriteAttempt`, `CategoriesPageUi`, `EditCategoryPage`) and of the `Intent` / `Effect` files is on the reviewer.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`, which the plugin does not declare and the screens import. Depends on `:core:domain`, `:core:presentation` and `:core:ui`, with `:core:testing` for its tests, and nothing else. `compose_stability.conf` declares `com.emm.justchill.**` stable so the `:core:domain` values the screens take are not treated as unstable; the build file wires it, and losing that line fails nothing.

## DI and navigation

- `CategoryRoutes.kt` holds `CategoriesListRoute`, `CategoryRoute` and `EditCategoryRoute`, and `categoryRoutes`, the registry `:androidApp`'s `RouteSerializationTest` concatenates. A route missing from it is never round-tripped, so it crashes on process-death restore and nowhere else.
- Each entry of `categoryEntries` calls `rememberAppNavigator(bindings.tabStacks)` in its own body: hoisting it would read the Activity's lifecycle owner instead of nav3's per-scene one and silently drop the mid-transition guard.
- `categoryModule` binds the three ViewModels and nothing else. The use cases are bound in `:androidApp`'s `wiring/CategoryWiring.kt`, which `includes` it. `AddCategoryViewModel` and `EditCategoryViewModel` take Koin parameters, so each is a `viewModel { parameters -> }` block, never `viewModelOf`.
- `CategoryRoute.forMovement` says that a movement waits for the Category, and its `cents` the amount the button promises, null when the pad has none. Saving with it calls `AppNavigator.popToFormAwaitingResult()`, which pops to whatever implements `:core:ui`'s `FormAwaitingResultRoute` and returns it. The feature never names a transaction route, and the created category reaches the capture screen through `bindings.results.createdCategory`, addressed to that route, not through the back stack.
- The taps of Categorías that open a page are `dropUnlessResumed` (`TapWhileCategoriasLeavesTest` in `:androidApp`).

## Feature gotchas

- The type of a Category is chosen by where it is created, `CategoryRoute.initialType`, and never changes: no form offers it.
- `CategoryFormUi` holds what is stored in `start` and only what the user changed in `draft`, so a read that arrives while the form is open renews the first and keeps the second. A read that changes a name nobody typed raises `rewriteCount`, and the field takes the new one.
- `WriteAttempt` stays running after a write that worked, until the page leaves, so a second tap writes nothing. While it runs the fields refuse what is typed, no tap changes the form (a colour, a drawing, opening or closing the search), and Back does nothing. The copy of the name still follows its field, because undo skips the field's rules (ADR 032). `failureCount` makes the same words twice two announcements.
- Leaving with changes asks first (`LeaveUnsavedSheet`). Back carries the name its field shows, as the save does, because the copy can be a frame late. Once it is confirmed, the ViewModel ignores every intent (`isLeaving`). No save starts while a question is open.
- `EditCategoryPage.Gone` is a Category that no longer exists, whether a read or the save found it out. While it is being deleted the page stays `Editing`, so it does not say so on its way out.
- A failed read is a state of the page, never a message. `ScreenShown` and `RetryClicked` start the list's read again only after it failed. With nothing to show the page goes back to `Loading`; old rows stay with their notice (`hasFailedRead`) until the read answers.
- The question before a delete says how many movements are left without a Category, or that none is, so a harmless cleanup does not read as losing history (`DeleteCategorySheet.kt`).
- Each colour carries its name for TalkBack and a ring on the chosen one, so none is told apart by hue alone.

## Testing

`./gradlew :feature:category:testDebugUnitTest`, which the gate runs. `MainDispatcherRule` comes from `:core:testing`; the Koin graph and route serialization suites stay in `:androidApp`.

The suites that compose, on Robolectric, follow `:feature:loan`'s `## Composition tests` recipe. `CategoryScreensFitTest` draws the states of the three screens and checks that no text is cut; a new state goes there. `EditedNameTypingTest` and `NewNameTypingTest` type on the page over the real ViewModel and compare what is shown with what is stored.
