package com.emm.justchill.feature.loan.editpayment

import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.loan.EditedLedger
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.personloans.december
import com.emm.justchill.feature.loan.personloans.lent
import com.emm.justchill.feature.loan.personloans.november
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class EditPaymentViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val ledger: EditedLedger = EditedLedger()
    private val effects: MutableList<EditPaymentEffect> = mutableListOf()
    private val locked: DomainException = DomainException.DatabaseError(
        IllegalStateException("locked"),
        isDefect = false,
    )
    private val edited: LoanPayment = concertTickets.payments.single()
    private val changedElsewhere: LoanPayment = edited.copy(amount = Money(7_000L))
    private val saved: LoanPayment get() = ledger.rows.payments.value.single { it.id == edited.id }
    private val paidTwice: LoanWithPayments = lent(
        id = "concert",
        cents = 18_000L,
        on = november(22),
        payments = listOf(5_500L to december(20), 2_500L to december(21)),
    )

    @Test
    fun `the page opens on the payment as it was saved`() = runTest {
        val page: EditPaymentPage.Editing = open().editing

        assertEquals(edited, page.stored)
        assertEquals(concertTickets.balance.loan, page.loan)
        assertEquals(Money(5_500L) to Money(18_000L), page.amount to page.mostThatFits)
        assertEquals(listOf(false, false), listOf(page.hasChanges, page.isTooMuch))
    }

    @Test
    fun `a change writes that field alone`() = runTest {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        val changes: Map<LoanPayment, List<EditPaymentIntent>> = mapOf(
            edited.copy(amount = Money(9_000L)) to
                listOf(EditPaymentIntent.AmountTyped(Money(9_000L))),
            edited.copy(method = PaymentMethod.Transfer) to
                listOf(EditPaymentIntent.MethodPicked(PaymentMethod.Transfer)),
            edited.copy(paidAt = LocalDateTime(christmas, LocalTime(12, 0))) to
                listOf(EditPaymentIntent.DayPicked(christmas)),
            edited.copy(note = "Otra") to notingDown("Otra"),
        )

        changes.forEach { [expected: LoanPayment, intents: List<EditPaymentIntent>] ->
            val fresh = EditedLedger()
            val vm: EditPaymentViewModel = fresh.openPayment()

            (intents + EditPaymentIntent.SaveClicked).forEach(vm::onIntent)

            assertEquals(listOf(expected), fresh.rows.payments.value)
        }
    }

    @Test
    fun `a payment never goes over what its debt can take`() = runTest {
        val refusals: Map<Long, Boolean> = mapOf(15_500L to false, 15_501L to true)

        refusals.forEach { [cents: Long, isRefused: Boolean] ->
            val fresh = EditedLedger(paidTwice)
            val vm: EditPaymentViewModel = fresh.openPayment()
            vm.onIntent(EditPaymentIntent.AmountTyped(Money(cents)))
            val page: EditPaymentPage.Editing = vm.editing

            vm.onIntent(EditPaymentIntent.SaveClicked)

            assertEquals(isRefused to !isRefused, page.isTooMuch to page.canSave, "$cents")
            assertEquals(if (isRefused) 0 else 1, fresh.rows.writes, "$cents")
        }
    }

    @Test
    fun `the interest of the debt makes room`() = runTest {
        val vm: EditPaymentViewModel = open()

        ledger.rows.loans.value = ledger.rows.loans.value.map {
            it.copy(interestBps = 1_000, totalDue = Money(19_800L))
        }

        assertEquals(Money(19_800L), vm.editing.mostThatFits)
    }

    @Test
    fun `another payment noted elsewhere takes room at once`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(18_000L)))
        val before: Boolean = vm.editing.isTooMuch

        ledger.rows.payments.value += edited.copy(id = LoanPaymentId("late"), amount = Money(1L))

        assertEquals(listOf(false, true), listOf(before, vm.editing.isTooMuch))
    }

    @Test
    fun `a debt that moved to another person is shown with it`() = runTest {
        val vm: EditPaymentViewModel = open()

        ledger.rows.loans.value = ledger.rows.loans.value.map { it.copy(personName = "Luis", personKey = "luis") }

        assertEquals("Luis", vm.editing.loan.personName)
    }

    @Test
    fun `a payment whose debt was deleted is gone`() = runTest {
        val vm: EditPaymentViewModel = open()

        ledger.rows.loans.value = emptyList()

        assertEquals(EditPaymentPage.Gone, vm.state.value.page)
    }

    @Test
    fun `a pick closes its sheet`() = runTest {
        val picks: Map<EditPaymentSheet, EditPaymentIntent> = mapOf(
            EditPaymentSheet.Amount to EditPaymentIntent.AmountTyped(Money(9_000L)),
            EditPaymentSheet.Method to EditPaymentIntent.MethodPicked(PaymentMethod.Transfer),
        )
        val vm: EditPaymentViewModel = open()

        picks.forEach { [sheet: EditPaymentSheet, pick: EditPaymentIntent] ->
            vm.onIntent(EditPaymentIntent.SheetRequested(sheet))
            val opened: EditPaymentSheet? = vm.editing.sheet
            vm.onIntent(pick)

            assertEquals(listOf(sheet, null), listOf(opened, vm.editing.sheet))
        }
    }

    @Test
    fun `deleting takes that payment alone`() = runTest {
        val twice = EditedLedger(paidTwice)
        val vm: EditPaymentViewModel = twice.openPayment()

        vm.onIntent(EditPaymentIntent.DeleteClicked)

        assertEquals(listOf("concert-1"), twice.rows.payments.value.map { it.id.value })
        assertEquals(listOf(paidTwice.balance.loan), twice.rows.loans.value)
        assertEquals(edited.amount, vm.editing.stored.amount)
    }

    @Test
    fun `Deshacer brings back the same payment`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.DeleteClicked)

        assertIs<EditPaymentEffect.PaymentDeleted>(effects.single()).deleted.undo()

        assertEquals(listOf(edited), ledger.rows.payments.value)
    }

    @Test
    fun `a save with no change writes nothing`() = runTest {
        val vm: EditPaymentViewModel = open()

        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(0, ledger.rows.writes)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `two taps on save write once`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

        repeat(2) { vm.onIntent(EditPaymentIntent.SaveClicked) }
        ledger.rows.gate.complete(Unit)
        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(1, ledger.rows.writes)
        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.PaymentSaved), effects)
    }

    @Test
    fun `nothing changes while a save runs`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.SaveClicked)
        val saving: EditPaymentPage.Editing = vm.editing

        listOf(
            EditPaymentIntent.NoteChanged("Otra"),
            EditPaymentIntent.EditsDiscarded,
            EditPaymentIntent.SheetRequested(EditPaymentSheet.Note),
            EditPaymentIntent.DeleteClicked,
            EditPaymentIntent.BackClicked,
        ).forEach(vm::onIntent)

        assertEquals(saving, vm.editing)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a failed save keeps the changes for another try`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

        repeat(2) { vm.onIntent(EditPaymentIntent.SaveClicked) }
        val failed: EditPaymentPage.Editing = vm.editing
        ledger.rows.refusal = null
        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(LoanOrPaymentWriteFailure.NotSaved to 2, failed.writing.failure to failed.writing.failureCount)
        assertEquals(edited.copy(amount = Money(9_000L)), saved)
    }

    @Test
    fun `a change takes the failure away`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.SaveClicked)
        val failure: LoanOrPaymentWriteFailure? = vm.editing.writing.failure

        vm.note("Otra")

        assertEquals(listOf(LoanOrPaymentWriteFailure.NotSaved, null), listOf(failure, vm.editing.writing.failure))
    }

    @Test
    fun `only a day that has not come is refused`() = runTest {
        val refused: Map<LocalDate, LoanOrPaymentWriteFailure?> =
            mapOf(today to null, LocalDate(2026, Month.DECEMBER, 29) to LoanOrPaymentWriteFailure.DayAhead)

        refused.forEach { [day: LocalDate, failure: LoanOrPaymentWriteFailure?] ->
            val vm: EditPaymentViewModel = EditedLedger().openPayment()
            vm.onIntent(EditPaymentIntent.DayPicked(day))

            vm.onIntent(EditPaymentIntent.SaveClicked)

            assertEquals(failure, vm.editing.writing.failure, "$day")
        }
    }

    @Test
    fun `today follows midnight`() = runTest {
        val vm: EditPaymentViewModel = open()
        val tomorrow = LocalDate(2026, Month.DECEMBER, 29)

        ledger.days.value = tomorrow

        assertEquals(tomorrow, vm.state.value.today)
    }

    @Test
    fun `the changes can be put back as they were`() = runTest {
        val vm: EditPaymentViewModel = open()
        val opened: EditPaymentPage.Editing = vm.editing
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.note("Otra")

        vm.onIntent(EditPaymentIntent.EditsDiscarded)

        assertEquals(opened, vm.editing)
    }

    @Test
    fun `two taps on delete delete once`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditPaymentViewModel = open()

        repeat(2) { vm.onIntent(EditPaymentIntent.DeleteClicked) }
        ledger.rows.gate.complete(Unit)
        vm.onIntent(EditPaymentIntent.DeleteClicked)

        assertEquals(1, ledger.rows.writes)
        assertEquals(1, effects.size)
    }

    @Test
    fun `a failed delete says so`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditPaymentViewModel = open()

        vm.onIntent(EditPaymentIntent.DeleteClicked)

        assertEquals(LoanOrPaymentWriteFailure.NotDeleted, vm.editing.writing.failure)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `what was deleted elsewhere is gone`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

        ledger.rows.payments.value = emptyList()

        assertEquals(EditPaymentPage.Gone, vm.state.value.page)
    }

    @Test
    fun `a write that finds nothing says it is gone`() = runTest {
        listOf(EditPaymentIntent.SaveClicked, EditPaymentIntent.DeleteClicked).forEach { write: EditPaymentIntent ->
            val fresh = EditedLedger()
            fresh.rows.refusal = DomainException.NotFound("LoanPayment")
            val vm: EditPaymentViewModel = fresh.openPayment()
            vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

            vm.onIntent(write)

            assertEquals(EditPaymentPage.Gone, vm.state.value.page, "$write")
        }
    }

    @Test
    fun `a save writes only what was changed here`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.note("Otra")

        changeElsewhere()
        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(changedElsewhere.copy(note = "Otra"), saved)
    }

    @Test
    fun `a payment that changed while the read of its page was dead is left as it is stored`() = runTest {
        val vm: EditPaymentViewModel = openWithADeadRead()

        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(LoanOrPaymentWriteFailure.ChangedMeanwhile, vm.editing.writing.failure)
        assertEquals(changedElsewhere, saved)
    }

    @Test
    fun `a page whose save was refused reads the payment again and keeps what was typed`() = runTest {
        val vm: EditPaymentViewModel = openWithADeadRead()

        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(changedElsewhere to "Otra", vm.editing.stored to vm.editing.note)
    }

    @Test
    fun `a refused save goes over the new values once they are read`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.note("Otra")
        ledger.rows.isReadable = false
        changeElsewhere()
        vm.onIntent(EditPaymentIntent.SaveClicked)

        ledger.rows.isReadable = true
        advanceUntilIdle()
        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(changedElsewhere.copy(note = "Otra"), saved)
    }

    @Test
    fun `back with no change leaves`() = runTest {
        val vm: EditPaymentViewModel = open()

        vm.onIntent(EditPaymentIntent.BackClicked)

        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `back with changes asks before it leaves`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

        vm.onIntent(EditPaymentIntent.BackClicked)
        val asked: EditPaymentSheet? = vm.editing.sheet
        val leftUnasked: List<EditPaymentEffect> = effects.toList()
        vm.onIntent(EditPaymentIntent.LeaveConfirmed)

        assertEquals(EditPaymentSheet.LeaveUnsaved, asked)
        assertEquals(emptyList(), leftUnasked)
        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
        assertEquals(0, ledger.rows.writes)
    }

    @Test
    fun `nothing is saved once leaving is confirmed`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.BackClicked)
        vm.onIntent(EditPaymentIntent.LeaveConfirmed)

        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(0, ledger.rows.writes)
        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted once leaving is confirmed`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.BackClicked)
        vm.onIntent(EditPaymentIntent.LeaveConfirmed)

        vm.onIntent(EditPaymentIntent.DeleteClicked)

        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `leaving is confirmed once`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))

        repeat(2) {
            vm.onIntent(EditPaymentIntent.BackClicked)
            vm.onIntent(EditPaymentIntent.LeaveConfirmed)
        }

        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved while it asks before it leaves`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.BackClicked)

        vm.onIntent(EditPaymentIntent.SaveClicked)
        vm.onIntent(EditPaymentIntent.LeaveConfirmed)

        assertEquals(0, ledger.rows.writes)
        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted while it asks before it leaves`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.BackClicked)

        vm.onIntent(EditPaymentIntent.DeleteClicked)
        vm.onIntent(EditPaymentIntent.LeaveConfirmed)

        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.NavigateBack), effects)
    }

    @Test
    fun `a save after staying is written at once`() = runTest {
        val vm: EditPaymentViewModel = open()
        vm.onIntent(EditPaymentIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditPaymentIntent.BackClicked)
        vm.onIntent(EditPaymentIntent.SheetDismissed)

        vm.onIntent(EditPaymentIntent.SaveClicked)

        assertEquals(listOf<EditPaymentEffect>(EditPaymentEffect.PaymentSaved), effects)
    }

    @Test
    fun `a retry goes from the failure to loading and to the payment`() = runTest {
        ledger.rows.isReadable = false
        val vm: EditPaymentViewModel = open()
        advanceUntilIdle()
        val pages: MutableList<EditPaymentPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { pages += it.page } }
        ledger.rows.isReadable = true

        vm.onIntent(EditPaymentIntent.RetryClicked)

        assertEquals(listOf(EditPaymentPage.Unreadable, EditPaymentPage.Loading, vm.editing), pages)
        assertEquals(edited, vm.editing.stored)
    }

    private fun TestScope.openWithADeadRead(): EditPaymentViewModel {
        val vm: EditPaymentViewModel = open()
        vm.note("Otra")
        ledger.rows.isReadable = false
        changeElsewhere()
        advanceUntilIdle()
        ledger.rows.isReadable = true
        return vm
    }

    private fun changeElsewhere() {
        ledger.rows.payments.value = ledger.rows.payments.value.map { stored: LoanPayment ->
            if (stored.id == edited.id) changedElsewhere else stored
        }
    }

    private fun TestScope.open(): EditPaymentViewModel {
        val vm: EditPaymentViewModel = ledger.openPayment()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return vm
    }

    private val EditPaymentViewModel.editing: EditPaymentPage.Editing
        get() = assertIs<EditPaymentPage.Editing>(state.value.page)
}
