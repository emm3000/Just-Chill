package com.emm.justchill.core.ui.atoms

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import com.emm.justchill.core.ui.colorAt
import com.emm.justchill.core.ui.isTextCut
import com.emm.justchill.core.ui.isWordBroken
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.EmmTheme
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TITLE: String = "¿Reemplazar todo lo de este teléfono?"
private const val LOSS: String = "Queda como estaba en el archivo del 15 de diciembre, con 399 movimientos. " +
    "Los 13 que anotaste después se borran y no se pueden recuperar."
private const val CONFIRM: String = "Reemplazar todo"
private const val CANCEL: String = "Cancelar"
private const val FIGURES: String = "figures"
private const val FAILURE: String = "No se reemplazó. Prueba otra vez"

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
class AskSheetTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private lateinit var colors: EmmColors
    private var isDark: Boolean by mutableStateOf(true)
    private var isInFlight: Boolean by mutableStateOf(false)
    private var failure: String? by mutableStateOf(null)
    private var failureCount: Int by mutableIntStateOf(0)
    private var confirmed: Int = 0
    private var dismissed: Int = 0

    @Test
    fun `the question is a heading`() {
        render()

        node(TITLE).assert(isHeading())
    }

    @Test
    fun `the button that does it stands over the one that leaves`() {
        render()

        assertTrue(boundsOf(LOSS).bottom < boundsOf(CONFIRM).top)
        assertTrue(boundsOf(CONFIRM).bottom <= boundsOf(CANCEL).top)
    }

    @Test
    fun `confirming asks for nothing else`() {
        render()

        node(CONFIRM).performClick()

        assertEquals(1, confirmed)
        assertEquals(0, dismissed)
    }

    @Test
    fun `leaving does not confirm`() {
        render()

        node(CANCEL).performClick()

        assertEquals(0, confirmed)
        assertEquals(1, dismissed)
    }

    @Test
    fun `the back button leaves`() {
        render()

        pressBack()

        assertEquals(1, dismissed)
    }

    @Test
    fun `while it is being done the back button does not leave`() {
        isInFlight = true
        render()

        pressBack()

        assertEquals(0, dismissed)
        node(TITLE).assertIsDisplayed()
    }

    @Test
    fun `while it is being done neither button acts`() {
        render()
        node(CONFIRM).assertIsEnabled()
        node(CANCEL).assertIsEnabled()

        isInFlight = true

        node(CANCEL).assertIsNotEnabled()
        node(CONFIRM).assertIsNotEnabled()
        node(CONFIRM).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun `a failure is written over the button to press again`() {
        render()

        failure = FAILURE
        failureCount = 1

        val written: DpRect = composeRule.onNodeWithText(FAILURE, useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertTrue(boundsOf(LOSS).bottom <= written.top)
        assertTrue(written.bottom <= boundsOf(CONFIRM).top)
        composeRule.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite))
            .assertExists()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `everything is whole on the smallest phone at font scale 1_3`() {
        render()

        listOf(TITLE, LOSS, CONFIRM, CANCEL).forEach { words: String ->
            val text: SemanticsNodeInteraction = composeRule.onNodeWithText(words, useUnmergedTree = true)
            assertFalse(text.isTextCut() || text.isWordBroken(), words)
        }
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `a text longer than the window scrolls over buttons that stay`() {
        val long: String = LOSS.repeat(8)
        render(text = long)

        assertTrue(boundsOf(CONFIRM).bottom <= 640.dp)
        assertTrue(boundsOf(CANCEL).bottom <= 640.dp)
        node(long).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the button of a sheet that deletes is danger in both themes`() {
        render(tone = AskSheetTone.Danger)

        assertConfirmsOn(EmmColors::danger)
    }

    @Test
    fun `the button of a sheet that deletes nothing is accent in both themes`() {
        render(tone = AskSheetTone.Main)

        assertConfirmsOn(EmmColors::accent)
    }

    @Test
    fun `what the screen adds stands between the text and the buttons`() {
        render(content = { Box(modifier = Modifier.testTag(FIGURES).fillMaxWidth().height(80.dp)) })

        val figures: DpRect = composeRule.onNodeWithTag(FIGURES).getUnclippedBoundsInRoot()
        assertTrue(boundsOf(LOSS).bottom <= figures.top)
        assertTrue(figures.bottom <= boundsOf(CONFIRM).top)
    }

    @Test
    fun `what the screen adds reaches both edges of the sheet`() {
        render(content = { Box(modifier = Modifier.testTag(FIGURES).fillMaxWidth().height(80.dp)) })

        assertEquals(360.dp, composeRule.onNodeWithTag(FIGURES).getUnclippedBoundsInRoot().width)
    }

    @Test
    fun `without a text what the screen adds follows the question`() {
        render(text = null, content = { Box(modifier = Modifier.testTag(FIGURES).fillMaxWidth().height(80.dp)) })

        val figures: DpRect = composeRule.onNodeWithTag(FIGURES).getUnclippedBoundsInRoot()
        assertEquals(16f, (figures.top - boundsOf(TITLE).bottom).value, absoluteTolerance = 0.5f)
    }

    @Test
    @Config(fontScale = 1.3f)
    fun `what the screen adds scrolls over buttons that stay`() {
        render(content = { Box(modifier = Modifier.testTag(FIGURES).fillMaxWidth().height(700.dp)) })

        assertTrue(boundsOf(CANCEL).bottom <= 640.dp)
        composeRule.onNodeWithTag(FIGURES).performScrollTo().assertIsDisplayed()
    }

    private fun assertConfirmsOn(ground: (EmmColors) -> Color) {
        listOf(true, false).forEach { dark: Boolean ->
            isDark = dark
            composeRule.waitForIdle()
            assertEquals(ground(colors), node(CONFIRM).colorAt(8.dp, 30.dp), "dark is $dark")
        }
    }

    private fun pressBack() {
        checkNotNull(ShadowDialog.getLatestDialog()).onBackPressed()
        composeRule.waitForIdle()
    }

    private fun boundsOf(words: String): DpRect = node(words).getUnclippedBoundsInRoot()

    private fun node(words: String): SemanticsNodeInteraction = composeRule.onNodeWithText(words)

    private fun render(
        text: String? = LOSS,
        tone: AskSheetTone = AskSheetTone.Danger,
        content: (@Composable () -> Unit)? = null,
    ) {
        composeRule.setContent {
            EmmTheme(isDark = isDark) {
                colors = LocalEmmColors.current
                AskSheet(
                    title = TITLE,
                    text = text,
                    confirmLabel = CONFIRM,
                    onConfirm = { confirmed++ },
                    dismissLabel = CANCEL,
                    onDismiss = { dismissed++ },
                    tone = tone,
                    content = content,
                    isInFlight = isInFlight,
                    failure = failure,
                    failureCount = failureCount,
                )
            }
        }
        composeRule.waitForIdle()
    }
}
