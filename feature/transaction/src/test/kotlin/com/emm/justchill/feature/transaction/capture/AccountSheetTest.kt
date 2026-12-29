package com.emm.justchill.feature.transaction.capture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import com.emm.justchill.core.domain.account.Account
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.domain.shared.AccountId
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.capture.components.AccountSheet
import com.emm.justchill.feature.transaction.isTextCut
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LONGEST_NAME: String = "Tarjeta de crédito Interbank 2"
private const val ADD_FAILED: String = "No se agregó. Prueba otra vez"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class AccountSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var state: AddTransactionUiState by mutableStateOf(padWithAccounts(yape, bcp))
    private var isDark: Boolean by mutableStateOf(true)
    private val intents: MutableList<AddTransactionIntent> = mutableListOf()
    private var newAccountsAsked: Int = 0
    private var canOpenPages: Boolean = true

    @Test
    fun `an account is picked before the sheet leaves`() {
        show()

        composeRule.onNodeWithText("BCP").performClick()

        assertEquals(
            listOf(AddTransactionIntent.OnAccountSelected(bcp), AddTransactionIntent.OnSheetDismissed),
            intents,
        )
    }

    @Test
    fun `the account of the movement is the one with the check`() {
        state = state.copy(accountId = bcp.accountId)
        show()

        composeRule.onNodeWithText("BCP").assertIsSelected()
        composeRule.onNodeWithText("Yape").assertIsNotSelected()
    }

    @Test
    fun `an only account can be chosen beside the ones that can be added`() {
        state = padWithAccounts(yape)
        show()

        composeRule.onNodeWithText("Yape").assertIsSelected()
        composeRule.onNodeWithContentDescription("Agregar Plin").assertIsDisplayed()
    }

    @Test
    fun `an account that leaves the ledger leaves the open sheet`() {
        val savings = Account(AccountId("savings"), "Caja Arequipa", AccountType.Bank)
        state = padWithAccounts(yape, savings).copy(accountId = savings.accountId)
        show()
        composeRule.onNodeWithText("Caja Arequipa").assertIsSelected()

        state = padWithAccounts(yape).copy(accountId = savings.accountId)

        composeRule.onNodeWithText("Caja Arequipa").assertDoesNotExist()
        composeRule.onNodeWithText("Yape").assertIsSelected()
    }

    @Test
    fun `a suggested account is added with one press`() {
        show()

        composeRule.onNodeWithContentDescription("Agregar Plin").performScrollTo().performClick()

        val plin = AccountSuggestion("Plin", AccountType.Wallet)
        assertEquals(listOf<AddTransactionIntent>(AddTransactionIntent.OnAccountSuggested(plin)), intents)
    }

    @Test
    fun `an account with another name is made in its own page`() {
        show()

        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(1, newAccountsAsked)
    }

    @Test
    fun `a double tap on another account opens its page once`() {
        show()

        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals(1, newAccountsAsked)
    }

    @Test
    fun `presses while the sheet leaves do nothing`() {
        show()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeByFrame()

        repeat(2) { composeRule.onNodeWithText("BCP").performClick() }
        composeRule.onNodeWithContentDescription("Agregar otra").performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(emptyList(), intents)
        assertEquals(1, newAccountsAsked)
    }

    @Test
    fun `a sheet whose page did not open comes back ready`() {
        canOpenPages = false
        show()
        composeRule.onNodeWithContentDescription("Agregar otra").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("BCP").assertIsDisplayed().performClick()
        assertEquals(
            listOf(AddTransactionIntent.OnAccountSelected(bcp), AddTransactionIntent.OnSheetDismissed),
            intents,
        )
    }

    @Test
    fun `an income asks where it came in`() {
        state = state.copy(transactionType = TransactionType.Income)
        show()

        composeRule.onNodeWithText("¿Dónde entró?").assertIsDisplayed()
    }

    @Test
    fun `an account that was not added says so above the chips`() {
        show()
        composeRule.onNodeWithText(ADD_FAILED).assertDoesNotExist()

        state = state.copy(accountAdd = AccountAdd(AccountAddProgress.Failed, failureCount = 1))

        composeRule.onNodeWithText(ADD_FAILED, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-xhdpi", fontScale = 2f)
    fun `an account that was not added moves no chip, even with a failure of two lines`() {
        show()
        val before: DpRect = boundsOfTheChipOfPlin()

        state = state.copy(accountAdd = AccountAdd(AccountAddProgress.Failed, failureCount = 1))
        composeRule.waitForIdle()

        assertEquals(before, boundsOfTheChipOfPlin())
    }

    @Test
    fun `TalkBack says that a press chooses the account`() {
        show()

        composeRule.onNodeWithText("BCP").assert(
            SemanticsMatcher("its press says Elegir") { node ->
                node.config[SemanticsActions.OnClick].label == "Elegir"
            },
        )
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `with many accounts the last chip is reached whole on the smallest phone`() {
        state = padWithAccounts(*manyAccounts)
        show()

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            listOf(LONGEST_NAME, "Cuenta 12", "Agregar con un toque", "Tarjeta de crédito", "Otra").forEach(
                ::assertWhole,
            )
        }
        val other: DpRect = composeRule.onNodeWithContentDescription("Agregar otra")
            .performScrollTo()
            .getUnclippedBoundsInRoot()
        val title: DpRect = composeRule.onNodeWithText("¿Con qué pagaste?").getUnclippedBoundsInRoot()
        assertTrue(other.height >= 48.dp && other.bottom <= 640.dp, "the last chip is at $other")
        assertTrue(title.top >= 0.dp, "the title is at $title")
    }

    private val manyAccounts: Array<Account> =
        arrayOf(Account(AccountId("long"), LONGEST_NAME, AccountType.CreditCard)) +
            (2..12).map { number: Int -> Account(AccountId("$number"), "Cuenta $number", AccountType.Bank) }

    private fun boundsOfTheChipOfPlin(): DpRect =
        composeRule.onNodeWithContentDescription("Agregar Plin").getUnclippedBoundsInRoot()

    private fun assertWhole(text: String) {
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)
        node.performScrollTo().assertIsDisplayed()
        assertFalse(node.isTextCut(), "$text is cut")
    }

    private fun openAccountPage(): Boolean {
        newAccountsAsked++
        return canOpenPages
    }

    private fun show() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                AccountSheet(state = state, onIntent = { intents += it }, onAddNewAccount = ::openAccountPage)
            }
        }
        composeRule.waitForIdle()
    }

    private fun padWithAccounts(vararg accounts: Account): AddTransactionUiState {
        val pad: AddTransactionUiState = padWith("Comida")
        return pad.copy(
            catalog = PadCatalog.Loaded(accounts.toList(), lastUsedAccountId = null, categoryOrders = emptyMap()),
        )
    }
}
