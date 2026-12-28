package com.emm.justchill.feature.loan

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val FAILURE: String = "Hubo un problema guardando tu data"
private const val KEYBOARD_HEIGHT: Int = 300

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
        val politeLiveRegion: SemanticsMatcher =
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        form = paymentForm(amountDigits = "5000")
        renderPaymentSheet()
        val regionBeforeTheFailure: Int = composeRule.onNode(politeLiveRegion).fetchSemanticsNode().id

        form = form.withFailure(FAILURE)
        composeRule.waitForIdle()

        val announced: SemanticsNodeInteraction = composeRule.onNode(politeLiveRegion and hasText(FAILURE))
        announced.assertIsDisplayed()
        assertEquals(regionBeforeTheFailure, announced.fetchSemanticsNode().id)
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

    @Test
    fun `the button stays above the keyboard`() {
        renderPaymentSheet()

        val keyboardTop: Float = composeRule.openKeyboardOverTheSheet()

        val button: Rect = composeRule.onNode(hasText("Registrar abono") and hasClickAction())
            .fetchSemanticsNode().boundsInRoot
        assertTrue(
            button.bottom <= keyboardTop,
            "the button ends at ${button.bottom}, under the keyboard at $keyboardTop",
        )
    }

    private fun renderPaymentSheet() {
        composeRule.setContent {
            EmmTheme { LoanPaymentSheet(form = form, onIntent = {}) }
        }
        composeRule.waitForIdle()
    }
}

private fun ComposeContentTestRule.openKeyboardOverTheSheet(): Float {
    val sheetWindow: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
    val keyboard: WindowInsetsCompat = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, KEYBOARD_HEIGHT))
        .build()
    runOnUiThread { ViewCompat.dispatchApplyWindowInsets(sheetWindow, keyboard) }
    waitForIdle()
    return (sheetWindow.height - KEYBOARD_HEIGHT).toFloat()
}
