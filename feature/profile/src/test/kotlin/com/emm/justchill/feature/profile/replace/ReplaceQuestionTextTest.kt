package com.emm.justchill.feature.profile.replace

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.preview.LeftAlone
import com.emm.justchill.core.domain.shared.backup.preview.OnlyOnPhone
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReplaceQuestionTextTest {

    private val today = LocalDate(2026, Month.DECEMBER, 28)

    @Test
    fun `the moment of the copy has its day with its time`() {
        assertEquals("15 dic, 21:40", copyMomentText(LocalDateTime(2026, Month.DECEMBER, 15, 21, 40), today))
        assertEquals("15 dic, 9:05", copyMomentText(LocalDateTime(2026, Month.DECEMBER, 15, 9, 5), today))
    }

    @Test
    fun `a copy of another year says which`() {
        assertEquals("15 dic 2025, 21:40", copyMomentText(LocalDateTime(2025, Month.DECEMBER, 15, 21, 40), today))
    }

    @Test
    fun `what is only here is counted`() {
        val lossByLedger: Map<OnlyOnPhone, String> = mapOf(
            nothingLost.copy(movements = 1_300, debts = 1) to
                "1,300 movimientos y 1 deuda solo están aquí. Se borran y no se pueden recuperar.",
            nothingLost.copy(movements = 1) to "1 movimiento solo está aquí. Se borra y no se puede recuperar.",
            nothingLost.copy(debts = 2) to "2 deudas solo están aquí. Se borran y no se pueden recuperar.",
            nothingLost.copy(paymentsOfDebtsThatStay = 1, payments = 1) to
                "1 abono solo está aquí. Se borra y no se puede recuperar.",
        )

        for ([lost: OnlyOnPhone, sentence: String] in lossByLedger) {
            assertEquals(sentence, questionOf(onlyOnPhone = lost).lossSentence())
        }
    }

    @Test
    fun `the payments of a lost debt are not told apart from it`() {
        assertEquals(
            "1 deuda solo está aquí. Se borra y no se puede recuperar.",
            questionOf(onlyOnPhone = nothingLost.copy(debts = 1, payments = 3)).lossSentence(),
        )
        assertEquals(
            "1 deuda y 2 abonos de otras deudas solo están aquí. Se borran y no se pueden recuperar.",
            questionOf(onlyOnPhone = nothingLost.copy(debts = 1, payments = 5, paymentsOfDebtsThatStay = 2))
                .lossSentence(),
        )
    }

    @Test
    fun `what was saved first can be recovered`() {
        assertEquals(
            "2 movimientos solo están aquí. Se borran de este teléfono y quedan en el archivo que guardaste.",
            questionOf(onlyOnPhone = nothingLost.copy(movements = 2)).copy(hasSavedPhoneFirst = true).lossSentence(),
        )
        assertEquals(
            "1 movimiento solo está aquí. Se borra de este teléfono y queda en el archivo que guardaste.",
            questionOf(onlyOnPhone = nothingLost.copy(movements = 1)).copy(hasSavedPhoneFirst = true).lossSentence(),
        )
    }

    @Test
    fun `a copy with everything of the phone still takes back what changed`() {
        assertEquals(
            "Nada de lo que tienes aquí falta en esa copia. Lo que cambiaste después vuelve a como estaba.",
            questionOf().lossSentence(),
        )
    }

    @Test
    fun `a limit alone is something to lose`() {
        val question: ReplaceQuestion =
            questionOf(onlyOnPhone = nothingLost.copy(monthsThatSetLimit = 1, limitInForce = Money(150_000L)))

        assertEquals("Esto solo está aquí. Se borra y no se puede recuperar.", question.lossSentence())
        assertEquals(listOf("Límite del mes: S/\u00A01,500"), question.preview.onlyOnPhone.namedLines())
    }

    @Test
    fun `the limit is never told as a number of months`() {
        val linesByLimit: Map<OnlyOnPhone, List<String>> = mapOf(
            nothingLost.copy(monthsThatSetLimit = 3, limitInForce = Money(150_000L)) to
                listOf("Límite del mes: S/\u00A01,500, y los de antes"),
            nothingLost.copy(monthsThatSetLimit = 2) to listOf("Límite del mes: el que pusiste antes"),
            nothingLost.copy(limitInForce = Money(150_000L)) to listOf("Límite del mes: S/\u00A01,500"),
            nothingLost to emptyList(),
        )

        for ([lost: OnlyOnPhone, lines: List<String>] in linesByLimit) assertEquals(lines, lost.namedLines())
    }

    @Test
    fun `what was made by hand goes by its name`() {
        val lost: OnlyOnPhone = nothingLost.copy(
            accountsMadeByHand = listOf(accountNamed("BCP")),
            categoriesMadeByHand = listOf(categoryNamed("Gato"), categoryNamed("Hijos")),
        )

        assertEquals(listOf("Cuenta: BCP", "Categorías: Gato e Hijos"), lost.namedLines())
    }

    @Test
    fun `what could not be read of the copy is counted`() {
        val sentenceByCount: Map<Int, String?> = mapOf(
            0 to null,
            1 to "No pudimos leer 1 cosa de esta copia. No vas a traerla.",
            3 to "No pudimos leer 3 cosas de esta copia. No vas a traerlas.",
        )

        for ([count: Int, sentence: String?] in sentenceByCount) {
            assertEquals(sentence, questionOf(unreadRowsOfCopy = count).unreadSentence())
        }
    }

    @Test
    fun `each failure says that the phone did not change`() {
        val failuresWithNoChange: List<ReplaceFailure> = ReplaceFailure.entries - ReplaceFailure.PhoneChanged

        for (failure: ReplaceFailure in failuresWithNoChange) {
            assertEquals(1, Regex("[Nn]o cambió").findAll(failure.toText()).count(), failure.toText())
        }
    }

    @Test
    fun `what an old copy leaves alone is told with the reason`() {
        val textByLeftAlone: Map<LeftAlone, List<String>> = mapOf(
            LeftAlone(lentDebts = 0, borrowedDebts = 2, monthsThatSetLimit = 0) to listOf(
                "Esa copia es de antes de que pudieras anotar lo que debes",
                "Tus 2 deudas por pagar se quedan como están.",
            ),
            LeftAlone(lentDebts = 0, borrowedDebts = 1, monthsThatSetLimit = 0) to listOf(
                "Esa copia es de antes de que pudieras anotar lo que debes",
                "Tu deuda por pagar se queda como está.",
            ),
            LeftAlone(lentDebts = 0, borrowedDebts = 0, monthsThatSetLimit = 3) to listOf(
                "Esa copia es de antes de que pudieras poner un límite",
                "Tu límite del mes se queda como está.",
            ),
            LeftAlone(lentDebts = 0, borrowedDebts = 1, monthsThatSetLimit = 1) to listOf(
                "Esa copia es de antes de que pudieras anotar lo que debes",
                "Tu deuda por pagar y tu límite del mes se quedan como están.",
            ),
            LeftAlone(lentDebts = 2, borrowedDebts = 1, monthsThatSetLimit = 0) to listOf(
                "Esa copia es de antes de que pudieras anotar deudas",
                "Tus 3 deudas se quedan como están.",
            ),
        )

        for ([leftAlone: LeftAlone, words: List<String>] in textByLeftAlone) {
            val text: LeftAloneText? = leftAlone.toText()
            assertEquals(words, listOf(text?.title, text?.detail))
        }
    }

    @Test
    fun `a copy that leaves nothing alone says nothing of it`() {
        assertNull(nothingLeftAlone.toText())
    }
}
