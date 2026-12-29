package com.emm.justchill.feature.loan.addloan

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TIME_TO_READ_ALREADY_NOTED_MS
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.core.testing.failedRead
import com.emm.justchill.core.testing.readThatFailsAfter
import com.emm.justchill.feature.loan.TakenBackLoan
import com.emm.justchill.feature.loan.leftByTheProcess
import com.emm.justchill.feature.loan.loans.lentToAna
import com.emm.justchill.feature.loan.loans.open
import com.emm.justchill.feature.loan.stateWithDraft
import com.emm.justchill.feature.loan.today
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.Month
import org.junit.Rule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private const val ANA: String = "Ana Torres"
private const val LUIS: String = "Luis"
private const val ROSA: String = "Rosa"

class AddLoanViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val ledger: AddLoanLedger = AddLoanLedger()

    private val writtenNames: List<String> get() = ledger.loans.written.map(Loan::personName)

    private val decemberNoon: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 5, 12, 0, 7)

    private val takenBackFromBeto = TakenBackLoan(
        loanId = "loan-undone",
        direction = LoanDirection.Borrowed,
        personName = "Beto",
        cents = 5_050L,
        interestBps = 1_000,
        lentAt = decemberNoon,
        note = "Pasajes",
    )

    @Test
    fun `a tap on a person writes what was typed`() = padTest { pad ->
        pad.note("Entradas")
        pad.chargeInterest("10")
        pad.press("50.5")
        pad.tap(LUIS)
        advanceUntilIdle()

        val expected = Loan(
            id = LoanId("loan-1"),
            personName = LUIS,
            personKey = "luis",
            principal = Money(5_050L),
            interestBps = 1_000,
            totalDue = Money(5_555L),
            note = "Entradas",
            lentAt = LocalDateTime(today, LocalTime(14, 30)),
            direction = LoanDirection.Lent,
        )
        assertEquals(listOf(expected), ledger.loans.written)
    }

    @Test
    fun `money that was lent to the reader is written as borrowed`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))
        pad.press("50")
        pad.tap(ROSA)
        advanceUntilIdle()

        assertEquals(LoanDirection.Borrowed, ledger.loans.written.single().direction)
    }

    @Test
    fun `of two quick taps the first wins`() = padTest { pad ->
        pad.press("50")
        pad.tap(LUIS)
        pad.tap(ANA)
        advanceUntilIdle()

        assertEquals(listOf(LUIS), writtenNames)
    }

    @Test
    fun `a tap while the write runs is ignored`() = padTest { pad ->
        ledger.loans.gate = CompletableDeferred()
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        pad.tap(ANA)
        ledger.loans.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf(LUIS), writtenNames)
    }

    @Test
    fun `a tap after the save is ignored until the pad closes`() = padTest { pad ->
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(listOf(LUIS), writtenNames)
    }

    @Test
    fun `nothing typed while the write runs changes the draft`() = padTest { pad ->
        ledger.loans.gate = CompletableDeferred()
        pad.press("50")
        pad.tap(LUIS)
        val saving: AddLoanUiState = pad.state.value

        pad.press("5")
        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))

        assertEquals(AddLoanAttempt.Running, saving.attempt)
        assertEquals(saving, pad.state.value)
    }

    @Test
    fun `an amount of nothing saves nothing, however it was typed`() = padTest { pad ->
        listOf("", "0", "0.", "0.00").forEach { keys: String ->
            pad.onIntent(AddLoanIntent.OnKeyPressed(KeypadKey.DeleteAll))
            pad.press(keys)
            pad.tap(LUIS)
            advanceUntilIdle()

            assertEquals(AddLoanPrompt.AmountMissing, pad.state.value.prompt, "after \"$keys\"")
        }
        assertEquals(emptyList(), writtenNames)
    }

    @Test
    fun `one cent is an amount`() = padTest { pad ->
        pad.press("0.01")
        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(Money(1L), ledger.loans.written.single().principal)
    }

    @Test
    fun `each refused tap counts, so it can be told again`() = padTest { pad ->
        repeat(2) { pad.tap(LUIS) }

        assertEquals(2, pad.state.value.attemptCount)
    }

    @Test
    fun `deleting the amount that answered the question asks it calmly again`() = padTest { pad ->
        pad.tap(LUIS)
        pad.press("5")
        pad.onIntent(AddLoanIntent.OnKeyPressed(KeypadKey.DeleteLast))

        assertEquals(AddLoanPrompt.AskAmount, pad.state.value.prompt)
    }

    @Test
    fun `a failed save keeps everything typed`() = padTest { pad ->
        ledger.loans.refusals = 1
        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))
        pad.note("Entradas")
        pad.press("50")
        val draft: AddLoanUiState = pad.state.value
        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(AddLoanPrompt.SaveFailed, pad.state.value.prompt)
        assertEquals(
            draft.copy(attempt = AddLoanAttempt.Failed, attemptCount = 1, loanId = LoanId("loan-1")),
            pad.state.value,
        )
    }

    @Test
    fun `the same tap tries a failed save again`() = padTest { pad ->
        ledger.loans.refusals = 1
        pad.press("50")
        repeat(2) {
            pad.tap(LUIS)
            advanceUntilIdle()
        }

        assertEquals(listOf(LUIS), writtenNames)
    }

    @Test
    fun `a change of direction keeps the amount`() = padTest { pad ->
        pad.press("50")

        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))

        assertEquals("50", pad.state.value.typed.text)
    }

    @Test
    fun `whoever has a debt in the chosen direction comes first`() = padTest { pad ->
        assertEquals(listOf(ANA, LUIS, ROSA), pad.state.value.people)

        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))

        assertEquals(listOf(ROSA, ANA, LUIS), pad.state.value.people)
    }

    @Test
    fun `somebody with debts in both directions is offered once`() {
        ledger.people.read = { flowOf(listOf(lentToAna, lentToAna.copy(direction = LoanDirection.Borrowed))) }

        padTest { pad -> assertEquals(listOf(ANA), pad.state.value.people) }
    }

    @Test
    fun `an untouched day is the day of the tap, not the one the pad opened on`() = padTest { pad ->
        val afterMidnight: LocalDateTime = LocalDateTime(2026, Month.DECEMBER, 29, 0, 5)
        pad.press("50")
        ledger.moveTo(afterMidnight)
        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(afterMidnight, ledger.loans.written.single().lentAt)
    }

    @Test
    fun `a picked day is written at the hour of the tap`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnDateSelected(LocalDate(2026, Month.DECEMBER, 5)))
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(LocalDateTime(2026, Month.DECEMBER, 5, 14, 30), ledger.loans.written.single().lentAt)
    }

    @Test
    fun `without an amount the question for another person does not open`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson))

        assertNull(pad.state.value.openSheet)
        assertEquals(AddLoanPrompt.AmountMissing, pad.state.value.prompt)
    }

    @Test
    fun `somebody new is saved with the name typed`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("  Beto ")
        pad.confirmTheName()
        advanceUntilIdle()

        assertEquals(listOf("Beto"), writtenNames)
    }

    @Test
    fun `a blank name saves nothing`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("   ")
        pad.confirmTheName()
        advanceUntilIdle()

        assertEquals(emptyList(), writtenNames)
        assertEquals(AddLoanAttempt.None, pad.state.value.attempt)
    }

    @Test
    fun `the name of somebody known is saved as it was already written`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("ana  torres")
        pad.confirmTheName()
        advanceUntilIdle()

        assertEquals(listOf(ANA), writtenNames)
    }

    @Test
    fun `the reader is not another person, however it is spelled`() = padTest { pad ->
        pad.press("50")

        listOf("Tú", " tu ", "TÚ", "Tu\u0301").forEach { spelling: String ->
            pad.nameAnother(spelling)
            pad.confirmTheName()
            advanceUntilIdle()

            assertEquals(0, ledger.loans.rows.size, spelling)
            assertEquals(AddLoanSheet.OtherPerson, pad.state.value.openSheet, spelling)
        }
    }

    @Test
    fun `each refused try to name the reader counts, so it can be told again`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Tú")

        repeat(2) { pad.confirmTheName() }
        advanceUntilIdle()

        assertEquals(0 to 2, ledger.loans.rows.size to pad.state.value.attemptCount)
    }

    @Test
    fun `a draft that named the reader is refused after a process death`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Tú")
        advanceUntilIdle()

        val reopened: AddLoanViewModel = ledger.openPadAfterProcessDeath()
        reopened.confirmTheName()
        advanceUntilIdle()

        assertEquals("Tú", reopened.state.value.otherPersonName)
        assertEquals(0, ledger.loans.rows.size)
    }

    @Test
    fun `another name after the reader was refused is saved once`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Tú")
        pad.confirmTheName()

        pad.onIntent(AddLoanIntent.OnOtherPersonNameChange("Tulio"))
        pad.confirmTheName()
        advanceUntilIdle()

        assertEquals(listOf("Tulio"), writtenNames)
    }

    @Test
    fun `the sheet of another person opens again without the refusal of the reader`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Tú")
        pad.confirmTheName()
        val refused: AddLoanAttempt = pad.state.value.attempt
        pad.onIntent(AddLoanIntent.OnSheetDismissed)

        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson))

        assertEquals(
            listOf(AddLoanAttempt.NamedTheReader, AddLoanAttempt.None),
            listOf(refused, pad.state.value.attempt),
        )
    }

    @Test
    fun `a debt stored with the reader does not offer them for another`() {
        ledger.people.read = { flowOf(listOf(lentToAna, open("Tú", LoanDirection.Lent, cents = 1_000L))) }

        padTest { pad ->
            pad.press("50")
            pad.tap("Tú")
            advanceUntilIdle()

            assertEquals(listOf(ANA), pad.state.value.people)
            assertEquals(0, ledger.loans.rows.size)
        }
    }

    @Test
    fun `the people offered are the ones the typed name fits`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("TÓR")

        assertEquals(listOf(ANA), pad.state.value.peopleNamedLikeTheOther)
    }

    @Test
    fun `a new name survives a save that fails`() = padTest { pad ->
        ledger.loans.refusals = 1
        pad.press("50")
        pad.nameAnother("Beto")
        pad.confirmTheName()
        advanceUntilIdle()

        val failed: AddLoanUiState = pad.state.value
        assertEquals(AddLoanAttempt.Failed, failed.attempt)
        assertEquals("Beto" to AddLoanSheet.OtherPerson, failed.otherPersonName to failed.openSheet)
    }

    @Test
    fun `a sheet opens without the refusal of the last time`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        pad.onIntent(AddLoanIntent.OnInterestRefused("101"))
        assertEquals(true, pad.state.value.interest.isLastEditRefused)
        pad.onIntent(AddLoanIntent.OnInterestClosed(""))

        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))

        assertEquals(false, pad.state.value.interest.isLastEditRefused)
    }

    @Test
    fun `the name that is saved is the one that came with the confirmation`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Bet")
        pad.onIntent(AddLoanIntent.OnOtherPersonConfirmed("Beto"))
        advanceUntilIdle()

        assertEquals(listOf("Beto"), writtenNames)
    }

    @Test
    fun `a name told again keeps its refusal`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("T")
        pad.onIntent(AddLoanIntent.OnOtherPersonConfirmed("Tú"))

        pad.onIntent(AddLoanIntent.OnOtherPersonNameChange("Tú"))

        assertEquals<AddLoanAttempt>(AddLoanAttempt.NamedTheReader, pad.state.value.attempt)
    }

    @Test
    fun `the name follows its field while the write runs`() = padTest { pad ->
        ledger.loans.gate = CompletableDeferred()
        pad.press("50")
        pad.nameAnother("Beto")
        pad.confirmTheName()

        pad.onIntent(AddLoanIntent.OnOtherPersonNameChange("Bet"))

        assertEquals("Bet" to AddLoanAttempt.Running, pad.state.value.run { otherPersonName to attempt })
    }

    @Test
    fun `nothing told by the sheet of another person after it closed changes the pad`() = padTest { pad ->
        pad.press("50")
        pad.nameAnother("Bet")
        pad.onIntent(AddLoanIntent.OnSheetDismissed)
        val closed: AddLoanUiState = pad.state.value

        listOf(AddLoanIntent.OnOtherPersonNameChange("Beto"), AddLoanIntent.OnOtherPersonConfirmed("Beto"))
            .forEach { late: AddLoanIntent ->
                pad.onIntent(late)
                advanceUntilIdle()

                assertEquals(closed, pad.state.value, "$late")
            }
    }

    @Test
    fun `the interest of the pad is the one that came as its sheet closed`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        pad.onIntent(AddLoanIntent.OnInterestChange("1"))

        pad.onIntent(AddLoanIntent.OnInterestClosed("10"))

        assertEquals("10" to null, pad.state.value.run { interest.text to openSheet })
    }

    @Test
    fun `an interest that does not fit leaves the one there was as its sheet closes`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        pad.onIntent(AddLoanIntent.OnInterestChange("10"))

        pad.onIntent(AddLoanIntent.OnInterestClosed("101"))

        assertEquals("10" to null, pad.state.value.run { interest.text to openSheet })
    }

    @Test
    fun `nothing told by the sheet of interest after it closed changes the pad`() = padTest { pad ->
        pad.chargeInterest("10")
        val closed: AddLoanUiState = pad.state.value

        listOf(
            AddLoanIntent.OnInterestChange("20"),
            AddLoanIntent.OnInterestRefused("101"),
            AddLoanIntent.OnInterestClosed("20"),
        ).forEach { late: AddLoanIntent ->
            pad.onIntent(late)

            assertEquals(closed, pad.state.value, "$late")
        }
    }

    @Test
    fun `a save leaves the pad once with what the message says`() = padTest { pad ->
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(pad)
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        assertEquals(listOf(savedForLuis()), exits.map { it.loan })
    }

    @Test
    fun `Deshacer takes back the debt that the save stored`() = padTest { pad ->
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(pad)
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        val undo: Undo = assertNotNull(exits.single().undo)
        undo()

        assertEquals(ledger.loans.written.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `a save that ended off screen offers Deshacer when the pad comes back`() = padTest { pad ->
        pad.press("50")
        pad.tap(LUIS)
        pad.onIntent(AddLoanIntent.OnPaused)
        advanceUntilIdle()
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(pad)

        pad.onIntent(AddLoanIntent.OnResumed)
        advanceUntilIdle()
        val undo: Undo = assertNotNull(exits.last().undo)
        undo()

        assertEquals(ledger.loans.written.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `coming back to a pad that saved leaves it again`() = padTest { pad ->
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(pad)
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        pad.onIntent(AddLoanIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(List(2) { savedForLuis() }, exits.map { it.loan })
    }

    @Test
    fun `coming back while the write runs does not leave the pad`() = padTest { pad ->
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(pad)
        ledger.loans.gate = CompletableDeferred()
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        pad.onIntent(AddLoanIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(emptyList(), exits)
    }

    @Test
    fun `what was typed survives a process death`() = padTest { pad ->
        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Borrowed))
        pad.onIntent(AddLoanIntent.OnDateSelected(LocalDate(2026, Month.DECEMBER, 5)))
        pad.note("Entradas")
        pad.chargeInterest("7.5")
        pad.press("0.5")
        pad.nameAnother("Bet")
        advanceUntilIdle()

        val reopened: AddLoanViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a tap repeated after dying during the write leaves one debt`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.tap(ANA)
        advanceUntilIdle()

        assertEquals(2, ledger.loans.written.size)
        assertEquals(ANA, ledger.loans.rows.values.single().personName)
    }

    @Test
    fun `an amount typed after dying during the write is another debt`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.press("5")
        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(listOf(Money(5_000L), Money(50_500L)), ledger.loans.rows.values.map(Loan::principal))
    }

    @Test
    fun `a tap repeated over a debt that changed meanwhile leaves it as it is`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)
        val edited: Loan = ledger.loans.rows.values.single().copy(note = "Editada")
        ledger.loans.rows[edited.id] = edited

        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(listOf(edited), ledger.loans.rows.values.toList())
        assertEquals(AddLoanPrompt.AlreadyNoted, reopened.state.value.prompt)
    }

    @Test
    fun `the tap after being told notes another debt on purpose`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)
        ledger.loans.rows.clear()
        reopened.tap(LUIS)
        advanceUntilIdle()

        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(listOf(LoanId("loan-2")), ledger.loans.rows.keys.toList())
    }

    @Test
    fun `a second tap before the words can be read notes nothing`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)
        ledger.loans.rows.clear()
        reopened.tap(LUIS)
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(emptyList(), ledger.loans.rows.keys.toList())
    }

    @Test
    fun `a pad that told of its debt tells it again after dying`() = padTest { pad ->
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        advanceUntilIdle()

        assertEquals<AddLoanAttempt>(AddLoanAttempt.AlreadyNoted(canNoteAnother = true), reopened.state.value.attempt)
    }

    @Test
    fun `a tap as a told pad comes back notes nothing`() = padTest { pad ->
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(1, ledger.loans.rows.size)
    }

    @Test
    fun `a tap just after the people could not be read notes nothing`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
            advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS + 10)

            reopened.tap(LUIS)
            advanceUntilIdle()

            assertEquals(1, ledger.loans.rows.size)
        }
    }

    @Test
    fun `a pad that could not read the people still lets another debt be noted once told`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
            advanceUntilIdle()

            reopened.tap(LUIS)
            advanceUntilIdle()

            assertEquals(2, ledger.loans.rows.size)
        }
    }

    @Test
    fun `no sheet clears that the debt was already noted`() = padTest { pad ->
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        advanceUntilIdle()

        AddLoanSheet.entries.forEach { sheet: AddLoanSheet ->
            reopened.onIntent(AddLoanIntent.OnSheetRequested(sheet))
            reopened.onIntent(AddLoanIntent.OnSheetDismissed)

            assertEquals(AddLoanPrompt.AlreadyNoted, reopened.state.value.prompt, "$sheet")
        }
    }

    @Test
    fun `the time a sheet covers the words is not time to read them`() = padTest { pad ->
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        reopened.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Note))
        advanceUntilIdle()

        reopened.onIntent(AddLoanIntent.OnSheetDismissed)
        reopened.tap(LUIS)
        advanceUntilIdle()

        assertEquals(1, ledger.loans.rows.size)
    }

    @Test
    fun `the words told in the sheet of another person can be read there`() = padTest { pad ->
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftAfterBeingTold(pad))
        reopened.onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson))
        advanceUntilIdle()

        assertEquals<AddLoanAttempt>(AddLoanAttempt.AlreadyNoted(canNoteAnother = true), reopened.state.value.attempt)
    }

    @Test
    fun `a draft with a missing field keeps the rest`() = padTest {
        val withNoAmount: SavedStateHandle = stateWithDraft(
            """{"note":"Entradas","direction":"Borrowed","sheet":"Note"}""",
        )

        val reopened: AddLoanViewModel = ledger.openPad(savedState = withNoAmount)
        advanceUntilIdle()

        val shown: AddLoanUiState = reopened.state.value
        assertEquals("" to "Entradas", shown.typed.text to shown.note)
        assertEquals(LoanDirection.Borrowed to AddLoanSheet.Note, shown.direction to shown.openSheet)
    }

    @Test
    fun `a draft in the old shape opens an empty pad`() = padTest { pad ->
        val oldShape = SavedStateHandle(mapOf("amount" to "50", "direction" to "Borrowed", "note" to "Entradas"))

        val reopened: AddLoanViewModel = ledger.openPad(savedState = oldShape)
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a draft that cannot be read opens an empty pad`() = padTest { pad ->
        listOf("", "not a draft", """{"amount":"50","date":"yesterday"}""").forEach { unreadable: String ->
            val reopened: AddLoanViewModel = ledger.openPad(savedState = stateWithDraft(unreadable))
            advanceUntilIdle()

            assertEquals(pad.state.value, reopened.state.value, unreadable)
        }
    }

    @Test
    fun `an unknown direction or sheet in a draft reads as the default one`() = padTest {
        val unknown: SavedStateHandle = stateWithDraft("""{"amount":"50","direction":"Other","sheet":"Other"}""")

        val reopened: AddLoanViewModel = ledger.openPad(savedState = unknown)
        advanceUntilIdle()

        val shown: AddLoanUiState = reopened.state.value
        assertEquals("50" to LoanDirection.Lent, shown.typed.text to shown.direction)
        assertNull(shown.openSheet)
    }

    @Test
    fun `a draft whose amount is not an amount opens an empty pad`() = padTest { pad ->
        val notAnAmount: SavedStateHandle = stateWithDraft("""{"amount":"dieciocho"}""")

        val reopened: AddLoanViewModel = ledger.openPad(savedState = notAnAmount)
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a field that the pad no longer has is ignored`() = padTest {
        val withAnotherField: SavedStateHandle = stateWithDraft("""{"amount":"50","photo":"lunch.png"}""")

        val reopened: AddLoanViewModel = ledger.openPad(savedState = withAnotherField)
        advanceUntilIdle()

        assertEquals("50", reopened.state.value.typed.text)
    }

    @Test
    fun `a draft kept before the pad remembered what it told still opens`() = padTest {
        val olderDraft: SavedStateHandle = stateWithDraft("""{"amount":"50","direction":"Borrowed"}""")

        val reopened: AddLoanViewModel = ledger.openPad(savedState = olderDraft)
        advanceUntilIdle()

        val shown: AddLoanUiState = reopened.state.value
        assertEquals("50" to LoanDirection.Borrowed, shown.typed.text to shown.direction)
        assertEquals<AddLoanAttempt>(AddLoanAttempt.None, shown.attempt)
    }

    @Test
    fun `another amount answers that the debt was already noted`() = padTest { pad ->
        val reopened: AddLoanViewModel = reopenedAfterDyingInTheWrite(pad)
        ledger.loans.rows.clear()
        reopened.tap(LUIS)
        advanceUntilIdle()

        reopened.press("5")

        assertEquals(AddLoanPrompt.AskPerson, reopened.state.value.prompt)
    }

    @Test
    fun `a pad that died after saving leaves when it comes back`() = padTest { pad ->
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()

        val reopened: AddLoanViewModel = ledger.openPadAfterProcessDeath()
        val exits: List<AddLoanEffect.LoanSaved> = exitsOf(reopened)
        advanceUntilIdle()

        val savedBeforeDying: SavedLoan = savedForLuis().copy(undoable = null)
        assertEquals(savedBeforeDying, exits.single().loan)
        assertNull(exits.single().undo)
    }

    @Test
    fun `a debt taken back brings everything it had`() = runTest(testDispatcher) {
        val pad: AddLoanViewModel = ledger.openPad(takenBackFromBeto)
        advanceUntilIdle()

        val shown: AddLoanUiState = pad.state.value
        assertEquals(LoanDirection.Borrowed, shown.direction)
        assertEquals("50.50", shown.typed.text)
        assertEquals("10", shown.interest.text)
        assertEquals(decemberNoon.date, shown.date)
        assertEquals("Pasajes", shown.note)
        assertEquals("Beto", shown.people.first())
        assertEquals(AddLoanPrompt.AskPersonAgain, shown.prompt)
        assertEquals(emptyList(), writtenNames)
    }

    @Test
    fun `a debt taken back from the reader does not offer them`() = runTest(testDispatcher) {
        val pad: AddLoanViewModel = ledger.openPad(takenBackFromBeto.copy(personName = "Tú"))
        advanceUntilIdle()

        assertEquals(listOf("Rosa", ANA, LUIS), pad.state.value.people)
    }

    @Test
    fun `a debt taken back keeps its hour under a new id`() = runTest(testDispatcher) {
        val pad: AddLoanViewModel = ledger.openPad(takenBackFromBeto)
        pad.tap("Beto")
        advanceUntilIdle()

        val written: Loan = ledger.loans.written.single()
        assertEquals(LoanId("loan-1"), written.id)
        assertEquals(decemberNoon, written.lentAt)
    }

    @Test
    fun `what changed after a debt was taken back survives a process death`() = runTest(testDispatcher) {
        val pad: AddLoanViewModel = ledger.openPad(takenBackFromBeto)
        pad.onIntent(AddLoanIntent.OnDirectionChange(LoanDirection.Lent))
        advanceUntilIdle()

        val reopened: AddLoanViewModel = ledger.openPadAfterProcessDeath(takenBackFromBeto)
        advanceUntilIdle()

        assertEquals(LoanDirection.Lent, reopened.state.value.direction)
        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `people that cannot be read still let a debt be saved`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            assertEquals<KnownPeople>(KnownPeople.Unread, pad.state.value.knownPeople)
            pad.press("50")
            pad.nameAnother("Beto")
            pad.confirmTheName()
            advanceUntilIdle()

            assertEquals(listOf("Beto"), writtenNames)
        }
    }

    @Test
    fun `people that cannot be read are reported once`() {
        ledger.people.read = { failedRead() }

        padTest { assertEquals(1, ledger.warnings.causes.size) }
    }

    @Test
    fun `somebody known who is typed while the people are unread is the same person`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            pad.press("50")
            pad.nameAnother(" ANA  Tórres ")
            pad.confirmTheName()
            advanceUntilIdle()

            assertEquals(lentToAna.personKey, ledger.loans.written.single().personKey)
        }
    }

    @Test
    fun `a retry goes from the failure to loading and to the people`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            assertEquals<KnownPeople>(KnownPeople.Unread, pad.state.value.knownPeople)

            ledger.people.read = { flowOf(listOf(lentToAna)) }
            pad.onIntent(AddLoanIntent.OnRetryClicked)
            assertEquals<KnownPeople>(KnownPeople.Loading, pad.state.value.knownPeople)

            advanceUntilIdle()
            assertEquals<KnownPeople>(KnownPeople.Loaded(listOf(lentToAna)), pad.state.value.knownPeople)
        }
    }

    @Test
    fun `people read on a retry come to what was already typed`() {
        ledger.people.read = { failedRead() }

        padTest { pad ->
            pad.press("50")
            pad.note("Entradas")
            pad.nameAnother("ana  tórres")
            val typed: AddLoanUiState = pad.state.value

            ledger.people.read = { flowOf(listOf(lentToAna)) }
            pad.onIntent(AddLoanIntent.OnRetryClicked)
            assertEquals(typed.copy(knownPeople = KnownPeople.Loading), pad.state.value)
            advanceUntilIdle()

            assertEquals(typed.copy(knownPeople = KnownPeople.Loaded(listOf(lentToAna))), pad.state.value)
            pad.confirmTheName()
            advanceUntilIdle()
            assertEquals(listOf(ANA), writtenNames)
        }
    }

    @Test
    fun `a read that fails over people on screen keeps them`() {
        ledger.people.read = { readThatFailsAfter(listOf(lentToAna)) }

        padTest { pad -> assertEquals<KnownPeople>(KnownPeople.Loaded(listOf(lentToAna)), pad.state.value.knownPeople) }
    }

    private fun savedForLuis(): SavedLoan = SavedLoan(
        direction = LoanDirection.Lent,
        amount = Money(5_000L),
        personName = LUIS,
        undoable = ledger.loans.written.single(),
    )

    private fun TestScope.reopenedAfterDyingInTheWrite(pad: AddLoanViewModel): AddLoanViewModel {
        val reopened: AddLoanViewModel = ledger.openPad(savedState = leftDuringTheWrite(pad))
        advanceUntilIdle()
        return reopened
    }

    private fun TestScope.leftDuringTheWrite(pad: AddLoanViewModel): SavedStateHandle {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.loans.gate = gate
        pad.press("50")
        pad.tap(LUIS)
        advanceUntilIdle()
        val leftByTheProcess: SavedStateHandle = ledger.stateLeftByTheProcess()
        gate.complete(Unit)
        advanceUntilIdle()
        return leftByTheProcess
    }

    private fun TestScope.leftAfterBeingTold(pad: AddLoanViewModel): SavedStateHandle {
        val savedState: SavedStateHandle = leftDuringTheWrite(pad)
        val written: Loan = ledger.loans.rows.values.single()
        ledger.loans.rows[written.id] = written.copy(note = "Editada")
        ledger.openPad(savedState = savedState).tap(LUIS)
        advanceUntilIdle()
        return savedState.leftByTheProcess()
    }

    private fun AddLoanViewModel.nameAnother(name: String) {
        onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.OtherPerson))
        onIntent(AddLoanIntent.OnOtherPersonNameChange(name))
    }

    private fun AddLoanViewModel.confirmTheName() {
        onIntent(AddLoanIntent.OnOtherPersonConfirmed(state.value.otherPersonName))
    }

    private fun AddLoanViewModel.chargeInterest(percent: String) {
        onIntent(AddLoanIntent.OnSheetRequested(AddLoanSheet.Interest))
        onIntent(AddLoanIntent.OnInterestClosed(percent))
    }

    private fun TestScope.exitsOf(pad: AddLoanViewModel): List<AddLoanEffect.LoanSaved> {
        val exits: MutableList<AddLoanEffect.LoanSaved> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            pad.effect.collect { exit: AddLoanEffect ->
                when (exit) {
                    is AddLoanEffect.LoanSaved -> exits += exit
                }
            }
        }
        return exits
    }

    private fun padTest(body: suspend TestScope.(AddLoanViewModel) -> Unit): TestResult = runTest(testDispatcher) {
        val pad: AddLoanViewModel = ledger.openPad()
        advanceUntilIdle()
        body(pad)
    }
}
