package com.emm.justchill

import android.content.Intent
import android.os.Bundle
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.loan.CreateLoanUseCase
import com.emm.justchill.core.domain.loan.Loan
import com.emm.justchill.core.domain.loan.LoanDirection
import com.emm.justchill.core.domain.loan.LoanInsert
import com.emm.justchill.core.domain.shared.CategoryId
import com.emm.justchill.core.domain.shared.LoanId
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.shared.TransactionId
import com.emm.justchill.core.domain.transaction.Transaction
import com.emm.justchill.core.domain.transaction.TransactionRepository
import com.emm.justchill.shell.ACTION_ADD_TRANSACTION
import com.emm.justchill.shell.ACTION_OPEN_LOANS
import com.emm.justchill.shell.openDeudas
import com.emm.justchill.shell.openFromInicio
import com.emm.justchill.shell.openTheSplit
import com.emm.justchill.shell.saveASpend
import com.emm.justchill.shell.splitWith
import com.emm.justchill.shell.tab
import com.emm.justchill.shell.tapOnceDrawn
import com.emm.justchill.shell.waitUntilDrawn
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.Month
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.android.controller.ActivityController
import kotlin.test.Test
import kotlin.test.assertEquals

private const val FIVE_SOLES: String = "S/\u00A05"
private const val SAVE_FIVE: String = "Guardar S/\u00A05.00 en Comida"
private const val SPLIT_DONE: String = "Repartiste S/\u00A018.00. Te deben S/\u00A09.00"

@RunWith(RobolectricTestRunner::class)
class PadLeftInAnotherTabTest {

    @get:Rule(order = 0)
    val graph = InstalledGraphRule()

    @get:Rule(order = 1)
    val composeRule: ComposeTestRule = createEmptyComposeRule()

    private val launcher: Intent =
        Intent(Intent.ACTION_MAIN).setClass(RuntimeEnvironment.getApplication(), MainActivity::class.java)
    private val menuId: TransactionId = TransactionId("menu")
    private val editForm: SemanticsMatcher = hasContentDescription("Borrar gasto")
    private val saveChanges: SemanticsMatcher = hasText("Guardar cambios")
    private lateinit var app: ActivityController<MainActivity>

    @Before
    fun openTheApp() {
        graph.host.saveASpend()
        runBlocking {
            graph.host.get<CategoryRepository>().create(
                CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
            )
        }
        app = Robolectric.buildActivity(MainActivity::class.java, launcher).setup()
        composeRule.waitForIdle()
    }

    @After
    fun closeTheApp() = app.close()

    @Test
    fun `a split in Resumen ends on the pad left over Inicio`() {
        leaveFiveOverInicio()

        openTheMenuFromResumen()
        splitTheMenu()

        composeRule.waitUntilDrawn(hasContentDescription(FIVE_SOLES))
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `the pad left over Inicio closes on Inicio, and then the split is told`() {
        leaveFiveOverInicio()
        openTheMenuFromResumen()
        splitTheMenu()
        composeRule.waitUntilDrawn(hasContentDescription(FIVE_SOLES))

        composeRule.onNodeWithContentDescription("Cerrar").performClick()

        composeRule.waitUntilDrawn(hasText(SPLIT_DONE))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `the pad left over Inicio comes back when the process ends after the split`() {
        leaveFiveOverInicio()
        openTheMenuFromResumen()
        splitTheMenu()
        composeRule.waitUntilDrawn(hasContentDescription(FIVE_SOLES))

        endTheProcess()

        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `the pad left over Inicio comes back when the process ends before the split`() {
        leaveFiveOverInicio()
        openTheMenuFromResumen()

        endTheProcess()

        splitTheMenu()
        composeRule.waitUntilDrawn(hasContentDescription(FIVE_SOLES))
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    @Test
    fun `a save in Deudas ends on the movement left edited over Inicio`() {
        leaveTheMenuEditedOverInicio()

        saveFiveFromDeudas()

        composeRule.onNode(saveChanges).assertIsDisplayed()
    }

    @Test
    fun `a movement edited over Inicio and split in Resumen is saved with its new share`() {
        leaveTheMenuEditedOverInicio()

        openTheMenuFromResumen()
        splitTheMenu()
        composeRule.tapOnceDrawn(saveChanges)
        composeRule.waitUntilDrawn(hasText("Cambios guardados"))

        val stored: Transaction = checkNotNull(storedMenu())
        assertEquals(Money(900L), stored.amount)
        assertEquals(CategoryId("food"), stored.categoryId)
    }

    @Test
    fun `a movement edited over Inicio and deleted in Resumen comes back as gone`() {
        leaveTheMenuEditedOverInicio()
        openTheMenuFromResumen()
        composeRule.tapOnceDrawn(editForm)
        composeRule.waitUntilDrawn(hasText("Borraste Menú, S/\u00A018.00"))
        composeRule.waitForIdle()

        pressBack()
        pressBack()

        composeRule.waitUntilDrawn(hasText("Este movimiento ya no está"))
        composeRule.onNode(saveChanges).assertDoesNotExist()
        assertEquals(null, storedMenu())
    }

    @Test
    fun `a movement being edited is there after Gasto saves another one`() {
        editTheMenu()

        tapInTheLauncher(ACTION_ADD_TRANSACTION)
        typeFive()
        composeRule.tapOnceDrawn(hasContentDescription(SAVE_FIVE))

        composeRule.waitUntilDrawn(saveChanges)
        composeRule.onNodeWithText("Guardaste S/\u00A05.00 en Comida").assertIsDisplayed()
        composeRule.onNodeWithText("Deshacer").assertIsDisplayed()
    }

    @Test
    fun `Deudas opens on the payment left half typed`() {
        lendToAna()
        composeRule.openDeudas()
        composeRule.tapOnceDrawn(hasText("Ana"))
        composeRule.tapOnceDrawn(hasText("Me pagó"))
        composeRule.waitUntilDrawn(hasText("Ana te pagó"))
        typeFive()

        tapInTheLauncher(ACTION_OPEN_LOANS)

        composeRule.onNodeWithText("Ana te pagó").assertIsDisplayed()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    private fun leaveFiveOverInicio() {
        openThePad()
        typeFive()
        openDeudasFromTheLauncher()
    }

    private fun leaveTheMenuEditedOverInicio() {
        editTheMenu()
        openDeudasFromTheLauncher()
    }

    private fun editTheMenu() {
        composeRule.openFromInicio("Menú")
        composeRule.waitUntilDrawn(editForm)
        composeRule.onNode(hasText("En qué")).performScrollTo().performClick()
        composeRule.tapOnceDrawn(hasText("Comida") and hasClickAction())
        composeRule.waitUntilDrawn(saveChanges)
    }

    private fun saveFiveFromDeudas() {
        openThePad()
        typeFive()
        composeRule.tapOnceDrawn(hasContentDescription(SAVE_FIVE))
        composeRule.waitUntilDrawn(saveChanges)
    }

    private fun openTheMenuFromResumen() {
        composeRule.tab("Resumen").performClick()
        composeRule.tapOnceDrawn(hasText("Sin categoría") and hasClickAction())
        composeRule.tapOnceDrawn(hasText("Menú") and hasClickAction())
        composeRule.waitUntilDrawn(editForm)
    }

    private fun splitTheMenu() {
        composeRule.openTheSplit()
        composeRule.splitWith("Ana")
    }

    private fun openThePad() {
        composeRule.onNodeWithContentDescription("Anotar movimiento").performClick()
        composeRule.waitUntilDrawn(hasContentDescription("Cerrar"))
    }

    private fun typeFive() {
        composeRule.onNodeWithContentDescription("5").performClick()
        composeRule.onNodeWithContentDescription(FIVE_SOLES).assertIsDisplayed()
    }

    private fun openDeudasFromTheLauncher() {
        tapInTheLauncher(ACTION_OPEN_LOANS)
        composeRule.tab("Deudas").assertIsSelected()
    }

    private fun tapInTheLauncher(action: String) {
        app.pause()
        app.newIntent(Intent(launcher).setAction(action))
        app.resume()
        composeRule.waitForIdle()
    }

    private fun lendToAna(): Unit = runBlocking {
        val _: Loan = graph.host.get<CreateLoanUseCase>()(
            LoanId("loan-ana"),
            LoanInsert(
                direction = LoanDirection.Lent,
                personName = "Ana",
                principal = Money(20_000L),
                interestBps = 0,
                note = "",
                lentAt = LocalDateTime(2026, Month.AUGUST, 3, 9, 0),
            ),
        )
    }

    private fun pressBack() {
        composeRule.runOnUiThread { app.get().onBackPressedDispatcher.onBackPressed() }
        composeRule.waitForIdle()
    }

    private fun endTheProcess() {
        val saved = Bundle()
        app.pause().stop().saveInstanceState(saved).destroy()
        app = Robolectric.buildActivity(MainActivity::class.java, launcher).setup(saved)
        composeRule.waitForIdle()
    }

    private fun storedMenu(): Transaction? = runBlocking { graph.host.get<TransactionRepository>().find(menuId) }
}
