package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanWithPayments
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PersonPaymentRequestTest {

    @Test
    fun `the message explains where the amount comes from`() {
        assertEquals(
            "Hola, Ana Torres. ¿Me puedes pagar los S/\u00A0245.00 cuando tengas? " +
                "Son S/\u00A0180.00 de «Entradas al concierto» y S/\u00A0120.00 de «Almuerzo de cumpleaños», " +
                "menos los S/\u00A055.00 que ya me diste. ¡Gracias!",
            requestFor(birthdayLunch, concertTickets),
        )
    }

    @Test
    fun `one debt with nothing paid is not counted again`() {
        assertEquals(
            "Hola, Ana Torres. ¿Me puedes pagar los S/\u00A0120.00 cuando tengas? " +
                "Son de «Almuerzo de cumpleaños». ¡Gracias!",
            requestFor(birthdayLunch),
        )
    }

    @Test
    fun `a debt with no note is told by its day`() {
        assertEquals(
            "Hola, Ana Torres. ¿Me puedes pagar los S/\u00A090.00 cuando tengas? Son del 3 de diciembre. ¡Gracias!",
            requestFor(lent("plain", 9_000L, december(3))),
        )
    }

    @Test
    fun `three debts are told one by one`() {
        assertTrue("S/\u00A090.00 del 3 de diciembre" in requestFor(*threeDebts()))
    }

    @Test
    fun `more than three debts are told as one amount`() {
        assertEquals(
            "Hola, Ana Torres. ¿Me puedes pagar los S/\u00A0336.00 cuando tengas? " +
                "Ya me diste S/\u00A055.00. ¡Gracias!",
            requestFor(*threeDebts(), lent("fourth", 100L, december(4))),
        )
    }

    @Test
    fun `a debt already paid is not part of the message`() {
        assertEquals(requestFor(birthdayLunch), requestFor(birthdayLunch, paidSneakers))
    }

    @Test
    fun `what the reader owes is not part of the message`() {
        assertEquals(requestFor(birthdayLunch), requestFor(birthdayLunch, airportTaxi))
    }

    private fun threeDebts(): Array<LoanWithPayments> =
        arrayOf(concertTickets, birthdayLunch, lent("plain", 9_000L, december(3)))

    private fun requestFor(vararg loans: LoanWithPayments): String = checkNotNull(personState(*loans).paymentRequest)
}
