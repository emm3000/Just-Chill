package com.emm.justchill.feature.transaction.edit

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.transaction.TransactionType
import kotlin.test.Test
import kotlin.test.assertEquals

class EditTransactionTextsTest {

    private val lunchDeleted: DeletedMovement = DeletedMovement(
        type = TransactionType.Spend,
        note = "Almuerzo",
        categoryName = "Comida",
        amount = Money(1_800L),
        undo = Undo {},
    )

    @Test
    fun `the notice names what the row was called`() {
        val notices: Map<DeletedMovement, String> = mapOf(
            lunchDeleted to "Borraste Almuerzo, S/\u00A018.00",
            lunchDeleted.copy(note = " ") to "Borraste Comida, S/\u00A018.00",
            lunchDeleted.copy(note = "", categoryName = null) to "Borraste un gasto de S/\u00A018.00",
            lunchDeleted.copy(type = TransactionType.Income, note = "", categoryName = null) to
                "Borraste un ingreso de S/\u00A018.00",
        )

        notices.forEach { [deleted: DeletedMovement, words: String] -> assertEquals(words, deleted.notice()) }
    }
}
