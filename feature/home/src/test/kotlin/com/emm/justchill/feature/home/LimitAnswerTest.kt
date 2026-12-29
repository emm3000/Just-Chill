package com.emm.justchill.feature.home

import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val NBSP: String = "\u00A0"

class LimitAnswerTest {

    private val limit: Money = Money(180_000L)

    @Test
    fun `under the limit the answer is what is left`() {
        val answer: MonthAnswer = comparedPage(limit).answer

        assertEquals("Te quedan" to Money(64_250L), answer.answerLabel() to answer.answerAmount())
    }

    @Test
    fun `what is left is told by day with today among them`() {
        assertEquals("S/${NBSP}128.50 por día hasta el 31", comparedPage(limit).answer.supportSentence())
    }

    @Test
    fun `the figure by day is rounded down to the cent`() {
        val answer: MonthAnswer = answerOn(LocalDate(2027, Month.JANUARY, 1), limit = limit)

        assertEquals("S/${NBSP}58.06 por día hasta el 31", answer.supportSentence())
    }

    @Test
    fun `the last day but one still tells the figure by day`() {
        val answer: MonthAnswer = answerOn(december(30), spend(december(1), 170_000L), limit = limit)

        assertEquals("S/${NBSP}50.00 por día hasta el 31", answer.supportSentence())
    }

    @Test
    fun `on the last day all that is left is for today`() {
        val answer: MonthAnswer = answerOn(december(31), spend(december(1), 170_000L), limit = limit)

        assertEquals("Para hoy, el último día del mes", answer.supportSentence())
    }

    @Test
    fun `spending exactly the limit leaves nothing`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 180_000L), limit = limit)

        assertEquals("Te quedan" to Money.Zero, answer.answerLabel() to answer.answerAmount())
    }

    @Test
    fun `with nothing left there is no figure by day`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 180_000L), limit = limit)

        assertEquals("Gastaste S/${NBSP}1,800.00 de S/${NBSP}1,800", answer.supportSentence())
    }

    @Test
    fun `less than a cent by day is no figure`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 179_996L), limit = limit)

        assertEquals("Gastaste S/${NBSP}1,799.96 de S/${NBSP}1,800", answer.supportSentence())
    }

    @Test
    fun `one cent by day is a figure`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 179_995L), limit = limit)

        assertEquals("S/${NBSP}0.01 por día hasta el 31", answer.supportSentence())
    }

    @Test
    fun `one cent over the limit says that it went over`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 180_001L), limit = limit)

        assertEquals("Te pasaste" to Money(1L), answer.answerLabel() to answer.answerAmount())
    }

    @Test
    fun `over the limit it tells what was spent of it`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 188_640L), limit = limit)

        assertEquals("Gastaste S/${NBSP}1,886.40 de S/${NBSP}1,800", answer.supportSentence())
    }

    @Test
    fun `a movement dated after today counts against the limit`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(28), 10_000L), limit = limit)

        assertEquals(Money(170_000L), answer.answerAmount())
    }

    @Test
    fun `what came in does not count against the limit`() {
        val answer: MonthAnswer = answerOn(december(27), income(december(5), 320_000L), limit = limit)

        assertEquals(limit, answer.answerAmount())
    }

    @Test
    fun `on the first day of the ledger there is no figure by day`() {
        val answer: MonthAnswer = answerOfNewLedger(december(27), spend(december(27), 1_200L), limit = limit)

        assertEquals("Te quedan", answer.answerLabel())
        assertEquals("Contando desde el 27 de diciembre", answer.supportSentence())
    }

    @Test
    fun `on the first day of the ledger going over the limit is told`() {
        val answer: MonthAnswer = answerOfNewLedger(december(27), spend(december(27), 180_100L), limit = limit)

        assertEquals("Gastaste S/${NBSP}1,801.00 de S/${NBSP}1,800", answer.supportSentence())
    }

    @Test
    fun `a closed month never says what is left`() {
        val answer: MonthAnswer = closedNovember(limit).answer

        assertEquals("Gastaste en noviembre" to Money(159_000L), answer.answerLabel() to answer.answerAmount())
        assertNotNull(answer.limit)
        assertNull(answer.limitStillRunning)
    }

    @Test
    fun `a closed month under its limit is compared with it`() {
        assertEquals(
            "S/${NBSP}210.00 menos que tu límite de S/${NBSP}1,800",
            closedNovember(limit).answer.supportSentence(),
        )
    }

    @Test
    fun `a closed month over its limit is compared with it`() {
        assertEquals(
            "S/${NBSP}90.00 más que tu límite de S/${NBSP}1,500",
            closedNovember(Money(150_000L)).answer.supportSentence(),
        )
    }

    @Test
    fun `a closed month that spent its limit says that it is the same`() {
        assertEquals(
            "Lo mismo que tu límite de S/${NBSP}1,590",
            closedNovember(Money(159_000L)).answer.supportSentence(),
        )
    }

    @Test
    fun `the line is read with the limit`() {
        assertEquals(
            "Llevas S/${NBSP}1,157.50 gastados en diciembre. " +
                "Tu límite es S/${NBSP}1,800 y te quedan S/${NBSP}642.50",
            comparedPage(limit).answer.spokenLine(),
        )
    }

    @Test
    fun `the line over the limit is read with what went over`() {
        val answer: MonthAnswer = answerOn(december(27), spend(december(1), 188_640L), limit = limit)

        assertEquals(
            "Llevas S/${NBSP}1,886.40 gastados en diciembre. " +
                "Tu límite es S/${NBSP}1,800 y te pasaste S/${NBSP}86.40",
            answer.spokenLine(),
        )
    }

    @Test
    fun `the line is read with the total of the month when a movement is dated after today`() {
        val answer: MonthAnswer = answerOn(
            december(27),
            spend(december(1), 10_000L),
            spend(december(28), 30_000L),
            limit = Money(10_000L),
        )

        assertEquals(
            "Llevas S/${NBSP}400.00 gastados en diciembre. " +
                "Tu límite es S/${NBSP}100 y te pasaste S/${NBSP}300.00",
            answer.spokenLine(),
        )
    }

    @Test
    fun `with a limit that could not be read the line has only what was spent`() {
        assertEquals(
            "Llevas S/${NBSP}1,157.50 gastados al 27 de diciembre",
            comparedPage().withUnreadableLimit().answer.spokenLine(),
        )
    }

    @Test
    fun `the line of a closed month is read against its limit`() {
        assertEquals(
            "Gastaste S/${NBSP}1,590.00 en noviembre, S/${NBSP}210.00 menos que tu límite de S/${NBSP}1,800",
            closedNovember(limit).answer.spokenLine(),
        )
    }
}
