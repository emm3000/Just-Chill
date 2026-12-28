package com.emm.justchill.feature.loan.personloans

import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.Money
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PersonLoansPageTest {

    @Test
    fun `what is left leads with what was already given`() {
        assertEquals(
            PersonBalanceSummaryUi.Open("S/\u00A0245.00", "Ya te dio S/\u00A055.00 de S/\u00A0300.00"),
            page(concertTickets, birthdayLunch).summary,
        )
    }

    @Test
    fun `what the reader gave back is said of the reader`() {
        val fares: LoanWithPayments = borrowed("fares", 8_000L, december(3), payments = listOf(3_000L to december(10)))

        assertEquals(
            PersonBalanceSummaryUi.Open("S/\u00A050.00", "Ya le diste S/\u00A030.00 de S/\u00A080.00"),
            page(fares, direction = LoanDirection.Borrowed).summary,
        )
    }

    @Test
    fun `with nothing paid it says since when`() {
        assertEquals(
            PersonBalanceSummaryUi.Open("S/\u00A040.00", "Desde el 14 de diciembre"),
            page(airportTaxi, direction = LoanDirection.Borrowed).summary,
        )
    }

    @Test
    fun `a debt settled before the open one began is not counted as given`() {
        val paidInNovember: LoanWithPayments = lent(
            "old",
            8_000L,
            november(1),
            payments = listOf(8_000L to november(9)),
        )

        assertEquals("Desde el 12 de diciembre", openSummary(paidInNovember, birthdayLunch).progress)
    }

    @Test
    fun `a debt settled the day the open one began is not counted as given`() {
        val paidThatDay: LoanWithPayments = lent("old", 8_000L, november(1), payments = listOf(8_000L to december(12)))

        assertEquals("Desde el 12 de diciembre", openSummary(paidThatDay, birthdayLunch).progress)
    }

    @Test
    fun `a debt settled the day after the open one began is counted as given`() {
        val paidLater: LoanWithPayments = lent("old", 8_000L, november(1), payments = listOf(8_000L to december(13)))

        assertEquals(
            "Ya te dio S/\u00A080.00 de S/\u00A0200.00",
            openSummary(paidLater, birthdayLunch).progress,
        )
    }

    @Test
    fun `a direction with nothing left says when it was settled with its total`() {
        assertEquals(
            PersonBalanceSummaryUi.Settled("El 20 de diciembre. Fueron S/\u00A0150.00 en total."),
            page(paidSneakers).summary,
        )
    }

    @Test
    fun `whoever overpaid is settled for what was due`() {
        val overpaid: LoanWithPayments = lent("over", 1_000L, december(2), payments = listOf(1_001L to december(20)))

        assertEquals(
            PersonBalanceSummaryUi.Settled("El 20 de diciembre. Fueron S/\u00A010.00 en total."),
            page(overpaid).summary,
        )
    }

    @Test
    fun `one cent left is still open`() {
        val almost: LoanWithPayments = lent("almost", 1_000L, december(2), payments = listOf(999L to december(20)))

        assertEquals("S/\u00A00.01", openSummary(almost).remaining)
    }

    @Test
    fun `settled without a payment has no day to tell`() {
        assertEquals(PersonBalanceSummaryUi.Settled(null), page(lent("nothing", 0L, december(2))).summary)
    }

    @Test
    fun `a new debt after everything was settled opens the direction again`() {
        val newDebt: LoanWithPayments = lent("new", 2_000L, december(27))

        assertEquals(PersonBalanceSummaryUi.Open("S/\u00A020.00", "Desde ayer"), page(paidSneakers, newDebt).summary)
    }

    @Test
    fun `what is open the other way is told apart`() {
        assertEquals(
            OtherDirectionUi("También le debes", "Desde el 14 de diciembre", "S/\u00A040.00"),
            page(concertTickets, airportTaxi).otherDirection,
        )
    }

    @Test
    fun `from what the reader owes the other way is what they are owed`() {
        assertEquals(
            OtherDirectionUi("También te debe", "Desde el 12 de diciembre", "S/\u00A0120.00"),
            page(birthdayLunch, airportTaxi, direction = LoanDirection.Borrowed).otherDirection,
        )
    }

    @Test
    fun `beside a settled direction the open one adds to nothing`() {
        assertEquals("Le debes", page(paidSneakers, airportTaxi).otherDirection?.title)
    }

    @Test
    fun `what the reader finished paying is still told`() {
        val paidBack: LoanWithPayments = borrowed("back", 4_000L, november(1), payments = listOf(4_000L to november(3)))

        assertEquals(
            OtherDirectionUi("Lo que le debías", "Terminaste de pagarle el 3 de noviembre", null),
            page(paidSneakers, paidBack).otherDirection,
        )
    }

    @Test
    fun `what they finished paying is still told`() {
        assertEquals(
            OtherDirectionUi("Lo que te debía", "Terminó de pagarte el 20 de diciembre", null),
            page(paidSneakers, airportTaxi, direction = LoanDirection.Borrowed).otherDirection,
        )
    }

    @Test
    fun `a direction that never was is not offered`() {
        assertNull(page(concertTickets).otherDirection)
    }

    @Test
    fun `a direction left without debts says so beside the other one`() {
        val page: PersonLoansPageUi.Loans = page(airportTaxi)

        assertEquals(PersonBalanceSummaryUi.NothingNoted, page.summary)
        assertEquals("Le debes", page.otherDirection?.title)
    }

    @Test
    fun `everything that happened is one list with the latest first`() {
        assertEquals(
            listOf("Te pagó", "Almuerzo de cumpleaños", "Entradas al concierto"),
            page(concertTickets, birthdayLunch, airportTaxi).events.map { it.title },
        )
    }

    @Test
    fun `a payment made at the hour of its debt goes above it`() {
        val paidAtOnce: LoanWithPayments = lent("once", 1_000L, december(2), payments = listOf(500L to december(2)))

        assertEquals(listOf("Te pagó", "Le prestaste"), page(paidAtOnce).events.map { it.title })
    }

    @Test
    fun `a payment names its debt when there is another`() {
        assertEquals("Entradas al concierto · 20 dic", page(concertTickets, birthdayLunch).events.first().secondLine)
    }

    @Test
    fun `a payment names its debt when the other one is settled`() {
        assertEquals("Entradas al concierto · 20 dic", paymentLineOf("concert", concertTickets, paidSneakers))
    }

    @Test
    fun `a payment of the only debt says just its day`() {
        assertEquals("20 dic", page(concertTickets, airportTaxi).events.first().secondLine)
    }

    @Test
    fun `a debt without a note is named by its day`() {
        val unnamed: LoanWithPayments = lent("unnamed", 9_000L, december(2), payments = listOf(100L to december(20)))

        assertEquals("Deuda del 2 dic · 20 dic", paymentLineOf("unnamed", unnamed, birthdayLunch))
    }

    @Test
    fun `debts that share a note are told apart by their day`() {
        val lunch: LoanWithPayments =
            lent("another", 9_000L, december(2), "Almuerzo de cumpleaños", listOf(100L to december(20)))

        assertEquals("Almuerzo de cumpleaños del 2 dic · 20 dic", paymentLineOf("another", lunch, birthdayLunch))
    }

    @Test
    fun `a note of forty letters names its debt whole`() {
        val note: String = "a".repeat(40)

        assertEquals("$note · 20 dic", paymentLineOf("noted", notedDebt(note), birthdayLunch))
    }

    @Test
    fun `a longer note is shortened in the name of its debt`() {
        assertEquals("${"a".repeat(40)}… · 20 dic", paymentLineOf("noted", notedDebt("a".repeat(41)), birthdayLunch))
    }

    @Test
    fun `a note of several lines is told in one`() {
        assertEquals("Pan y queso", page(lent("noted", 100L, december(2), "Pan\n y  queso ")).events.single().title)
    }

    @Test
    fun `a debt with interest says so beside what is due`() {
        val withInterest: LoanWithPayments = birthdayLunch.changeLoan {
            copy(
                totalDue = Money(13_200L),
                interestBps = 1_000,
            )
        }
        val event: LoanEventUi = page(withInterest).events.single()

        assertEquals(listOf("12 dic · con interés", "S/\u00A0132.00"), listOf(event.secondLine, event.amount))
    }

    @Test
    fun `a day of another year says which`() {
        assertEquals("31 dic 2025", page(lent("old", 100L, LocalDate(2025, Month.DECEMBER, 31))).events[0].secondLine)
    }

    @Test
    fun `money lent goes out while its payment comes in`() {
        assertEquals(listOf(true, false), page(concertTickets).events.map { it.isMoneyReceived })
    }

    @Test
    fun `money borrowed comes in while its payment goes out`() {
        val fares: LoanWithPayments = borrowed("fares", 8_000L, december(3), payments = listOf(3_000L to december(10)))
        val events: List<LoanEventUi> = page(fares, direction = LoanDirection.Borrowed).events

        assertEquals(listOf("Le pagaste" to false, "Te prestó" to true), events.map { it.title to it.isMoneyReceived })
    }

    @Test
    fun `a payment is subtracted on screen but not aloud`() {
        val payment: LoanEventUi = page(concertTickets).events.first()

        assertEquals("−S/\u00A055.00" to "S/\u00A055.00", payment.amount to payment.spokenAmount)
    }

    @Test
    fun `a debt titled by its note says aloud what it was`() {
        assertEquals("le prestaste S/\u00A0120.00", page(birthdayLunch).events.single().spokenAmount)
    }

    @Test
    fun `a payment goes to the oldest debt with something left`() {
        val settledFirst: LoanWithPayments = lent("settled", 100L, november(1), payments = listOf(100L to december(1)))

        assertEquals("concert", personState(birthdayLunch, settledFirst, concertTickets).oldestOpenLoanId)
    }

    @Test
    fun `of two debts of the same hour the lower id is the oldest`() {
        val sameHour: List<LoanWithPayments> = listOf(lent("b", 100L, december(2)), lent("a", 100L, december(2)))

        assertEquals("a", personState(*sameHour.toTypedArray()).oldestOpenLoanId)
    }

    @Test
    fun `an earlier hour of the same day is older`() {
        val morning: LoanWithPayments = lent("morning", 100L, december(2))
            .changeLoan { copy(lentAt = LocalDateTime(2026, Month.DECEMBER, 2, 8, 0)) }

        assertEquals("morning", personState(lent("a", 100L, december(2)), morning).oldestOpenLoanId)
    }

    private fun notedDebt(note: String): LoanWithPayments =
        lent("noted", 9_000L, december(2), note, listOf(100L to december(20)))

    private fun paymentLineOf(loanId: String, vararg loans: LoanWithPayments): String =
        page(*loans).events.first { it.loanId == loanId && it.key.startsWith("payment") }.secondLine

    private fun openSummary(vararg loans: LoanWithPayments): PersonBalanceSummaryUi.Open =
        page(*loans).summary as PersonBalanceSummaryUi.Open

    private fun page(
        vararg loans: LoanWithPayments,
        direction: LoanDirection = LoanDirection.Lent,
    ): PersonLoansPageUi.Loans = personState(*loans, direction = direction).page as PersonLoansPageUi.Loans
}
