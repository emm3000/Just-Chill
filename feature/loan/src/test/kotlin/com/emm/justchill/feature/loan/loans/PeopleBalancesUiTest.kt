package com.emm.justchill.feature.loan.loans

import com.emm.justchill.core.domain.loan.DirectedPersonBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.feature.loan.today
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PeopleBalancesUiTest {

    @Test
    fun `the two totals are never netted`() {
        val balances: PeopleBalancesUi = listOf(lentToAna, lentToLuis, borrowedFromRosa).toUi(today)

        assertEquals(
            listOf<String?>("S/\u00A0365.00", "S/\u00A080.00"),
            listOf(balances.lent?.total, balances.borrowed?.total),
        )
    }

    @Test
    fun `the same person is in both lists`() {
        val borrowedFromAna: DirectedPersonBalance = open("Ana Torres", LoanDirection.Borrowed, cents = 4_000L)

        val balances: PeopleBalancesUi = listOf(lentToAna, borrowedFromAna).toUi(today)

        assertEquals(
            listOf<List<String?>?>(listOf("S/\u00A0245.00"), listOf("S/\u00A040.00")),
            listOf(balances.lent, balances.borrowed).map { side -> side?.people?.map { it.remaining } },
        )
    }

    @Test
    fun `a direction with nothing open has no total`() {
        assertNull(listOf(lentToAna, settled("Rosa", LoanDirection.Borrowed, decemberDay)).toUi(today).borrowed)
    }

    @Test
    fun `a settled person is not among those who owe`() {
        val balances: PeopleBalancesUi = listOf(lentToAna, settledByJuan).toUi(today)

        assertEquals(listOf("Ana Torres"), balances.lent?.people?.map { it.personName })
        assertEquals(listOf("Juan"), balances.settled.map { it.personName })
    }

    @Test
    fun `whoever is settled one way is not up to date while the other way is open`() {
        val settledByRosa: DirectedPersonBalance = settled("Rosa", LoanDirection.Lent, decemberDay)

        val balances: PeopleBalancesUi = listOf(borrowedFromRosa, settledByRosa).toUi(today)

        assertEquals(listOf("Rosa"), balances.borrowed?.people?.map { it.personName })
        assertEquals(emptyList(), balances.settled)
    }

    @Test
    fun `somebody settled both ways is one row that tells the latest`() {
        val balances: PeopleBalancesUi = listOf(
            settled("Juan", LoanDirection.Lent, novemberDay),
            settled("Juan", LoanDirection.Borrowed, decemberDay),
        ).toUi(today)

        assertEquals(listOf<String?>("Terminaste de pagarle el 20 de diciembre"), balances.settled.map { it.dateLine })
    }

    @Test
    fun `somebody settled both ways on one day tells what was lent`() {
        val balances: PeopleBalancesUi = listOf(
            settled("Juan", LoanDirection.Borrowed, decemberDay),
            settled("Juan", LoanDirection.Lent, decemberDay),
        ).toUi(today)

        assertEquals(listOf(LoanDirection.Lent), balances.settled.map { it.direction })
    }

    @Test
    fun `an open balance says since when`() {
        assertEquals("Desde el 22 de noviembre", lentToAna.toRow(today).dateLine)
    }

    @Test
    fun `whoever finished paying the reader says when`() {
        assertEquals("Terminó de pagarte el 20 de diciembre", settledByJuan.toRow(today).dateLine)
    }

    @Test
    fun `somebody settled without a payment has no date`() {
        assertNull(settled("Juan", LoanDirection.Lent, lastPaidOn = null).toRow(today).dateLine)
    }
}
