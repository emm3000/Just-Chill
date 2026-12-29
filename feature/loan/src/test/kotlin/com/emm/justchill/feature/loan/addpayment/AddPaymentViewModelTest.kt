package com.emm.justchill.feature.loan.addpayment

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanBalance
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanPayment
import com.emm.justchill.core.domain.loan.LoansWithPerson
import com.emm.justchill.core.domain.loan.PaymentMethod
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.LoanPaymentId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteAll
import com.emm.justchill.core.presentation.amount.KeypadKey.DeleteLast
import com.emm.justchill.core.presentation.amount.TIME_TO_READ_ALREADY_NOTED_MS
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.core.testing.unfinishedRead
import com.emm.justchill.feature.loan.AddPaymentRoute
import com.emm.justchill.feature.loan.TakenBackPayment
import com.emm.justchill.feature.loan.leftByTheProcess
import com.emm.justchill.feature.loan.personloans.birthdayLunch
import com.emm.justchill.feature.loan.personloans.concertTickets
import com.emm.justchill.feature.loan.personloans.december
import com.emm.justchill.feature.loan.personloans.lent
import com.emm.justchill.feature.loan.stateWithDraft
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val CONCERT: String = "concert"
private const val LUNCH: String = "lunch"

class AddPaymentViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val ledger: AddPaymentLedger = AddPaymentLedger()

    private val savedPayments: List<LoanPayment> get() = ledger.payments.savedTogether.flatten()

    private val savedAmounts: List<Pair<String, Long>>
        get() = savedPayments.map { payment: LoanPayment -> payment.loanId.value to payment.amount.cents }

    private val decemberMorning: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 24, 9, 0, 7)

    private val takenBack = TakenBackPayment(
        paymentId = "payment-undone",
        cents = 5_050L,
        method = PaymentMethod.Transfer,
        paidAt = decemberMorning,
        note = "Yape",
    )

    @Test
    fun `a payment reaches the oldest debt first`() = padTest { pad ->
        pad.press("200")
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 12_500L, LUNCH to 7_500L), savedAmounts)
    }

    @Test
    fun `a payment is written with what was chosen on the pad`() = padTest { pad ->
        pad.onIntent(AddPaymentIntent.OnMethodSelected(PaymentMethod.Transfer))
        pad.note("Yape")
        pad.press("50.5")
        pad.save()
        advanceUntilIdle()

        val expected = LoanPayment(
            id = LoanPaymentId("payment-1"),
            loanId = LoanId(CONCERT),
            amount = Money(5_050L),
            method = PaymentMethod.Transfer,
            paidAt = LocalDateTime(today, LocalTime(14, 30)),
            note = "Yape",
        )
        assertEquals(listOf(expected), savedPayments)
    }

    @Test
    fun `what the reader pays never lowers what they are owed`() = runTest(testDispatcher) {
        val pad: AddPaymentViewModel = ledger.openPad(anaIsPaid)
        advanceUntilIdle()
        pad.press("30")
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf("taxi" to 3_000L), savedAmounts)
    }

    @Test
    fun `a debt stored with the reader takes a payment`() = runTest(testDispatcher) {
        val stored: Loan = concertTickets.balance.loan.copy(personName = "Tú", personKey = "tu")
        ledger.payments.balances.value = listOf(concertTickets.balance.copy(loan = stored))
        val pad: AddPaymentViewModel = ledger.openPad(AddPaymentRoute("tu", "Tú", LoanDirection.Lent))
        advanceUntilIdle()

        pad.press("50")
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `a double tap writes one payment`() = padTest { pad ->
        pad.press("50")
        repeat(2) { pad.save() }
        advanceUntilIdle()

        assertSavedInOneTry(pad)
    }

    @Test
    fun `a tap while the write runs is ignored`() = padTest { pad ->
        ledger.held.gate = CompletableDeferred()
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        pad.save()
        ledger.held.gate.complete(Unit)
        advanceUntilIdle()

        assertSavedInOneTry(pad)
    }

    @Test
    fun `a tap after the save is ignored until the pad closes`() = padTest { pad ->
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        pad.save()
        advanceUntilIdle()

        assertSavedInOneTry(pad)
    }

    @Test
    fun `nothing typed while the write runs changes the draft`() = padTest { pad ->
        ledger.held.gate = CompletableDeferred()
        pad.press("50")
        pad.save()
        val saving: AddPaymentUiState = pad.state.value

        pad.press("5")
        pad.onIntent(AddPaymentIntent.OnWholeBalancePicked)

        assertIs<AddPaymentAttempt.Running>(saving.attempt)
        assertEquals(saving, pad.state.value)
    }

    @Test
    fun `the pad keeps saying what it saved until it closes`() = padTest { pad ->
        pad.press("200")
        val before: PaymentOutlook = pad.state.value.outlook
        pad.save()
        advanceUntilIdle()

        assertEquals<PaymentOutlook>(PaymentOutlook.Leaves(Money(4_500L)), before)
        assertEquals(before, pad.state.value.outlook)
    }

    @Test
    fun `the whole balance settles everything`() = padTest { pad ->
        pad.press("245")

        assertEquals<PaymentOutlook>(PaymentOutlook.Leaves(Money.Zero), pad.state.value.outlook)
        assertNotNull(pad.state.value.savablePayment)
    }

    @Test
    fun `one cent above the balance is refused`() = padTest { pad ->
        pad.press("245.01")
        pad.save()
        advanceUntilIdle()

        assertEquals<PaymentOutlook>(PaymentOutlook.AboveBalance(Money(24_500L)), pad.state.value.outlook)
        assertEquals(emptyList(), savedPayments)
    }

    @Test
    fun `an amount of nothing saves nothing, however it was typed`() = padTest { pad ->
        listOf("", "0", "0.", "0.00").forEach { keys: String ->
            pad.onIntent(AddPaymentIntent.OnKeyPressed(KeypadKey.DeleteAll))
            pad.press(keys)
            pad.save()
            advanceUntilIdle()

            assertEquals<PaymentOutlook>(PaymentOutlook.AskAmount, pad.state.value.outlook, "after \"$keys\"")
        }
        assertEquals(emptyList(), savedPayments)
    }

    @Test
    fun `one cent is an amount`() = padTest { pad ->
        pad.press("0.01")
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 1L), savedAmounts)
    }

    @Test
    fun `nothing is saved before the debts are read`() {
        ledger.payments.brokenRead = unfinishedRead()

        padTest { pad ->
            pad.press("50")
            pad.save()
            advanceUntilIdle()

            assertEquals<PaymentOutlook>(PaymentOutlook.Unknown, pad.state.value.outlook)
            assertEquals(emptyList(), savedPayments)
        }
    }

    @Test
    fun `everything is typed with one tap`() = padTest { pad ->
        pad.onIntent(AddPaymentIntent.OnWholeBalancePicked)

        assertEquals("245", pad.state.value.typed.text)
    }

    @Test
    fun `half of it is typed with one tap`() = padTest { pad ->
        pad.onIntent(AddPaymentIntent.OnHalfPicked)

        assertEquals("122.50", pad.state.value.typed.text)
    }

    @Test
    fun `half of one cent is one cent`() {
        ledger.payments.balances.value = listOf(lent("cent", cents = 1L, on = today).balance)

        padTest { pad ->
            pad.onIntent(AddPaymentIntent.OnHalfPicked)

            assertEquals(Money(1L), pad.state.value.typed.money)
        }
    }

    @Test
    fun `debts that changed meanwhile keep what was typed`() = padTest { pad ->
        pad.press("200")
        pad.note("Yape")
        changeTheDebtsDuringTheWriteOf(pad)

        val refused: AddPaymentUiState = pad.state.value
        assertEquals<AddPaymentAttempt>(AddPaymentAttempt.LoansChanged, refused.attempt)
        assertEquals("200" to "Yape", refused.typed.text to refused.note)
        assertEquals(emptyList(), savedPayments)
    }

    @Test
    fun `debts that changed meanwhile show the new shares`() = padTest { pad ->
        pad.press("200")
        changeTheDebtsDuringTheWriteOf(pad)

        val shares: List<Long>? = pad.state.value.payment?.parts?.map { it.amount.cents }
        assertEquals(listOf(18_000L, 2_000L), shares)
    }

    @Test
    fun `the tap after debts changed writes the new shares`() = padTest { pad ->
        pad.press("200")
        changeTheDebtsDuringTheWriteOf(pad)

        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 18_000L, LUNCH to 2_000L), savedAmounts)
    }

    @Test
    fun `debts that changed after their read stopped are read again`() {
        ledger.payments.brokenRead = readThatFailsAfter(
            LoansWithPerson("ana torres", LoanDirection.Lent, listOf(concertTickets.balance)),
        )

        padTest { pad ->
            pad.press("50")
            ledger.payments.brokenRead = null
            pad.save()
            advanceUntilIdle()

            assertEquals(Money(24_500L), pad.state.value.balance)
        }
    }

    @Test
    fun `a failed save keeps everything typed`() = padTest { pad ->
        ledger.payments.refusal = DomainException.Busy("locked")
        pad.note("Yape")
        pad.press("50")
        val draft: AddPaymentUiState = pad.state.value
        pad.save()
        advanceUntilIdle()

        assertEquals(
            draft.copy(
                attempt = AddPaymentAttempt.Failed,
                attemptCount = 1,
                paymentId = LoanPaymentId("payment-1"),
            ),
            pad.state.value,
        )
    }

    @Test
    fun `the same tap tries a failed save again`() = padTest { pad ->
        ledger.payments.refusal = DomainException.Busy("locked")
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        ledger.payments.refusal = null
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
        assertEquals(2, pad.state.value.attemptCount)
    }

    @Test
    fun `another amount clears what the last try said`() = padTest { pad ->
        ledger.payments.refusal = DomainException.Busy("locked")
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        pad.press("5")

        assertEquals<AddPaymentAttempt>(AddPaymentAttempt.None, pad.state.value.attempt)
    }

    @Test
    fun `an untouched day is the day of the tap, not the one the pad opened on`() = padTest { pad ->
        val afterMidnight: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 29, 0, 5)
        pad.press("50")
        ledger.moveTo(afterMidnight)
        pad.save()
        advanceUntilIdle()

        assertEquals(afterMidnight, savedPayments.single().paidAt)
    }

    @Test
    fun `a picked day is written at the hour of the tap`() = padTest { pad ->
        pad.onIntent(AddPaymentIntent.OnDateSelected(december(5)))
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        assertEquals(LocalDateTime(2026, Month.DECEMBER, 5, 14, 30), savedPayments.single().paidAt)
    }

    @Test
    fun `a save leaves the pad once with every payment it wrote`() = padTest { pad ->
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(pad)
        pad.press("200")
        pad.save()
        advanceUntilIdle()

        assertEquals(listOf(savedByAna(20_000L)), exits.map { it.payment })
        assertEquals(2, savedPayments.size)
    }

    @Test
    fun `Deshacer takes back every payment that the save stored`() = padTest { pad ->
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(pad)
        pad.press("200")
        pad.save()
        advanceUntilIdle()

        val undo: Undo = assertNotNull(exits.single().undo)
        undo()

        assertEquals(ledger.payments.savedTogether.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `a save that ended off screen offers Deshacer when the pad comes back`() = padTest { pad ->
        pad.press("200")
        pad.save()
        pad.onIntent(AddPaymentIntent.OnPaused)
        advanceUntilIdle()
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(pad)

        pad.onIntent(AddPaymentIntent.OnResumed)
        advanceUntilIdle()
        val undo: Undo = assertNotNull(exits.last().undo)
        undo()

        assertEquals(ledger.payments.savedTogether.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `coming back to a pad that saved leaves it again`() = padTest { pad ->
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(pad)
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        pad.onIntent(AddPaymentIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(List(2) { savedByAna(5_000L) }, exits.map { it.payment })
    }

    @Test
    fun `coming back while the write runs does not leave the pad`() = padTest { pad ->
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(pad)
        ledger.held.gate = CompletableDeferred()
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        pad.onIntent(AddPaymentIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(emptyList(), exits)
    }

    @Test
    fun `what was typed survives a process death`() = padTest { pad ->
        pad.onIntent(AddPaymentIntent.OnMethodSelected(PaymentMethod.Transfer))
        pad.onIntent(AddPaymentIntent.OnDateSelected(december(5)))
        pad.note("Yape")
        pad.press("0.5")
        pad.onIntent(AddPaymentIntent.OnSheetRequested(AddPaymentSheet.Note))
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()

        assertEquals("0.5" to AddPaymentSheet.Note, reopened.state.value.run { typed.text to openSheet })
        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a tap repeated after dying during the write leaves one payment`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedBeforeTheWriteEnds(pad)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
        assertEquals<AddPaymentAttempt>(
            AddPaymentAttempt.AlreadyNoted(canNoteAnother = true),
            reopened.state.value.attempt,
        )
    }

    @Test
    fun `the tap after being told notes another payment on purpose`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedBeforeTheWriteEnds(pad)
        reopened.save()
        advanceUntilIdle()

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L, CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `a second tap before the words can be read notes nothing`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedBeforeTheWriteEnds(pad)
        reopened.save()
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `the first tap after coming back told notes another payment`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L, CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `a tap before the words of a pad that came back can be read notes nothing`() = padTest { pad ->
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = leftDuringTheWrite(pad))
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)
        assertIs<AddPaymentAttempt.AlreadyNoted>(reopened.state.value.attempt)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `a pad that told of its payment tells it again after dying a second time`() = padTest { pad ->
        val told: SavedStateHandle = leftAfterBeingTold(pad)

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = told)
        advanceUntilIdle()

        assertEquals<AddPaymentAttempt>(
            AddPaymentAttempt.AlreadyNoted(canNoteAnother = true),
            reopened.state.value.attempt,
        )
    }

    @Test
    fun `a tap as a told pad comes back a second time notes nothing`() = padTest { pad ->
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `a tap as a pad whose repeat was refused comes back notes nothing`() = padTest { pad ->
        val refused: SavedStateHandle = leftAfterTheRepeatWasRefused(pad)
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = refused)
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L), savedAmounts)
    }

    @Test
    fun `another amount typed after being told is not told again`() = padTest { pad ->
        val told: SavedStateHandle = leftAfterBeingTold(pad)
        ledger.openPad(savedState = told).onIntent(AddPaymentIntent.OnKeyPressed(KeypadKey.DeleteLast))
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = told.leftByTheProcess())
        advanceUntilIdle()

        assertEquals<AddPaymentAttempt>(AddPaymentAttempt.None, reopened.state.value.attempt)
    }

    @Test
    fun `the time a sheet covers the words is not time to read them`() = padTest { pad ->
        val told: SavedStateHandle = leftAfterBeingTold(pad)

        AddPaymentSheet.entries.forEach { sheet: AddPaymentSheet ->
            val savedBefore: Int = ledger.payments.savedTogether.size
            val reopened: AddPaymentViewModel = ledger.openPad(savedState = told.leftByTheProcess())
            reopened.onIntent(AddPaymentIntent.OnSheetRequested(sheet))
            advanceUntilIdle()

            reopened.onIntent(AddPaymentIntent.OnSheetDismissed)

            assertOnlyTheTapAfterTheWaitSaves(reopened, savedBefore, "$sheet")
        }
    }

    @Test
    fun `the time the debts load is not time to read the words`() = padTest { pad ->
        val told: SavedStateHandle = leftAfterBeingTold(pad)
        val stored: Flow<LoansWithPerson> = ledger.payments.loansWithPerson("ana torres", LoanDirection.Lent)
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.payments.brokenRead = flow {
            gate.await()
            emitAll(stored)
        }
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = told)
        advanceUntilIdle()

        gate.complete(Unit)
        runCurrent()

        assertOnlyTheTapAfterTheWaitSaves(reopened, savedBefore = 1)
    }

    @Test
    fun `the time the debts cannot be read is not time to read the words`() = padTest { pad ->
        val told: SavedStateHandle = leftAfterBeingTold(pad)
        ledger.payments.brokenRead = failedRead()
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = told)
        advanceUntilIdle()

        ledger.payments.brokenRead = null
        reopened.onIntent(AddPaymentIntent.OnRetryClicked)
        runCurrent()

        assertOnlyTheTapAfterTheWaitSaves(reopened, savedBefore = 1)
    }

    @Test
    fun `a draft with a missing field keeps the rest`() = padTest {
        val withNoAmount: SavedStateHandle = stateWithDraft(
            """{"note":"Entradas","method":"Transfer","sheet":"Note"}""",
        )

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = withNoAmount)
        advanceUntilIdle()

        val shown: AddPaymentUiState = reopened.state.value
        assertEquals("" to "Entradas", shown.typed.text to shown.note)
        assertEquals(PaymentMethod.Transfer to AddPaymentSheet.Note, shown.method to shown.openSheet)
    }

    @Test
    fun `a draft in the old shape opens an empty pad`() = padTest { pad ->
        val oldShape = SavedStateHandle(mapOf("amount" to "50", "method" to "Transfer", "note" to "Entradas"))

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = oldShape)
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a draft that cannot be read opens an empty pad`() = padTest { pad ->
        listOf("", "not a draft", """{"amount":"50","date":"yesterday"}""").forEach { unreadable: String ->
            val reopened: AddPaymentViewModel = ledger.openPad(savedState = stateWithDraft(unreadable))
            advanceUntilIdle()

            assertEquals(pad.state.value, reopened.state.value, unreadable)
        }
    }

    @Test
    fun `an unknown method or sheet in a draft reads as the default one`() = padTest {
        val unknown: SavedStateHandle = stateWithDraft("""{"amount":"50","method":"Other","sheet":"Other"}""")

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = unknown)
        advanceUntilIdle()

        val shown: AddPaymentUiState = reopened.state.value
        assertEquals("50" to PaymentMethod.Cash, shown.typed.text to shown.method)
        assertNull(shown.openSheet)
    }

    @Test
    fun `a draft whose amount is not an amount opens an empty pad`() = padTest { pad ->
        val notAnAmount: SavedStateHandle = stateWithDraft("""{"amount":"dieciocho"}""")

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = notAnAmount)
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a field that the pad no longer has is ignored`() = padTest {
        val withAnotherField: SavedStateHandle = stateWithDraft("""{"amount":"50","photo":"lunch.png"}""")

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = withAnotherField)
        advanceUntilIdle()

        assertEquals("50", reopened.state.value.typed.text)
    }

    @Test
    fun `a draft kept before the pad remembered what it told still opens`() = padTest {
        val olderDraft: SavedStateHandle = stateWithDraft("""{"amount":"50","method":"Transfer"}""")

        val reopened: AddPaymentViewModel = ledger.openPad(savedState = olderDraft)
        advanceUntilIdle()

        val shown: AddPaymentUiState = reopened.state.value
        assertEquals("50" to PaymentMethod.Transfer, shown.typed.text to shown.method)
        assertEquals<AddPaymentAttempt>(AddPaymentAttempt.None, shown.attempt)
    }

    @Test
    fun `a payment that settled everything while the pad died says it was noted`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedAfterDyingInTheWrite(pad, keys = "245")

        assertEquals<AddPaymentAttempt>(
            AddPaymentAttempt.AlreadyNoted(canNoteAnother = true),
            reopened.state.value.attempt,
        )
    }

    @Test
    fun `a payment that was never written says nothing when the pad comes back`() = padTest { pad ->
        ledger.held.gate = CompletableDeferred()
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()

        assertEquals<AddPaymentAttempt>(AddPaymentAttempt.None, reopened.state.value.attempt)
    }

    @Test
    fun `a pad that died after saving never says that its payment does not fit`() = padTest { pad ->
        pad.press("245")
        pad.save()
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()

        assertEquals<PaymentOutlook>(PaymentOutlook.Unknown, reopened.state.value.outlook)
    }

    @Test
    fun `an amount typed after dying during the write is another payment`() = padTest { pad ->
        val reopened: AddPaymentViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.onIntent(AddPaymentIntent.OnKeyPressed(KeypadKey.DeleteLast))
        reopened.save()
        advanceUntilIdle()

        assertEquals(listOf(CONCERT to 5_000L, CONCERT to 500L), savedAmounts)
    }

    @Test
    fun `a pad that died after saving leaves when it comes back`() = padTest { pad ->
        pad.press("50")
        pad.save()
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath()
        val exits: List<AddPaymentEffect.PaymentSaved> = exitsOf(reopened)
        advanceUntilIdle()

        val savedBeforeDying: SavedPayment = savedByAna(5_000L).copy(undoable = null)
        assertEquals(savedBeforeDying, exits.single().payment)
        assertNull(exits.single().undo)
    }

    @Test
    fun `a payment taken back brings everything it had`() = runTest(testDispatcher) {
        val pad: AddPaymentViewModel = ledger.openPad(anaPays.copy(takenBack = takenBack))
        advanceUntilIdle()

        val shown: AddPaymentUiState = pad.state.value
        assertEquals("50.50", shown.typed.text)
        assertEquals(PaymentMethod.Transfer, shown.method)
        assertEquals(decemberMorning.date, shown.date)
        assertEquals("Yape", shown.note)
        assertEquals(emptyList(), savedPayments)
    }

    @Test
    fun `a payment taken back keeps its hour under a new id`() = runTest(testDispatcher) {
        val pad: AddPaymentViewModel = ledger.openPad(anaPays.copy(takenBack = takenBack))
        advanceUntilIdle()
        pad.save()
        advanceUntilIdle()

        val written: LoanPayment = savedPayments.single()
        assertEquals(LoanPaymentId("payment-1") to decemberMorning, written.id to written.paidAt)
    }

    @Test
    fun `what changed after a payment was taken back survives a process death`() = runTest(testDispatcher) {
        val route: AddPaymentRoute = anaPays.copy(takenBack = takenBack)
        val pad: AddPaymentViewModel = ledger.openPad(route)
        pad.onIntent(AddPaymentIntent.OnMethodSelected(PaymentMethod.Cash))
        advanceUntilIdle()

        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath(route)
        advanceUntilIdle()

        assertEquals(PaymentMethod.Cash, reopened.state.value.method)
        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a retry goes from the failure to loading and to the debts`() {
        ledger.payments.brokenRead = failedRead()

        padTest { pad ->
            assertEquals<OwedLoans>(OwedLoans.Unread, pad.state.value.owed)

            ledger.payments.brokenRead = null
            pad.onIntent(AddPaymentIntent.OnRetryClicked)
            assertEquals<OwedLoans>(OwedLoans.Loading, pad.state.value.owed)

            advanceUntilIdle()
            assertEquals(Money(24_500L), pad.state.value.balance)
        }
    }

    @Test
    fun `what was typed stays while the debts are read again`() {
        ledger.payments.brokenRead = failedRead()

        padTest { pad ->
            pad.press("50")
            pad.note("Yape")
            val typed: AddPaymentUiState = pad.state.value

            ledger.payments.brokenRead = null
            pad.onIntent(AddPaymentIntent.OnRetryClicked)
            assertEquals(typed.copy(owed = OwedLoans.Loading), pad.state.value)
            advanceUntilIdle()

            assertEquals(typed.copy(owed = pad.state.value.owed), pad.state.value)
            assertEquals(Money(24_500L), pad.state.value.balance)
        }
    }

    @Test
    fun `a read that fails over debts on screen keeps them`() {
        val loans = LoansWithPerson("ana torres", LoanDirection.Lent, listOf(concertTickets.balance))
        ledger.payments.brokenRead = readThatFailsAfter(loans)

        padTest { pad -> assertEquals<OwedLoans>(OwedLoans.Loaded(loans), pad.state.value.owed) }
    }

    private fun TestScope.assertOnlyTheTapAfterTheWaitSaves(
        pad: AddPaymentViewModel,
        savedBefore: Int,
        where: String? = null,
    ) {
        pad.save()
        advanceUntilIdle()
        assertEquals(savedBefore, ledger.payments.savedTogether.size, where)

        pad.save()
        advanceUntilIdle()
        assertEquals(savedBefore + 1, ledger.payments.savedTogether.size, where)
    }

    private fun assertSavedInOneTry(pad: AddPaymentViewModel) {
        assertEquals(1, ledger.payments.savedTogether.size)
        assertIs<AddPaymentAttempt.Done>(pad.state.value.attempt)
        assertEquals(1, pad.state.value.attemptCount)
    }

    private fun savedByAna(cents: Long): SavedPayment = SavedPayment(
        direction = LoanDirection.Lent,
        amount = Money(cents),
        personName = "Ana Torres",
        undoable = savedPayments,
    )

    private fun TestScope.changeTheDebtsDuringTheWriteOf(pad: AddPaymentViewModel) {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.held.gate = gate
        pad.save()
        advanceUntilIdle()
        val unpaidTickets: LoanBalance = concertTickets.balance.copy(paidSoFar = Money.Zero)
        ledger.payments.balances.value = listOf(birthdayLunch.balance, unpaidTickets)
        gate.complete(Unit)
        advanceUntilIdle()
    }

    private fun TestScope.reopenedAfterDyingInTheWrite(
        pad: AddPaymentViewModel,
        keys: String = "50",
    ): AddPaymentViewModel {
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = leftDuringTheWrite(pad, keys))
        advanceUntilIdle()
        return reopened
    }

    private fun TestScope.reopenedBeforeTheWriteEnds(pad: AddPaymentViewModel): AddPaymentViewModel {
        val gate: CompletableDeferred<Unit> = startWriting(pad, keys = "50")
        val reopened: AddPaymentViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        return reopened
    }

    private fun TestScope.leftAfterBeingTold(pad: AddPaymentViewModel): SavedStateHandle {
        val savedState: SavedStateHandle = leftDuringTheWrite(pad)
        ledger.openPad(savedState = savedState)
        advanceUntilIdle()
        return savedState.leftByTheProcess()
    }

    private fun TestScope.leftAfterTheRepeatWasRefused(pad: AddPaymentViewModel): SavedStateHandle {
        val gate: CompletableDeferred<Unit> = startWriting(pad, keys = "50")
        val savedState: SavedStateHandle = ledger.stateLeftByTheProcess()
        val reopened: AddPaymentViewModel = ledger.openPad(savedState = savedState)
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()
        reopened.save()
        advanceUntilIdle()
        return savedState.leftByTheProcess()
    }

    private fun TestScope.leftDuringTheWrite(pad: AddPaymentViewModel, keys: String = "50"): SavedStateHandle {
        val gate: CompletableDeferred<Unit> = startWriting(pad, keys)
        val leftByTheProcess: SavedStateHandle = ledger.stateLeftByTheProcess()
        gate.complete(Unit)
        advanceUntilIdle()
        return leftByTheProcess
    }

    private fun TestScope.startWriting(pad: AddPaymentViewModel, keys: String): CompletableDeferred<Unit> {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.held.gate = gate
        pad.press(keys)
        pad.save()
        advanceUntilIdle()
        return gate
    }

    private fun TestScope.exitsOf(pad: AddPaymentViewModel): List<AddPaymentEffect.PaymentSaved> {
        val exits: MutableList<AddPaymentEffect.PaymentSaved> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            pad.effect.collect { exit: AddPaymentEffect ->
                when (exit) {
                    is AddPaymentEffect.PaymentSaved -> exits += exit
                }
            }
        }
        return exits
    }

    private fun padTest(body: suspend TestScope.(AddPaymentViewModel) -> Unit): TestResult = runTest(testDispatcher) {
        val pad: AddPaymentViewModel = ledger.openPad()
        advanceUntilIdle()
        body(pad)
    }
}
