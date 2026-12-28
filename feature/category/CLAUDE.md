# :feature:category — CLAUDE.md

Categories: the list with its edit and delete dialogs, the create screen with the icon and colour pickers and the preview, and the two routes the host pushes. Extracted by ADR 015's wave 7 (#119). One package, `com.emm.justchill.feature.category`, in one source set: the two ViewModels, their `UiState` / `Intent` / `Effect` with the derived rows and copy (`CategoryRowUi`, the delete message, the save label) and `categoryModule`, and beside them the screens, the list rows, the pickers, `CategoryIconTag`, the `@Serializable` routes, `categoryRoutes` and `categoryEntries`. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, so keeping Compose out of `CategoryRowUi` and the `Intent` / `Effect` files is on the reviewer.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`, which the plugin does not declare and the screens import. Depends on `:core:domain`, `:core:presentation` and `:core:ui`, with `:core:testing` for its tests, and nothing else. `compose_stability.conf` declares `com.emm.justchill.**` stable so the `:core:domain` values the screens take are not treated as unstable; the build file wires it, and losing that line fails nothing.

## What lives where

- `CategoryRoutes.kt` — `CategoriesListRoute` and `CategoryRoute`, both `@Serializable` over `:core:ui`'s `AppRoute`, and `categoryRoutes`, the registry `:androidApp`'s `RouteSerializationTest` concatenates. A route missing from it is never round-tripped, so it crashes on process-death restore and nowhere else.
- `CategoryEntries.kt` — `categoryEntries(bindings)`. Each entry body calls `rememberAppNavigator(bindings.tabStacks)` itself: hoisting it would read the Activity's lifecycle owner instead of nav3's per-scene one and silently drop the mid-transition guard.
- `CategoryModule.kt` — `categoryModule`, the two ViewModels and nothing else. The use cases are bound in `:androidApp`'s `wiring/CategoryWiring.kt`, which `includes` it.
- `CategoryIconTag.kt` — the grey icon and the `CategoryTag` of a category. The list rows and the form's preview both draw it, so the preview cannot drift from the list.

## Gotchas

- `AddCategoryViewModel` takes `initialType` and `initialName` as Koin parameters, so it is a `viewModel { parameters -> }` block, never `viewModelOf`. The entry passes them with `parametersOf(key.initialType, key.initialName)`.
- Saving with `propagateToTransaction` calls `AppNavigator.popToCapture()`, which pops to whatever implements `:core:ui`'s `CaptureRoute` and returns it. The feature never names a transaction route, and the created category reaches the capture screen through `bindings.results.createdCategory`, addressed to that route, not through the back stack.
- A form opened to capture a movement (`propagateToTransaction`) hides "Tipo" (`isTypeFixed`): a category of the other type would not go to that movement.
- Write `""`, never a `String.Empty` extension; that one is gone.
- The edit dialog (`EditCategoryDialog.kt`) and the delete one (`CategoriesScreen.kt`) are built on `:core:ui`'s `EmmDialog` atom (#194), general enough for another feature's confirmation dialog to reuse.
- `CategoriesUiState.isLoaded` is false until the categories and their counts are read. Until then the page is its bar alone, or its bar and `UnreadCategoriesCallout` once the read has failed (`isUnreadable`).
- A rename that fails is `failureMessage` on the edit in `UiState`, drawn as the name field's error; while it saves, the ViewModel ignores a dismissal and a delete, so the dialog is there to say how it ended. A read that fails under the edit dialog is the page's: the ViewModel keeps it and tells it once when the dialog closes, and if the delete dialog follows, when that one closes.
- `ColorGrid` offers each colour as a tag that carries its name, with a check on the chosen one, so no colour is told apart by hue alone.

## Testing

`./gradlew :feature:category:testDebugUnitTest`, which the gate runs. `DeleteCategoryCopyTest` pins `CategoriesUiState.pendingDeleteMessage`, including the zero-movement branch that stops a harmless cleanup from reading as a history wipe. `MainDispatcherRule` comes from `:core:testing` when a ViewModel test here touches `viewModelScope`; the Koin graph and route serialization suites stay in `:androidApp`.

Four suites compose on Robolectric. `EditCategoryFieldsTest` renders the edit dialog's body, not the dialog: a text field inside a platform-width `Dialog` lays out there without end until the heap runs out. `CategoryRowsTest` pins what a row says and that a long name gives way to its count; `AddCategoryScreenTest` pins the placeholder of the form's preview, its type, icons, colours and Done key; `CategoriesScreenTest` is below. Their harness is `:feature:loan`'s `## Composition tests` recipe: four lines of this module's build file, `isIncludeAndroidResources` among them, and `src/test/resources/robolectric.properties`. Without that flag every one of them fails. `CategoriesScreenTest` renders `CategoriesScreen` inside `EmmTheme` and pins the empty-state `FilledCta` the #267 swap produced: "Crear categoría" exists with a click action, announces `Role.Button`, invokes `onAddCategory` exactly once, and spans the root width less twice `spacing.s5` — `371.dp` at the module's fixed `w411dp` viewport, since `FilledCta.fillMaxWidth()` fills `EmptyState`'s own `spacing.s5` horizontal padding. With one category, the CTA is gone and the top-bar `IconBtn` ("Nueva categoría") still renders.
