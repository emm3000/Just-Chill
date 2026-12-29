package com.emm.justchill.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class SheetChosenWithoutATouchTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val moreCategories: SemanticsMatcher = hasContentDescription("Más categorías")
    private val searchField: SemanticsMatcher = hasSetTextAction() and hasContentDescription("Buscar o crear")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
        composeRule.waitUntilOnInicio(movementRow("Menú"))
    }

    @Test
    fun `the categories of the pad are there with no touch at all`() {
        press(hasContentDescription("Anotar movimiento"))
        press(moreCategories)

        assertTheWordIsThereAfterANewCategoryIsGivenUp()
    }

    @Test
    fun `the categories of the pad are there after Inicio was scrolled`() {
        scrollThePage()
        press(hasContentDescription("Anotar movimiento"))
        press(moreCategories)

        assertTheWordIsThereAfterANewCategoryIsGivenUp()
    }

    @Test
    fun `the categories of a movement are there after it was scrolled`() {
        press(movementRow("Menú"))
        composeRule.waitUntilStill(control("En qué"))
        scrollThePage()
        press(control("En qué"))

        assertTheWordIsThereAfterANewCategoryIsGivenUp()
    }

    @Test
    fun `the categories that a finger opened are there after a choice without a touch`() {
        press(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilStill(moreCategories)
        composeRule.onNode(moreCategories).performTouchInput { click() }

        assertTheWordIsThereAfterANewCategoryIsGivenUp()
    }

    private fun assertTheWordIsThereAfterANewCategoryIsGivenUp() {
        composeRule.waitUntilStill(searchField)
        composeRule.onNode(searchField).performTextReplacement("cine")
        press(hasText("Crear «Cine»"))
        composeRule.waitUntilGone(searchField, from = hasContentDescription("Volver"))

        press(hasContentDescription("Volver"))

        composeRule.waitUntilStill(searchField and hasText("cine"))
        composeRule.onNode(searchField).assertIsDisplayed()
    }

    private fun scrollThePage() {
        composeRule.onRoot().performTouchInput { swipeUp() }
        composeRule.waitForIdle()
    }

    private fun press(target: SemanticsMatcher) {
        composeRule.waitUntilStill(target)
        composeRule.onNode(target).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.waitForIdle()
    }
}
