package com.emm.justchill.feature.loan

import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.presentation.loan.PersonBalanceUi
import com.emm.justchill.core.presentation.loan.PersonRemainingTone
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class PersonPropertiesTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a person with interest shows the total to pay`() {
        renderTotals(totalDueWithInterest = "S/ 310.00")

        composeRule.onNodeWithText("Total a pagar").assertExists()
        composeRule.onNodeWithText("S/ 310.00").assertExists()
    }

    @Test
    fun `a person without interest shows no total to pay`() {
        renderTotals(totalDueWithInterest = null)

        composeRule.onNodeWithText("Total a pagar").assertDoesNotExist()
    }

    private fun renderTotals(totalDueWithInterest: String?) {
        composeRule.setContent {
            EmmTheme {
                PersonProperties(
                    totals = PersonTotalsUi(
                        balance = PersonBalanceUi(
                            personKey = "ana",
                            personName = "Ana",
                            remaining = "+S/ 160.00",
                            isSettled = false,
                            tone = PersonRemainingTone.Positive,
                        ),
                        principal = "S/ 300.00",
                        totalDueWithInterest = totalDueWithInterest,
                        paidSoFar = "S/ 150.00",
                        paymentRequest = "Me debes S/ 160.00, ¿me yapeas?",
                    ),
                )
            }
        }
    }
}
