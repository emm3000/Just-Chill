package com.emm.justchill.feature.loan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class PersonLoansScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var backClicks: Int = 0

    @Test
    fun `an unread page keeps the person's name`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithText("Ana").assertIsDisplayed()
    }

    @Test
    fun `an unread page keeps its way back`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithContentDescription("Volver").performClick()

        assertEquals(1, backClicks)
    }

    @Test
    fun `an unread page never says the person has no loans`() {
        renderPerson(PersonLoansUiState(personName = "Ana"))

        composeRule.onNodeWithText("Ana").assertIsDisplayed()
        composeRule.onNodeWithText("Sin préstamos con", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a person read as having no loans says so by name`() {
        renderPerson(PersonLoansUiState(personName = "Ana", isLoaded = true))

        composeRule.onNodeWithText("Sin préstamos con Ana").assertIsDisplayed()
    }

    private fun renderPerson(state: PersonLoansUiState) {
        composeRule.setContent {
            EmmTheme { PersonLoansScreen(state = state, onIntent = {}, onBack = { backClicks += 1 }) }
        }
    }
}
