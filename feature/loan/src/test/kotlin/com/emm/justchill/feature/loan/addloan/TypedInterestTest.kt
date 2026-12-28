package com.emm.justchill.feature.loan.addloan

import kotlin.test.Test
import kotlin.test.assertEquals

class TypedInterestTest {

    @Test
    fun `the whole amount is the highest interest`() {
        val atTheLimit: TypedInterest = TypedInterest().edited("100")

        assertEquals(TypedInterest("100"), atTheLimit)
        assertEquals(10_000, atTheLimit.bps)
    }

    @Test
    fun `an interest one hundredth above the limit is not written`() {
        assertEquals(
            TypedInterest("100.0", isLastEditRefused = true, refusalCount = 1),
            TypedInterest("100.0").edited("100.01"),
        )
    }

    @Test
    fun `the next edit that fits ends the refusal`() {
        val refused: TypedInterest = TypedInterest("99").edited("999")

        assertEquals(TypedInterest("9", isLastEditRefused = false, refusalCount = 1), refused.edited("9"))
    }

    @Test
    fun `each refused edit counts, so it can be told again`() {
        assertEquals(2, TypedInterest("99").edited("999").edited("998").refusalCount)
    }

    @Test
    fun `an interest of nothing has no percentage to show`() {
        assertEquals(listOf(null, null, "7.50%"), listOf("", "0", "7,5").map { TypedInterest(it).percentLabel })
    }
}
