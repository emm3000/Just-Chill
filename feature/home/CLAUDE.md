# :feature:home — CLAUDE.md

Inicio, the page that answers "how am I doing this month" (ADR 028 Decisions 1 and 2): what was spent, the comparison with the month before, the month as a line, and what came in with the difference. `HomeViewModel` with its `UiState` and `Intent`, `HomeScreen`, the `@Serializable` `HomeRoute`, `homeRoutes`, `homeEntries` and `homeModule`, which binds the ViewModel and nothing else. It has no effect: a failed read is said on the page.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. No route, entry or Koin module of this feature is wired in `:androidApp` until Inicio takes the place of Movimientos (#904). `HomeRoute` is a plain `AppRoute` until then, because `BottomBarRoute` marks the tab roots.

One package, `com.emm.justchill.feature.home`. The Compose-free half sits at its root beside the screen: `MonthAnswer` and `LineReference`, `buildMonthAnswer`, the sentences (`MonthAnswerCopy.kt`) and the geometry (`MonthLineShape.kt`, `ChartScale`, `SmoothCurve.kt`, `SideOfDot.kt`). `components/` draws them.

## The answer

- The figure is `MonthByDay.spend` and the line is `runningSpendUntil(today)`, so a movement dated after today is in the first and not in the second. TalkBack's sentence names the line's amount and its day.
- `LineReference` holds the one reference the line has. A month before with nothing spent is not compared and draws no line, whether it is missing, empty or holds only income.
- The first movement ever is a dot. It stays one while every movement of the ledger falls on one day of this month: until there is a second day, a line would only say zero. The ledger's size comes from `observeTotals()`.
- A longer month before is drawn up to the day this month has, the same days `spendDifferenceUntil` counts.
- Today comes from `TodayFlow` inside the read, so at midnight the month, the line and the comparison change together.
- A failed read over a month on screen keeps it, under `OutdatedRowsNotice`. Reintentar and coming back to the page read again. While they do, the failure stays on the page with its button busy.

## The line

- `monthLineShape` returns points in the pixels of a `ChartFrame`; `MonthLine` only strokes them. The curve is monotone, so it never dips between two days nor passes a total.
- The name of the month before is in the axis row, under the canvas, so no line can meet it.
- `MonthLineFrame.kt` and `MonthAnswerPage.kt` hold the measures of the drawing. They are off `EmmSpacing` because they belong to the drawing and not to the layout.
- `HalvesOrStack` puts the two amounts one under the other when one does not fit in its half: `FlowRow` with weights cut an amount of seven digits at font scale 1.3.

## Testing

`./gradlew :feature:home:testDebugUnitTest`. `BuildMonthAnswerTest`, `MonthAnswerCopyTest`, `MonthLineShapeTest`, `SideOfDotTest` and `HomeViewModelTest` need no Compose. `HomeStatesTest` renders every state at 360x640dp and font scale 1.3 in both themes, and `HomeScreenTest` and `HomeEntriesTest` pin what the page does, all on `feature/loan/CLAUDE.md`'s "## Composition tests". `HomeRoutesTest` round-trips the route until `:androidApp`'s `RouteSerializationTest` takes its registry.
