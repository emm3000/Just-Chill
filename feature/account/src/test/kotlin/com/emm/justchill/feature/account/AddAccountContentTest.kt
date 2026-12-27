package com.emm.justchill.feature.account

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.account.AccountType
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AddAccountContentTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val inTypeSheet: SemanticsMatcher = hasAnySibling(hasText("Tipo de cuenta"))
    private val intents: MutableList<AddAccountIntent> = mutableListOf()

    @Test
    fun `the name is typed in its property row`() {
        render(AddAccountUiState())

        composeRule.onNode(hasSetTextAction()).performTextInput("Ahorros")

        assertEquals(listOf<AddAccountIntent>(AddAccountIntent.OnNameChange("Ahorros")), intents)
    }

    @Test
    fun `a shortcut fills the name`() {
        render(AddAccountUiState())

        composeRule.onNodeWithText("Plin").performClick()

        assertContains(intents, AddAccountIntent.OnNameChange("Plin"))
    }

    @Test
    fun `a shortcut sets its type`() {
        render(AddAccountUiState())

        composeRule.onNodeWithText("Plin").performClick()

        assertContains(intents, AddAccountIntent.OnTypeChange(AccountType.Wallet))
    }

    @Test
    fun `the shortcut in use says it is selected`() {
        render(AddAccountUiState(name = "Yape"))

        composeRule.onNode(hasText("Yape") and isSelectable()).assertIsSelected()
        composeRule.onNode(hasText("Plin") and isSelectable()).assertIsNotSelected()
    }

    @Test
    fun `the type row asks for the type sheet`() {
        render(AddAccountUiState())

        composeRule.onNode(hasText("Tipo") and hasClickAction()).performClick()

        assertEquals(listOf<AddAccountIntent>(AddAccountIntent.OnTypeSheetRequested), intents)
    }

    @Test
    fun `the type sheet offers every account type`() {
        render(AddAccountUiState(isTypeSheetOpen = true))

        AccountType.entries.forEach { type: AccountType ->
            composeRule.onNode(hasText(type.toLabel()) and isSelectable() and inTypeSheet).assertExists()
        }
    }

    @Test
    fun `a type picked in the sheet is the one the form takes`() {
        render(AddAccountUiState(isTypeSheetOpen = true))

        composeRule.onNodeWithText("Inversión").performClick()

        assertContains(intents, AddAccountIntent.OnTypeChange(AccountType.Investment))
    }

    @Test
    fun `a pick closes the type sheet`() {
        render(AddAccountUiState(isTypeSheetOpen = true))

        composeRule.onNodeWithText("Inversión").performClick()

        assertContains(intents, AddAccountIntent.OnTypeSheetDismissed)
    }

    private fun render(state: AddAccountUiState) {
        composeRule.setContent {
            EmmTheme { AddAccountContent(state = state, onIntent = { intents.add(it) }) }
        }
    }
}
