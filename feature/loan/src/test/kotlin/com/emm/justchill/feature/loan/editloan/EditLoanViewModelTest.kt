package com.emm.justchill.feature.loan.editloan

import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoanWithPayments
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.loan.EditedLedger
import com.emm.justchill.feature.loan.editor.LoanOrPaymentWriteFailure
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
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
import kotlin.test.assertFalse
import kotlin.test.assertIs

class EditLoanViewModelTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private val ledger: EditedLedger = EditedLedger()
    private val effects: MutableList<EditLoanEffect> = mutableListOf()
    private val locked: DomainException = DomainException.DatabaseError(
        IllegalStateException("locked"),
        isDefect = false,
    )
    private val edited: Loan = concertTickets.balance.loan
    private val changedElsewhere: Loan = edited.copy(principal = Money(20_000L), totalDue = Money(20_000L))
    private val withTheReader: Loan = edited.copy(personName = "Tú", personKey = "tu")
    private val saved: Loan get() = ledger.rows.loans.value.single { it.id == edited.id }

    @Test
    fun `the page opens on the debt as it was saved`() = runTest {
        val page: EditLoanPage.Editing = open().editing

        assertEquals(edited, page.stored)
        assertEquals(Money(18_000L) to Money(5_500L), page.amount to page.paid)
        assertEquals(listOf(false, false), listOf(page.hasChanges, page.isBelowPaid))
    }

    @Test
    fun `a change writes that field alone`() = runTest {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        val changes: Map<Loan, List<EditLoanIntent>> = mapOf(
            edited.copy(principal = Money(9_000L), totalDue = Money(9_000L)) to
                listOf(EditLoanIntent.AmountTyped(Money(9_000L))),
            edited.copy(personName = "Luis", personKey = "luis") to listOf(EditLoanIntent.PersonPicked("Luis")),
            edited.copy(lentAt = LocalDateTime(christmas, LocalTime(12, 0))) to
                listOf(EditLoanIntent.DayPicked(christmas)),
            edited.copy(note = "Otra") to notingDown("Otra"),
            edited.copy(interestBps = 1_050, totalDue = Money(19_890L)) to
                chargingInterest("10.5"),
        )

        changes.forEach { [expected: Loan, intents: List<EditLoanIntent>] ->
            val fresh = EditedLedger()
            val vm: EditLoanViewModel = fresh.openLoan()

            (intents + EditLoanIntent.SaveClicked).forEach(vm::onIntent)

            assertEquals(listOf(expected, birthdayLunch.balance.loan), fresh.rows.loans.value)
        }
    }

    @Test
    fun `a debt never goes under what was paid`() = runTest {
        val refusals: Map<Long, Boolean> = mapOf(5_499L to true, 5_500L to false)

        refusals.forEach { [cents: Long, isRefused: Boolean] ->
            val fresh = EditedLedger()
            val vm: EditLoanViewModel = fresh.openLoan()
            vm.onIntent(EditLoanIntent.AmountTyped(Money(cents)))
            val page: EditLoanPage.Editing = vm.editing

            vm.onIntent(EditLoanIntent.SaveClicked)

            assertEquals(isRefused to !isRefused, page.isBelowPaid to page.canSave, "$cents")
            assertEquals(if (isRefused) 0 else 1, fresh.rows.writes, "$cents")
        }
    }

    @Test
    fun `the interest counts in what the debt adds up to`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(5_000L)))
        val withoutInterest: Boolean = vm.editing.isBelowPaid

        val belowAtEach: List<Boolean> = listOf("9.99", "10").map { percent: String ->
            chargingInterest(percent).forEach(vm::onIntent)
            vm.editing.isBelowPaid
        }

        assertEquals(listOf(true, false, false), listOf(withoutInterest) + belowAtEach)
    }

    @Test
    fun `taking the interest off can leave the debt under what was paid`() = runTest {
        val lentWithInterest: LoanWithPayments = concertTickets.run {
            val loan: Loan = edited.copy(principal = Money(5_000L), interestBps = 1_000, totalDue = Money(5_500L))
            copy(balance = balance.copy(loan = loan))
        }
        val vm: EditLoanViewModel = EditedLedger(lentWithInterest).openLoan()
        val asSaved: Boolean = vm.editing.isBelowPaid

        chargingInterest("").forEach(vm::onIntent)

        assertEquals(listOf(false, true), listOf(asSaved, vm.editing.isBelowPaid))
    }

    @Test
    fun `an interest above one hundred percent is not taken`() = runTest {
        val vm: EditLoanViewModel = open()

        val taken: List<Int> = listOf("100", "100.01").map { percent: String ->
            chargingInterest(percent).forEach(vm::onIntent)
            vm.editing.interest.bps
        }

        assertEquals(listOf(10_000, 10_000), taken)
    }

    @Test
    fun `the refused interest is forgotten once its sheet closes`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        vm.onIntent(EditLoanIntent.InterestChanged("50"))
        vm.onIntent(EditLoanIntent.InterestRefused("500"))
        val isRefused: Boolean = vm.editing.interest.isLastEditRefused

        vm.onIntent(EditLoanIntent.InterestClosed("50"))

        assertEquals(true, isRefused)
        assertEquals(5_000 to false, vm.editing.interest.run { bps to isLastEditRefused })
    }

    @Test
    fun `the interest of the page is the one that came as its sheet closed`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        vm.onIntent(EditLoanIntent.InterestChanged("1"))

        vm.onIntent(EditLoanIntent.InterestClosed("10"))

        assertEquals("10" to null, vm.editing.run { interest.text to sheet })
    }

    @Test
    fun `nothing told by the sheet of interest after it closed changes the page`() = runTest {
        val vm: EditLoanViewModel = open()
        chargingInterest("10").forEach(vm::onIntent)
        val closed: EditLoanPage.Editing = vm.editing

        listOf(
            EditLoanIntent.InterestChanged("20"),
            EditLoanIntent.InterestRefused("101"),
            EditLoanIntent.InterestClosed("20"),
        ).forEach { late: EditLoanIntent ->
            vm.onIntent(late)

            assertEquals(closed, vm.editing, "$late")
        }
    }

    @Test
    fun `nothing told by the sheet of another person after it closed changes the page`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.PersonPicked("Luis"))
        val closed: EditLoanPage.Editing = vm.editing

        listOf(EditLoanIntent.OtherPersonNameChanged("Beto"), EditLoanIntent.OtherPersonConfirmed("Beto"))
            .forEach { late: EditLoanIntent ->
                vm.onIntent(late)

                assertEquals(closed, vm.editing, "$late")
            }
    }

    @Test
    fun `the name that is taken is the one that came with the confirmation`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Bet"))

        vm.onIntent(EditLoanIntent.OtherPersonConfirmed("Beto"))

        assertEquals("Beto", vm.editing.personName)
    }

    @Test
    fun `a name told again keeps its refusal`() = runTest {
        val vm: EditLoanViewModel = openRefusingTheReader()

        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Tú"))

        assertEquals(1, vm.editing.readerRefusals)
    }

    @Test
    fun `closing the interest as it was keeps the failure of the save`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditLoanViewModel = open()
        vm.note("Otra")
        vm.onIntent(EditLoanIntent.SaveClicked)

        chargingInterest("").forEach(vm::onIntent)

        assertEquals(LoanOrPaymentWriteFailure.NotSaved, vm.editing.writing.failure)
    }

    @Test
    fun `an interest told while a save runs does not end it`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditLoanViewModel = open()
        vm.note("Otra")
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.Interest))
        vm.onIntent(EditLoanIntent.SaveClicked)

        vm.onIntent(EditLoanIntent.InterestChanged("10"))

        assertEquals("10" to true, vm.editing.run { interest.text to writing.isRunning })
    }

    @Test
    fun `a payment noted elsewhere counts at once`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(6_000L)))
        val before: Boolean = vm.editing.isBelowPaid

        ledger.rows.payments.value += concertTickets.payments.single().run {
            copy(id = LoanPaymentId("late"), amount = Money(501L))
        }

        assertEquals(listOf(false, true), listOf(before, vm.editing.isBelowPaid))
    }

    @Test
    fun `changing the person moves the debt with its payments`() = runTest {
        val paidBefore: List<LoanPayment> = ledger.rows.payments.value
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.PersonPicked("Luis"))
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals("luis" to "Luis", saved.personKey to saved.personName)
        assertEquals(paidBefore, ledger.rows.payments.value)
        assertEquals("ana torres", ledger.rows.loans.value.single { it.id.value == "lunch" }.personKey)
    }

    @Test
    fun `another person is named in its own sheet`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("  "))
        vm.confirmTheName()
        val leftBlank: EditLoanSheet? = vm.editing.sheet

        vm.onIntent(EditLoanIntent.OtherPersonNameChanged(" Pedro "))
        vm.confirmTheName()

        assertEquals(EditLoanSheet.OtherPerson, leftBlank)
        assertEquals("Pedro" to null, vm.editing.run { personName to sheet })
        assertEquals(listOf("Ana Torres", "Pedro"), vm.editing.people)
    }

    @Test
    fun `a known name typed again is that person`() = runTest {
        ledger.rows.loans.value += edited.copy(id = LoanId("luis"), personName = "Luis", personKey = "luis")
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("LUIS"))
        vm.confirmTheName()

        assertEquals("Luis", vm.editing.personName)
    }

    @Test
    fun `the spelling of the person of the debt can be corrected`() = runTest {
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged(" Ána Torres "))
        vm.confirmTheName()
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(edited.copy(personName = "Ána Torres"), saved)
    }

    @Test
    fun `the reader is not the person of a debt, however it is spelled`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))

        listOf("Tú", " tu ", "TÚ", "Tu\u0301").forEach { spelling: String ->
            vm.onIntent(EditLoanIntent.OtherPersonNameChanged(spelling))
            repeat(2) { vm.confirmTheName() }
            vm.onIntent(EditLoanIntent.SaveClicked)

            assertEquals(0, ledger.rows.writes, spelling)
            assertEquals("Ana Torres" to EditLoanSheet.OtherPerson, vm.editing.run { personName to sheet }, spelling)
        }
    }

    @Test
    fun `each refused try to name the reader counts, so it can be told again`() = runTest {
        val vm: EditLoanViewModel = openRefusingTheReader()

        vm.confirmTheName()

        assertEquals(2, vm.editing.readerRefusals)
    }

    @Test
    fun `the refusal of the reader goes when the name changes`() = runTest {
        val vm: EditLoanViewModel = openRefusingTheReader()

        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Tul"))

        assertEquals(0, vm.editing.readerRefusals)
    }

    @Test
    fun `the sheet of another person opens again without the refusal of the reader`() = runTest {
        val vm: EditLoanViewModel = openRefusingTheReader()
        vm.onIntent(EditLoanIntent.SheetDismissed)

        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))

        assertEquals(0, vm.editing.readerRefusals)
    }

    @Test
    fun `another name after the reader was refused is taken`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Tú"))
        vm.confirmTheName()

        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Tulio"))
        vm.confirmTheName()
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals("Tulio", saved.personName)
    }

    @Test
    fun `a debt stored with the reader does not offer them for another`() = runTest {
        ledger.rows.loans.value += withTheReader.copy(id = LoanId("other"))
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.PersonPicked("Tú"))
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(listOf("Ana Torres"), vm.editing.people)
        assertEquals(edited, saved)
    }

    @Test
    fun `a debt stored with the reader takes every other change`() = runTest {
        val christmas = LocalDate(2026, Month.DECEMBER, 25)
        val changes: Map<Loan, List<EditLoanIntent>> = mapOf(
            withTheReader.copy(principal = Money(9_000L), totalDue = Money(9_000L)) to
                listOf(EditLoanIntent.AmountTyped(Money(9_000L))),
            withTheReader.copy(lentAt = LocalDateTime(christmas, LocalTime(12, 0))) to
                listOf(EditLoanIntent.DayPicked(christmas)),
            withTheReader.copy(note = "Otra") to notingDown("Otra"),
            withTheReader.copy(interestBps = 1_000, totalDue = Money(19_800L)) to chargingInterest("10"),
            withTheReader.copy(personName = "Luis", personKey = "luis") to listOf(EditLoanIntent.PersonPicked("Luis")),
        )

        changes.forEach { [expected: Loan, change: List<EditLoanIntent>] ->
            storeWithTheReader()
            val vm: EditLoanViewModel = open()
            change.forEach(vm::onIntent)
            vm.onIntent(EditLoanIntent.SaveClicked)

            assertEquals(expected, saved)
        }
    }

    @Test
    fun `a debt stored with the reader can go back to them before it is saved`() = runTest {
        storeWithTheReader()
        val goingBack: List<List<EditLoanIntent>> = listOf(
            listOf(EditLoanIntent.PersonPicked("Tú")),
            listOf(
                EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson),
                EditLoanIntent.OtherPersonConfirmed("Tú"),
            ),
        )

        goingBack.forEach { intents: List<EditLoanIntent> ->
            val vm: EditLoanViewModel = open()
            vm.onIntent(EditLoanIntent.PersonPicked("Luis"))
            intents.forEach(vm::onIntent)

            assertEquals("Tú" to false, vm.editing.run { personName to hasChanges })
        }
    }

    @Test
    fun `a debt stored with the reader can be deleted`() = runTest {
        storeWithTheReader()

        open().onIntent(EditLoanIntent.DeleteClicked)

        assertEquals(emptyList(), ledger.rows.loans.value.filter { it.id == edited.id })
    }

    @Test
    fun `a pick closes its sheet`() = runTest {
        val picks: Map<EditLoanSheet, EditLoanIntent> = mapOf(
            EditLoanSheet.Amount to EditLoanIntent.AmountTyped(Money(9_000L)),
            EditLoanSheet.Person to EditLoanIntent.PersonPicked("Luis"),
        )
        val vm: EditLoanViewModel = open()

        picks.forEach { [sheet: EditLoanSheet, pick: EditLoanIntent] ->
            vm.onIntent(EditLoanIntent.SheetRequested(sheet))
            val opened: EditLoanSheet? = vm.editing.sheet
            vm.onIntent(pick)

            assertEquals(listOf(sheet, null), listOf(opened, vm.editing.sheet))
        }
    }

    @Test
    fun `deleting takes the debt with its payments alone`() = runTest {
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.DeleteClicked)

        assertEquals(listOf(birthdayLunch.balance.loan), ledger.rows.loans.value)
        assertEquals(emptyList(), ledger.rows.payments.value)
        assertEquals(1, assertIs<EditLoanEffect.LoanDeleted>(effects.single()).deleted.paymentCount)
        assertEquals(edited, vm.editing.stored)
    }

    @Test
    fun `Deshacer brings back the debt with the same payments`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.DeleteClicked)

        assertIs<EditLoanEffect.LoanDeleted>(effects.single()).deleted.undo()

        assertEquals(setOf(edited, birthdayLunch.balance.loan), ledger.rows.loans.value.toSet())
        assertEquals(concertTickets.payments, ledger.rows.payments.value)
    }

    @Test
    fun `a save with no change writes nothing`() = runTest {
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(0, ledger.rows.writes)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `two taps on save write once`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

        repeat(2) { vm.onIntent(EditLoanIntent.SaveClicked) }
        ledger.rows.gate.complete(Unit)
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(1, ledger.rows.writes)
        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.LoanSaved), effects)
    }

    @Test
    fun `nothing changes while a save runs`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.SaveClicked)
        val saving: EditLoanPage.Editing = vm.editing

        listOf(
            EditLoanIntent.NoteChanged("Otra"),
            EditLoanIntent.EditsDiscarded,
            EditLoanIntent.SheetRequested(EditLoanSheet.Note),
            EditLoanIntent.DeleteClicked,
            EditLoanIntent.BackClicked,
        ).forEach(vm::onIntent)

        assertEquals(saving, vm.editing)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `a failed save keeps the changes for another try`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

        repeat(2) { vm.onIntent(EditLoanIntent.SaveClicked) }
        val failed: EditLoanPage.Editing = vm.editing
        ledger.rows.refusal = null
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(LoanOrPaymentWriteFailure.NotSaved to 2, failed.writing.failure to failed.writing.failureCount)
        assertEquals(edited.copy(principal = Money(9_000L), totalDue = Money(9_000L)), saved)
    }

    @Test
    fun `a change takes the failure away`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.SaveClicked)
        val failure: LoanOrPaymentWriteFailure? = vm.editing.writing.failure

        vm.note("Otra")

        assertEquals(listOf(LoanOrPaymentWriteFailure.NotSaved, null), listOf(failure, vm.editing.writing.failure))
    }

    @Test
    fun `only a day that has not come is refused`() = runTest {
        val refused: Map<LocalDate, LoanOrPaymentWriteFailure?> =
            mapOf(today to null, LocalDate(2026, Month.DECEMBER, 29) to LoanOrPaymentWriteFailure.DayAhead)

        refused.forEach { [day: LocalDate, failure: LoanOrPaymentWriteFailure?] ->
            val vm: EditLoanViewModel = EditedLedger().openLoan()
            vm.onIntent(EditLoanIntent.DayPicked(day))

            vm.onIntent(EditLoanIntent.SaveClicked)

            assertEquals(failure, vm.editing.writing.failure, "$day")
        }
    }

    @Test
    fun `today follows midnight`() = runTest {
        val vm: EditLoanViewModel = open()
        val tomorrow = LocalDate(2026, Month.DECEMBER, 29)

        ledger.days.value = tomorrow

        assertEquals(tomorrow, vm.state.value.today)
    }

    @Test
    fun `the changes can be put back as they were`() = runTest {
        val vm: EditLoanViewModel = open()
        val opened: EditLoanPage.Editing = vm.editing
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.note("Otra")

        vm.onIntent(EditLoanIntent.EditsDiscarded)

        assertEquals(opened, vm.editing)
    }

    @Test
    fun `two taps on delete delete once`() = runTest {
        ledger.rows.gate = CompletableDeferred()
        val vm: EditLoanViewModel = open()

        repeat(2) { vm.onIntent(EditLoanIntent.DeleteClicked) }
        ledger.rows.gate.complete(Unit)
        vm.onIntent(EditLoanIntent.DeleteClicked)

        assertEquals(1, ledger.rows.writes)
        assertEquals(1, effects.size)
    }

    @Test
    fun `a failed delete says so`() = runTest {
        ledger.rows.refusal = locked
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.DeleteClicked)

        assertEquals(LoanOrPaymentWriteFailure.NotDeleted, vm.editing.writing.failure)
        assertEquals(emptyList(), effects)
    }

    @Test
    fun `what was deleted elsewhere is gone`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

        ledger.rows.loans.value = emptyList()

        assertEquals(EditLoanPage.Gone, vm.state.value.page)
    }

    @Test
    fun `a write that finds nothing says it is gone`() = runTest {
        listOf(EditLoanIntent.SaveClicked, EditLoanIntent.DeleteClicked).forEach { write: EditLoanIntent ->
            val fresh = EditedLedger()
            fresh.rows.refusal = DomainException.NotFound("Loan")
            val vm: EditLoanViewModel = fresh.openLoan()
            vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

            vm.onIntent(write)

            assertEquals(EditLoanPage.Gone, vm.state.value.page, "$write")
        }
    }

    @Test
    fun `a save writes only what was changed here`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.note("Otra")

        changeElsewhere()
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(
            changedElsewhere.copy(note = "Otra"),
            saved,
        )
    }

    @Test
    fun `a debt that changed while the read of its page was dead is left as it is stored`() = runTest {
        val vm: EditLoanViewModel = openWithADeadRead()

        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(LoanOrPaymentWriteFailure.ChangedMeanwhile, vm.editing.writing.failure)
        assertEquals(changedElsewhere, saved)
    }

    @Test
    fun `a page whose save was refused reads the debt again and keeps what was typed`() = runTest {
        val vm: EditLoanViewModel = openWithADeadRead()

        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(changedElsewhere to "Otra", vm.editing.stored to vm.editing.note)
    }

    @Test
    fun `a refused save goes over the new values once they are read`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.note("Otra")
        ledger.rows.isReadable = false
        changeElsewhere()
        vm.onIntent(EditLoanIntent.SaveClicked)

        ledger.rows.isReadable = true
        advanceUntilIdle()
        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(
            changedElsewhere.copy(note = "Otra"),
            saved,
        )
    }

    @Test
    fun `back with no change leaves`() = runTest {
        val vm: EditLoanViewModel = open()

        vm.onIntent(EditLoanIntent.BackClicked)

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `back with changes asks before it leaves`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

        vm.onIntent(EditLoanIntent.BackClicked)
        val asked: EditLoanSheet? = vm.editing.sheet
        val leftUnasked: List<EditLoanEffect> = effects.toList()
        vm.onIntent(EditLoanIntent.LeaveConfirmed)

        assertEquals(EditLoanSheet.LeaveUnsaved, asked)
        assertEquals(emptyList(), leftUnasked)
        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
        assertEquals(0, ledger.rows.writes)
    }

    @Test
    fun `nothing is saved once leaving is confirmed`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.BackClicked)
        vm.onIntent(EditLoanIntent.LeaveConfirmed)

        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(0, ledger.rows.writes)
        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted once leaving is confirmed`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.BackClicked)
        vm.onIntent(EditLoanIntent.LeaveConfirmed)

        vm.onIntent(EditLoanIntent.DeleteClicked)

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `leaving is confirmed once`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))

        repeat(2) {
            vm.onIntent(EditLoanIntent.BackClicked)
            vm.onIntent(EditLoanIntent.LeaveConfirmed)
        }

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is saved while it asks before it leaves`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.BackClicked)

        vm.onIntent(EditLoanIntent.SaveClicked)
        vm.onIntent(EditLoanIntent.LeaveConfirmed)

        assertEquals(0, ledger.rows.writes)
        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `nothing is deleted while it asks before it leaves`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.BackClicked)

        vm.onIntent(EditLoanIntent.DeleteClicked)
        vm.onIntent(EditLoanIntent.LeaveConfirmed)

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.NavigateBack), effects)
    }

    @Test
    fun `a save after staying is written at once`() = runTest {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.AmountTyped(Money(9_000L)))
        vm.onIntent(EditLoanIntent.BackClicked)
        vm.onIntent(EditLoanIntent.SheetDismissed)

        vm.onIntent(EditLoanIntent.SaveClicked)

        assertEquals(listOf<EditLoanEffect>(EditLoanEffect.LoanSaved), effects)
    }

    @Test
    fun `a retry goes from the failure to loading and to the debt`() = runTest {
        ledger.rows.isReadable = false
        val vm: EditLoanViewModel = open()
        advanceUntilIdle()
        val pages: MutableList<EditLoanPage> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect { pages += it.page } }
        ledger.rows.isReadable = true

        vm.onIntent(EditLoanIntent.RetryClicked)

        assertEquals(listOf(EditLoanPage.Unreadable, EditLoanPage.Loading, vm.editing), pages)
        assertEquals(edited, vm.editing.stored)
    }

    private fun TestScope.openWithADeadRead(): EditLoanViewModel {
        val vm: EditLoanViewModel = open()
        vm.note("Otra")
        ledger.rows.isReadable = false
        changeElsewhere()
        advanceUntilIdle()
        ledger.rows.isReadable = true
        return vm
    }

    private fun changeElsewhere() {
        ledger.rows.loans.value = ledger.rows.loans.value.map { stored: Loan ->
            if (stored.id == edited.id) changedElsewhere else stored
        }
    }

    private fun chargingInterest(percent: String): List<EditLoanIntent> =
        listOf(EditLoanIntent.SheetRequested(EditLoanSheet.Interest), EditLoanIntent.InterestClosed(percent))

    private fun EditLoanViewModel.confirmTheName() {
        onIntent(EditLoanIntent.OtherPersonConfirmed(editing.otherPersonName))
    }

    private fun storeWithTheReader() {
        ledger.rows.loans.value = listOf(withTheReader)
    }

    private fun TestScope.openRefusingTheReader(): EditLoanViewModel {
        val vm: EditLoanViewModel = open()
        vm.onIntent(EditLoanIntent.SheetRequested(EditLoanSheet.OtherPerson))
        vm.onIntent(EditLoanIntent.OtherPersonNameChanged("Tú"))
        vm.confirmTheName()
        assertEquals(1, vm.editing.readerRefusals)
        return vm
    }

    private fun TestScope.open(): EditLoanViewModel {
        val vm: EditLoanViewModel = ledger.openLoan()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.effect.collect(effects::add) }
        return vm
    }

    private val EditLoanViewModel.editing: EditLoanPage.Editing
        get() = assertIs<EditLoanPage.Editing>(state.value.page)
}
