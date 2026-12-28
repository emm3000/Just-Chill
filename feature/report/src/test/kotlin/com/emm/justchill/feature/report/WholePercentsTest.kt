package com.emm.justchill.feature.report

import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals

class WholePercentsTest {

    @Test
    fun `three equal parts add up to a hundred`() {
        assertEquals(listOf(34, 33, 33), wholePercents(listOf(Money(100L), Money(100L), Money(100L))))
    }

    @Test
    fun `the part that lost the most when rounded down is the one rounded up`() {
        assertEquals(listOf(50, 33, 17), wholePercents(listOf(Money(500L), Money(332L), Money(168L))))
    }

    @Test
    fun `parts that are whole percents stay as they are`() {
        assertEquals(listOf(60, 40), wholePercents(listOf(Money(600L), Money(400L))))
    }

    @Test
    fun `a single part is the whole`() {
        assertEquals(listOf(100), wholePercents(listOf(Money(7L))))
    }

    @Test
    fun `nothing spent has no parts`() {
        assertEquals(emptyList(), wholePercents(emptyList()))
    }
}
