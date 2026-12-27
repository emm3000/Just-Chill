package com.emm.justchill.feature.loan

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class LoanPaymentsListTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Test
    fun `a payment is read as one item`() {
        composeRule.setContent {
            EmmTheme {
                LazyColumn {
                    loanPaymentItems(
                        payments = listOf(paymentRow(note = "Primer abono")),
                        onEditClick = {},
                        onDeleteClick = {},
                    )
                }
            }
        }

        composeRule.onNodeWithText("Efectivo")
            .assertTextEquals("Efectivo", "S/ 300.00", "15 de agosto de 2026", "Primer abono")
    }
}
