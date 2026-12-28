package com.emm.justchill.feature.account

import org.junit.Test
import kotlin.test.assertEquals

class AccountTypeColumnsTest {

    @Test
    fun `the five types share a row while the widest label fits`() {
        assertEquals(5, columnsThatFit(widestLabel = 60, gap = 8, width = 332))
        assertEquals(3, columnsThatFit(widestLabel = 60, gap = 8, width = 331))
    }

    @Test
    fun `a label wider than a third of the row leaves two columns`() {
        assertEquals(3, columnsThatFit(widestLabel = 100, gap = 8, width = 316))
        assertEquals(2, columnsThatFit(widestLabel = 100, gap = 8, width = 315))
    }

    @Test
    fun `a label wider than half the row takes it alone`() {
        assertEquals(1, columnsThatFit(widestLabel = 100, gap = 8, width = 207))
    }
}
