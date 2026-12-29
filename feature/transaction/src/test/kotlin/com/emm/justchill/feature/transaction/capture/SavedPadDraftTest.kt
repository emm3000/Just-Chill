package com.emm.justchill.feature.transaction.capture

import androidx.lifecycle.SavedStateHandle
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.shared.YearMonth
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.testing.MainDispatcherRule
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals

class SavedPadDraftTest {

    @get:Rule
    val mainDispatcherRule: MainDispatcherRule = MainDispatcherRule(StandardTestDispatcher())

    private val ledger: PadLedger = PadLedger()

    @Test
    fun `a draft with a missing field keeps the rest`() {
        val shown: AddTransactionUiState = shownAfter(draft("""{"amount":"18","movementId":"movement-9"}"""))

        assertEquals("18", shown.typed.text)
        assertEquals(TransactionId("movement-9"), shown.movementId)
    }

    @Test
    fun `a draft in the old shape opens an empty pad`() {
        val oldShape = SavedStateHandle(
            mapOf("amount" to "18", "type" to "Income", "movementId" to "movement-9", "alreadyNoted" to true),
        )

        assertEquals(emptyPad(), shownAfter(oldShape))
    }

    @Test
    fun `a draft that is not readable opens an empty pad`() {
        assertEquals(emptyPad(), shownAfter(draft("""{"amount":""")))
    }

    @Test
    fun `a draft with an impossible amount opens an empty pad`() {
        assertEquals(emptyPad(), shownAfter(draft("""{"amount":"dieciocho"}""")))
    }

    @Test
    fun `an unknown type reads as a spend`() {
        val shown: AddTransactionUiState = shownAfter(draft("""{"amount":"18","type":"Transfer"}"""))

        assertEquals("18", shown.typed.text)
        assertEquals(TransactionType.Spend, shown.transactionType)
    }

    @Test
    fun `an unknown sheet reads as no sheet`() {
        val shown: AddTransactionUiState = shownAfter(draft("""{"amount":"18","sheet":"Photo"}"""))

        assertEquals("18", shown.typed.text)
        assertEquals(null, shown.openSheet)
    }

    @Test
    fun `a field that the pad no longer has is ignored`() {
        val shown: AddTransactionUiState = shownAfter(draft("""{"amount":"18","photo":"lunch.png"}"""))

        assertEquals("18", shown.typed.text)
    }

    @Test
    fun `a save already done keeps its month its amount and its category`() {
        val saved = SavedMovement(
            month = YearMonth.of(LocalDate(2026, Month.JULY, 9)),
            amount = Money(1_850L),
            categoryName = "Comida",
            undoable = null,
        )
        val savedState = SavedStateHandle()

        savedState.keepDraftOf(emptyPad().copy(attempt = SaveAttempt.Done(saved)))

        assertEquals(SaveAttempt.Done(saved), shownAfter(savedState.leftByTheProcess()).attempt)
    }

    private fun emptyPad(): AddTransactionUiState = shownAfter(SavedStateHandle())

    private fun draft(json: String): SavedStateHandle = SavedStateHandle(mapOf("draft" to json))

    private fun shownAfter(savedState: SavedStateHandle): AddTransactionUiState =
        ledger.openPadOffScreen(savedState).state.value
}
