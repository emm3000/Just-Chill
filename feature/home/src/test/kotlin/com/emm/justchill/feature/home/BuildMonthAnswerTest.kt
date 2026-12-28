package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionWithCategory
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class BuildMonthAnswerTest {

    private val today: LocalDate = december(27)

    @Test
    fun `the figure is everything spent in the month`() {
        val answer: MonthAnswer = answerOf(spend(december(1), 1_250L), spend(december(27), 1_800L))

        assertEquals(Money(3_050L), answer.spend)
    }

    @Test
    fun `a movement dated after today is in the figure`() {
        val answer: MonthAnswer = answerOf(spend(december(27), 1_800L), spend(december(28), 900L))

        assertEquals(Money(2_700L), answer.spend)
    }

    @Test
    fun `a movement dated after today is not in the line`() {
        val answer: MonthAnswer = answerOf(spend(december(27), 1_800L), spend(december(28), 900L))

        assertEquals(List(26) { Money.Zero } + Money(1_800L), answer.runningSpend)
    }

    @Test
    fun `what came in less what was spent is the difference of the pair`() {
        val answer: MonthAnswer = answerOf(income(december(15), 320_000L), spend(december(20), 115_750L))

        assertEquals(Money(320_000L) to Money(204_250L), answer.income to answer.net)
    }

    @Test
    fun `the comparison stops at the same day of the month before`() {
        val answer: MonthAnswer = answerOf(
            spend(november(27), 130_000L),
            spend(november(28), 29_000L),
            spend(december(27), 115_750L),
        )

        assertEquals(Money(-14_250L), assertIs<LineReference.MonthBefore>(answer.reference).difference)
    }

    @Test
    fun `the line of the month before runs to its last day`() {
        val answer: MonthAnswer = answerOf(spend(november(30), 900L), spend(december(27), 100L))

        val monthBefore: LineReference.MonthBefore = assertIs(answer.reference)
        assertEquals(NOVEMBER, monthBefore.month)
        assertEquals(List(29) { Money.Zero } + Money(900L), monthBefore.runningSpend)
    }

    @Test
    fun `the days a longer month before has beyond this one are not drawn`() {
        val answer: MonthAnswer = answerOf(
            spend(LocalDate(2027, Month.JANUARY, 28), 1_000L),
            spend(LocalDate(2027, Month.JANUARY, 29), 9_000L),
            today = LocalDate(2027, Month.FEBRUARY, 3),
        )

        val monthBefore: LineReference.MonthBefore = assertIs(answer.reference)
        assertEquals(List(27) { Money.Zero } + Money(1_000L), monthBefore.runningSpend)
    }

    @Test
    fun `a month before with nothing spent is compared when the ledger is older`() {
        val answer: MonthAnswer = answerOf(spend(december(27), 100L))

        assertEquals(Money(100L), assertIs<LineReference.MonthBefore>(answer.reference).difference)
    }

    @Test
    fun `a ledger begun on the same day of the month before is compared`() {
        val answer: MonthAnswer = answerOfNewLedger(today, spend(november(27), 1_200L))

        assertIs<LineReference.MonthBefore>(answer.reference)
    }

    @Test
    fun `a ledger begun after the same day of the month before is not compared`() {
        val answer: MonthAnswer = answerOfNewLedger(today, spend(november(28), 1_200L), spend(december(27), 100L))

        assertEquals(LineReference.NothingToCompare, answer.reference)
    }

    @Test
    fun `a ledger begun with an income is compared from its day`() {
        val answer: MonthAnswer = answerOfNewLedger(today, income(november(27), 320_000L), spend(december(27), 100L))

        assertIs<LineReference.MonthBefore>(answer.reference)
    }

    @Test
    fun `a ledger begun on the last day of a shorter month before is compared`() {
        val answer: MonthAnswer = answerOfNewLedger(december(31), spend(november(30), 1_200L))

        assertIs<LineReference.MonthBefore>(answer.reference)
    }

    @Test
    fun `the first movement ever starts the line`() {
        val answer: MonthAnswer = answerOfNewLedger(today, spend(december(27), 1_200L))

        assertEquals(LineReference.FirstDayOfLedger, answer.reference)
    }

    @Test
    fun `a second movement on the first day still starts the line`() {
        val answer: MonthAnswer =
            answerOfNewLedger(today, spend(december(27), 1_200L), spend(december(27), 300L))

        assertEquals(LineReference.FirstDayOfLedger, answer.reference)
    }

    @Test
    fun `the day after the first movement there is a line`() {
        val answer: MonthAnswer = answerOfNewLedger(today, spend(december(26), 1_200L))

        assertEquals(LineReference.NothingToCompare, answer.reference)
    }

    @Test
    fun `a second day with movements makes it a line`() {
        val answer: MonthAnswer =
            answerOfNewLedger(today, spend(december(26), 1_200L), spend(december(27), 300L))

        assertEquals(LineReference.NothingToCompare, answer.reference)
    }

    @Test
    fun `the first movement of a month is not the first ever when the ledger holds an older one`() {
        val answer: MonthAnswer = answerOf(spend(december(27), 1_200L))

        assertIs<LineReference.MonthBefore>(answer.reference)
    }

    @Test
    fun `a first movement dated after today starts no line`() {
        val answer: MonthAnswer = answerOfNewLedger(today, spend(december(28), 1_200L))

        assertEquals(LineReference.NothingToCompare, answer.reference)
    }

    @Test
    fun `a closed month is compared whole with the whole month before`() {
        val answer: MonthAnswer = closedPage(
            spend(LocalDate(2026, Month.OCTOBER, 31), 9_000L),
            spend(november(30), 1_000L),
        ).answer

        assertEquals(Money(-8_000L), assertIs<LineReference.MonthBefore>(answer.reference).difference)
    }

    @Test
    fun `the line of a longer month before ends on its whole figure once the month is closed`() {
        val reference: LineReference.MonthBefore =
            assertIs(closedPage(spend(LocalDate(2026, Month.OCTOBER, 31), 9_000L)).answer.reference)

        assertEquals(List(29) { Money.Zero } + Money(9_000L), reference.runningSpend)
    }

    @Test
    fun `the line of a shorter month before ends where that month did`() {
        val march = YearMonth(2027, Month.MARCH)
        val page: HomePage.Answered = closedPage(
            spend(LocalDate(2027, Month.FEBRUARY, 28), 9_000L),
            month = march,
            today = LocalDate(2027, Month.APRIL, 1),
        )

        val reference: LineReference.MonthBefore = assertIs(page.answer.reference)
        assertEquals(List(27) { Money.Zero } + Money(9_000L), reference.runningSpend)
    }

    @Test
    fun `the line of a closed month runs to its last day`() {
        val answer: MonthAnswer = closedPage(spend(november(30), 1_000L)).answer

        assertEquals(List(29) { Money.Zero } + Money(1_000L), answer.runningSpend)
    }

    @Test
    fun `a closed month is compared with a month before that began on its last day`() {
        val answer: MonthAnswer =
            closedPage(spend(LocalDate(2026, Month.OCTOBER, 31), 100L), spend(november(2), 100L)).answer

        assertIs<LineReference.MonthBefore>(answer.reference)
    }

    @Test
    fun `the first month of the ledger has nothing to compare once closed`() {
        val answer: MonthAnswer = closedPage(spend(november(1), 100L)).answer

        assertEquals(LineReference.NothingToCompare, answer.reference)
    }

    @Test
    fun `a month closes when its last day has passed`() {
        val lastDay: MonthAnswer = closedPage(spend(november(1), 100L), today = november(30)).answer
        val dayAfter: MonthAnswer = closedPage(spend(november(1), 100L), today = december(1)).answer

        assertEquals(false to true, lastDay.isClosed to dayAfter.isClosed)
    }

    private fun answerOf(vararg transactions: TransactionWithCategory, today: LocalDate = this.today): MonthAnswer =
        answerOn(today, *transactions)
}
