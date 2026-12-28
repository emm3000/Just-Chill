package com.emm.justchill.core.domain.loan

import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.ValidationCode
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PersonPaymentTest {

    private val novemberNoon: LocalDateTime = LocalDateTime(2026, Month.NOVEMBER, 22, 12, 0)
    private val decemberNoon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 5, 12, 0)

    private val oldest: LoanBalance = balance(id = "z-oldest", lentAt = novemberNoon, totalDue = 18_000L)
    private val newest: LoanBalance = balance(id = "a-newest", lentAt = decemberNoon, totalDue = 6_500L)

    @Test
    fun `the oldest loan is covered first`() {
        assertEquals(listOf("z-oldest" to 10_000L), partsOf(10_000L, newest, oldest))
    }

    @Test
    fun `what the oldest loan cannot take goes to the next one`() {
        assertEquals(listOf("z-oldest" to 18_000L, "a-newest" to 2_000L), partsOf(20_000L, newest, oldest))
    }

    @Test
    fun `a payment that settles the oldest loan exactly reaches no other`() {
        assertEquals(listOf("z-oldest" to 18_000L), partsOf(18_000L, newest, oldest))
    }

    @Test
    fun `one cent over the oldest loan reaches the next one`() {
        assertEquals(listOf("z-oldest" to 18_000L, "a-newest" to 1L), partsOf(18_001L, newest, oldest))
    }

    @Test
    fun `an hour decides between two loans of the same day`() {
        val lentLater: LoanBalance =
            balance(id = "a-later", lentAt = LocalDateTime(2026, Month.NOVEMBER, 22, 12, 1), totalDue = 5_000L)

        assertEquals(listOf("z-oldest" to 1_000L), partsOf(1_000L, lentLater, oldest))
    }

    @Test
    fun `the lower id is the oldest of two loans that share their date`() {
        val lowerId: LoanBalance = balance(id = "loan-1", lentAt = novemberNoon, totalDue = 5_000L)
        val higherId: LoanBalance = balance(id = "loan-2", lentAt = novemberNoon, totalDue = 5_000L)

        assertEquals(listOf("loan-1" to 5_000L, "loan-2" to 1_000L), partsOf(6_000L, higherId, lowerId))
    }

    @Test
    fun `a settled loan gets nothing`() {
        val settled: LoanBalance = oldest.copy(paidSoFar = oldest.loan.totalDue)

        assertEquals(listOf("a-newest" to 3_000L), partsOf(3_000L, settled, newest))
    }

    @Test
    fun `a loan paid in part takes only what is left`() {
        val almostPaid: LoanBalance = oldest.copy(paidSoFar = Money(17_999L))

        assertEquals(listOf("z-oldest" to 1L, "a-newest" to 2_999L), partsOf(3_000L, almostPaid, newest))
    }

    @Test
    fun `a loan with interest is covered up to its total due`() {
        val withInterest: LoanBalance = balance(id = "interest", lentAt = novemberNoon, totalDue = 11_000L, bps = 1_000)

        assertEquals(listOf("interest" to 11_000L, "a-newest" to 500L), partsOf(11_500L, withInterest, newest))
    }

    @Test
    fun `the parts add up to every amount that fits`() {
        val balances: List<LoanBalance> = listOf(
            balance(id = "one", lentAt = novemberNoon, totalDue = 1L),
            balance(id = "three", lentAt = decemberNoon, totalDue = 3L),
            balance(id = "seven", lentAt = decemberNoon, totalDue = 7L),
        )

        (1L..11L).forEach { cents: Long ->
            val payment: PersonPayment = payment(cents, balances)
            assertEquals(cents, payment.parts.sumOf { part: PaymentPart -> part.amount.cents }, "$cents cents")
        }
    }

    @Test
    fun `no part is ever zero`() {
        val settled: LoanBalance =
            balance(id = "between", lentAt = decemberNoon, totalDue = 100L).copy(paidSoFar = Money(100L))
        val balances: List<LoanBalance> = listOf(oldest, settled, newest)

        listOf(1L, 17_999L, 18_000L, 18_001L, 24_500L).forEach { cents: Long ->
            val amounts: List<Long> = payment(cents, balances).parts.map { part: PaymentPart -> part.amount.cents }
            assertEquals(amounts.filter { it > 0L }, amounts, "$cents cents")
        }
    }

    @Test
    fun `a payment equal to the person balance settles every loan`() {
        val payment: PersonPayment = payment(24_500L, listOf(newest, oldest))

        assertNull(payment.refusal)
        assertEquals(listOf(oldest.remaining, newest.remaining), payment.parts.map(PaymentPart::amount))
    }

    @Test
    fun `a payment one cent above the person balance is refused`() {
        assertRefused(ValidationCode.PaymentExceedsBalance, payment(24_501L, listOf(newest, oldest)))
    }

    @Test
    fun `a payment of zero is refused`() {
        assertRefused(ValidationCode.AmountMustBePositive, payment(0L, listOf(newest, oldest)))
    }

    @Test
    fun `a negative payment is refused`() {
        assertRefused(ValidationCode.AmountMustBePositive, payment(-1L, listOf(newest, oldest)))
    }

    @Test
    fun `a payment for a person with nothing left is refused`() {
        val settled: LoanBalance = oldest.copy(paidSoFar = oldest.loan.totalDue)

        assertRefused(ValidationCode.PaymentExceedsBalance, payment(1L, listOf(settled)))
    }

    @Test
    fun `what was overpaid on one loan lowers what the person can still pay`() {
        val overpaid: LoanBalance = oldest.copy(paidSoFar = Money(18_500L))
        val balances: List<LoanBalance> = listOf(overpaid, newest)

        assertEquals(listOf("a-newest" to 6_000L), partsOf(6_000L, overpaid, newest))
        assertRefused(ValidationCode.PaymentExceedsBalance, payment(6_001L, balances))
    }

    private fun assertRefused(expected: ValidationCode, payment: PersonPayment) {
        assertEquals(expected, payment.refusal)
        assertEquals(emptyList(), payment.parts)
    }

    private fun partsOf(cents: Long, vararg balances: LoanBalance): List<Pair<String, Long>> =
        payment(cents, balances.toList()).parts.map { part: PaymentPart -> part.loan.id.value to part.amount.cents }

    private fun payment(cents: Long, balances: List<LoanBalance>): PersonPayment =
        PersonPayment(LoansWithPerson("ana", LoanDirection.Lent, balances), Money(cents))

    private fun balance(id: String, lentAt: LocalDateTime, totalDue: Long, bps: Int = 0): LoanBalance = LoanBalance(
        loan = Loan(
            id = LoanId(id),
            personName = "Ana",
            personKey = "ana",
            principal = Money(10_000L),
            interestBps = bps,
            totalDue = Money(totalDue),
            note = "",
            lentAt = lentAt,
        ),
        paidSoFar = Money.Zero,
    )
}
