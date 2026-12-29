# :feature:home — CLAUDE.md

Inicio, the page that answers "how am I doing this month" (ADR 028 Decisions 1 and 2): what was spent, the comparison with the month before, the month as a line, what came in with the difference, and the days of the Month with their movements; and Buscar, the page its magnifier opens. `HomeViewModel` with its `UiState` and `Intent`, `HomeScreen`, the `@Serializable` `HomeRoute`, `homeRoutes`, `homeEntries` and `homeModule`, which binds the two ViewModels and nothing else. Neither has effects: a failed read is said on the page.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. No route, entry or Koin module of this feature is wired in `:androidApp` until Inicio takes the place of Movimientos (#904). `HomeRoute` is a plain `AppRoute` until then, because `BottomBarRoute` marks the tab roots.

Two packages. `com.emm.justchill.feature.home` is Inicio: the Compose-free half sits at its root beside the screen: `HomePage` and `buildHomePage`, `MonthAnswer` and `LineReference`, `buildMonthAnswer`, `MonthDayUi` and `DayTransactionUi`, the sentences (`MonthAnswerCopy.kt`, `MonthSheetCopy.kt`) and the geometry (`MonthLineShape.kt`, `ChartScale`, `SmoothCurve.kt`, `SideOfDot.kt`). `components/` draws them. `search/` is Buscar, laid out the same way.

## The answer

- The figure is `MonthByDay.spend` and the line is `runningSpendUntil(today)`, so a movement dated after today is in the first and not in the second. TalkBack's sentence names the line's amount and its day.
- `LineReference` holds the one reference the line has. In the current Month, the month before is compared only when the ledger already existed a month ago: its first movement, spend or income, is dated on or before the same day of that month, or its last day when it is shorter. Reporte follows the same rule. A month before with nothing spent in the days drawn is still compared, and neither its line nor its name is drawn.
- A closed Month is compared whole against whole, when the ledger already existed in the month before.
- On the first day of the ledger the line is a dot: the state holds while every movement is dated today, and from the next day on there is a line. The whole page comes from one read, `MonthLedgerRepository.observe(month)`: the rows of the Month and the one before, with the first and the last day of the ledger. Read apart, the age of the ledger arrives before the rows and flashes a comparison (`a ledger that grows is not compared before its rows arrive`).
- The pair of amounts appears in a month where something came in. Without income, "Diferencia" would be the figure again with a minus.
- A longer month before is drawn up to the last day this month has. In the current Month those are the days `spendDifferenceUntil` counts; in a closed one the last point carries the spend of the days left out, so the line ends at the total that is compared.
- Today comes from `TodayFlow` inside the read, so at midnight the month, the line and the comparison change together.
- A failed read over a month on screen keeps it, under `OutdatedRowsNotice`. Reintentar and coming back to the page read again. While they do, the failure stays on the page with its button busy.

## The line

- `monthLineShape` returns points in the pixels of a `ChartFrame`; `MonthLine` only strokes them. The curve is monotone, so it never dips between two days nor passes a total.
- The name of the month before is in the axis row, under the canvas, so no line can meet it.
- `MonthLineFrame.kt`, `MonthPage.kt` and `StartOfLineLabel.kt` hold the measures of the drawing. They are off `EmmSpacing` because they belong to the drawing and not to the layout, as `ShortestWeek` is in `MonthCalendar.kt`.
- `HalvesOrStack` puts the two amounts one under the other when one does not fit in its half: `FlowRow` with weights cut an amount of seven digits at font scale 1.3.

## The days

- A day's total is what was spent, so the days add up to the figure; a day when money only came in has none.
- `MonthPage` is a lazy list. The failure notice shares the item of the answer: as an item of its own it would enter above the top and stay hidden.
- `HomePage.EmptyLedger` has no figure, and a Month without movements is a `HomePage.Answered` with no days. `page` is null while nothing was read, which is neither.

## A copy brought from the empty page

- "Traer una copia" runs where it is pressed: `:androidApp` gives `homeEntries` the host, `:feature:profile`'s `BringCopyHost`, as it does for the welcome page.
- `HomeUiState.isCopyHosted` is on from the first empty read, and `CopyHostedUntilTold` ends it once there are movements and the host brings nothing. The rows arrive before the host has told what landed, so an end tied to the empty page would lose that message.
- The host reads more than the copy (`ProfileViewModel`), so it is there only when it is needed, and on this path `ProfileEffect.isAboutTheCopy` keeps the end of a backup and a failed read out of Inicio.

## The sheet of the Month

- The title opens `MonthSheet`: the chips of the Months and the calendar of the one shown. A tap on a day closes it and takes the list to that day.
- `HomeUiState.page` is null while the Month read last is not the one shown, so the figures of one never stand under the title of another.
- `chosenClosedMonth` is null while the page follows the current Month, which moves at midnight; a closed one stays. The system back goes from a closed Month to the current one.
- The place in the list is kept per Month (`placeKey`), a key that can be saved, so it outlives the process.

## Buscar

- `SearchUiState.asked` is what a read answers: the filter with its text trimmed and without the Categories that no longer exist. Results and failures carry the `asked` they belong to, so one that answers something else is never shown as a failure of this one.
- The Categories come in the pad's order (`GetCategoryOrderUseCase.ordersByType`), also while a word is typed.
- Typing is read after a pause; a change with no text is read at once. A range of amounts applies when its sheet closes.
- `TextToldOnceSettled` tells TalkBack the totals once they stop changing, not on every letter.

## Testing

`./gradlew :feature:home:testDebugUnitTest`. `BuildHomePageTest`, `BuildMonthAnswerTest`, `DayTransactionUiTest`, `MonthAnswerCopyTest`, `MonthLineShapeTest`, `MonthSheetCopyTest`, `SideOfDotTest`, `HomeUiStateTest` and `HomeViewModelTest` need no Compose. `HomeStatesTest` renders the states of the page at 360x640dp and font scale 1.3 in both themes, and `HomeScreenTest`, `MonthSheetTest` and `HomeEntriesTest` pin what the page does. In `search/`, `SearchStatesTest`, `SearchScreenTest` and `SearchEntriesTest` do the same for Buscar, and the other suites need no Compose. All that compose are on `feature/loan/CLAUDE.md`'s "## Composition tests". `HomeRoutesTest` round-trips the routes until `:androidApp`'s `RouteSerializationTest` takes its registry.
