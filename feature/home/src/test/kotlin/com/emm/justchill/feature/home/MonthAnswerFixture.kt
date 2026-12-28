package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.DatedAmount
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month

internal const val OLD_LEDGER: Long = 400L

internal val NOVEMBER: YearMonth = YearMonth(2026, Month.NOVEMBER)
internal val DECEMBER: YearMonth = YearMonth(2026, Month.DECEMBER)

internal fun november(day: Int): LocalDate = LocalDate(2026, Month.NOVEMBER, day)

internal fun december(day: Int): LocalDate = LocalDate(2026, Month.DECEMBER, day)

internal fun answerOn(today: LocalDate, vararg transactions: DatedAmount, ledgerSize: Long = OLD_LEDGER): MonthAnswer =
    buildMonthAnswer(today, transactions.toList(), ledgerSize)

internal fun comparedAnswer(): MonthAnswer = answerOn(
    december(27),
    spend(november(2), 40_000L),
    spend(november(20), 90_000L),
    spend(november(30), 29_000L),
    income(december(15), 320_000L),
    spend(december(2), 35_000L),
    spend(december(24), 77_700L),
    spend(december(27), 3_050L),
)

internal fun firstMovementAnswer(today: LocalDate = december(27)): MonthAnswer =
    answerOn(today, spend(today, 1_200L), ledgerSize = 1L)

internal fun answerWithNothingToCompare(): MonthAnswer =
    answerOn(december(27), spend(december(3), 5_000L), spend(december(27), 1_200L), ledgerSize = 2L)
