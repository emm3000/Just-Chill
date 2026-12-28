package com.emm.justchill.feature.loan

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

private const val ICON_COLUMN_WIDTH: Int = 34

@RunWith(RobolectricTestRunner::class)
class LoanDetailScreenTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val recordedIntents: MutableList<LoanDetailIntent> = mutableListOf()

    private val openLoan: LoanSummaryUi = loanSummary()

    private val settledLoan: LoanSummaryUi = openLoan.copy(
        paidSoFar = "S/ 100.00",
        remaining = "S/ 0.00",
        remainingCents = 0L,
    )

    @Test
    fun `renders both loan actions in the top bar with a click action`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithContentDescription("Editar préstamo").assertHasClickAction()
        composeRule.onNodeWithContentDescription("Eliminar préstamo").assertHasClickAction()
    }

    @Test
    fun `a borrowed loan says what the reader owes`() {
        renderLoanDetail(summary = loanSummary(direction = LoanDirection.Borrowed))

        composeRule.onNodeWithText("Le debes").assertIsDisplayed()
        composeRule.onNodeWithText("Te debe").assertDoesNotExist()
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the arrows of a borrowed loan go the other way`() {
        var direction: LoanDirection by mutableStateOf(LoanDirection.Lent)
        composeRule.setContent { EmmTheme { LoanProperties(summary = loanSummary(direction = direction)) } }
        val lentOut: List<Int> = iconOf("Prestado")
        val paidIn: List<Int> = iconOf("Pagado")

        direction = LoanDirection.Borrowed
        composeRule.waitForIdle()

        assertNotEquals(lentOut, paidIn)
        assertEquals(paidIn, iconOf("Prestado"))
        assertEquals(lentOut, iconOf("Pagado"))
    }

    @Test
    fun `labels the payments section with the Abonos header`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithText("Abonos").assertExists()
    }

    @Test
    fun `renders the payment call to action with a click action while the loan is open`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithText("Registrar abono").assertHasClickAction()
    }

    @Test
    fun `clicking the payment call to action records the add payment intent`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithText("Registrar abono").performClick()

        assertEquals(LoanDetailIntent.PaymentFormIntent.OnAddPaymentClick, recordedIntents.single())
    }

    @Test
    fun `clicking the edit action records the edit loan intent`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithContentDescription("Editar préstamo").performClick()

        assertEquals(LoanDetailIntent.OnEditLoanClick, recordedIntents.single())
    }

    @Test
    fun `clicking the delete action records the delete loan intent`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithContentDescription("Eliminar préstamo").performClick()

        assertEquals(LoanDetailIntent.OnDeleteLoanClick, recordedIntents.single())
    }

    @Test
    fun `a settled loan keeps the payment call to action announced as a disabled button`() {
        renderLoanDetail(summary = settledLoan)

        composeRule.onNodeWithText("Registrar abono")
            .assertHasClickAction()
            .assertIsNotEnabled()
    }

    @Test
    fun `clicking the message action records the payment request intent`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithContentDescription(REQUEST_ACTION).performClick()

        assertEquals(LoanDetailIntent.OnPaymentRequestClick, recordedIntents.single())
    }

    @Test
    fun `a settled loan draws no message action`() {
        renderLoanDetail(summary = settledLoan)

        composeRule.onNodeWithContentDescription("Editar préstamo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(REQUEST_ACTION).assertDoesNotExist()
    }

    @Test
    fun `an unread loan draws no message action`() {
        renderLoanDetail(summary = null)

        composeRule.onNodeWithContentDescription("Editar préstamo").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(REQUEST_ACTION).assertDoesNotExist()
    }

    @Test
    fun `an outdated loan announces its message action as a disabled button`() {
        renderLoanDetail(summary = openLoan, hasReadFailed = true)

        composeRule.onNodeWithContentDescription(REQUEST_ACTION).assertHasClickAction().assertIsNotEnabled()
    }

    private fun iconOf(label: String): List<Int> {
        val row: Bitmap = composeRule.onNodeWithText(label).captureToImage().asAndroidBitmap()
        val pixels = IntArray(ICON_COLUMN_WIDTH * row.height)
        row.getPixels(pixels, 0, ICON_COLUMN_WIDTH, 0, 0, ICON_COLUMN_WIDTH, row.height)
        return pixels.toList()
    }

    private fun renderLoanDetail(summary: LoanSummaryUi?, hasReadFailed: Boolean = false) {
        composeRule.setContent {
            EmmTheme {
                LoanDetailScreen(
                    state = LoanDetailUiState(summary = summary, hasReadFailed = hasReadFailed),
                    onIntent = { intent -> recordedIntents.add(intent) },
                    onBack = {},
                )
            }
        }
    }

    @Test
    fun `an unread loan never spins`() {
        renderLoanDetail(summary = null)

        composeRule.onNodeWithContentDescription("Volver").assertHasClickAction()
        composeRule.onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate)).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read says so`() {
        renderLoanDetail(summary = null, hasReadFailed = true)

        composeRule.onNodeWithText("No pudimos leer este préstamo: regresa y entra otra vez.").assertIsDisplayed()
    }

    @Test
    fun `a page still being read says nothing failed`() {
        renderLoanDetail(summary = null)

        composeRule.onNodeWithContentDescription("Volver").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data never says it could not be read`() {
        renderLoanDetail(summary = openLoan, hasReadFailed = true)

        composeRule.onNodeWithText("Abonos").assertIsDisplayed()
        composeRule.onNodeWithText("No pudimos leer", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a page that kept its data after a failed read says the last changes may be missing`() {
        renderLoanDetail(summary = openLoan, hasReadFailed = true)

        composeRule.onNodeWithText(OUTDATED_NOTICE).assertIsDisplayed()
    }

    @Test
    fun `a page read without failure says nothing is missing`() {
        renderLoanDetail(summary = openLoan)

        composeRule.onNodeWithText("Abonos").assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED_NOTICE).assertDoesNotExist()
    }

    @Test
    fun `a page that could not be read never says its changes may be missing`() {
        renderLoanDetail(summary = null, hasReadFailed = true)

        composeRule.onNodeWithText("No pudimos leer", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText(OUTDATED_NOTICE).assertDoesNotExist()
    }
}
