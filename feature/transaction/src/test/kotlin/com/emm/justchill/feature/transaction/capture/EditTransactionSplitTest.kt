package com.emm.justchill.feature.transaction.capture

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.transaction.Catalog
import com.emm.justchill.core.ui.theme.EmmTheme
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class EditTransactionSplitTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var splits: Int = 0
    private val splitRow: SemanticsMatcher = hasText("Reparto")
    private val account: Account = Account(AccountId("yape"), "Yape")

    @Test
    fun `a saved spend opens the split with one tap`() {
        show(savedMovement(TransactionType.Spend))

        composeRule.onNode(
            splitRow and hasText("Pagué por todos"),
        ).performScrollTo().assertHasClickAction().performClick()

        assertEquals(1, splits)
    }

    @Test
    fun `an unsaved change is asked for before the split`() {
        show(savedMovement(TransactionType.Spend).copy(amount = "9000"))

        composeRule.onNode(splitRow and hasText("Guarda tus cambios primero"))
            .performScrollTo()
            .assertIsDisplayed()
            .assertIsNotEnabled()
    }

    @Test
    fun `an income has no split`() {
        show(savedMovement(TransactionType.Income))

        composeRule.onNodeWithText("Fecha").performScrollTo().assertIsDisplayed()
        composeRule.onNode(splitRow).assertDoesNotExist()
    }

    @Test
    fun `the capture pad has no split`() {
        composeRule.showPad(width = 360, height = 728, fontScale = 1f)

        composeRule.onNodeWithText("Fecha").assertIsDisplayed()
        composeRule.onNode(splitRow).assertDoesNotExist()
    }

    private fun show(state: EditTransactionUiState) {
        composeRule.setContent {
            EmmTheme { EditTransactionContent(state = state, onIntent = {}, onBack = {}, onSplit = { splits++ }) }
        }
    }

    private fun savedMovement(type: TransactionType): EditTransactionUiState {
        val stored: Transaction = Transaction(
            transactionId = TransactionId("tx-1"),
            type = type,
            amount = Money(8_000L),
            description = "Almuerzo",
            occurredAt = LocalDateTime(2026, Month.DECEMBER, 26, 13, 45),
            accountId = account.accountId,
            categoryId = null,
        )
        return EditTransactionUiState(
            date = stored.occurredAt.date,
            today = LocalDate(2026, Month.DECEMBER, 27),
            original = stored,
            amount = "8000",
            description = stored.description,
            transactionType = type,
            catalog = Catalog.Loaded(accounts = listOf(account), categories = emptyMap()),
            accountId = account.accountId,
        )
    }
}
