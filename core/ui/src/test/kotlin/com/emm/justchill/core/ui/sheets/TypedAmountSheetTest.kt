package com.emm.justchill.core.ui.sheets

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.emm.justchill.core.domain.shared.Money
import com.emm.justchill.core.ui.theme.EmmTheme
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val TARGET_DP: Float = 48f
private const val WINDOW_DP: Float = 640f

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class TypedAmountSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val done: MutableList<Money> = mutableListOf()
    private var isDark: Boolean by mutableStateOf(true)

    @Test
    fun `the amount opens as if it had been typed`() {
        show(Money(2_850L))

        composeRule.onNodeWithContentDescription("S/\u00A028.50").assertIsDisplayed()
    }

    @Test
    fun `Listo hands over what was typed`() {
        show(Money(4_500L))

        press("Punto decimal", "5")
        composeRule.onNodeWithText("Listo").performClick()

        assertEquals(listOf(Money(4_550L)), done)
    }

    @Test
    fun `back keeps what was typed`() {
        show(Money(4_500L))
        press("1")

        goBack()

        assertEquals(listOf(Money(45_100L)), done)
    }

    @Test
    fun `with nothing typed the amount stays as it was`() {
        show(Money(4_500L))
        composeRule.onNodeWithContentDescription("Borrar").performTouchInput { longClick() }

        composeRule.onNodeWithText("Listo").assertIsNotEnabled()
        goBack()

        assertEquals(listOf(Money(4_500L)), done)
    }

    @Test
    fun `what was typed outlives a recreation`() {
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Sheet(Money(4_500L)) }
        press("1")

        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("S/\u00A0451").assertIsDisplayed()
    }

    @Test
    fun `a sheet that comes back for another amount shows that amount`() {
        var amount = Money(4_500L)
        val restoration = StateRestorationTester(composeRule)
        restoration.setContent { Sheet(amount) }
        press("1")

        amount = Money(2_850L)
        restoration.emulateSavedInstanceStateRestore()

        composeRule.onNodeWithContentDescription("S/\u00A028.50").assertIsDisplayed()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `every key keeps its target under a text in a short window`() {
        show(Money(999_999_999L))

        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            (0..9).map(Int::toString).plus(listOf("Punto decimal", "Borrar")).forEach { key: String ->
                assertIsATarget(key, composeRule.onNodeWithContentDescription(key).fetchSemanticsNode())
            }
            assertIsATarget("Listo", composeRule.onNodeWithText("Listo").fetchSemanticsNode())
            composeRule.onNodeWithText("¿Cuánto fue?").assertIsDisplayed()
            composeRule.onNodeWithText("El gasto fue de S/\u00A045.00.").assertIsDisplayed()
        }
    }

    private fun assertIsATarget(name: String, node: SemanticsNode) {
        val density: Float = composeRule.density.density
        val height: Float = node.boundsInRoot.height / density
        val bottom: Float = node.boundsInRoot.bottom / density
        assertTrue(height >= TARGET_DP, "$name shows $height dp, dark is $isDark")
        assertTrue(bottom <= WINDOW_DP, "$name ends at $bottom, dark is $isDark")
    }

    private fun press(vararg keys: String) {
        keys.forEach { key: String -> composeRule.onNodeWithContentDescription(key).performClick() }
    }

    private fun goBack() {
        checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed()
        composeRule.waitForIdle()
    }

    private fun show(amount: Money) {
        composeRule.setContent { Sheet(amount) }
        composeRule.waitForIdle()
    }

    @Composable
    private fun Sheet(amount: Money) {
        EmmTheme(isDark = isDark) {
            TypedAmountSheet(
                title = "¿Cuánto fue?",
                text = "El gasto fue de S/\u00A045.00.",
                amount = amount,
                onDone = { done += it },
            )
        }
    }
}
