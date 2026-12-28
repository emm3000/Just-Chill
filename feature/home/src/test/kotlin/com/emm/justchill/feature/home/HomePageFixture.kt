package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.MonthLedger
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import com.emm.justchill.core.testing.monthLedgerOf
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.assertIs

private val longAgo: LocalDate = LocalDate(2026, Month.MARCH, 1)

internal val OCTOBER: YearMonth = YearMonth(2026, Month.OCTOBER)

internal val NOVEMBER: YearMonth = YearMonth(2026, Month.NOVEMBER)
internal val DECEMBER: YearMonth = YearMonth(2026, Month.DECEMBER)

internal fun october(day: Int): LocalDate = LocalDate(2026, Month.OCTOBER, day)

internal fun november(day: Int): LocalDate = LocalDate(2026, Month.NOVEMBER, day)

internal fun december(day: Int): LocalDate = LocalDate(2026, Month.DECEMBER, day)

internal fun answerOn(today: LocalDate, vararg transactions: TransactionWithCategory): MonthAnswer =
    answerOfNewLedger(today, *transactions, spend(longAgo, 100L))

internal fun answerOfNewLedger(today: LocalDate, vararg transactions: TransactionWithCategory): MonthAnswer =
    pageOfNewLedger(today, *transactions).answer

internal fun pageOn(today: LocalDate, vararg transactions: TransactionWithCategory): HomePage.Answered =
    pageOfNewLedger(today, *transactions, spend(longAgo, 100L))

internal fun pageOfNewLedger(today: LocalDate, vararg transactions: TransactionWithCategory): HomePage.Answered =
    assertIs(buildHomePage(today, YearMonth.of(today), ledgerOn(today, transactions.toList())))

internal fun ledgerOn(today: LocalDate, transactions: List<TransactionWithCategory>): MonthLedger =
    monthLedgerOf(YearMonth.of(today), transactions)

internal fun comparedPage(): HomePage.Answered = pageOn(
    december(27),
    spend(november(2), 40_000L),
    spend(november(20), 90_000L),
    spend(november(30), 29_000L),
    income(december(15), 320_000L),
    spend(december(2), 35_000L),
    spend(december(24), 77_700L),
    spend(december(27), 3_050L),
)

internal fun comparedAnswer(): MonthAnswer = comparedPage().answer

internal fun firstMovementPage(today: LocalDate = december(27)): HomePage.Answered =
    pageOfNewLedger(today, spend(today, 1_200L))

internal fun firstMovementAnswer(today: LocalDate = december(27)): MonthAnswer = firstMovementPage(today).answer

internal fun pageWithNothingToCompare(): HomePage.Answered =
    pageOfNewLedger(december(27), spend(december(3), 5_000L), spend(december(27), 1_200L))

internal fun answerWithNothingToCompare(): MonthAnswer = pageWithNothingToCompare().answer

internal fun closedPage(
    vararg transactions: TransactionWithCategory,
    month: YearMonth = NOVEMBER,
    today: LocalDate = december(27),
): HomePage.Answered = assertIs(buildHomePage(today, month, monthLedgerOf(month, transactions.toList())))

internal fun closedNovember(): HomePage.Answered = closedPage(
    spend(LocalDate(2026, Month.OCTOBER, 31), 148_000L),
    income(november(15), 320_000L),
    spend(november(2), 100_000L),
    spend(november(20), 49_200L),
    spend(november(30), 9_800L),
    spend(december(5), 7_000L),
)

internal fun stateOf(page: HomePage, isMonthSheetOpen: Boolean = false, failure: ReadFailure? = null): HomeUiState =
    HomeUiState(
        today = page.today,
        month = page.month,
        lastRead = page,
        failure = failure,
        isMonthSheetOpen = isMonthSheetOpen,
    )
