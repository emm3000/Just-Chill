package com.emm.justchill.feature.transaction.list

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

private val SHORT_WINDOW: Dp = 260.dp
private const val MOVEMENTS: Int = 20

@RunWith(RobolectricTestRunner::class)
class FirstResultsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var state: SeeTransactionsUiState by mutableStateOf(monthOf(MOVEMENTS))

    @Test
    fun `a filter shows its first result without scrolling past the cover`() {
        scrollTheMonthDown()

        state = state.copy(activeCategory = ActiveCategoryInfo("food", "Comida"))

        assertFirstMovementIsVisible()
    }

    @Test
    fun `an amount range shows its first result without scrolling past the cover`() {
        scrollTheMonthDown()

        state = state.copy(minAmount = Money(1_000L))

        assertFirstMovementIsVisible()
    }

    @Test
    fun `an open search shows its first result without scrolling past the cover`() {
        scrollTheMonthDown()

        state = state.copy(searchRequested = true)

        assertFirstMovementIsVisible()
    }

    @Test
    fun `each new query starts at its first result`() {
        state = state.copy(query = "p")
        scrollTheMonthDown()

        state = state.copy(query = "pa")

        assertFirstMovementIsVisible()
    }

    private fun scrollTheMonthDown() {
        composeRule.setContent {
            EmmTheme {
                Box(Modifier.requiredHeight(SHORT_WINDOW)) {
                    SeeTransactionsContent(state = state, onIntent = {}, navigateToEdit = {})
                }
            }
        }
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(movement(1))
        composeRule.onNode(movement(MOVEMENTS)).assertDoesNotExist()
    }

    private fun assertFirstMovementIsVisible() {
        composeRule.onNode(movement(MOVEMENTS)).assertIsDisplayed()
    }

    private fun movement(number: Int): SemanticsMatcher = hasContentDescription("Pan $number,", substring = true)
}
