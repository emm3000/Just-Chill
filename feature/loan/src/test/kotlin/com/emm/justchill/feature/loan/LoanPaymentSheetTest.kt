package com.emm.justchill.feature.loan

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val FAILURE: String = "Hubo un problema guardando tu data"

@RunWith(RobolectricTestRunner::class)
class LoanPaymentSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var form: LoanPaymentFormUi by mutableStateOf(
        paymentForm(amountDigits = "5000").copy(failureMessage = FAILURE, failureCount = 1),
    )

    private val failureInTheSheet: SemanticsMatcher = hasText(FAILURE) and hasAnyAncestor(isDialog())

    @Test
    fun `a failure is drawn in the window of the sheet`() {
        renderPaymentSheet()

        composeRule.onNode(failureInTheSheet, useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun `a failure leaves the button free for another try`() {
        renderPaymentSheet()

        val failure: Rect = composeRule.onNode(failureInTheSheet, useUnmergedTree = true)
            .fetchSemanticsNode().boundsInRoot
        val button: Rect = composeRule.onNode(hasText("Registrar abono") and hasClickAction())
            .assertIsEnabled()
            .fetchSemanticsNode().boundsInRoot
        assertTrue(failure.bottom <= button.top, "the failure $failure covers the button $button")
    }

    @Test
    fun `a failure is announced as it arrives`() {
        val isPoliteLiveRegion: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        renderPaymentSheet()

        composeRule.onNode(isPoliteLiveRegion and hasText(FAILURE)).assertIsDisplayed()
    }

    @Test
    fun `a second failure in the same words is a new message to announce`() {
        renderPaymentSheet()
        val firstId: Int = composeRule.onNode(failureInTheSheet, useUnmergedTree = true).fetchSemanticsNode().id

        form = form.copy(failureCount = 2)
        composeRule.waitForIdle()

        val secondId: Int = composeRule.onNode(failureInTheSheet, useUnmergedTree = true).fetchSemanticsNode().id
        assertNotEquals(firstId, secondId)
    }

    private fun renderPaymentSheet() {
        composeRule.setContent {
            EmmTheme { LoanPaymentSheet(form = form, onIntent = {}) }
        }
        composeRule.waitForIdle()
    }
}
