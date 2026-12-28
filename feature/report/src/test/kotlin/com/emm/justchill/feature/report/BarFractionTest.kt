package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class BarFractionTest {

    @Test
    fun `a bar is drawn to the scale of the largest amount`() {
        assertEquals(0.25f, barFraction(Money(800L), largest = Money(3_200L)))
    }

    @Test
    fun `one cent beside a fortune still has a bar`() {
        assertEquals(0.03f, barFraction(Money(1L), largest = Money(999_999_999L)))
    }

    @Test
    fun `nothing has no bar`() {
        assertEquals(0f, barFraction(Money.Zero, largest = Money(3_200L)))
    }

    @Test
    fun `nothing beside nothing has no bar`() {
        assertEquals(0f, barFraction(Money.Zero, largest = Money.Zero))
    }
}
