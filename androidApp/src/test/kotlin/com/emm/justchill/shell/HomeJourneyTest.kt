package com.emm.justchill.shell

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.emm.justchill.core.domain.category.CategoryRepository
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.category.CategoryUpsert
import com.emm.justchill.core.domain.shared.CategoryId
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.koin.compose.KoinIsolatedContext
import org.robolectric.RobolectricTestRunner
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
class HomeJourneyTest {

    @get:Rule(order = 0)
    val host: AppHostRule = AppHostRule()

    @get:Rule(order = 1)
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var addShortcutTaps: Int by mutableIntStateOf(0)

    @Test
    fun `the app opens on Inicio`() {
        host.saveASpend()
        openApp()

        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `the gear opens Ajustes`() {
        openApp()

        composeRule.openAjustes()

        composeRule.onNodeWithText("Tu mes").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Volver").performClick()
        composeRule.tab("Inicio").assertIsSelected()
    }

    @Test
    fun `an empty ledger leads to the page where a copy is brought`() {
        openApp()
        composeRule.waitUntilDrawn(hasText("Todavía no anotas nada"))

        composeRule.onNodeWithText("Traer una copia").performScrollTo().performClick()

        composeRule.onNodeWithText("Ajustes").assertIsDisplayed()
        composeRule.onNodeWithText("Traer una copia").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `back from a movement found in Buscar returns to what was searched`() {
        openAMovementFoundInBuscar()

        composeRule.onNodeWithContentDescription("Volver").performClick()

        composeRule.waitUntilDrawn(hasSetTextAction() and hasText("Menú"))
    }

    @Test
    fun `back from Buscar returns to Inicio`() {
        host.saveASpend()
        openApp()
        composeRule.onNodeWithContentDescription("Buscar").performClick()

        composeRule.tapOnceDrawn(hasContentDescription("Volver"))

        composeRule.tab("Inicio").assertIsSelected()
        composeRule.waitUntilDrawn(hasText("Gastaste", substring = true))
    }

    @Test
    fun `a pad opened over Buscar saves onto Inicio`() {
        host.saveASpend()
        createTheCategoryOfThePad()
        openApp()
        composeRule.onNodeWithContentDescription("Buscar").performClick()

        addShortcutTaps += 1
        composeRule.tapOnceDrawn(hasContentDescription("5"))
        composeRule.tapOnceDrawn(hasContentDescription("Guardar S/\u00A05.00 en Comida"))

        composeRule.waitUntilDrawn(isTab("Inicio"))
        composeRule.tab("Inicio").assertIsSelected()
        composeRule.waitUntilOnInicio(movementRow("Comida"))
    }

    private fun openAMovementFoundInBuscar() {
        host.saveASpend()
        openApp()
        composeRule.onNodeWithContentDescription("Buscar").performClick()
        composeRule.waitUntilDrawn(hasSetTextAction())
        composeRule.onNode(hasSetTextAction()).performTextInput("Menú")
        composeRule.tapOnceDrawn(movementRow("Menú") and hasContentDescription("Gasto S/\u00A018.00"))
        composeRule.waitUntilDrawn(hasContentDescription("Borrar gasto"))
    }

    private fun createTheCategoryOfThePad(): Unit = runBlocking {
        host.get<CategoryRepository>().create(
            CategoryUpsert(CategoryId("food"), "Comida", "food", "orange", CategoryType.Spend),
        )
    }

    private fun openApp() {
        composeRule.setContent {
            KoinIsolatedContext(host.app) {
                val action: String? = if (addShortcutTaps > 0) ACTION_ADD_TRANSACTION else null
                AppNavHost(shortcut = ShortcutIntent(action = action), shortcutRequestId = addShortcutTaps)
            }
        }
    }
}
