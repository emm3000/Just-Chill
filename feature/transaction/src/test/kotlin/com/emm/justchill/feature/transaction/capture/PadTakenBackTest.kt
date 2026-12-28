package com.emm.justchill.feature.transaction.capture

import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.testing.MainDispatcherRule
import com.emm.justchill.feature.transaction.TakenBackMovement
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.TestResult
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PadTakenBackTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val ledger: PadLedger = PadLedger()

    private val quincena = TakenBackMovement(
        transactionId = "taken-back",
        type = TransactionType.Income,
        cents = 320_050L,
        accountId = "bcp",
        occurredAt = LocalDateTime(2026, Month.AUGUST, 5, 9, 15),
        note = "Quincena",
    )

    @Test
    fun `the pad comes back with all that was typed`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))

        val shown: AddTransactionUiState = pad.state.value
        assertEquals(TransactionType.Income, shown.transactionType)
        assertEquals("3200.50", shown.typed.text)
        assertEquals<Account?>(bcp, shown.accountSelected)
        assertEquals(LocalDate(2026, Month.AUGUST, 5), shown.date)
        assertEquals("Quincena", shown.note)
    }

    @Test
    fun `the pad that comes back asks for the category`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))

        assertEquals(PadPrompt.AskCategoryAgain, pad.state.value.prompt)
    }

    @Test
    fun `a pad that comes back asks for the amount once it is deleted`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.onIntent(AddTransactionIntent.OnKeyPressed(KeypadKey.DeleteAll))

        assertEquals(PadPrompt.AskAmount, pad.state.value.prompt)
    }

    @Test
    fun `a save that fails in the pad that came back says so`() = padTest { pad ->
        ledger.transactions.refusals = 1
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.tap(salary)
        advanceUntilIdle()

        assertEquals(PadPrompt.SaveFailed, pad.state.value.prompt)
    }

    @Test
    fun `saving again writes one movement under an id of its own`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.tap(salary)
        advanceUntilIdle()

        assertEquals(setOf(TransactionId("movement-1")), ledger.transactions.rows.keys)
    }

    @Test
    fun `saving again keeps the day and the hour of the movement`() = padTest { pad ->
        ledger.moveTo(LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 5))
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.tap(salary)
        advanceUntilIdle()

        assertEquals(quincena.occurredAt, ledger.transactions.written.single().occurredAt)
    }

    @Test
    fun `another day picked in the pad that came back keeps the hour`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.AUGUST, 30)))
        pad.tap(salary)
        advanceUntilIdle()

        assertEquals(
            LocalDateTime(2026, Month.AUGUST, 30, 9, 15),
            ledger.transactions.written.single().occurredAt,
        )
    }

    @Test
    fun `a movement told twice does not undo what was typed after it`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.onIntent(AddTransactionIntent.OnNoteChange("Bono"))

        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))

        assertEquals("Bono", pad.state.value.note)
    }

    @Test
    fun `the pad that came back survives a process death`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        pad.onIntent(AddTransactionIntent.OnNoteChange("Bono"))
        advanceUntilIdle()

        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()
        reopened.onIntent(AddTransactionIntent.OnTakenBack(quincena))
        advanceUntilIdle()

        assertEquals(PadPrompt.AskCategoryAgain, reopened.state.value.prompt)
        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a save tells what Deshacer has to take back`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnNoteChange("Menú"))
        pad.press("18.5")
        pad.tap(food)
        advanceUntilIdle()

        val expected = UndoableSave(
            transactionId = TransactionId("movement-1"),
            written = TransactionInsert(
                type = TransactionType.Spend,
                amount = Money(1_850L),
                description = "Menú",
                categoryId = food.categoryId,
                occurredAt = LocalDateTime(2026, Month.AUGUST, 31, 14, 30),
                accountId = yape.accountId,
            ),
        )
        assertEquals(expected, savedIn(pad)?.undoable)
    }

    @Test
    fun `a movement saved before the process died has nothing to take back`() = padTest { pad ->
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        val saved: SavedMovement? = savedIn(ledger.openPadAfterProcessDeath())

        assertEquals("Comida", saved?.categoryName)
        assertNull(saved?.undoable)
    }

    private fun savedIn(pad: AddTransactionViewModel): SavedMovement? =
        (pad.state.value.attempt as? SaveAttempt.Done)?.movement

    private fun padTest(body: suspend TestScope.(AddTransactionViewModel) -> Unit): TestResult =
        runTest(testDispatcher) {
            val pad: AddTransactionViewModel = ledger.openPad()
            advanceUntilIdle()
            body(pad)
        }
}
