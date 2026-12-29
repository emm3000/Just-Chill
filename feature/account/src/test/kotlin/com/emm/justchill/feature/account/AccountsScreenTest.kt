package com.emm.justchill.feature.account

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.presentation.account.AccountSuggestion
import com.emm.justchill.core.ui.atoms.HeaderExit
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class AccountsScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val sent: MutableList<AccountsIntent> = mutableListOf()
    private val page: AccountsUiState = loadedWith(yape to 214, bcp to 0)

    @Test
    fun `a press on an account opens it`() {
        render(page)

        composeRule.onNodeWithText("Yape").performClick()

        assertEquals(listOf<AccountsIntent>(AccountsIntent.AccountClicked(yape)), sent)
    }

    @Test
    fun `a chip adds its account`() {
        render(page)

        composeRule.onNodeWithText("Plin").performScrollTo().performClick()

        val plin: AccountSuggestion = AccountSuggestion("Plin", AccountType.Wallet)
        assertEquals(listOf<AccountsIntent>(AccountsIntent.SuggestionClicked(plin)), sent)
    }

    @Test
    fun `the last chip opens an empty editor`() {
        render(page)

        composeRule.onNodeWithText("Otra").performScrollTo().performClick()

        assertEquals(listOf<AccountsIntent>(AccountsIntent.OtherClicked), sent)
    }

    @Test
    fun `an account with movements says why it cannot be deleted instead of offering it`() {
        render(page.copy(editor = AccountEditorUi(yape)))

        composeRule.onNodeWithText("No se puede borrar: 214 movimientos dicen que pagaste con Yape.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Borrar Yape").assertDoesNotExist()
    }

    @Test
    fun `the only account says why it cannot be deleted instead of offering it`() {
        render(loadedWith(bcp to 0).copy(editor = AccountEditorUi(bcp)))

        composeRule.onNodeWithText("No se puede borrar: es la única que tienes. Agrega otra antes.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Borrar BCP").assertDoesNotExist()
    }

    @Test
    fun `an account with no movements is deleted from its editor`() {
        render(page.copy(editor = AccountEditorUi(bcp)))

        composeRule.onNodeWithText("Borrar BCP").performClick()

        assertEquals(listOf<AccountsIntent>(AccountsIntent.DeleteClicked), sent)
    }

    @Test
    fun `there is nothing to save until something changes`() {
        render(page.copy(editor = AccountEditorUi(yape)))

        composeRule.onNodeWithText("Guardar cambios").assertIsNotEnabled()
    }

    @Test
    fun `a changed name can be saved`() {
        render(page.copy(editor = AccountEditorUi(yape, name = "Yape personal")))

        composeRule.onNodeWithText("Guardar cambios").assertIsEnabled()
    }

    @Test
    fun `the type of the account is the one selected`() {
        render(page.copy(editor = AccountEditorUi(yape)))

        composeRule.onNodeWithText("Billetera").assertIsSelected()
        composeRule.onNodeWithText("Tarjeta").performClick()

        assertEquals(listOf<AccountsIntent>(AccountsIntent.TypeSelected(AccountType.CreditCard)), sent)
    }

    private fun render(state: AccountsUiState) {
        composeRule.setContent {
            EmmTheme {
                AccountsScreen(
                    state = state,
                    onIntent = sent::add,
                    exit = HeaderExit.Back {},
                )
            }
        }
    }
}
