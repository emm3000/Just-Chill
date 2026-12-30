package com.emm.justchill.core.domain.shared.backup.preview

import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.limit.MonthlyLimit
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.backup.DatedSnapshot
import com.emm.justchill.core.domain.shared.backup.LocalSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import org.junit.Test
import kotlin.coroutines.CoroutineContext
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import kotlin.time.Instant

class PreviewRestoreUseCaseTest {

    private val lima: TimeZone = TimeZoneContext.System.get("America/Lima")
    private val exportedAt: Instant = Instant.parse("2026-12-28T04:59:59Z")

    @Test
    fun `the last second of a day in Lima is still that day`() = runTest {
        assertEquals(
            LocalDateTime(2026, Month.DECEMBER, 27, 23, 59, 59),
            preview(emptyLedger, emptyLedger).copyTakenAt,
        )
    }

    @Test
    fun `midnight in Lima is the next day`() = runTest {
        val midnight: Instant = Instant.parse("2026-12-28T05:00:00Z")

        assertEquals(
            LocalDateTime(2026, Month.DECEMBER, 28, 0, 0),
            preview(emptyLedger, emptyLedger, midnight).copyTakenAt,
        )
    }

    @Test
    fun `each side is told in its own movements`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("a"), movement("b")))
        val copy: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("c")))

        val result: RestorePreview = preview(phone, copy)

        assertEquals(listOf(2, 1), listOf(result.phone.movements, result.copy.movements))
    }

    @Test
    fun `each side is told in its own debts`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(loans = listOf(debt("a"), debt("b", LoanDirection.Borrowed)))
        val copy: LocalSnapshot = emptyLedger.copy(loans = listOf(debt("c")))

        val result: RestorePreview = preview(phone, copy)

        assertEquals(listOf(2, 1), listOf(result.phone.debts, result.copy.debts))
    }

    @Test
    fun `a movement is only here by its id though the copy holds more of them`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("both"), movement("here")))
        val copy: LocalSnapshot =
            emptyLedger.copy(transactions = listOf(movement("both"), movement("x"), movement("y")))

        assertEquals(1, preview(phone, copy).onlyOnPhone.movements)
    }

    @Test
    fun `a movement that only the copy holds is not only here`() = runTest {
        val copy: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("deleted-here")))

        assertEquals(0, preview(emptyLedger, copy).onlyOnPhone.movements)
    }

    @Test
    fun `a movement with other content in the copy is not only here`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(transactions = listOf(movement("both")))
        val copy: LocalSnapshot =
            emptyLedger.copy(transactions = listOf(movement("both").copy(amount = Money(99L))))

        assertEquals(0, preview(phone, copy).onlyOnPhone.movements)
    }

    @Test
    fun `a debt is only here by its id though the copy holds more of them`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(loans = listOf(debt("both"), debt("here")))
        val copy: LocalSnapshot = emptyLedger.copy(loans = listOf(debt("both"), debt("x"), debt("y")))

        assertEquals(1, preview(phone, copy).onlyOnPhone.debts)
    }

    @Test
    fun `a payment of a debt that both sides hold can be only here`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(
            loans = listOf(debt("both")),
            loanPayments = listOf(payment("old", "both"), payment("new", "both")),
        )
        val copy: LocalSnapshot =
            emptyLedger.copy(loans = listOf(debt("both")), loanPayments = listOf(payment("old", "both")))

        assertEquals(1, preview(phone, copy).onlyOnPhone.payments)
    }

    @Test
    fun `the payments of a debt that is lost too are not counted among those of debts that stay`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(
            loans = listOf(debt("both"), debt("here")),
            loanPayments = listOf(payment("a", "both"), payment("b", "here"), payment("c", "here")),
        )
        val copy: LocalSnapshot = emptyLedger.copy(loans = listOf(debt("both")))

        assertEquals(1, preview(phone, copy).onlyOnPhone.paymentsOfDebtsThatStay)
    }

    @Test
    fun `a payment the copy holds without its debt is only here`() = runTest {
        val phone: LocalSnapshot =
            emptyLedger.copy(loans = listOf(debt("ana")), loanPayments = listOf(payment("paid", "ana")))
        val copy: LocalSnapshot = emptyLedger.copy(loanPayments = listOf(payment("paid", "ana")))

        assertEquals(1, preview(phone, copy).onlyOnPhone.payments)
    }

    @Test
    fun `a copy of lent debts takes none of the borrowed ones`() = runTest {
        val result: RestorePreview =
            preview(debtsBothWays, emptyLedger.copy(loanDirections = setOf(LoanDirection.Lent)))

        assertEquals(listOf(1, 1), listOf(result.onlyOnPhone.debts, result.onlyOnPhone.payments))
    }

    @Test
    fun `a copy of lent debts leaves the borrowed ones alone`() = runTest {
        val result: RestorePreview =
            preview(debtsBothWays, emptyLedger.copy(loanDirections = setOf(LoanDirection.Lent)))

        assertEquals(LeftAlone(lentDebts = 0, borrowedDebts = 2, monthsThatSetLimit = 0), result.leftAlone)
    }

    @Test
    fun `a copy older than the debts takes none`() = runTest {
        val result: RestorePreview = preview(debtsBothWays, emptyLedger.copy(loanDirections = emptySet()))

        assertEquals(listOf(0, 0), listOf(result.onlyOnPhone.debts, result.onlyOnPhone.payments))
    }

    @Test
    fun `a copy older than the debts leaves both directions alone`() = runTest {
        val result: RestorePreview = preview(debtsBothWays, emptyLedger.copy(loanDirections = emptySet()))

        assertEquals(LeftAlone(lentDebts = 1, borrowedDebts = 2, monthsThatSetLimit = 0), result.leftAlone)
    }

    @Test
    fun `a copy of both directions leaves no debt alone`() = runTest {
        assertEquals(
            LeftAlone(lentDebts = 0, borrowedDebts = 0, monthsThatSetLimit = 0),
            preview(debtsBothWays, emptyLedger).leftAlone,
        )
    }

    @Test
    fun `a limit the copy lacks is only here`() = runTest {
        assertEquals(1, preview(ledgerWithLimit, emptyLedger).onlyOnPhone.monthsThatSetLimit)
    }

    @Test
    fun `a limit the copy says was removed is only here`() = runTest {
        val copy: LocalSnapshot =
            emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = null)))

        assertEquals(1, preview(ledgerWithLimit, copy).onlyOnPhone.monthsThatSetLimit)
    }

    @Test
    fun `a limit of another amount in the same month is not only here`() = runTest {
        val copy: LocalSnapshot =
            emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = Money(200_000L))))

        assertEquals(0, preview(ledgerWithLimit, copy).onlyOnPhone.monthsThatSetLimit)
    }

    @Test
    fun `a removed limit is not only here`() = runTest {
        val phone: LocalSnapshot =
            emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = null)))

        assertEquals(0, preview(phone, emptyLedger).onlyOnPhone.monthsThatSetLimit)
    }

    @Test
    fun `a copy older than the limit takes none`() = runTest {
        assertEquals(0, preview(ledgerWithLimit, emptyLedger.copy(monthlyLimits = null)).onlyOnPhone.monthsThatSetLimit)
    }

    @Test
    fun `a copy older than the limit leaves it alone`() = runTest {
        assertEquals(1, preview(ledgerWithLimit, emptyLedger.copy(monthlyLimits = null)).leftAlone.monthsThatSetLimit)
    }

    @Test
    fun `a copy with an empty limits section leaves no limit alone`() = runTest {
        assertEquals(0, preview(ledgerWithLimit, emptyLedger).leftAlone.monthsThatSetLimit)
    }

    @Test
    fun `a limit in force that the copy removed in a later month is only here`() = runTest {
        val november: MonthlyLimit = limitFrom(Month.NOVEMBER)
        val phone: LocalSnapshot = emptyLedger.copy(monthlyLimits = listOf(november))
        val copy: LocalSnapshot =
            emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = null), november))

        val lost: OnlyOnPhone = preview(phone, copy).onlyOnPhone

        assertEquals(Money(150_000L), lost.limitInForce)
        assertEquals(0, lost.monthsThatSetLimit)
    }

    @Test
    fun `a limit in force that the copy has at another amount is only here`() = runTest {
        val copy: LocalSnapshot =
            emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = Money(200_000L))))

        assertEquals(Money(150_000L), preview(ledgerWithLimit, copy).onlyOnPhone.limitInForce)
    }

    @Test
    fun `a limit in force that the copy set in another month is not only here`() = runTest {
        val copy: LocalSnapshot = emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.NOVEMBER)))

        assertNull(preview(ledgerWithLimit, copy).onlyOnPhone.limitInForce)
    }

    @Test
    fun `a limit removed here is not in force`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(
            monthlyLimits = listOf(limitFrom(Month.DECEMBER, amount = null), limitFrom(Month.NOVEMBER)),
        )

        assertNull(preview(phone, emptyLedger).onlyOnPhone.limitInForce)
    }

    @Test
    fun `a copy older than the limit does not take the one in force`() = runTest {
        assertNull(preview(ledgerWithLimit, emptyLedger.copy(monthlyLimits = null)).onlyOnPhone.limitInForce)
    }

    @Test
    fun `an account made by hand that the copy lacks is named`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(accounts = listOf(seededAccount, accountMadeByHand))

        assertEquals(listOf(accountMadeByHand), preview(phone, emptyLedger).onlyOnPhone.accountsMadeByHand)
    }

    @Test
    fun `an account made by hand that the copy has under another name is not named`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(accounts = listOf(accountMadeByHand))
        val copy: LocalSnapshot = emptyLedger.copy(accounts = listOf(accountMadeByHand.copy(name = "Banco")))

        assertEquals(emptyList(), preview(phone, copy).onlyOnPhone.accountsMadeByHand)
    }

    @Test
    fun `a category made by hand that the copy lacks is named`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(categories = newInstall.categories + categoryMadeByHand)

        assertEquals(listOf(categoryMadeByHand), preview(phone, emptyLedger).onlyOnPhone.categoriesMadeByHand)
    }

    @Test
    fun `a category made by hand that the copy has under another name is not named`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(categories = listOf(categoryMadeByHand))
        val copy: LocalSnapshot = emptyLedger.copy(categories = listOf(categoryMadeByHand.copy(name = "Gato")))

        assertEquals(emptyList(), preview(phone, copy).onlyOnPhone.categoriesMadeByHand)
    }

    @Test
    fun `a renamed seeded category that the copy lacks counts as made by hand`() = runTest {
        val renamed: Category = seededFood.copy(name = "Menú")
        val phone: LocalSnapshot = newInstall.copy(categories = listOf(renamed, seededSalary))

        assertEquals(listOf(renamed), preview(phone, emptyLedger).onlyOnPhone.categoriesMadeByHand)
    }

    @Test
    fun `a category of the old seed that the copy lacks is not named`() = runTest {
        val phone: LocalSnapshot = emptyLedger.copy(categories = listOf(oldSeededFood))

        assertEquals(emptyList(), preview(phone, newInstall).onlyOnPhone.categoriesMadeByHand)
    }

    @Test
    fun `it says that the phone is untouched`() = runTest {
        assertTrue(preview(newInstall, emptyLedger).isPhoneUntouched)
    }

    @Test
    fun `it says that the phone was touched`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(transactions = listOf(movement("lunch")))

        assertFalse(preview(phone, newInstall).isPhoneUntouched)
    }

    @Test
    fun `it says how many rows of the copy could not be read`() = runTest {
        val previewRestore = PreviewRestoreUseCase({ newInstall }, twoSeeds, lima, Dispatchers.Unconfined)
        val copy = DatedSnapshot(exportedAt, emptyLedger, unreadRows = 3)

        assertEquals(3, previewRestore(copy).preview.unreadRowsOfCopy)
    }

    @Test
    fun `a movement saved after a preview changes the next one`() = runTest {
        var phone: LocalSnapshot = newInstall
        val previewRestore = PreviewRestoreUseCase({ phone }, twoSeeds, lima, Dispatchers.Unconfined)
        val copy = DatedSnapshot(exportedAt, emptyLedger, unreadRows = 0)
        val shown: RestorePreview = previewRestore(copy).preview

        phone = phone.copy(transactions = listOf(movement("saved-meanwhile")))

        assertNotEquals(shown, previewRestore(copy).preview)
    }

    @Test
    fun `a phone that did not change is the one already shown`() = runTest {
        val phone: LocalSnapshot = newInstall.copy(transactions = listOf(movement("lunch")))
        val previewRestore = PreviewRestoreUseCase({ phone.copy() }, twoSeeds, lima, Dispatchers.Unconfined)
        val copy = DatedSnapshot(exportedAt, emptyLedger, unreadRows = 0)
        val shown: PreviewedLedger = previewRestore(copy)

        assertSame(shown, previewRestore(copy, shown))
    }

    @Test
    fun `an amount edited with the same figures is another phone`() = runTest {
        var phone: LocalSnapshot = newInstall.copy(transactions = listOf(movement("lunch")))
        val previewRestore = PreviewRestoreUseCase({ phone }, twoSeeds, lima, Dispatchers.Unconfined)
        val copy = DatedSnapshot(exportedAt, emptyLedger, unreadRows = 0)
        val shown: PreviewedLedger = previewRestore(copy)

        phone = phone.copy(transactions = phone.transactions.map { it.copy(amount = Money(990L)) })
        val now: PreviewedLedger = previewRestore(copy, shown)

        assertEquals(shown.preview, now.preview)
        assertEquals(phone, now.ledger)
        assertNotSame(shown, now)
    }

    @Test
    fun `the two sides are compared on the dispatcher it was given`() = runTest {
        val background = RecordingDispatcher()
        val previewRestore = PreviewRestoreUseCase({ emptyLedger }, twoSeeds, lima, background)

        previewRestore(DatedSnapshot(exportedAt, emptyLedger, unreadRows = 0))

        assertTrue(background.hasRun)
    }

    private suspend fun preview(
        phone: LocalSnapshot,
        copy: LocalSnapshot,
        exportedAt: Instant = this.exportedAt,
    ): RestorePreview = PreviewRestoreUseCase({ phone }, twoSeeds, lima, Dispatchers.Unconfined)
        .invoke(DatedSnapshot(exportedAt, copy, unreadRows = 0))
        .preview

    private companion object {
        val debtsBothWays: LocalSnapshot = emptyLedger.copy(
            loans = listOf(
                debt("lent"),
                debt("borrowed-1", LoanDirection.Borrowed),
                debt("borrowed-2", LoanDirection.Borrowed),
            ),
            loanPayments = listOf(payment("of-lent", "lent"), payment("of-borrowed", "borrowed-1")),
        )
        val ledgerWithLimit: LocalSnapshot = emptyLedger.copy(monthlyLimits = listOf(limitFrom(Month.DECEMBER)))
    }
}

private class RecordingDispatcher : CoroutineDispatcher() {

    var hasRun: Boolean = false
        private set

    override fun dispatch(context: CoroutineContext, block: Runnable) {
        hasRun = true
        block.run()
    }
}
