package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.category.Category
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.Undo
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.shared.error.DomainException
import com.emm.justchill.core.domain.transaction.TransactionInsert
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.amount.KeypadKey
import com.emm.justchill.core.presentation.amount.TIME_TO_READ_ALREADY_NOTED_MS
import com.emm.justchill.core.presentation.category.SelectableCategory
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class AddTransactionViewModelTest {

    private val testDispatcher: TestDispatcher = StandardTestDispatcher()

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(testDispatcher)

    private val ledger: PadLedger = PadLedger()

    private val pets: Category = Category(CategoryId("pets"), "Mascotas", "pets", "teal", CategoryType.Spend)

    private val writtenCategories: List<CategoryId?>
        get() = ledger.transactions.written.map(TransactionInsert::categoryId)

    @Test
    fun `a tap on a category writes what was typed`() = padTest { pad ->
        pad.note("Menú")
        pad.press("18.5")
        pad.tap(food)
        advanceUntilIdle()

        val expected = TransactionInsert(
            type = TransactionType.Spend,
            description = "Menú",
            occurredAt = LocalDateTime(2026, Month.AUGUST, 31, 14, 30),
            amount = Money(1_850L),
            categoryId = food.categoryId,
            accountId = yape.accountId,
        )
        assertEquals(listOf(expected), ledger.transactions.written)
    }

    @Test
    fun `two quick taps on one category write one movement`() = padTest { pad ->
        pad.press("18")
        pad.tap(food)
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(food.categoryId), writtenCategories)
    }

    @Test
    fun `of two quick taps on two categories the first wins`() = padTest { pad ->
        pad.press("18")
        pad.tap(transport)
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(transport.categoryId), writtenCategories)
    }

    @Test
    fun `a tap while the write runs is ignored`() = padTest { pad ->
        ledger.transactions.gate = CompletableDeferred()
        pad.press("18")
        pad.tap(transport)
        advanceUntilIdle()

        pad.tap(food)
        ledger.transactions.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(transport.categoryId), writtenCategories)
    }

    @Test
    fun `a tap after the save is ignored until the pad closes`() = padTest { pad ->
        pad.press("18")
        pad.tap(transport)
        advanceUntilIdle()

        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(transport.categoryId), writtenCategories)
    }

    @Test
    fun `a movement saved without a category carries none`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(null), writtenCategories)
        assertEquals(Money(1_800L), ledger.transactions.written.single().amount)
    }

    @Test
    fun `two quick taps without a category write one movement`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(null), writtenCategories)
    }

    @Test
    fun `without an amount nothing is saved without a category`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        advanceUntilIdle()

        assertEquals(emptyList(), ledger.transactions.written)
        assertEquals(PadPrompt.AmountMissing, pad.state.value.prompt)
    }

    @Test
    fun `a save from the sheet closes it`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category))
        assertEquals(AddTransactionSheet.Category, pad.state.value.openSheet)

        pad.tap(food)

        assertNull(pad.state.value.openSheet)
    }

    @Test
    fun `a refusal closes the sheet that hides its prompt`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category))
        assertEquals(AddTransactionSheet.Category, pad.state.value.openSheet)

        pad.tap(food)

        assertNull(pad.state.value.openSheet)
        assertEquals(PadPrompt.AmountMissing, pad.state.value.prompt)
    }

    @Test
    fun `a category created after the process died saves one movement`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Category))
        advanceUntilIdle()
        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()

        reopened.tap(pets)
        reopened.tap(pets)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(pets.categoryId), writtenCategories)
        assertNull(reopened.state.value.openSheet)
    }

    @Test
    fun `a created category told again after dying during its write leaves one movement`() = padTest { pad ->
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.transactions.gate = gate
        pad.press("18")
        pad.tap(pets)
        advanceUntilIdle()
        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()
        gate.complete(Unit)
        advanceUntilIdle()

        reopened.tap(pets)
        advanceUntilIdle()

        assertEquals(2, ledger.transactions.written.size)
        assertEquals(pets.categoryId, ledger.transactions.rows.values.single().categoryId)
    }

    @Test
    fun `a pad that died after saving without a category leaves when it comes back`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        advanceUntilIdle()

        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(reopened)
        advanceUntilIdle()

        val saved = SavedMovement(YearMonth(2026, Month.AUGUST), Money(1_800L), categoryName = null, undoable = null)
        assertEquals(listOf(saved), exits.map { it.movement })
    }

    @Test
    fun `a key while the write runs does not change the amount`() = padTest { pad ->
        ledger.transactions.gate = CompletableDeferred()
        pad.press("18")
        pad.tap(food)

        pad.press("5")
        ledger.transactions.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals("18", pad.state.value.typed.text)
        assertEquals(Money(1_800L), ledger.transactions.written.single().amount)
    }

    @Test
    fun `an amount of nothing saves nothing, however it was typed`() = padTest { pad ->
        listOf("", "0", "0.", "0.0", "0.00").forEach { keys: String ->
            pad.onIntent(AddTransactionIntent.OnKeyPressed(KeypadKey.DeleteAll))
            pad.press(keys)
            pad.tap(food)
            advanceUntilIdle()

            assertEquals(PadPrompt.AmountMissing, pad.state.value.prompt, "after \"$keys\"")
        }
        assertEquals(emptyList(), writtenCategories)
    }

    @Test
    fun `one cent is an amount`() = padTest { pad ->
        pad.press("0.01")
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(Money(1L), ledger.transactions.written.single().amount)
    }

    @Test
    fun `a zero does not answer the question a tap left`() = padTest { pad ->
        pad.tap(food)
        pad.press("0")

        assertEquals(PadPrompt.AmountMissing, pad.state.value.prompt)
    }

    @Test
    fun `deleting the amount that answered the question asks it calmly again`() = padTest { pad ->
        pad.tap(food)
        pad.press("5")
        pad.onIntent(AddTransactionIntent.OnKeyPressed(KeypadKey.DeleteLast))

        assertEquals(PadPrompt.AskAmount, pad.state.value.prompt)
    }

    @Test
    fun `each refused tap counts, so it can be told again`() = padTest { pad ->
        pad.tap(food)
        pad.tap(food)

        assertEquals(2, pad.state.value.attemptCount)
    }

    @Test
    fun `a failed save keeps everything typed`() = padTest { pad ->
        ledger.transactions.refusals = 1
        pad.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))
        pad.onIntent(AddTransactionIntent.OnAccountSelected(bcp.accountId))
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.AUGUST, 5)))
        pad.note("Quincena")
        pad.press("3200")
        val typed: AddTransactionUiState = pad.state.value

        pad.tap(salary)
        advanceUntilIdle()

        val expected: AddTransactionUiState = typed.copy(
            attempt = SaveAttempt.Failed,
            attemptCount = 1,
            movementId = TransactionId("movement-1"),
        )
        assertEquals(expected, pad.state.value)
        assertEquals(PadPrompt.SaveFailed, pad.state.value.prompt)
    }

    @Test
    fun `the same tap tries a failed save again`() = padTest { pad ->
        ledger.transactions.refusals = 1
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(food.categoryId), writtenCategories)
    }

    @Test
    fun `a change of type keeps the amount`() = padTest { pad ->
        pad.press("18.5")
        pad.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))

        assertEquals("18.5", pad.state.value.typed.text)
    }

    @Test
    fun `a change of type offers the categories of the new one`() = padTest { pad ->
        assertEquals(listOf("Comida", "Transporte"), pad.state.value.categories.map(SelectableCategory::name))

        pad.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Income))

        assertEquals(listOf("Sueldo"), pad.state.value.categories.map(SelectableCategory::name))
    }

    @Test
    fun `a category of the other type saves nothing`() = padTest { pad ->
        pad.press("18")
        pad.tap(salary)
        advanceUntilIdle()

        assertEquals(emptyList(), writtenCategories)
        assertEquals(SaveAttempt.None, pad.state.value.attempt)
    }

    @Test
    fun `the order is asked for the month that starts with the pad open`() = padTest {
        ledger.categories.monthsAsked.clear()

        ledger.moveTo(LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 5))
        advanceUntilIdle()

        assertEquals(setOf("2026-09-01"), ledger.categories.monthsAsked.map { it.endExclusive }.toSet())
    }

    @Test
    fun `an untouched day is the day of the tap, not the one the pad opened on`() = padTest { pad ->
        pad.press("18")
        ledger.moveTo(LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 5))
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(
            LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 5),
            ledger.transactions.written.single().occurredAt,
        )
    }

    @Test
    fun `a picked day stays picked over midnight`() = padTest { pad ->
        pad.press("18")
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.AUGUST, 31)))
        ledger.moveTo(LocalDateTime(2026, Month.SEPTEMBER, 1, 0, 5))
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(LocalDate(2026, Month.AUGUST, 31), ledger.transactions.written.single().occurredAt.date)
        assertEquals("Ayer", pad.state.value.dateLabel)
    }

    @Test
    fun `the last used account is the one offered`() {
        ledger.lastUsedAccountId = bcp.accountId

        padTest { pad -> assertEquals<Account?>(bcp, pad.state.value.accountSelected) }
    }

    @Test
    fun `a last used account that cannot be read still lets a movement be saved`() {
        ledger.lastUsedAccountFailure = DomainException.Unknown(IllegalStateException("a defect"))

        padTest { pad ->
            pad.press("18")
            pad.tap(food)
            advanceUntilIdle()

            assertEquals(yape.accountId, ledger.transactions.written.single().accountId)
        }
    }

    @Test
    fun `a last used account that cannot be read is reported once`() {
        val failure = DomainException.Unknown(IllegalStateException("a defect"))
        ledger.lastUsedAccountFailure = failure

        padTest { assertEquals(listOf<Throwable?>(failure), ledger.warnings.causes) }
    }

    @Test
    fun `a deleted last used account leaves the first one`() {
        ledger.lastUsedAccountId = bcp.accountId
        ledger.accounts.value = listOf(yape)

        padTest { pad -> assertEquals<Account?>(yape, pad.state.value.accountSelected) }
    }

    @Test
    fun `a picked account wins over the last used one`() {
        ledger.lastUsedAccountId = bcp.accountId

        padTest { pad ->
            pad.onIntent(AddTransactionIntent.OnAccountSelected(yape.accountId))

            assertEquals<Account?>(yape, pad.state.value.accountSelected)
        }
    }

    @Test
    fun `without an account a tap asks for one`() {
        ledger.accounts.value = emptyList()

        padTest { pad ->
            pad.press("18")
            pad.tap(food)
            advanceUntilIdle()

            assertEquals(PadPrompt.AccountMissing, pad.state.value.prompt)
            assertEquals(emptyList(), writtenCategories)
        }
    }

    @Test
    fun `the account created on request lets the next tap save`() {
        ledger.accounts.value = emptyList()

        padTest { pad ->
            pad.press("18")
            pad.tap(food)
            advanceUntilIdle()

            ledger.accounts.value = listOf(yape)
            advanceUntilIdle()
            assertEquals(PadPrompt.AskCategory, pad.state.value.prompt)

            pad.tap(food)
            advanceUntilIdle()
            assertEquals(yape.accountId, ledger.transactions.written.single().accountId)
        }
    }

    @Test
    fun `a save leaves the pad once with what the message says`() = padTest { pad ->
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf(savedInJune), exits.map { it.movement })
    }

    @Test
    fun `Deshacer takes back the movement that the save stored`() = padTest { pad ->
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        val undo: Undo = assertNotNull(exits.single().undo)
        undo()

        assertEquals(ledger.transactions.rows.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `a save that ended off screen offers Deshacer when the pad comes back`() = padTest { pad ->
        pad.press("18")
        pad.tap(food)
        pad.onIntent(AddTransactionIntent.OnPaused)
        advanceUntilIdle()
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)

        pad.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()
        val undo: Undo = assertNotNull(exits.last().undo)
        undo()

        assertEquals(ledger.transactions.rows.toList(), ledger.undo.undoneSaves.toList())
    }

    @Test
    fun `coming back to a pad that saved leaves it again`() = padTest { pad ->
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(listOf(savedInJune, savedInJune), exits.map { it.movement })
    }

    @Test
    fun `coming back while the write runs does not leave the pad`() = padTest { pad ->
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        ledger.transactions.gate = CompletableDeferred()
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(emptyList(), exits)
    }

    @Test
    fun `coming back after a failed save does not leave the pad`() = padTest { pad ->
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        ledger.transactions.refusals = 1
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.onIntent(AddTransactionIntent.OnResumed)
        advanceUntilIdle()

        assertEquals(emptyList(), exits)
    }

    @Test
    fun `a shortcut opens the pad on its type`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnPreselected(TransactionType.Income))

        assertEquals(TransactionType.Income, pad.state.value.transactionType)
    }

    @Test
    fun `a shortcut told twice does not undo what was picked after it`() = padTest { pad ->
        val shortcut = AddTransactionIntent.OnPreselected(TransactionType.Income)
        pad.onIntent(shortcut)
        pad.onIntent(AddTransactionIntent.OnTransactionTypeChange(TransactionType.Spend))

        pad.onIntent(shortcut)

        assertEquals(TransactionType.Spend, pad.state.value.transactionType)
    }

    @Test
    fun `a pad requested over a draft changes only its type`() = padTest { pad ->
        pad.press("18")
        pad.note("Quincena")
        val draft: AddTransactionUiState = pad.state.value

        pad.onIntent(AddTransactionIntent.OnPadRequested(TransactionType.Income))

        assertEquals(draft.copy(transactionType = TransactionType.Income), pad.state.value)
    }

    @Test
    fun `a pad requested during the write leaves one movement`() = padTest { pad ->
        ledger.transactions.gate = CompletableDeferred()
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(pad)
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.onIntent(AddTransactionIntent.OnPadRequested(TransactionType.Income))
        pad.onIntent(AddTransactionIntent.OnNoCategoryPicked)
        ledger.transactions.gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(TransactionType.Spend, ledger.transactions.written.single().type)
        assertEquals<SaveAttempt>(SaveAttempt.Done(exits.single().movement), pad.state.value.attempt)
    }

    @Test
    fun `a pad requested after the save is empty`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnAccountSelected(bcp.accountId))
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        pad.onIntent(AddTransactionIntent.OnPadRequested(TransactionType.Income))

        assertIsEmptyIncomeOnBcp(pad.state.value)
    }

    @Test
    fun `a pad requested during a write that fails keeps the draft as it was`() = padTest { pad ->
        ledger.transactions.refusals = 1
        pad.press("18")
        pad.tap(food)
        pad.onIntent(AddTransactionIntent.OnPadRequested(TransactionType.Income))
        advanceUntilIdle()

        assertEquals("18", pad.state.value.typed.text)
        assertEquals(TransactionType.Spend, pad.state.value.transactionType)
        assertEquals(PadPrompt.SaveFailed, pad.state.value.prompt)
    }

    @Test
    fun `what was typed survives a process death`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnPreselected(TransactionType.Income))
        pad.onIntent(AddTransactionIntent.OnAccountSelected(bcp.accountId))
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.AUGUST, 5)))
        pad.note("Quincena")
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Note))
        pad.press("0.")
        advanceUntilIdle()

        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()
        advanceUntilIdle()

        assertEquals(pad.state.value, reopened.state.value)
    }

    @Test
    fun `a tap repeated after dying during the write leaves one movement`() = padTest { pad ->
        val reopened: AddTransactionViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.tap(transport)
        advanceUntilIdle()

        assertEquals(2, ledger.transactions.written.size)
        assertEquals(transport.categoryId, ledger.transactions.rows.values.single().categoryId)
    }

    @Test
    fun `an amount typed after dying during the write is another movement`() = padTest { pad ->
        val reopened: AddTransactionViewModel = reopenedAfterDyingInTheWrite(pad)

        reopened.press("5")
        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(
            listOf(Money(1_800L), Money(18_500L)),
            ledger.transactions.rows.values.map(TransactionInsert::amount),
        )
    }

    @Test
    fun `a tap repeated over a movement that changed meanwhile leaves it as it is`() = padTest { pad ->
        val reopened: AddTransactionViewModel = reopenedAfterDyingInTheWrite(pad)
        val edited: TransactionInsert = ledger.transactions.rows.values.single().copy(description = "Editado")
        ledger.transactions.rows[TransactionId("movement-1")] = edited

        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(listOf(edited), ledger.transactions.rows.values.toList())
        assertEquals(PadPrompt.AlreadyNoted, reopened.state.value.prompt)
    }

    @Test
    fun `the tap after being told notes another movement on purpose`() = padTest { pad ->
        val reopened: AddTransactionViewModel = toldThatItWasNoted(pad)

        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(listOf(TransactionId("movement-2")), ledger.transactions.rows.keys.toList())
    }

    @Test
    fun `a pad that told of its movement tells it again after dying`() = padTest { pad ->
        val reopened: AddTransactionViewModel = ledger.openPad(leftAfterBeingTold(pad))
        advanceUntilIdle()

        assertEquals(PadPrompt.AlreadyNoted, reopened.state.value.prompt)
    }

    @Test
    fun `a tap as a told pad comes back leaves one movement`() = padTest { pad ->
        val reopened: AddTransactionViewModel = ledger.openPad(leftAfterBeingTold(pad))
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)
        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(1, ledger.transactions.rows.size)
    }

    @Test
    fun `a second tap before the words can be read notes nothing`() = padTest { pad ->
        val reopened: AddTransactionViewModel = reopenedAfterDyingInTheWrite(pad)
        ledger.transactions.rows.clear()
        reopened.tap(food)
        advanceTimeBy(TIME_TO_READ_ALREADY_NOTED_MS - 1)

        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(emptyList(), ledger.transactions.rows.keys.toList())
    }

    @Test
    fun `a tap in the sheet too soon closes it`() = padTest { pad ->
        val savedState: SavedStateHandle = leftAfterBeingTold(pad, AddTransactionSheet.Category)
        val reopened: AddTransactionViewModel = ledger.openPad(savedState)

        reopened.tap(food)

        assertNull(reopened.state.value.openSheet)
    }

    @Test
    fun `the time a sheet covers the words is not time to read them`() = padTest { pad ->
        val savedState: SavedStateHandle = leftAfterBeingTold(pad, AddTransactionSheet.Note)
        val reopened: AddTransactionViewModel = ledger.openPad(savedState)
        advanceUntilIdle()

        reopened.onIntent(AddTransactionIntent.OnSheetDismissed)
        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(1, ledger.transactions.rows.size)
    }

    @Test
    fun `the words wait for the catalog before another tap counts`() = padTest { pad ->
        val savedState: SavedStateHandle = leftAfterBeingTold(pad)
        ledger.categories.isReadable.value = false
        val reopened: AddTransactionViewModel = ledger.openPad(savedState)
        advanceUntilIdle()

        ledger.categories.isReadable.value = true
        reopened.onIntent(AddTransactionIntent.OnRetryClicked)
        runCurrent()
        reopened.tap(food)
        advanceUntilIdle()

        assertEquals(1, ledger.transactions.rows.size)
    }

    @Test
    fun `a draft kept before the pad remembered what it told still opens`() = padTest {
        val olderDraft = SavedStateHandle(mapOf("draft" to """{"amount":"18","note":"Menú","type":"Income"}"""))

        val reopened: AddTransactionViewModel = ledger.openPad(olderDraft)
        advanceUntilIdle()

        val shown: AddTransactionUiState = reopened.state.value
        assertEquals(listOf("18", "Menú"), listOf(shown.typed.text, shown.note))
        assertEquals(PadPrompt.AskCategory, shown.prompt)
    }

    @Test
    fun `another amount answers that the movement was already noted`() = padTest { pad ->
        val reopened: AddTransactionViewModel = toldThatItWasNoted(pad)

        reopened.press("5")

        assertEquals(PadPrompt.AskCategory, reopened.state.value.prompt)
    }

    @Test
    fun `a key that leaves the amount as it was does not answer that it was already noted`() = padTest { pad ->
        val reopened: AddTransactionViewModel = toldThatItWasNoted(pad)

        reopened.press(".")

        assertEquals(PadPrompt.AlreadyNoted, reopened.state.value.prompt)
    }

    @Test
    fun `a pad that died after saving leaves when it comes back`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnDateSelected(LocalDate(2026, Month.JUNE, 13)))
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        val reopened: AddTransactionViewModel = ledger.openPadAfterProcessDeath()
        val exits: List<AddTransactionEffect.TransactionSaved> = exitsOf(reopened)
        advanceUntilIdle()

        val savedBeforeDying: SavedMovement = savedInJune.copy(undoable = null)
        assertEquals(savedBeforeDying, exits.single().movement)
        assertNull(exits.single().undo)
    }

    @Test
    fun `a retry goes from the failure to loading and to the catalog`() {
        ledger.categories.isReadable.value = false

        padTest { pad ->
            assertEquals<PadCatalog>(PadCatalog.Unread, pad.state.value.catalog)

            ledger.categories.isReadable.value = true
            pad.onIntent(AddTransactionIntent.OnRetryClicked)
            assertEquals<PadCatalog>(PadCatalog.Loading, pad.state.value.catalog)

            advanceUntilIdle()
            assertEquals(listOf("Comida", "Transporte"), pad.state.value.categories.map(SelectableCategory::name))
        }
    }

    @Test
    fun `what is typed on the pad outlives a retry`() {
        ledger.categories.isReadable.value = false

        padTest { pad ->
            pad.press("18")
            pad.note("Menú")
            ledger.categories.isReadable.value = true

            pad.onIntent(AddTransactionIntent.OnRetryClicked)
            pad.press("5")
            advanceUntilIdle()

            assertEquals("185" to "Menú", pad.state.value.typed.text to pad.state.value.note)
        }
    }

    @Test
    fun `a read that fails over a pad on screen keeps it`() = padTest { pad ->
        val shown: PadCatalog = pad.state.value.catalog

        ledger.categories.isReadable.value = false
        ledger.categories.stored.value = listOf(food)
        advanceUntilIdle()

        assertEquals(shown, pad.state.value.catalog)
    }

    @Test
    fun `a category created before the catalog is read saves once it is`() = runTest(testDispatcher) {
        val pad: AddTransactionViewModel = ledger.openPad()
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()

        assertEquals(listOf<CategoryId?>(food.categoryId), writtenCategories)
    }

    @Test
    fun `a category created over an unreadable catalog does not leave the pad saving`() {
        ledger.categories.isReadable.value = false

        padTest { pad ->
            pad.press("18")
            pad.tap(food)
            advanceUntilIdle()

            assertEquals<SaveAttempt>(SaveAttempt.Failed, pad.state.value.attempt)
        }
    }

    @Test
    fun `a sheet asked for stays open until it is dismissed`() = padTest { pad ->
        pad.onIntent(AddTransactionIntent.OnSheetRequested(AddTransactionSheet.Day))
        assertEquals(AddTransactionSheet.Day, pad.state.value.openSheet)

        pad.onIntent(AddTransactionIntent.OnSheetDismissed)
        assertNull(pad.state.value.openSheet)
    }

    private val savedInJune = SavedMovement(
        month = YearMonth(2026, Month.JUNE),
        amount = Money(1_800L),
        categoryName = "Comida",
        undoable = UndoableSave(
            transactionId = TransactionId("movement-1"),
            written = TransactionInsert(
                type = TransactionType.Spend,
                amount = Money(1_800L),
                description = "",
                categoryId = food.categoryId,
                occurredAt = LocalDateTime(2026, Month.JUNE, 13, 14, 30),
                accountId = yape.accountId,
            ),
        ),
    )

    private fun TestScope.reopenedAfterDyingInTheWrite(pad: AddTransactionViewModel): AddTransactionViewModel =
        ledger.openPad(leftDuringTheWrite(pad))

    private fun TestScope.leftDuringTheWrite(pad: AddTransactionViewModel): SavedStateHandle {
        val gate: CompletableDeferred<Unit> = CompletableDeferred()
        ledger.transactions.gate = gate
        pad.press("18")
        pad.tap(food)
        advanceUntilIdle()
        val savedState: SavedStateHandle = ledger.savedState.leftByTheProcess()
        gate.complete(Unit)
        advanceUntilIdle()
        return savedState
    }

    private fun TestScope.toldThatItWasNoted(pad: AddTransactionViewModel): AddTransactionViewModel {
        val reopened: AddTransactionViewModel = reopenedAfterDyingInTheWrite(pad)
        ledger.transactions.rows.clear()
        reopened.tap(food)
        advanceUntilIdle()
        assertEquals(PadPrompt.AlreadyNoted, reopened.state.value.prompt)
        return reopened
    }

    private fun TestScope.leftAfterBeingTold(
        pad: AddTransactionViewModel,
        sheetLeftOpen: AddTransactionSheet? = null,
    ): SavedStateHandle {
        val savedState: SavedStateHandle = leftDuringTheWrite(pad)
        val written: TransactionInsert = ledger.transactions.rows.values.single()
        ledger.transactions.rows[TransactionId("movement-1")] = written.copy(description = "Editado")
        val told: AddTransactionViewModel = ledger.openPad(savedState)
        told.tap(food)
        advanceUntilIdle()
        sheetLeftOpen?.let { told.onIntent(AddTransactionIntent.OnSheetRequested(it)) }
        advanceUntilIdle()
        return savedState.leftByTheProcess()
    }

    private fun TestScope.exitsOf(pad: AddTransactionViewModel): List<AddTransactionEffect.TransactionSaved> {
        val exits: MutableList<AddTransactionEffect.TransactionSaved> = mutableListOf()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            pad.effect.collect { exit: AddTransactionEffect ->
                when (exit) {
                    is AddTransactionEffect.TransactionSaved -> exits += exit
                }
            }
        }
        return exits
    }

    private fun padTest(body: suspend TestScope.(AddTransactionViewModel) -> Unit): TestResult =
        runTest(testDispatcher) {
            val pad: AddTransactionViewModel = ledger.openPad()
            advanceUntilIdle()
            body(pad)
        }

    private fun assertIsEmptyIncomeOnBcp(shown: AddTransactionUiState) {
        val expected = AddTransactionUiState(
            today = shown.today,
            transactionType = TransactionType.Income,
            accountId = bcp.accountId,
            catalog = shown.catalog,
            isPreselectConsumed = true,
            isOnScreen = true,
        )
        assertEquals(expected, shown)
    }
}
