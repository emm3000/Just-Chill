# :feature:home — CLAUDE.md

Inicio, the page that answers "how am I doing this month" (ADR 028 Decisions 1 and 2): what was spent, the comparison with the month before, the month as a line, what came in with the difference, and the days of the Month with their movements; Buscar, the page its magnifier opens; and the pad of the limit. `homeModule` binds the three ViewModels and nothing else. Only the pad of the limit has an effect, the one that leaves it: a failed read is said on the page.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. `HomeRoute` is a `BottomBarRoute` and `:androidApp`'s `HOME_ROUTE`. `wiring/HomeWiring.kt` binds the two use cases that write the limit and `LimitOffer`, this feature's port of the answer to the offer of a limit, to `AppPreferences`. The Month of a movement just saved comes through `bindings.results.savedMonth`: the page applies it once and goes to its top, as it does on a tap on the open tab. "Traer una copia", on the empty page, opens the page `:androidApp` supplies as `onBringCopy`.

Three packages. `com.emm.justchill.feature.home` is Inicio: the Compose-free half sits at its root beside the screen: `HomePage` and `buildHomePage`, `MonthAnswer` and `LineReference`, `buildMonthAnswer`, `MonthDayUi` and `DayTransactionUi`, the sentences (`MonthAnswerCopy.kt`, `MonthSheetCopy.kt`) and the geometry (`MonthLineShape.kt`, `ChartScale`, `SmoothCurve.kt`, `SideOfDot.kt`). `components/` draws them. `search/` is Buscar and `limitpad/` the pad of the limit, which Inicio and Ajustes open, laid out the same way.

## The answer

- The figure is `MonthByDay.spend` and the line is `runningSpendUntil(today)`, so a movement dated after today is in the first and not in the second. TalkBack's sentence names the line's amount and its day.
- `LineReference` holds the one reference the line has: the limit when the Month has one, closed or current. Without one, in the current Month, the month before is compared only when the ledger already existed a month ago: its first movement, spend or income, is dated on or before the same day of that month, or its last day when it is shorter. Reporte follows the same rule. A month before with nothing spent in the days drawn is still compared, and neither its line nor its name is drawn.
- A closed Month is compared whole against whole, when the ledger already existed in the month before.
- On the first day of the ledger the line is a dot: the state holds while every movement is dated today, and from the next day on there is a line. The figures come from one read, `MonthLedgerRepository.observe(month)`: the rows of the Month and the one before, with the first and the last day of the ledger. Read apart, the age of the ledger arrives before the rows and flashes a comparison (`a ledger that grows is not compared before its rows arrive`).
- The month and its limit are one read, a `combine` that answers when both have, and they fail together: a limit that could not be read is a page that could not be read, never "no limit" and never an offer to set one. So the page never draws a comparison that a limit then replaces, nor a month with the limit of another.
- `AmountsUnderTheLine` decides the amounts. When the figure is not what was spent, in a current Month with a limit, "Gastaste" is always there and "Entró" with income. Otherwise "Entró" and "Diferencia" appear only with income: without it, "Diferencia" would be the figure again with a minus.
- A longer month before is drawn up to the last day this month has. In the current Month those are the days `spendDifferenceUntil` counts; in a closed one the last point carries the spend of the days left out, so the line ends at the total that is compared.
- Today comes from `TodayFlow` inside the read, so at midnight the month, the line and the comparison change together.
- Reintentar and coming back to the page start the read again only after it failed. With no month to show the page goes from `Unreadable` back to `Loading`. While the Month shown does not change, it stays under `OutdatedRowsNotice` (`hasFailedRead`), without the offer of a limit, until the read answers.

## The line of the stopped copies

- `StoppedCopiesLine` is drawn by `HomeScreen` under the header, outside the list, so every page of Inicio has it. It opens the page `:androidApp` supplies as `onOpenDriveCopy`.
- It is read each time Inicio is shown, on coming back to the app too. The answer is applied when it arrives, and a read that fails leaves the line as it was. While a copy is going up there is no line; one that goes up under the page takes it away on the next visit.

## The line

- `monthLineShape` returns points in the pixels of a `ChartFrame`; `MonthLine` only strokes them. The curve is monotone, so it never dips between two days nor passes a total.
- The name of the month before is in the axis row, under the canvas, so no line can meet it. The limit's name stands over its dotted line only where it is clear of the curve (`isClearOf`), and in the axis row otherwise. `topOfStartLabel` keeps the words of the first day off the dotted line.
- `MonthLineFrame.kt`, `MonthPage.kt` and `StartOfLineLabel.kt` hold the measures of the drawing. They are off `EmmSpacing` because they belong to the drawing and not to the layout, as `ShortestWeek` is in `MonthCalendar.kt`.

## The days

- A day's total is what was spent, so the days add up to the figure; a day when money only came in has none.
- `MonthPage` is a lazy list. The failure notice and the offer of a limit share the item of the answer: as an item of its own the notice would enter above the top and stay hidden.
- `HomePage.EmptyLedger` has no figure, and a Month without movements is a `HomePage.Answered` with no days. `Loading` and `Unreadable` are neither; the pages that name a month are `HomePage.Read`.

## The sheet of the Month

- The title opens `MonthSheet`: the chips of the Months and the calendar of the one shown. A tap on a day closes it and takes the list to that day.
- `HomeUiState.page` is `Loading` or `Unreadable` while the Month read last is not the one shown, so the figures of one never stand under the title of another.
- `chosenClosedMonth` is null while the page follows the current Month, which moves at midnight; a closed one stays. The system back goes from a closed Month to the current one.
- The place in the list is kept per Month (`placeKey`), a key that can be saved, so it outlives the process.

## Buscar

- `SearchUiState.asked` is what a read answers: the filter with its text trimmed and without the Categories that no longer exist. Results and failures carry the `asked` they belong to, so one that answers something else is never shown as a failure of this one.
- The Categories come in the pad's order (`GetCategoryOrderUseCase.ordersByType`), also while a word is typed.
- Typing is read after a pause; a change with no text is read at once. A range of amounts applies when its sheet closes, with the text its two fields show, which the close carries (ADR 032). What arrives after the sheet closed is ignored.
- The chips are `dropUnlessResumed`, as the month title of Inicio is; what their sheets send does not (`TapWhileBuscarLeavesTest` and `TapWhileInicioLeavesTest` in `:androidApp`).
- Reintentar goes back to `Loading` in the results and in the sheet of categories; results on screen stay with their notice until the read answers.
- `TextAnnouncedWhenStable` tells TalkBack the totals once they stop changing, not on every letter.

## Testing

`./gradlew :feature:home:testDebugUnitTest`. `BuildHomePageTest`, `BuildMonthAnswerTest`, `DayTransactionUiTest`, `MonthAnswerCopyTest`, `MonthLineShapeTest`, `LimitAnswerTest`, `LimitLineShapeTest`, `TopOfStartLabelTest`, `MonthSheetCopyTest`, `SideOfDotTest`, `HomeUiStateTest`, `HomeViewModelTest` and `StoppedCopiesInHomeTest` need no Compose. `HomeStatesTest` renders the states of the page at 360x640dp and font scale 1.3 in both themes, `StoppedCopiesLineTest` renders its line at font scale 2, and `HomeScreenTest`, `MonthSheetTest` and `HomeEntriesTest` pin what the page does. In `search/`, `SearchStatesTest`, `SearchScreenTest` and `SearchEntriesTest` do the same for Buscar, `AmountsTypingTest` types in the sheet of amounts over the real ViewModel and compares what is shown with what is searched, and `SearchTypingTest` types in Buscar and in its sheet of categories; in `limitpad/` `LimitPadStatesTest`, `LimitPadHeightsTest`, `LimitPadScreenTest` and `LimitPadEntriesTest` for the pad of the limit; the other suites need no Compose. All that compose are on `feature/loan/CLAUDE.md`'s "## Composition tests".
