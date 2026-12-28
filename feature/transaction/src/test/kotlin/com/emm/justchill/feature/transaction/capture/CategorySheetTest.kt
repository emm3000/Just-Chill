package com.emm.justchill.feature.transaction.capture

import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.emm.justchill.core.domain.category.CategoryOrder
import com.emm.justchill.core.domain.category.CategoryType
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.domain.transaction.TransactionType
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.feature.transaction.NewCategoryRequest
import com.emm.justchill.feature.transaction.capture.components.CategorySheet
import com.emm.justchill.feature.transaction.list.isTextCut
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

private const val KEYBOARD_DP: Int = 300
private const val WINDOW_DP: Int = 640
private const val TARGET_DP: Float = 48f
private const val NO_CATEGORY: String = "Guardar sin categoría"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class CategorySheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private var state: AddTransactionUiState by mutableStateOf(padWith("Comida", "Transporte"))
    private var isDark: Boolean by mutableStateOf(true)
    private val intents: MutableList<AddTransactionIntent> = mutableListOf()
    private var canOpenPages: Boolean = true
    private val requests: MutableList<NewCategoryRequest> = mutableListOf()

    private val thirtyNames: List<String> =
        listOf("Supermercado", "Transporte público", "Servicios básicos") +
            (4..30).map { number: Int -> "Gasto $number" }

    @Test
    fun `a chip says what it saves before it is pressed`() {
        show()

        composeRule.onNodeWithContentDescription("Guardar S/\u00A018.00 en Transporte").performClick()

        val picked: AddTransactionIntent = intents.single()
        assertIs<AddTransactionIntent.OnCategoryPicked>(picked)
        assertEquals("Transporte", picked.value.name)
    }

    @Test
    fun `the button under the chips saves without a category`() {
        show()

        composeRule.onNodeWithText(NO_CATEGORY).performClick()

        assertEquals(listOf<AddTransactionIntent>(AddTransactionIntent.OnNoCategoryPicked), intents)
    }

    @Test
    fun `a search leaves only what it finds`() {
        show()
        composeRule.onNodeWithText("Comida", useUnmergedTree = true).assertExists()

        search("transp")

        composeRule.onNodeWithText("Transporte", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Comida", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `a searched name that is not there is created with the amount it will save`() {
        show()
        search("mascotas")

        composeRule.onNodeWithText("Crear «Mascotas»").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(NewCategoryRequest(CategoryType.Spend, "Mascotas", Money(1_800L))), requests)
    }

    @Test
    fun `a searched name that exists is not created again`() {
        show()

        search("comida")

        composeRule.onNodeWithText("Crear «Comida»").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Nueva categoría").assertExists()
    }

    @Test
    fun `a double tap on a new category opens its page once`() {
        show()

        composeRule.onNodeWithContentDescription("Nueva categoría")
            .performScrollTo()
            .performTouchInput { doubleClick() }
        composeRule.waitForIdle()

        assertEquals(1, requests.size)
    }

    @Test
    fun `presses while the sheet leaves do nothing`() {
        show()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithContentDescription("Nueva categoría").performScrollTo().performClick()
        composeRule.mainClock.advanceTimeByFrame()

        composeRule.onNodeWithText(NO_CATEGORY).performClick()
        composeRule.onNodeWithContentDescription("Guardar S/\u00A018.00 en Comida").performClick()
        composeRule.onNodeWithContentDescription("Nueva categoría").performClick()
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()

        assertEquals(emptyList(), intents)
        assertEquals(1, requests.size)
    }

    @Test
    fun `a sheet whose page did not open comes back ready`() {
        canOpenPages = false
        show()
        composeRule.onNodeWithContentDescription("Nueva categoría").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText(NO_CATEGORY).assertIsDisplayed().performClick()
        assertEquals(listOf<AddTransactionIntent>(AddTransactionIntent.OnNoCategoryPicked), intents)
    }

    @Test
    fun `the title promises a save only with an amount`() {
        show()
        composeRule.onNodeWithText("¿En qué? Toca y queda guardado").assertIsDisplayed()

        state = padWith("Comida", typed = "")

        composeRule.onNodeWithText("¿En qué?").assertIsDisplayed()
    }

    @Test
    fun `an income is asked where it came from`() {
        state = state.copy(transactionType = TransactionType.Income)
        show()

        composeRule.onNodeWithText("¿De dónde vino? Toca y queda guardado").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `with thirty categories every action keeps its target over the keyboard`() {
        state = padWith(*thirtyNames.toTypedArray())
        show()

        openKeyboard()

        inBothThemes {
            assertIsATarget("the search", composeRule.onNode(hasSetTextAction()))
            assertIsATarget("Nueva", composeRule.onNodeWithContentDescription("Nueva categoría").performScrollTo())
            assertIsATarget(NO_CATEGORY, composeRule.onNodeWithText(NO_CATEGORY))
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `the category to create keeps its target over the keyboard`() {
        state = padWith(*thirtyNames.toTypedArray())
        show()
        search("mascotas")

        openKeyboard()

        inBothThemes {
            assertIsATarget("Crear", composeRule.onNodeWithText("Crear «Mascotas»").performScrollTo())
            assertFalse(composeRule.onNodeWithText("Crear «Mascotas»", useUnmergedTree = true).isTextCut())
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `nothing is cut with thirty categories`() {
        state = padWith(*thirtyNames.toTypedArray())
        show()

        inBothThemes {
            listOf("¿En qué? Toca y queda guardado", NO_CATEGORY).forEach(::assertWhole)
            (thirtyNames + "Nueva").forEach { text: String ->
                composeRule.onNodeWithText(text, useUnmergedTree = true).performScrollTo()
                assertWhole(text)
            }
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `nothing is cut on an income with no categories`() {
        val loaded: PadCatalog.Loaded = assertIs<PadCatalog.Loaded>(state.catalog)
        val none: Map<CategoryType, CategoryOrder> = emptyMap()
        state = state.copy(transactionType = TransactionType.Income, catalog = loaded.copy(categoryOrders = none))
        show()

        inBothThemes {
            listOf("¿De dónde vino? Toca y queda guardado", "Nueva", NO_CATEGORY).forEach(::assertWhole)
        }
    }

    private fun inBothThemes(check: () -> Unit) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            check()
        }
    }

    private fun assertWhole(text: String) {
        val node: SemanticsNodeInteraction = composeRule.onNodeWithText(text, useUnmergedTree = true)
        node.assertIsDisplayed()
        assertFalse(node.isTextCut(), "$text is cut, dark is $isDark")
    }

    private fun assertIsATarget(name: String, control: SemanticsNodeInteraction) {
        val node: SemanticsNode = control.fetchSemanticsNode()
        val density: Float = composeRule.density.density
        val height: Float = node.boundsInRoot.height / density
        val bottom: Float = node.boundsInRoot.bottom / density
        assertTrue(height >= TARGET_DP, "$name shows $height dp, dark is $isDark")
        assertTrue(bottom <= WINDOW_DP - KEYBOARD_DP, "$name ends at $bottom, dark is $isDark")
    }

    private fun search(query: String) {
        composeRule.onNode(hasSetTextAction()).performTextInput(query)
        composeRule.waitForIdle()
    }

    private fun openKeyboard() {
        val sheetWindow: View = checkNotNull(ShadowDialog.getLatestDialog().window).decorView
        val height: Int = (KEYBOARD_DP * composeRule.density.density).roundToInt()
        val keyboard: WindowInsetsCompat = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, height))
            .setVisible(WindowInsetsCompat.Type.ime(), true)
            .build()
        composeRule.runOnUiThread {
            val _: WindowInsetsCompat = ViewCompat.dispatchApplyWindowInsets(sheetWindow, keyboard)
        }
        composeRule.waitForIdle()
    }

    private fun openPageFor(request: NewCategoryRequest): Boolean {
        requests += request
        return canOpenPages
    }

    private fun show() {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                CategorySheet(state = state, onIntent = { intents += it }, onAddNewCategory = ::openPageFor)
            }
        }
        composeRule.waitForIdle()
    }
}
