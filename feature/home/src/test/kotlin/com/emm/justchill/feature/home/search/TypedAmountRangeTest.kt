package com.emm.justchill.feature.home.search

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionFilter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TypedAmountRangeTest {

    @Test
    fun `a smallest amount alone leaves the other end open`() {
        assertEquals(TransactionFilter(minAmount = Money(1_000L)), applied("10", ""))
    }

    @Test
    fun `a largest amount alone leaves the other end open`() {
        assertEquals(TransactionFilter(maxAmount = Money(5_000L)), applied("", "50"))
    }

    @Test
    fun `swapped ends are put in order`() {
        assertEquals(TransactionFilter(minAmount = Money(1_000L), maxAmount = Money(5_000L)), applied("50", "10"))
    }

    @Test
    fun `equal ends are one amount`() {
        assertEquals(TransactionFilter(minAmount = Money(1_050L), maxAmount = Money(1_050L)), applied("10.5", "10.50"))
    }

    @Test
    fun `from zero is no smallest amount`() {
        assertEquals(TransactionFilter(maxAmount = Money(5_000L)), applied("0", "50"))
    }

    @Test
    fun `up to zero is kept`() {
        assertEquals(TransactionFilter(maxAmount = Money.Zero), applied("", "0"))
    }

    @Test
    fun `up to zero opens again as zero`() {
        assertEquals("0", TransactionFilter(maxAmount = Money.Zero).toTypedAmountRange().largest.text)
    }

    @Test
    fun `clearing both ends keeps the word`() {
        val ranged = TransactionFilter(query = "taxi", minAmount = Money(1_000L), maxAmount = Money(5_000L))

        assertEquals(TransactionFilter(query = "taxi"), ranged.within(TypedAmountRange()))
    }

    @Test
    fun `text that is not an amount is not taken`() {
        assertTrue(TypedAmountRange().withSmallest("abc").isEmpty)
    }

    @Test
    fun `a space typed beside an amount is refused`() {
        assertFalse(canBeAmount(from = "12", to = "12 "))
        assertFalse(canBeAmount(from = "", to = " "))
    }

    @Test
    fun `an amount pasted between spaces is taken`() {
        assertTrue(canBeAmount(from = "", to = " 12.5 "))
    }

    private fun applied(smallest: String, largest: String): TransactionFilter =
        TransactionFilter.None.within(TypedAmountRange().withSmallest(smallest).withLargest(largest))
}
