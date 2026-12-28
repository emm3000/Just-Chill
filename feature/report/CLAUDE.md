# :feature:report — CLAUDE.md

The month Report (ADR 015, wave 7): `ReportViewModel` with its `UiState` / `Intent` / `Effect`, the `CategoryShare`, `MonthlyBarItem`, `TopCategoryItem` and `TrendsUiData` presentation models with their mappers, the share text formatter, `ReportScreen` and its `components/`, `ReportRoute` and `reportEntries`. `reportModule` in `di/` binds the ViewModel and nothing else; the five report use cases are bound in `:androidApp`'s `wiring/ReportWiring.kt`.

One source set under `com.emm.justchill.feature.report`: `ReportViewModel`, its `UiState` / `Intent` / `Effect` and the Compose-free files they import (`ReportTab`, `CategoryShare`, `MonthlyBarItem`, `TopCategoryItem`, `TrendsUiData`, `MonthSentence`, `SavingsSentence`, `BarFraction`, `ReportMappers`, `ReportShareFormatter`, `ReportCopy`, `ReportAmountFormat`, `ComparisonPercentLabel`) sit beside `ReportScreen`, the `@Serializable` `ReportRoute`, `reportRoutes` and `reportEntries`; `components/` holds the screen's pieces and `di/` holds `reportModule`. `checkComposeFreeViewModels` reads only `*ViewModel.kt` and `*UiState.kt`, so keeping Compose out of the other files is on the reviewer.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. It depends on `:core:domain`, `:core:presentation` and `:core:ui`, with `:core:testing` for its tests, and nothing else — `checkModuleBoundaries` holds that edge, so no other feature and no `:androidApp`.

## Screens

- The screen owns income, spend and savings rate for a month; the transaction list is another feature's number. Before adding a section, find the owner.
- The page (ADR 026) opens with the month as its title; on Tendencias the title is the window, "Últimos 6 meses", because those figures do not follow the browsed month. The month's page has one callout, and `monthSentence` writes it: the total first, then the exact difference with the month before. Tendencias has none.
- `accentInk` marks the calendar's current month, in both charts, and never the browsed one: `MonthlyBarItem.isCurrentMonth` comes from `TodayFlow`. The monthly bars reuse the trends window, so they always end today.
- `BarRows` draws the categories, and the months too when an amount is wider than its column. Its rows share one arrangement, picked from the widest name and amount, so the bars start and end together: the bar goes below before a name is cut, then the figures do.
- On "Entró vs salió" the income bar is hollow and the spend bar is filled, so the pair reads without colour.
- A period with no income has no savings rate: `savingsRatePercent` is null and every text says so. The rate rounds down, so a deficit never reads 0%.
- `danger` on `SavingsRateSection`'s deficit rate is deliberate: a deficit is a broken state, not an amount. The change beside it and `ComparisonValue`'s unfavourable delta are comparisons and stay `AmountTone.Neutral`.
- `compose_stability.conf` declares `com.emm.justchill.**` stable, so a `Money` or a `YearMonth` crossing from `:core:domain` still skips recomposition.

## State

- The browsed month, the type and the figures change together, when the load settles: `requestedMonth` and `requestedType` hold what was asked for, a newer request cancels the older load, and a failed one returns to the month on screen. `isLoaded` is false until the first load, and the month's page shows no figure before it.
- `TrendsUiData.isLoaded` is false until a trends load succeeds, and again when the calendar month changes. Meanwhile Tendencias shows only its title, its tabs and a disabled share button and cannot be shared. A failed reload in the same month keeps the last figures.
- The browsed month never follows a midnight rollover: a rollover only corrects `isCurrentMonth` and the trends window (`ReportViewModelTest` pins it).
- The report is loaded, not collected, and the ViewModel outlives a visit to another tab: `ReportIntent.ScreenShown`, sent by the entry each time the screen is shown, re-reads the month and the trends, and is also the first load. Without it a movement saved from another tab is missing here.
- `TodayFlow.today()` is the one way the ViewModel derives the date, and `TRENDS_WINDOW_MONTHS` is the window every trends read shares.
- Cross-feature navigation arrives as `onAddTransaction: (AppNavigator) -> Unit`, which `:androidApp` supplies; sharing goes out through `bindings.platform.onShareText`. The navigator handed over is the one the entry body remembered, so the host's push keeps nav3's per-scene lifecycle owner and the mid-transition guard with it.

## Testing

`./gradlew :feature:report:testDebugUnitTest`, which the gate runs. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`; the real `ClockTodayFlow` hangs `runTest`, because its self-rescheduling `delay` shares the scheduler and `advanceUntilIdle()` never returns.

The module runs five composition suites, `ReportHeaderTest`, `ReportBarsTest`, `ComparisonValueTest`, `TrendsFirstLoadTest` and `SavingsRateSectionTest`, on `feature/loan/CLAUDE.md` "## Composition tests" (its four build-file lines and `src/test/resources/robolectric.properties`, nothing else).

- `ReportHeaderTest` pins that the header's share button ends on the 16dp content column. The button at the foot of the page has the same words as text, not as a content description, so the matcher finds one node.
- `ReportBarsTest` pins what TalkBack hears for a month's bar, a pair and a category, and that the label and the figures drawn beside a bar are not read a second time.
- `ComparisonValueTest` pins that TalkBack gets the description `ReportUiState` carries and that a null direction still renders; the copy lives in `ComparisonPercentLabel.kt`'s `comparisonValueDescription` ("Subió", "Bajó", "Sin cambio, 0%"), pinned with the 999 cap by `ComparisonPercentLabelTest`. Direction follows the sign of `absoluteDelta`, never the rounded percent.
