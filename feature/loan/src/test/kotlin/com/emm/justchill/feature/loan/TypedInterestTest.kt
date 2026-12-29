package com.emm.justchill.feature.loan

import kotlin.test.Test
import kotlin.test.assertEquals

class TypedInterestTest {

    @Test
    fun `the whole amount is the highest interest`() {
        assertEquals(listOf(true, false), listOf("100", "100.01").map { canChangeInterest(from = "", to = it) })
    }

    @Test
    fun `what the parser would not read is refused`() {
        listOf("12.345", "1.2.3", "1,2.3", "a", "-1", "1 2", "1%2", "%", " ").forEach { refused: String ->
            assertEquals(false, canChangeInterest(from = "", to = refused), "\"$refused\"")
        }
    }

    @Test
    fun `an interest pasted with its sign or with spaces is taken`() {
        listOf("10%", "10 %", " 10 ", "7,5\u00A0%").forEach { pasted: String ->
            assertEquals(true, canChangeInterest(from = "", to = pasted), "\"$pasted\"")
        }
    }

    @Test
    fun `a sign or a space typed beside the interest is refused`() {
        listOf("10%", "10 ", " 10").forEach { typed: String ->
            assertEquals(false, canChangeInterest(from = "10", to = typed), "\"$typed\"")
        }
    }

    @Test
    fun `everything can be deleted`() {
        assertEquals(listOf(true, true, true), listOf("10", "%", "").map { canChangeInterest(from = "10%", to = it) })
    }

    @Test
    fun `an interest above the limit is refused without losing the one there was`() {
        assertEquals(
            TypedInterest("100", isLastEditRefused = true, refusalCount = 1),
            TypedInterest("100").refusing("100.01"),
        )
    }

    @Test
    fun `a letter is not told as an interest above the limit`() {
        assertEquals(TypedInterest("99"), TypedInterest("99").refusing("99a"))
    }

    @Test
    fun `what is no number is not told as an interest above the limit`() {
        listOf("10%5", "12%5", "10 5", "100.123", "1.2.345").forEach { refused: String ->
            assertEquals(TypedInterest("10%"), TypedInterest("10%").refusing(refused), "\"$refused\"")
        }
    }

    @Test
    fun `an interest above the limit pasted with its sign is told`() {
        assertEquals(1, TypedInterest("10").refusing("101 %").refusalCount)
    }

    @Test
    fun `the next edit that fits ends the refusal`() {
        val refused: TypedInterest = TypedInterest("99").refusing("999")

        assertEquals(TypedInterest("9", isLastEditRefused = false, refusalCount = 1), refused.typed("9"))
    }

    @Test
    fun `each refused edit counts, so it can be told again`() {
        assertEquals(2, TypedInterest("99").refusing("999").refusing("998").refusalCount)
    }

    @Test
    fun `an interest of nothing has no percentage to show`() {
        assertEquals(listOf(null, null), listOf("", "0").map { TypedInterest(it).percentLabel })
    }

    @Test
    fun `an interest is shown as it is written, with no zeros at the end`() {
        val shown: Map<String, String> =
            mapOf("7.5" to "7.5%", "7,50" to "7.5%", "7.25" to "7.25%", "7.05" to "7.05%", "10" to "10%")

        assertEquals(shown.values.toList(), shown.keys.map { TypedInterest(it).percentLabel })
    }

    @Test
    fun `a stored interest opens in its field with no zeros at the end`() {
        assertEquals(listOf("7.5", "7.25", "10"), listOf(750, 725, 1_000).map { typedInterestOf(it).text })
    }
}
