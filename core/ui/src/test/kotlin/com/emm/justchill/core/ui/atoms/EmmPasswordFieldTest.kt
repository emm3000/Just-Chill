package com.emm.justchill.core.ui.atoms

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.autofill.toAutofillValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import com.emm.justchill.core.ui.ControlOnGround
import com.emm.justchill.core.ui.colorsDownTheMiddle
import com.emm.justchill.core.ui.theme.EmmColors
import com.emm.justchill.core.ui.theme.LocalEmmColors
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val LABEL: String = "Contraseña"
private const val PASSWORD: String = "secreto"
private const val DOTS: String = "•••••••"
private const val REASON: String = "Ingresa tu contraseña"
private const val EXAMPLE: String = "Mínimo 8 caracteres"
private const val ONE_ACCESSIBILITY_PASS_MS: Long = 100
private const val LONG_ENOUGH_TO_BE_TOLD_MS: Long = 1_000

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EmmPasswordFieldTest {

    @get:Rule
    val composeRule: ComposeContentTestRule = createComposeRule()

    private val told: MutableList<String> = mutableListOf()
    private lateinit var colors: EmmColors
    private var isShown: Boolean by mutableStateOf(false)
    private var failureCount: Int by mutableIntStateOf(0)

    @Test
    fun `a hidden password is given to no screen reader`() {
        render(PASSWORD)

        assertEquals(DOTS, field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
    }

    @Test
    fun `a shown password can be read`() {
        isShown = true
        render(PASSWORD)

        assertEquals(PASSWORD, field().fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        assertEquals(PASSWORD, drawnText())
    }

    @Test
    fun `the letter just typed is drawn hidden too`() {
        render("secret")

        field().performTextInput("o")
        composeRule.mainClock.advanceTimeByFrame()

        assertEquals(DOTS, drawnText())
    }

    @Test
    fun `a hidden password is given whole to the password manager`() {
        render(PASSWORD)

        val given: CharSequence? =
            field().fetchSemanticsNode().config[SemanticsProperties.FillableData].toAutofillValue()?.textValue
        assertEquals(PASSWORD, given.toString())
        assertEquals(PASSWORD, field().fetchSemanticsNode().config[SemanticsProperties.InputText].text)
    }

    @Test
    fun `nothing of a password is saved`() {
        val registry: SaveableStateRegistry = SaveableStateRegistry(restoredValues = null, canBeSaved = { true })
        render(PASSWORD.repeat(20), registry)
        field().performTextInput("s")
        composeRule.waitForIdle()

        val saved: List<Any?> = composeRule.runOnUiThread { registry.performSave() }.values.flatten()

        assertEquals(emptyList(), saved)
    }

    @Test
    fun `what is typed in a password is told`() {
        render("")

        field().performTextInput(PASSWORD)
        composeRule.waitForIdle()

        assertEquals(listOf(PASSWORD), told)
    }

    @Test
    fun `a password says its name`() {
        render(PASSWORD)

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf(LABEL)))
    }

    @Test
    fun `a refused password tells why`() {
        render("", error = REASON)

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, REASON))
    }

    @Test
    fun `a second failure in the same words is told again`() {
        failureCount = 1
        render(PASSWORD, error = REASON)

        failureCount = 2
        composeRule.mainClock.advanceTimeBy(ONE_ACCESSIBILITY_PASS_MS)
        field().assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Error))
        composeRule.mainClock.advanceTimeBy(LONG_ENOUGH_TO_BE_TOLD_MS)

        field().assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, REASON))
    }

    @Test
    fun `the example leaves when a password is typed`() {
        render("")
        example().assertExists()

        field().performTextInput(PASSWORD)

        example().assertDoesNotExist()
    }

    @Test
    fun `the outline of a password being typed is accentInk`() {
        render("")
        assertFalse(colors.accentInk in field().colorsDownTheMiddle())

        field().performClick()

        assertTrue(colors.accentInk in field().colorsDownTheMiddle())
    }

    private fun example(): SemanticsNodeInteraction = composeRule.onNodeWithText(EXAMPLE, useUnmergedTree = true)

    private fun field(): SemanticsNodeInteraction = composeRule.onNode(hasSetTextAction())

    private fun drawnText(): String {
        val layouts: MutableList<TextLayoutResult> = mutableListOf()
        val read: ((MutableList<TextLayoutResult>) -> Boolean)? =
            field().fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action
        composeRule.runOnUiThread { read?.invoke(layouts) }
        return layouts.single().layoutInput.text.text
    }

    private fun render(startingText: String, registry: SaveableStateRegistry? = null, error: String? = null) {
        composeRule.setContent {
            val registryInUse: SaveableStateRegistry? = registry ?: LocalSaveableStateRegistry.current
            CompositionLocalProvider(LocalSaveableStateRegistry provides registryInUse) {
                ControlOnGround(isDark = true) {
                    colors = LocalEmmColors.current
                    EmmPasswordField(
                        label = LABEL,
                        typed = rememberTypedPassword(startingText = startingText, onTextChange = { told += it }),
                        isShown = isShown,
                        placeholder = EXAMPLE,
                        error = error,
                        failureCount = failureCount,
                    )
                }
            }
        }
        composeRule.waitForIdle()
    }
}
