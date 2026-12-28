package com.emm.justchill.core.domain.transaction

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private val OTHER_AMOUNT: Money = Money(100L)

class TransactionSearchTest {

    @Test
    fun `an amount matches the movement of that amount`() {
        assertTrue(TransactionSearch("15.50").matches("almuerzo", Money(1_550L), categoryName = null))
    }

    @Test
    fun `a decimal amount does not match a note that holds only its whole part`() {
        assertFalse(TransactionSearch("15.50").matches("piso 15", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `a whole amount does not match a movement with cents over it`() {
        assertFalse(TransactionSearch("15").matches("almuerzo", Money(1_550L), categoryName = null))
    }

    @Test
    fun `an amount with a group separator matches a note that writes it the same way`() {
        assertTrue(TransactionSearch("3,200").matches("pago 3,200", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `an amount with a group separator matches a note that writes it without one`() {
        assertTrue(TransactionSearch("3,200").matches("pago 3200", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `an amount with its currency matches a note that writes it without one`() {
        assertTrue(TransactionSearch("S/ 15.50").matches("vuelto 15.50", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `a comma in a text is searched as written`() {
        assertFalse(TransactionSearch("pan,leche").matches("panleche", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `a blank query matches every movement`() {
        assertTrue(TransactionSearch("  ").matches("taxi", OTHER_AMOUNT, categoryName = null))
    }

    @Test
    fun `a word matches the name of the category without a note`() {
        assertTrue(TransactionSearch("comida").matches(description = "", OTHER_AMOUNT, categoryName = "Comida"))
    }

    @Test
    fun `the name of a category matches without its accents`() {
        assertTrue(TransactionSearch("CAFE").matches(description = "", OTHER_AMOUNT, categoryName = "Café"))
    }

    @Test
    fun `a word that is in neither the note nor the category does not match`() {
        assertFalse(TransactionSearch("taxi").matches("almuerzo", OTHER_AMOUNT, categoryName = "Comida"))
    }
}
