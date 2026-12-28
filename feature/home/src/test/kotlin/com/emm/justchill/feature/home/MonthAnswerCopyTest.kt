package com.emm.justchill.feature.home

import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

private const val NBSP: String = "\u00A0"

class MonthAnswerCopyTest {

    @Test
    fun `less than the month before says how much less`() {
        assertEquals("S/${NBSP}142.50 menos que hace un mes", comparedAnswer().supportSentence())
    }

    @Test
    fun `more than the month before says how much more`() {
        val answer: MonthAnswer = answerOn(december(27), spend(november(1), 1_000L), spend(december(27), 1_001L))

        assertEquals("S/${NBSP}0.01 más que hace un mes", answer.supportSentence())
    }

    @Test
    fun `the same as the month before says that it is the same`() {
        val answer: MonthAnswer = answerOn(december(27), spend(november(1), 1_000L), spend(december(27), 1_000L))

        assertEquals("Lo mismo que hace un mes", answer.supportSentence())
    }

    @Test
    fun `the first movement ever says since when it counts`() {
        assertEquals("Contando desde el 27 de diciembre", firstMovementAnswer().supportSentence())
    }

    @Test
    fun `with nothing to compare it names the month so far`() {
        assertEquals("En lo que va de diciembre", answerWithNothingToCompare().supportSentence())
    }

    @Test
    fun `the line is read as one sentence with its figures`() {
        assertEquals(
            "Llevas S/${NBSP}1,157.50 gastados al 27 de diciembre, S/${NBSP}142.50 menos que hace un mes",
            comparedAnswer().spokenLine(),
        )
    }

    @Test
    fun `the line of a first movement is read with the day it counts from`() {
        assertEquals(
            "Llevas S/${NBSP}12.00 gastados al 27 de diciembre, contando desde el 27 de diciembre",
            firstMovementAnswer().spokenLine(),
        )
    }

    @Test
    fun `a line with nothing to compare is read alone`() {
        assertEquals(
            "Llevas S/${NBSP}62.00 gastados al 27 de diciembre",
            answerWithNothingToCompare().spokenLine(),
        )
    }

    @Test
    fun `the line is read with what it draws when a movement is dated after today`() {
        val answer: MonthAnswer = answerOn(
            december(27),
            spend(december(27), 1_000L),
            spend(december(28), 500L),
            ledgerSize = 2L,
        )

        assertEquals("Llevas S/${NBSP}10.00 gastados al 27 de diciembre", answer.spokenLine())
    }

    @Test
    fun `the first of January is compared with December`() {
        val answer: MonthAnswer = answerOn(LocalDate(2027, Month.JANUARY, 1), spend(december(1), 2_400L))

        assertEquals("S/${NBSP}24.00 menos que hace un mes", answer.supportSentence())
    }

    @Test
    fun `a line that spent the same as the month before is read with it`() {
        val answer: MonthAnswer = answerOn(december(27), spend(november(1), 1_000L), spend(december(27), 1_000L))

        assertEquals("Llevas S/\u00A010.00 gastados al 27 de diciembre, lo mismo que hace un mes", answer.spokenLine())
    }
}
