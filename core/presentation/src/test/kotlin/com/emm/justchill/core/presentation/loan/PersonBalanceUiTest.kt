package com.emm.justchill.core.presentation.loan

import com.emm.justchill.core.domain.loan.PersonBalance
import com.emm.justchill.core.domain.shared.Money
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PersonBalanceUiTest {

    private fun balance(remaining: Long, personKey: String = "ana", personName: String = "Ana") = PersonBalance(
        personKey = personKey,
        personName = personName,
        remaining = Money(remaining),
    )

    @Test
    fun `a zero remaining is settled`() {
        assertTrue(listOf(balance(remaining = 0L)).toUi().single().isSettled)
    }

    @Test
    fun `a nonzero remaining is not settled`() {
        assertFalse(listOf(balance(remaining = 100L)).toUi().single().isSettled)
    }

    @Test
    fun `a positive remaining takes success`() {
        assertEquals(PersonRemainingTone.Positive, listOf(balance(remaining = 100L)).toUi().single().tone)
    }

    @Test
    fun `a settled balance is the muted step, not success`() {
        assertEquals(PersonRemainingTone.Muted, listOf(balance(remaining = 0L)).toUi().single().tone)
    }

    @Test
    fun `an unsettled, non-positive remaining stays monochrome, not muted`() {
        assertEquals(PersonRemainingTone.Neutral, listOf(balance(remaining = -100L)).toUi().single().tone)
    }
}
