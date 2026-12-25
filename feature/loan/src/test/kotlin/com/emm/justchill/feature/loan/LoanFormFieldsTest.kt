package com.emm.justchill.feature.loan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class LoanFormFieldsTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var amountDigits: String by mutableStateOf("")

    @Test
    fun `an empty amount is drawn by the same hero the first digit lands in`() {
        composeRule.setContent {
            EmmTheme { AmountCard(amountDigits = amountDigits, onClick = {}) }
        }
        composeRule.onNodeWithText("0.00", useUnmergedTree = true).assertExists()

        amountDigits = "5"
        composeRule.waitForIdle()

        composeRule.onNodeWithText("0.05", useUnmergedTree = true).assertExists()
    }
}
