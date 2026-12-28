package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import kotlinx.datetime.atTime
import kotlin.test.Test
import kotlin.test.assertEquals

class BalancesByPersonAndDirectionTest {

    private val novemberFirst: LocalDate = LocalDate(2026, Month.NOVEMBER, 1)
    private val novemberTenth: LocalDate = LocalDate(2026, Month.NOVEMBER, 10)
    private val decemberThird: LocalDate = LocalDate(2026, Month.DECEMBER, 3)
    private val decemberTwentieth: LocalDate = LocalDate(2026, Month.DECEMBER, 20)

    @Test
    fun `what is left of every loan of a person is one balance`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 20_000L, paid = 5_000L),
            loan(totalDue = 9_500L),
        )

        assertEquals(listOf(Money(24_500L)), loans.openBalances().map { it.remaining })
    }

    @Test
    fun `the same person has one balance in each direction`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 24_500L, direction = LoanDirection.Lent),
            loan(totalDue = 8_000L, direction = LoanDirection.Borrowed),
        )

        assertEquals(
            listOf(
                LoanDirection.Lent to PersonBalanceStatus.Open(Money(24_500L), since = decemberThird),
                LoanDirection.Borrowed to PersonBalanceStatus.Open(Money(8_000L), since = decemberThird),
            ),
            loans.balancesByPersonAndDirection().map { it.direction to it.status },
        )
    }

    @Test
    fun `a person settled one way still has what is open the other way`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 24_500L, paid = 24_500L, lastPaidOn = decemberTwentieth, direction = LoanDirection.Lent),
            loan(totalDue = 8_000L, direction = LoanDirection.Borrowed),
        )

        assertEquals(
            setOf(
                LoanDirection.Lent to PersonBalanceStatus.Settled(lastPaidOn = decemberTwentieth),
                LoanDirection.Borrowed to PersonBalanceStatus.Open(Money(8_000L), since = decemberThird),
            ),
            loans.balancesByPersonAndDirection().map { it.direction to it.status }.toSet(),
        )
    }

    @Test
    fun `spellings that share a key are one person with the name of the latest loan`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(personName = "ana torres", lentOn = novemberFirst),
            loan(personName = "Ana Torres", lentOn = decemberTwentieth),
            loan(personName = "ANA TORRES", lentOn = decemberThird),
        )

        assertEquals(listOf("Ana Torres"), loans.balancesByPersonAndDirection().map { it.personName })
    }

    @Test
    fun `a person is written the same way in both directions`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(personName = "ana torres", lentOn = novemberFirst, direction = LoanDirection.Lent),
            loan(personName = "Ana Torres", lentOn = decemberThird, direction = LoanDirection.Borrowed),
        )

        assertEquals(listOf("Ana Torres", "Ana Torres"), loans.balancesByPersonAndDirection().map { it.personName })
    }

    @Test
    fun `a balance is as old as its oldest loan`() {
        val loans: List<LoanWithLastPayment> = listOf(loan(lentOn = decemberThird), loan(lentOn = novemberTenth))

        assertEquals(listOf(novemberTenth), loans.openBalances().map { it.since })
    }

    @Test
    fun `a loan already paid does not make a balance older`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 1_000L, paid = 1_000L, lentOn = novemberFirst, lastPaidOn = novemberTenth),
            loan(totalDue = 1_000L, paid = 999L, lentOn = novemberTenth, lastPaidOn = decemberThird),
            loan(lentOn = decemberThird),
        )

        assertEquals(listOf(novemberTenth), loans.openBalances().map { it.since })
    }

    @Test
    fun `a settled person was settled by the last payment of any loan`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 1_000L, paid = 1_000L, lastPaidOn = decemberTwentieth),
            loan(totalDue = 1_000L, paid = 1_000L, lastPaidOn = novemberTenth),
        )

        assertEquals(listOf(PersonBalanceStatus.Settled(decemberTwentieth)), loans.statuses())
    }

    @Test
    fun `one cent left is still open`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 1_000L, paid = 999L, lastPaidOn = decemberTwentieth),
        )

        assertEquals(listOf(PersonBalanceStatus.Open(Money(1L), since = decemberThird)), loans.statuses())
    }

    @Test
    fun `whoever paid more than was due is settled`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(totalDue = 1_000L, paid = 1_001L, lastPaidOn = decemberTwentieth),
        )

        assertEquals(listOf(PersonBalanceStatus.Settled(decemberTwentieth)), loans.statuses())
    }

    @Test
    fun `the largest balance comes first`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(personName = "Luis", totalDue = 12_000L),
            loan(personName = "Ana", totalDue = 24_500L),
        )

        assertEquals(listOf("Ana", "Luis"), loans.balancesByPersonAndDirection().map { it.personName })
    }

    @Test
    fun `equal balances go by name`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(personName = "Luis", totalDue = 12_000L),
            loan(personName = "Ana", totalDue = 12_000L),
        )

        assertEquals(listOf("Ana", "Luis"), loans.balancesByPersonAndDirection().map { it.personName })
    }

    @Test
    fun `whoever was settled last comes first among the settled`() {
        val loans: List<LoanWithLastPayment> = listOf(
            loan(personName = "Ana", totalDue = 1_000L, paid = 1_000L, lastPaidOn = novemberTenth),
            loan(personName = "Juan", totalDue = 1_000L, paid = 1_000L, lastPaidOn = decemberTwentieth),
        )

        assertEquals(listOf("Juan", "Ana"), loans.balancesByPersonAndDirection().map { it.personName })
    }

    private fun List<LoanWithLastPayment>.statuses(): List<PersonBalanceStatus> = balancesByPersonAndDirection().map {
        it.status
    }

    private fun List<LoanWithLastPayment>.openBalances(): List<PersonBalanceStatus.Open> =
        statuses().filterIsInstance<PersonBalanceStatus.Open>()

    private fun loan(
        personName: String = "Ana",
        totalDue: Long = 1_000L,
        paid: Long = 0L,
        lentOn: LocalDate = decemberThird,
        lastPaidOn: LocalDate? = null,
        direction: LoanDirection = LoanDirection.Lent,
    ): LoanWithLastPayment = LoanWithLastPayment(
        balance = LoanBalance(
            loan = Loan(
                id = LoanId("$personName-$direction-$lentOn-$totalDue"),
                personName = personName,
                personKey = personKey(personName),
                principal = Money(totalDue),
                interestBps = 0,
                totalDue = Money(totalDue),
                note = "",
                lentAt = lentOn.atTime(LocalTime(hour = 12, minute = 0)),
                direction = direction,
            ),
            paidSoFar = Money(paid),
        ),
        lastPaidOn = lastPaidOn,
    )
}
