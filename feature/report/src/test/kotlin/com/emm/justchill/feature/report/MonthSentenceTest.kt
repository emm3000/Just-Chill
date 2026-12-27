package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals

class MonthSentenceTest {

    private val monthWithoutComparison: ReportUiState = ReportUiState(
        month = YearMonth(2026, Month.DECEMBER),
        totalFormatted = "S/\u00A01,284.50",
    )

    private val monthWithComparison: ReportUiState = monthWithoutComparison.copy(
        comparisonAmountFormatted = "S/\u00A0206",
        comparisonExactFormatted = "S/\u00A0205.70",
    )

    @Test
    fun `a month below the last one says the total and how much less`() {
        assertEquals(
            "Gastaste S/\u00A01,284.50, S/\u00A0205.70 menos que en noviembre.",
            monthSentence(monthWithComparison.copy(comparisonDirectionUp = false)),
        )
    }

    @Test
    fun `a month above the last one says how much more`() {
        assertEquals(
            "Gastaste S/\u00A01,284.50, S/\u00A0205.70 más que en noviembre.",
            monthSentence(monthWithComparison.copy(comparisonDirectionUp = true)),
        )
    }

    @Test
    fun `a month equal to the last one says so without a difference`() {
        val equalMonth: ReportUiState = monthWithComparison.copy(
            comparisonDirectionUp = null,
            comparisonExactFormatted = "S/\u00A00.00",
        )

        assertEquals("Gastaste S/\u00A01,284.50, lo mismo que en noviembre.", monthSentence(equalMonth))
    }

    @Test
    fun `a first month, or one after an empty month, says only its total`() {
        assertEquals("Gastaste S/\u00A01,284.50 en diciembre.", monthSentence(monthWithoutComparison))
    }

    @Test
    fun `income is received, not spent`() {
        assertEquals(
            "Recibiste S/\u00A01,284.50 en diciembre.",
            monthSentence(monthWithoutComparison.copy(selectedType = TransactionType.Income)),
        )
    }

    @Test
    fun `a month with income and no spend names the missing side`() {
        assertEquals("No tienes gastos en diciembre.", monthSentence(monthWithoutComparison.copy(isEmpty = true)))
    }

    @Test
    fun `an empty month says there are no movements`() {
        val emptyMonth: ReportUiState = monthWithoutComparison.copy(isEmpty = true, isMonthEmpty = true)

        assertEquals("No tienes movimientos en diciembre.", monthSentence(emptyMonth))
    }

    @Test
    fun `January is compared with December`() {
        val january: ReportUiState = monthWithComparison.copy(
            month = YearMonth(2027, Month.JANUARY),
            comparisonDirectionUp = true,
        )

        assertEquals(
            "Gastaste S/\u00A01,284.50, S/\u00A0205.70 más que en diciembre.",
            monthSentence(january),
        )
    }
}
