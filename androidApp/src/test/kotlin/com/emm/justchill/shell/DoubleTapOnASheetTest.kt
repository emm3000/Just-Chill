package com.emm.justchill.shell

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.database.LedgerDatabase
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import kotlin.test.assertEquals

private const val NEAR_THE_TOP: Float = 0.1f
private const val OVER_A_DIGIT: Float = 0.8f

@RunWith(ParameterizedRobolectricTestRunner::class)
class DoubleTapOnASheetTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val stay: SemanticsMatcher = inTheSheet("Seguir editando")

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `Transferencia writes no payment`() {
        openThePaymentPadWithAFive()
        composeRule.onNode(hasText("Efectivo") and hasClickAction()).performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Transferencia"))
    }

    @Test
    fun `Listo of a note writes no payment`() {
        openThePaymentPadWithAFive()
        composeRule.onNode(hasContentDescription("Agregar una nota")).performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Listo"))
    }

    @Test
    fun `an account chosen in a changed movement is not saved`() {
        openAChangedMovement()
        composeRule.onNode(hasText("Con qué")).performScrollTo().performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Yape"))
    }

    @Test
    fun `a category chosen in a changed movement is not saved`() {
        host.saveACategoryBelowComida()
        openAChangedMovement()
        composeRule.onNode(hasText("En qué")).performScrollTo().performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Comida"))
    }

    @Test
    fun `Efectivo chosen in a changed payment is not saved`() {
        composeRule.openThePayment()
        composeRule.addAFiveTo("S/\u00A05.00")
        composeRule.onNode(hasText("Efectivo") and hasClickAction()).performScrollTo().performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Efectivo"))
    }

    @Test
    fun `Seguir editando keeps the change of a movement`() {
        openAChangedMovement()

        assertStayingKeeps("S/\u00A0185.00")
    }

    @Test
    fun `Seguir editando keeps the change of a debt`() {
        composeRule.openTheDebt()
        composeRule.addAFiveTo("S/\u00A0200.00")

        assertStayingKeeps("S/\u00A02,005.00")
    }

    @Test
    fun `Seguir editando keeps the change of a payment`() {
        composeRule.openThePayment()
        composeRule.addAFiveTo("S/\u00A05.00")

        assertStayingKeeps("S/\u00A055.00")
    }

    @Test
    fun `Seguir editando does not save a category`() {
        composeRule.openTheCategory()
        composeRule.typeTheName("Mascotas")
        composeRule.askToLeave()

        assertTheLedgerStaysAfterTapping(stay, downTheButton = NEAR_THE_TOP)
    }

    @Test
    fun `Seguir editando does not create a category`() {
        composeRule.openANewCategory()
        composeRule.typeTheName("Mascotas")
        composeRule.askToLeave()

        assertTheLedgerStaysAfterTapping(stay)
    }

    @Test
    fun `Cancelar of deleting a category does not save its name`() {
        composeRule.openTheCategory()
        composeRule.typeTheName("Mascotas")
        composeRule.onNode(hasText("Borrar categoría") and hasClickAction()).performClick()

        assertTheLedgerStaysAfterTapping(inTheSheet("Cancelar"), downTheButton = NEAR_THE_TOP)
    }

    @Test
    fun `a day chosen in the pad of Anotar types no digit`() {
        openThePad()
        composeRule.onNode(hasText("Hoy") and hasClickAction()).performClick()

        assertNoDigitAfterTapping(inTheSheet("Ayer"))
    }

    @Test
    fun `an account chosen in the pad of Anotar types no digit`() {
        openThePad()
        composeRule.onNode(hasText("Yape") and hasClickAction()).performClick()

        assertNoDigitAfterTapping(inTheSheet("Yape"), downTheOption = OVER_A_DIGIT)
    }

    @Test
    fun `Listo of a note in the pad of Anotar types no digit`() {
        openThePad()
        composeRule.onNode(hasContentDescription("Agregar una nota")).performClick()

        assertNoDigitAfterTapping(inTheSheet("Listo"))
    }

    @Test
    fun `a day chosen in the pad of a payment types no digit`() {
        composeRule.openThePaymentPad()
        composeRule.onNode(hasText("Hoy") and hasClickAction()).performClick()

        assertNoDigitAfterTapping(inTheSheet("Ayer"))
    }

    @Test
    fun `a double tap outside a sheet opens no other sheet`() {
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(hasText("Con qué"))
        val rowUnder: Offset = composeRule.spotOn(hasText("Con qué"))
        composeRule.onNode(hasText("Nota") and hasClickAction()).performClick()
        composeRule.waitUntilDrawn(isDialog())

        composeRule.tapAgainAt(rowUnder, taps = 2, gapMillis = gapMillis)

        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    private fun openAChangedMovement() {
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")
    }

    private fun openThePaymentPadWithAFive() {
        composeRule.openThePaymentPad()
        composeRule.onNode(hasContentDescription("5") and hasClickAction()).performClick()
    }

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilDrawn(hasContentDescription("Sin monto"))
    }

    private fun assertStayingKeeps(amount: String) {
        composeRule.askToLeave()

        assertTheLedgerStaysAfterTapping(stay)

        composeRule.onNode(hasText(amount) and hasClickAction()).assertIsDisplayed()
    }

    private fun assertTheLedgerStaysAfterTapping(button: SemanticsMatcher, downTheButton: Float = 0.5f) {
        val before: List<Any> = host.ledgerRowsWithoutStamps()
        composeRule.waitUntilDrawn(button)

        composeRule.tapTheSameSpot(button, taps = 2, gapMillis = gapMillis, downTheTarget = downTheButton)

        composeRule.onNode(isDialog()).assertDoesNotExist()
        assertEquals(before, host.ledgerRowsWithoutStamps())
    }

    private fun assertNoDigitAfterTapping(option: SemanticsMatcher, downTheOption: Float = 0.5f) {
        composeRule.waitUntilDrawn(option)

        composeRule.tapTheSameSpot(option, taps = 2, gapMillis = gapMillis, downTheTarget = downTheOption)

        composeRule.onNode(isDialog()).assertDoesNotExist()
        composeRule.onNode(hasContentDescription("Sin monto")).assertIsDisplayed()
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}

private fun inTheSheet(label: String): SemanticsMatcher =
    hasText(label) and hasClickAction() and hasAnyAncestor(isDialog())

private fun AppHostRule.saveACategoryBelowComida(): Unit = runBlocking {
    get<CategoryRepository>().create(
        CategoryUpsert(CategoryId("bus"), "Transporte", "transport", "blue", CategoryType.Spend),
    )
}
