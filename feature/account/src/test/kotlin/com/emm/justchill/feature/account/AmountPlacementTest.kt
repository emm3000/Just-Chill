package com.emm.justchill.feature.account

import kotlin.test.Test
import kotlin.test.assertEquals

class AmountPlacementTest {

    @Test
    fun `a title and an amount that fill the row to the last pixel share the first line`() {
        assertEquals(
            AmountPlacement.BesideTitle,
            amountPlacement(titleWidth = 208, amountWidth = 80, gap = 12, room = 300, isMetaWhole = true),
        )
    }

    @Test
    fun `the amount takes the last line once the title does not fit beside it`() {
        assertEquals(
            AmountPlacement.LastLine,
            amountPlacement(titleWidth = 209, amountWidth = 80, gap = 12, room = 300, isMetaWhole = true),
        )
    }

    @Test
    fun `the amount takes the last line when the meta would break a word`() {
        assertEquals(
            AmountPlacement.LastLine,
            amountPlacement(titleWidth = 40, amountWidth = 80, gap = 12, room = 300, isMetaWhole = false),
        )
    }
}
