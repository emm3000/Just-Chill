package com.emm.justchill.core.presentation.amount

import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteAll
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteLast
import com.emm.justchill.core.presentation.amount.KeypadKey.Digit
import com.emm.justchill.core.presentation.amount.KeypadKey.Point
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TypedAmountTest {

    @Test
    fun `eighteen soles take two keys`() {
        assertEquals(Money(1_800L), press(Digit(1), Digit(8)).money)
    }

    @Test
    fun `a digit is written after the ones before`() {
        assertEquals("18.5", typing("18.5").text)
    }

    @Test
    fun `a point first writes the zero before it`() {
        assertEquals("0.", press(Point).text)
    }

    @Test
    fun `a second point is refused`() {
        assertRefused("18.", Point)
        assertRefused("18.5", Point)
    }

    @Test
    fun `a digit takes the place of a lone zero`() {
        assertEquals("5", typing("05").text)
    }

    @Test
    fun `a point after a lone zero keeps it`() {
        assertEquals("0.5", typing("0.5").text)
    }

    @Test
    fun `a second zero before any other digit is refused`() {
        assertRefused("0", Digit(0))
    }

    @Test
    fun `a second decimal is taken`() {
        assertEquals("18.50", typing("18.50").text)
    }

    @Test
    fun `a third decimal is refused`() {
        assertRefused("18.50", Digit(9))
    }

    @Test
    fun `a seventh digit is taken`() {
        assertEquals("1234567", typing("1234567").text)
    }

    @Test
    fun `an eighth digit is refused`() {
        assertRefused("1234567", Digit(8))
    }

    @Test
    fun `seven digits leave room for two decimals`() {
        assertEquals("9999999.99", typing("9999999.99").text)
    }

    @Test
    fun `delete takes the last digit away`() {
        assertEquals("1", typing("18").after(DeleteLast).text)
    }

    @Test
    fun `delete takes the point away once no decimal is left`() {
        assertEquals("18", typing("18.").after(DeleteLast).text)
    }

    @Test
    fun `deleting the only digit leaves nothing typed`() {
        assertEquals("", typing("8").after(DeleteLast).text)
    }

    @Test
    fun `delete with nothing typed is refused`() {
        assertRefused("", DeleteLast)
    }

    @Test
    fun `delete all leaves nothing typed`() {
        assertEquals("", typing("1250.5").after(DeleteAll).text)
    }

    @Test
    fun `a key that is taken leaves the count of refused ones as it was`() {
        val refusedOnce: TypedAmount = typing("18.").after(Point)

        assertEquals(1, refusedOnce.after(Digit(5)).refusedKeyCount)
    }

    @Test
    fun `what is typed is worth its cents`() {
        val cents: Map<String, Long> = mapOf(
            "" to 0L,
            "0" to 0L,
            "0." to 0L,
            "0.05" to 5L,
            "." to 0L,
            ".5" to 50L,
            "18" to 1_800L,
            "18." to 1_800L,
            "18.5" to 1_850L,
            "18.05" to 1_805L,
            "9999999.99" to 999_999_999L,
        )

        cents.forEach { [text: String, expected: Long] -> assertEquals(Money(expected), TypedAmount(text).money, text) }
    }

    @Test
    fun `what is typed is shown as typed`() {
        val shown: Map<String, String> = mapOf(
            "0" to "0",
            "0." to "0.",
            ".5" to "0.5",
            "18" to "18",
            "18." to "18.",
            "18.5" to "18.5",
            "18.50" to "18.50",
            "1250.5" to "1,250.5",
            "9999999.99" to "9,999,999.99",
        )

        shown.forEach { [text: String, expected: String] -> assertEquals(expected, TypedAmount(text).shown, text) }
    }

    @Test
    fun `nothing typed is shown as a zero`() {
        assertEquals("0", TypedAmount().shown)
    }

    @Test
    fun `what is typed is spoken as typed`() {
        assertEquals("S/\u00A01,250.5", TypedAmount("1250.5").spoken)
    }

    @Test
    fun `a point with no decimal yet is spoken`() {
        assertEquals("S/\u00A018, punto", TypedAmount("18.").spoken)
    }

    @Test
    fun `nothing typed is spoken in words`() {
        assertEquals("Sin monto", TypedAmount().spoken)
    }

    @Test
    fun `a saved amount of whole soles is edited without decimals`() {
        assertEquals(TypedAmount("1800"), Money(180_000L).toTypedAmount())
    }

    @Test
    fun `a saved amount with cents is edited with both decimals`() {
        assertEquals(TypedAmount("18.50"), Money(1_850L).toTypedAmount())
        assertEquals(TypedAmount("0.05"), Money(5L).toTypedAmount())
    }

    @Test
    fun `a saved zero is edited as nothing typed`() {
        assertEquals(TypedAmount(), Money.Zero.toTypedAmount())
    }

    @Test
    fun `a saved amount past seven digits is kept whole`() {
        val saved = Money(1_234_567_850L)

        assertEquals(saved, saved.toTypedAmount().money)
    }

    @Test
    fun `an amount below zero is not something typed`() {
        assertFailsWith<IllegalArgumentException> { Money(-1_850L).toTypedAmount() }
    }

    @Test
    fun `a text that is no amount being typed is rejected`() {
        listOf("05", "1.234", "1,250", "1.2.3", "-5", "S/ 5").forEach { text: String ->
            assertFailsWith<IllegalArgumentException>(text) { TypedAmount(text) }
        }
    }

    private fun press(vararg keys: KeypadKey): TypedAmount =
        keys.fold(TypedAmount()) { typed: TypedAmount, key: KeypadKey -> typed.after(key) }

    private fun typing(text: String): TypedAmount =
        press(*text.map { char: Char -> if (char == '.') Point else Digit(char.digitToInt()) }.toTypedArray())

    private fun assertRefused(typed: String, key: KeypadKey) {
        assertEquals(TypedAmount(typed, refusedKeyCount = 1), typing(typed).after(key))
    }

    @Test
    fun `text from a keyboard is taken without its spare zeros`() {
        val taken: List<String?> =
            listOf("", "18", "007", "0", "00", ".5", "0.5", "10,5", "10.", "9999999.99")
                .map { text: String -> typedAmountOrNull(text)?.text }

        assertEquals(listOf("", "18", "7", "0", "0", ".5", "0.5", "10.5", "10.", "9999999.99"), taken)
    }

    @Test
    fun `the zero before the point can be deleted`() {
        assertEquals(".5", typedAmountOrNull(".5")?.text)
    }

    @Test
    fun `text that is no amount is refused`() {
        val refused: List<String> = listOf("abc", "-1", "1.234", "1.2.3", "10000000")

        assertEquals(emptyList(), refused.mapNotNull(::typedAmountOrNull))
    }
}
