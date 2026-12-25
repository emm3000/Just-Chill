package com.emm.justchill.feature.transaction.capture.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class SignToggleTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var isSpend: Boolean by mutableStateOf(true)

    @Test
    fun `the chosen sign is announced as selected`() {
        renderToggle()

        composeRule.onNodeWithText("Gasto").assertIsSelected()
        composeRule.onNodeWithText("Ingreso").assertIsNotSelected()
    }

    @Test
    fun `both segments hold one width whichever is chosen`() {
        renderToggle()
        val income: DpRect = boundsOf("Ingreso")
        val spend: DpRect = boundsOf("Gasto")

        isSpend = false
        composeRule.waitForIdle()

        assertEquals(income.width, spend.width)
        assertEquals(listOf(income, spend), listOf(boundsOf("Ingreso"), boundsOf("Gasto")))
    }

    private fun boundsOf(label: String): DpRect = composeRule.onNodeWithText(label).getUnclippedBoundsInRoot()

    private fun renderToggle() {
        composeRule.setContent {
            EmmTheme { SignToggle(isSpend = isSpend, onIncomeClick = {}, onSpendClick = {}) }
        }
    }
}
