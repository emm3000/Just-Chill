# :feature:report — CLAUDE.md

The tab Resumen, one month at a time (ADR 015, ADR 028): what was spent, the difference with the month before, what came in, the categories, the last six months and the accounts; and the page of one category in one month. `ReportViewModel` with its `UiState` / `Intent` / `Effect`, `ReportScreen` and its `components/`, the two routes, `reportRoutes` and `reportEntries`, in one source set under `com.emm.justchill.feature.report`; `categoryreport/` holds the category's page. `reportEntries` takes `onOpenMovement`, the push `:androidApp` supplies. `MonthReportMapper.kt` turns the rows into `MonthReportUi`, `MonthReportTexts.kt` writes its sentences and `ReportShareText.kt` the shared text. `reportModule` in `di/` binds the two ViewModels, and `:androidApp` binds nothing for them. The transaction list is another feature's: before adding a section, find its owner.

`justchill.android.feature`, plus `androidx-lifecycle-runtime-compose` and `androidx-material-icons-extended`. It depends on `:core:domain`, `:core:presentation` and `:core:ui`, with `:core:testing` for its tests, and nothing else (`checkModuleBoundaries`). `compose_stability.conf` declares `com.emm.justchill.**` stable, so a `Money` or a `YearMonth` from `:core:domain` still skips recomposition.

## The figures

- On the month's page one read of six months gives every amount but the limits, so the categories, the accounts and the shared text add up to the figure on top. `wholePercents` makes the percents add up to 100.
- The difference of the current month stops at today's day of the month; a closed month's is whole against whole. It is null for the ledger's first month, for a month ahead of today, and while the ledger is younger than this day a month ago. `ComparedLedger` holds that rule for the month and for a category.
- `MonthSpendUi.limit` is the limit in force in that month, null when it had none. `LimitRun` groups the neighbouring months that share a line and `LimitLine.kt` draws it. A category has no limit of its own.
- The months before the first movement are left out; idle ones after it stay. `TransactionRepository.firstDay()` is asked only when the first month of the window is idle, and it also says whether the ledger is empty (`ReportReadCostTest`).
- `BarTone` colours the bars of the months and of what came in and went out: `accent` for the calendar's current month, `textPrimary` for another month on its own page, `borderFocus` for the rest, `success` for income. A category's bar is its own ink.
- `LastMonths` draws columns, and rows when a label is wider than its column.

## State

- `ReportPage` is the whole state of the month's page. A failed read is `Unreadable`, unless the same month is on screen: that one stays `Loaded` with `hasFailedRead`, with its timing worked out again (`MonthReportUi.asOf`). "Reintentar", or coming back to the page, takes `Unreadable` to `Loading`; figures on screen keep their notice until the read answers.
- `requestedMonth` holds what was asked for: a newer request cancels the older read.
- The report is collected while the screen is visible: `ScreenShown` starts the read and `ScreenHidden` stops it, because the ViewModel outlives a visit to another tab. `ScreenShown` and `RetryClicked` start a read only when none is running.
- A category's page is collected too, and Deshacer can bring a movement back while either is on screen. `ScreenShown` and `RetryClicked` start its read again only when it stopped.
- A midnight rollover reads again and never moves the month (`ReportViewModelTest`).
- The month title opens `ReportMonthSheet`, with the chips of Inicio's sheet. The first Month of the ledger is read on each tap, not with the page, so a movement saved over the page still costs one query (`ReportReadCostTest`). The sheet appears once that read answers; when it fails, it offers from the Month shown on.
- The place in the page is kept per Month (`placeKey`), a key that can be saved, so it outlives the process: another Month opens at its top.
- Sharing goes out through `bindings.platform.onShareText`, collected with `EffectsWhenResumed`, and its tap is `dropUnlessResumed`, as the month title's is (`TapWhileReporteLeavesTest` in `:androidApp`).

## Testing

`./gradlew :feature:report:testDebugUnitTest`. `MainDispatcherRule` and `FakeTodayFlow` come from `:core:testing`; the real `ClockTodayFlow` hangs `runTest`, because its self-rescheduling `delay` shares the scheduler and `advanceUntilIdle()` never returns.

`ReportScreenTest`, `ReportBarColorsTest`, `CategoryReportScreenTest` and `LimitLineTest` compose on `feature/loan/CLAUDE.md` "## Composition tests". The first checks that every word is whole at 360x640dp and font scale 1.3 in both themes, and what TalkBack reads for a bar, a category and an account.
