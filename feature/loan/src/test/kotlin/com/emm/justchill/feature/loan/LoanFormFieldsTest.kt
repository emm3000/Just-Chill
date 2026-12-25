package com.emm.justchill.feature.loan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
class LoanFormFieldsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var amountDigits: String by mutableStateOf("")

    @Test
    fun `the first digit keeps the typeface and the size the empty amount is drawn in`() {
        composeRule.setContent {
            EmmTheme { AmountCard(amountDigits = amountDigits, onClick = {}) }
        }
        val emptyStyle: TextStyle = drawnStyleOf("0.00")

        amountDigits = "5"
        composeRule.waitForIdle()
        val typedStyle: TextStyle = drawnStyleOf("0.05")

        assertEquals(emptyStyle.fontFamily, typedStyle.fontFamily)
        assertEquals(emptyStyle.fontSize, typedStyle.fontSize)
    }

    private fun drawnStyleOf(amount: String): TextStyle {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        composeRule
            .onNodeWithText(amount, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { readLayouts -> readLayouts(layouts) }
        return layouts.single().layoutInput.style
    }
}
