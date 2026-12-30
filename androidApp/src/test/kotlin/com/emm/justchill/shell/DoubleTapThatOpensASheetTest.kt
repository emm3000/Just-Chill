package com.emm.justchill.shell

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
import kotlinx.coroutines.Dispatchers
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.koin.dsl.module
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.ParameterizedRobolectricTestRunner.Parameters
import kotlin.test.assertEquals

@RunWith(ParameterizedRobolectricTestRunner::class)
class DoubleTapThatOpensASheetTest(private val gapMillis: Long) {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule(
        overrides = module { single { LedgerDatabase(database = get(), io = Dispatchers.Unconfined) } },
    )

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    @Before
    fun openTheApp() {
        host.saveOneOfEach()
        composeRule.setContent { KoinIsolatedContext(host.app) { AppNavHost() } }
    }

    @Test
    fun `the day of the pad stays open`() {
        openThePad()

        assertStaysOpenAfterADoubleTapOn(button("Hoy"), hasText("¿Cuándo fue?"))
    }

    @Test
    fun `the account of the pad stays open`() {
        openThePad()

        assertStaysOpenAfterADoubleTapOn(button("Yape"), hasText("Agregar con un toque"))
    }

    @Test
    fun `the note of the pad stays open`() {
        openThePad()

        assertStaysOpenAfterADoubleTapOn(hasContentDescription("Agregar una nota"), hasText("Listo"))
    }

    @Test
    fun `the categories of the pad stay open`() {
        openThePad()

        assertStaysOpenAfterADoubleTapOn(hasContentDescription("Más categorías"), hasText("Guardar sin categoría"))
    }

    @Test
    fun `the method of a payment stays open`() {
        composeRule.openThePaymentPad()

        assertStaysOpenAfterADoubleTapOn(button("Efectivo"), hasText("¿Cómo se pagó?"))
    }

    @Test
    fun `the amount of a movement stays open`() {
        composeRule.openFromInicio("Menú")

        assertStaysOpenAfterADoubleTapOn(button("S/\u00A018.00"), hasText("¿Cuánto fue?"))
    }

    @Test
    fun `the account of a movement stays open`() {
        composeRule.openFromInicio("Menú")

        assertStaysOpenAfterADoubleTapOn(button("Con qué"), hasText("Agregar otra cuenta"))
    }

    @Test
    fun `the category of a movement stays open`() {
        composeRule.openFromInicio("Menú")

        assertStaysOpenAfterADoubleTapOn(button("En qué"), hasText("Comida"))
    }

    @Test
    fun `the question before leaving a changed movement stays open`() {
        composeRule.openFromInicio("Menú")
        composeRule.addAFiveTo("S/\u00A018.00")

        assertStaysOpenAfterADoubleTapOn(hasContentDescription("Volver"), hasText("Seguir editando"))
    }

    @Test
    fun `the question before deleting a category stays open`() {
        composeRule.openTheCategory()

        assertStaysOpenAfterADoubleTapOn(button("Borrar categoría"), hasText("Cancelar"))
    }

    @Test
    fun `the interest of a debt stays open`() {
        composeRule.openTheDebt()

        assertStaysOpenAfterADoubleTapOn(button("Interés"), hasText("Porcentaje sobre el monto"))
    }

    @Test
    fun `the person of a debt stays open`() {
        composeRule.openTheDebt()

        assertStaysOpenAfterADoubleTapOn(button("A quién"), hasText("Otra persona"))
    }

    @Test
    fun `the sheet of another person stays open over the one of the person`() {
        composeRule.openTheDebt()
        composeRule.tapOnceDrawn(button("A quién"))

        assertStaysOpenAfterADoubleTapOn(button("Otra persona"), hasContentDescription("Nombre"))
    }

    @Test
    fun `the message that asks for a debt stays open`() {
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(button("Ana"))

        assertStaysOpenAfterADoubleTapOn(button("Pedirle la plata"), hasText("Copiar"))
    }

    @Test
    fun `the month of Inicio stays open`() {
        composeRule.waitUntilOnInicio(movementRow("Menú"))

        assertStaysOpenAfterADoubleTapOn(button("Agosto"), hasText("Agosto 2026"))
    }

    @Test
    fun `the month of Resumen stays open`() {
        composeRule.tab("Resumen").performClick()

        assertStaysOpenAfterADoubleTapOn(button("Agosto"), hasText("Agosto 2026"))
    }

    @Test
    fun `the categories of Buscar stay open`() {
        composeRule.onNode(hasContentDescription("Buscar")).performClick()

        assertStaysOpenAfterADoubleTapOn(hasContentDescription("Categoría"), hasText("Categorías"))
    }

    @Test
    fun `the amounts of Buscar stay open`() {
        composeRule.onNode(hasContentDescription("Buscar")).performClick()

        assertStaysOpenAfterADoubleTapOn(hasContentDescription("Monto"), hasText("Desde"))
    }

    @Test
    fun `the theme stays open`() {
        composeRule.openAjustes()

        assertStaysOpenAfterADoubleTapOn(button("Tema"), hasText("Claro"))
    }

    @Test
    fun `the files to save stay open`() {
        composeRule.openAjustes()
        composeRule.waitUntilStill(hasText("Traer una copia"))

        assertStaysOpenAfterADoubleTapOn(button("Guardar en un archivo"), hasText("Copia completa"))
    }

    @Test
    fun `an account of Con qué pagas stays open`() {
        composeRule.openAjustes()
        composeRule.waitUntilDrawn(hasText("Con qué pagas"))
        composeRule.onNode(hasText("Con qué pagas")).performScrollTo().performClick()

        assertStaysOpenAfterADoubleTapOn(button("Yape"), hasText("Guardar cambios"))
    }

    private fun button(label: String): SemanticsMatcher = hasText(label) and hasClickAction()

    private fun openThePad() {
        composeRule.tapOnceDrawn(hasContentDescription("Anotar movimiento"))
        composeRule.waitUntilDrawn(hasContentDescription("Sin monto"))
    }

    private fun assertStaysOpenAfterADoubleTapOn(opener: SemanticsMatcher, inTheSheet: SemanticsMatcher) {
        val before: List<Any> = host.ledgerRowsWithoutStamps()
        composeRule.waitUntilDrawn(opener)
        composeRule.scrollToIfItCan(opener)

        composeRule.tapTheSameSpot(opener, taps = 2, gapMillis = gapMillis)

        composeRule.onNode(isDialog()).assertExists()
        composeRule.onNode(inTheSheet and hasAnyAncestor(isDialog())).assertIsDisplayed()
        assertEquals(before, host.ledgerRowsWithoutStamps())
    }

    companion object {

        @JvmStatic
        @Parameters(name = "{0} ms")
        fun gaps(): List<Long> = DOUBLE_TAP_GAPS_MILLIS
    }
}

private fun ComposeContentTestRule.scrollToIfItCan(opener: SemanticsMatcher) {
    try {
        onNode(opener).performScrollTo()
    } catch (_: AssertionError) {
        waitForIdle()
    }
}
