package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class EditTransactionTextsTest {

    private val today: LocalDate = LocalDate.parse("2026-12-27")
    private val lunchDeleted: DeletedMovement = DeletedMovement(
        type = TransactionType.Spend,
        note = "Almuerzo",
        categoryName = "Comida",
        amount = Money(1_800L),
        undo = Undo {},
    )

    @Test
    fun `the day is written against today`() {
        val written: Map<String, String> = mapOf(
            "2026-12-27" to "Hoy",
            "2026-12-26" to "Ayer",
            "2026-12-25" to "Viernes 25 de diciembre",
            "2026-01-01" to "Jueves 1 de enero",
            "2025-12-31" to "Miércoles 31 de diciembre de 2025",
        )

        written.forEach { (day: String, words: String) ->
            assertEquals(words, LocalDate.parse(day).writtenDay(today))
        }
    }

    @Test
    fun `the notice names what the row was called`() {
        val notices: Map<DeletedMovement, String> = mapOf(
            lunchDeleted to "Borraste Almuerzo, S/\u00A018.00",
            lunchDeleted.copy(note = " ") to "Borraste Comida, S/\u00A018.00",
            lunchDeleted.copy(note = "", categoryName = null) to "Borraste un gasto de S/\u00A018.00",
            lunchDeleted.copy(type = TransactionType.Income, note = "", categoryName = null) to
                "Borraste un ingreso de S/\u00A018.00",
        )

        notices.forEach { (deleted: DeletedMovement, words: String) -> assertEquals(words, deleted.notice()) }
    }
}
